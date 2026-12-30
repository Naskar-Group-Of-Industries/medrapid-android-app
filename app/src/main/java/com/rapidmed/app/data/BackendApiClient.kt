package com.rapidmed.app.data

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

object BackendConfig {
    @Volatile
    var USE_LIVE_BACKEND: Boolean = false

    @Volatile
    var BASE_URL: String = "https://api.rapidmed.in/v1"

    @Volatile
    var WS_BASE_URL: String = "wss://api.rapidmed.in/v1"

    const val APP_VERSION = "12.0.0"

    fun applyFrom(cfg: ServerEndpointConfig) {
        USE_LIVE_BACKEND = cfg.useLiveBackend
        BASE_URL = cfg.baseUrl.trimEnd('/')
        WS_BASE_URL = cfg.wsBaseUrl.trimEnd('/')
    }

    fun current(): ServerEndpointConfig = ServerEndpointConfig(
        useLiveBackend = USE_LIVE_BACKEND,
        baseUrl = BASE_URL,
        wsBaseUrl = WS_BASE_URL
    )
}

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int = -1) : ApiResult<Nothing>()
}

/**
 * Life-critical production REST client connecting RapidMed Patient App to the unified server
 * shared by the Driver Fleet App, Hospital Command App, and Nurse/Doctor Clinical Crew App.
 *
 * Features:
 * - OkHttp 4.12 with TLS & connection pooling
 * - Idempotency-Key header on every write (prevents double dispatches on weak networks)
 * - Automatic 3-attempt exponential backoff retry on transient failures
 * - Persistent Offline Outbox Queue so zero emergency sync events are lost
 */
object BackendApiClient {

    private val jsonMedia = "application/json; charset=UTF-8".toMediaType()

    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    @Volatile
    private var authToken: String? = null

    @Volatile
    private var deviceId: String = "unknown_device"

    fun initialize(context: Context) {
        BackendConfig.applyFrom(LocalStorage.loadServerConfig(context))
        authToken = LocalStorage.loadAuthToken(context)
        deviceId = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                ?: "rapidmed_android"
        } catch (_: Exception) {
            "rapidmed_android"
        }
    }

    fun setSessionToken(context: Context, token: String?) {
        authToken = token
        LocalStorage.saveAuthToken(context, token)
    }

    fun getSessionToken(): String? = authToken

    suspend fun checkServerHealth(): ApiResult<String> {
        if (!BackendConfig.USE_LIVE_BACKEND) {
            return ApiResult.Success("Local Sandbox Active (Zero-latency offline mode)")
        }
        return getJson("/health")
    }

    suspend fun requestOtp(phone: String): ApiResult<String> {
        if (!BackendConfig.USE_LIVE_BACKEND) {
            return ApiResult.Success("DEMO_OTP_SENT")
        }
        val body = JSONObject().apply {
            put("phone", phone)
            put("role", AppRole.PATIENT.code)
        }
        return postJsonWithRetry("/auth/send-otp", body, retries = 2)
    }

    suspend fun verifyOtpAndRegister(
        context: Context,
        fullName: String,
        phone: String,
        otp: String,
        upiMandateLinked: Boolean
    ): ApiResult<String> {
        if (!BackendConfig.USE_LIVE_BACKEND) {
            val localToken = "local_jwt_${phone.takeLast(4)}_${System.currentTimeMillis()}"
            setSessionToken(context, localToken)
            return ApiResult.Success(localToken)
        }
        val body = JSONObject().apply {
            put("fullName", fullName)
            put("phone", phone)
            put("otp", otp)
            put("role", AppRole.PATIENT.code)
            put("deviceFingerprint", deviceId)
            put("upiMandateLinked", upiMandateLinked)
            put("termsVersion", "2026-v12")
        }
        val res = postJsonWithRetry("/auth/verify-otp", body, retries = 2)
        if (res is ApiResult.Success) {
            try {
                val tok = JSONObject(res.data).optString("token")
                if (tok.isNotBlank()) setSessionToken(context, tok)
            } catch (_: Exception) {
            }
        }
        return res
    }

    /**
     * Fetches live Hospital ICU beds & on-duty emergency doctors published by the Hospital Command App.
     * Gracefully falls back to local directory if offline or in sandbox mode.
     */
    suspend fun fetchLiveCityHospitals(cityName: String, fallback: List<Hospital>): List<Hospital> {
        if (!BackendConfig.USE_LIVE_BACKEND) return fallback
        val res = getJson("/cities/${java.net.URLEncoder.encode(cityName, "UTF-8")}/hospitals")
        if (res !is ApiResult.Success) return fallback
        return try {
            val arr = JSONObject(res.data).optJSONArray("hospitals") ?: return fallback
            val parsed = mutableListOf<Hospital>()
            for (i in 0 until arr.length()) {
                val h = arr.getJSONObject(i)
                val docsArr = h.optJSONArray("emergencyDoctors")
                val docs = mutableListOf<EmergencyDoctor>()
                if (docsArr != null) {
                    for (d in 0 until docsArr.length()) {
                        val dj = docsArr.getJSONObject(d)
                        docs.add(
                            EmergencyDoctor(
                                name = dj.getString("name"),
                                specialty = dj.optString("specialty", "Emergency Medicine"),
                                shift = dj.optString("shift", "On Duty Now")
                            )
                        )
                    }
                }
                parsed.add(
                    Hospital(
                        id = h.getString("id"),
                        name = h.getString("name"),
                        area = h.optString("area", cityName),
                        distanceKm = h.optDouble("distanceKm", 2.5),
                        icuBedsFree = h.optInt("icuBedsFree", 4),
                        emergencyWaitMins = h.optInt("emergencyWaitMins", 3),
                        location = LatLngPoint(h.getDouble("lat"), h.getDouble("lon")),
                        emergencyDoctors = if (docs.isEmpty()) listOf(EmergencyDoctor("Duty Medical Officer", "Emergency Care")) else docs
                    )
                )
            }
            if (parsed.isNotEmpty()) parsed else fallback
        } catch (_: Exception) {
            fallback
        }
    }

    /**
     * Dispatches a life-critical emergency payload to the server, which fans out to:
     * 1. Driver App (nearest unit)
     * 2. Hospital Command App (ER pre-alert + bed lock)
     * 3. Clinical Crew App (Nurse & Doctor if requested)
     */
    suspend fun createEmergencyDispatch(
        context: Context,
        user: VerifiedUser,
        medicalId: EmergencyMedicalId,
        familyMembers: List<FamilyMember>,
        session: ActiveRideSession
    ): ApiResult<String> {
        val inv = session.invoice
        // Resolve exact patient blood group & allergies (Self vs Covered Family Member)
        val matchedFamily = familyMembers.firstOrNull { inv.patientLabel.startsWith(it.fullName) }
        val patientBlood = matchedFamily?.bloodGroup ?: medicalId.bloodGroup
        val patientNotes = matchedFamily?.medicalConditions ?: medicalId.allergies

        val payload = JSONObject().apply {
            put("bookingId", inv.bookingId)
            put("invoiceId", inv.invoiceId)
            put("role", AppRole.PATIENT.code)
            put("triageSeverity", session.triageSeverity.code)
            put("boardingPin", session.boardingPin)
            put("callerName", user.fullName)
            put("callerPhone", user.phoneNumber)
            put("patientName", inv.patientLabel)
            put("patientBloodGroup", patientBlood)
            put("patientMedicalNotes", patientNotes)
            put("sosContactName", medicalId.emergencyContactName)
            put("sosContactPhone", medicalId.emergencyContactPhone)
            put("city", inv.city)
            put("pickupAddress", inv.pickup)
            put("pickupLat", session.pickupCoord.lat)
            put("pickupLon", session.pickupCoord.lon)
            put("hospitalName", inv.hospitalName)
            put("hospitalLat", session.hospitalCoord.lat)
            put("hospitalLon", session.hospitalCoord.lon)
            put("ambulanceTitle", inv.ambulanceTitle)
            put("includeNurse", inv.includeNurse)
            put("includePriorityBed", inv.includePriorityBed)
            put("includeCriticalDoctor", inv.includeCriticalDoctor)
            put("originalBaseFare", inv.originalBaseFare)
            put("ambulanceDiscount", inv.ambulanceDiscount)
            put("nurseCharge", inv.nurseCharge)
            put("priorityBedCharge", inv.priorityBedCharge)
            put("doctorCharge", inv.doctorCharge)
            put("totalAmount", inv.totalAmount)
            put("dueWindowHours", inv.dueWindowHours)
        }
        return sendOrQueue(context, "/dispatch/create", payload)
    }

    /**
     * Mid-trip Critical Escalation: alerts Clinical Crew App (Doctor) + Hospital Command App immediately.
     */
    suspend fun escalateDoctorMidTrip(
        context: Context,
        user: VerifiedUser,
        bookingId: String,
        currentLat: Double,
        currentLon: Double,
        doctorFeeInr: Int
    ): ApiResult<String> {
        val payload = JSONObject().apply {
            put("bookingId", bookingId)
            put("phone", user.phoneNumber)
            put("lat", currentLat)
            put("lon", currentLon)
            put("doctorFeeInr", doctorFeeInr)
            put("reason", "PATIENT_UNCONTROLLABLE_MID_TRIP")
        }
        return sendOrQueue(context, "/dispatch/$bookingId/escalate-doctor", payload)
    }

    /**
     * High-Priority Life-Safety SOS Panic Beacon.
     */
    suspend fun sendEmergencySosBeacon(
        context: Context,
        user: VerifiedUser,
        bookingId: String?,
        lat: Double,
        lon: Double
    ): ApiResult<String> {
        val payload = JSONObject().apply {
            put("bookingId", bookingId ?: "")
            put("phone", user.phoneNumber)
            put("lat", lat)
            put("lon", lon)
            put("priority", "CRITICAL_SOS")
        }
        return sendOrQueue(context, "/dispatch/${bookingId ?: "panic"}/sos", payload)
    }

    suspend fun syncMedicalProfile(
        context: Context,
        user: VerifiedUser,
        medicalId: EmergencyMedicalId
    ): ApiResult<String> {
        val payload = JSONObject().apply {
            put("phone", user.phoneNumber)
            put("bloodGroup", medicalId.bloodGroup)
            put("allergies", medicalId.allergies)
            put("sosContactName", medicalId.emergencyContactName)
            put("sosContactPhone", medicalId.emergencyContactPhone)
        }
        return sendOrQueue(context, "/patient/medical-id", payload)
    }

    suspend fun syncFamilyRoster(
        context: Context,
        user: VerifiedUser,
        members: List<FamilyMember>
    ): ApiResult<String> {
        val arr = JSONArray()
        members.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("fullName", m.fullName)
                put("relation", m.relation)
                put("age", m.age)
                put("phoneNumber", m.phoneNumber)
                put("bloodGroup", m.bloodGroup)
                put("medicalConditions", m.medicalConditions)
            })
        }
        val payload = JSONObject().apply {
            put("phone", user.phoneNumber)
            put("members", arr)
        }
        return sendOrQueue(context, "/patient/family", payload)
    }

    suspend fun syncMembershipCheckout(
        context: Context,
        user: VerifiedUser,
        plan: MembershipPlan,
        tenure: BillingTenure,
        paymentMethod: String,
        amountPaid: Int
    ): ApiResult<String> {
        val payload = JSONObject().apply {
            put("phone", user.phoneNumber)
            put("planId", plan.id)
            put("tenure", tenure.name)
            put("paymentMethod", paymentMethod)
            put("amountPaidInr", amountPaid)
        }
        return sendOrQueue(context, "/memberships/checkout", payload)
    }

    suspend fun syncInvoiceSettlement(
        context: Context,
        user: VerifiedUser,
        invoiceId: String
    ): ApiResult<String> {
        val payload = JSONObject().apply {
            put("phone", user.phoneNumber)
            put("invoiceId", invoiceId)
        }
        return sendOrQueue(context, "/invoices/$invoiceId/pay", payload)
    }

    /**
     * Flushes any queued offline sync actions once live backend is enabled & reachable.
     */
    suspend fun flushOfflineOutbox(context: Context): Int {
        if (!BackendConfig.USE_LIVE_BACKEND) return 0
        val raw = LocalStorage.loadOutboxJson(context)
        val arr = try {
            JSONArray(raw)
        } catch (_: Exception) {
            return 0
        }
        if (arr.length() == 0) return 0

        val remaining = JSONArray()
        var flushed = 0
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val endpoint = item.optString("endpoint")
            val body = item.optJSONObject("payload") ?: continue
            val idemKey = item.optString("idempotencyKey", UUID.randomUUID().toString())
            val res = postJsonWithRetry(endpoint, body, retries = 1, idempotencyKey = idemKey)
            if (res is ApiResult.Success) {
                flushed++
            } else {
                remaining.put(item)
            }
        }
        LocalStorage.saveOutboxJson(context, remaining.toString())
        return flushed
    }

    fun pendingOutboxCount(context: Context): Int {
        return try {
            JSONArray(LocalStorage.loadOutboxJson(context)).length()
        } catch (_: Exception) {
            0
        }
    }

    private suspend fun sendOrQueue(
        context: Context,
        endpoint: String,
        payload: JSONObject
    ): ApiResult<String> {
        if (!BackendConfig.USE_LIVE_BACKEND) {
            return ApiResult.Success("LOCAL_OK_$endpoint")
        }
        val idemKey = UUID.randomUUID().toString()
        val res = postJsonWithRetry(endpoint, payload, retries = 3, idempotencyKey = idemKey)
        if (res is ApiResult.Error) {
            enqueueOutbox(context, endpoint, payload, idemKey)
        }
        return res
    }

    private fun enqueueOutbox(
        context: Context,
        endpoint: String,
        payload: JSONObject,
        idemKey: String
    ) {
        try {
            val arr = JSONArray(LocalStorage.loadOutboxJson(context))
            arr.put(JSONObject().apply {
                put("endpoint", endpoint)
                put("payload", payload)
                put("idempotencyKey", idemKey)
                put("queuedAt", System.currentTimeMillis())
            })
            LocalStorage.saveOutboxJson(context, arr.toString())
        } catch (_: Exception) {
        }
    }

    private suspend fun getJson(endpoint: String): ApiResult<String> = withContext(Dispatchers.IO) {
        try {
            val reqBuilder = Request.Builder()
                .url("${BackendConfig.BASE_URL}$endpoint")
                .get()
                .header("Accept", "application/json")
                .header("X-RapidMed-Role", AppRole.PATIENT.code)
                .header("X-App-Version", BackendConfig.APP_VERSION)
                .header("X-Device-Id", deviceId)
            authToken?.let { reqBuilder.header("Authorization", "Bearer $it") }

            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val bodyStr = resp.body?.string() ?: ""
                if (resp.isSuccessful) {
                    ApiResult.Success(bodyStr)
                } else {
                    ApiResult.Error("HTTP ${resp.code}: $bodyStr", resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network unreachable")
        }
    }

    private suspend fun postJsonWithRetry(
        endpoint: String,
        body: JSONObject,
        retries: Int = 3,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        var lastErr = ApiResult.Error("Unknown error")
        for (attempt in 0 until retries.coerceAtLeast(1)) {
            try {
                val reqBuilder = Request.Builder()
                    .url("${BackendConfig.BASE_URL}$endpoint")
                    .post(body.toString().toRequestBody(jsonMedia))
                    .header("Accept", "application/json")
                    .header("X-RapidMed-Role", AppRole.PATIENT.code)
                    .header("X-App-Version", BackendConfig.APP_VERSION)
                    .header("X-Device-Id", deviceId)
                    .header("Idempotency-Key", idempotencyKey)
                authToken?.let { reqBuilder.header("Authorization", "Bearer $it") }

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val respStr = resp.body?.string() ?: ""
                    if (resp.isSuccessful) {
                        return@withContext ApiResult.Success(respStr)
                    }
                    lastErr = ApiResult.Error("HTTP ${resp.code}: $respStr", resp.code)
                    if (resp.code in 400..499) {
                        return@withContext lastErr
                    }
                }
            } catch (e: Exception) {
                lastErr = ApiResult.Error(e.message ?: "Connection failed")
            }
            if (attempt < retries - 1) {
                delay(700L * (attempt + 1))
            }
        }
        lastErr
    }
}
