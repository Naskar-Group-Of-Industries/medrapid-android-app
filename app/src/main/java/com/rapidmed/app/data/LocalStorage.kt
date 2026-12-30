package com.rapidmed.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object LocalStorage {
    private const val PREFS_NAME = "rapidmed_prefs_v4"
    private const val KEY_USER = "verified_user"
    private const val KEY_USAGE = "plan_usage_v7"
    private const val KEY_INVOICES = "postpay_invoices_v7"
    private const val KEY_MED_ID = "emergency_medical_id"
    private const val KEY_VOICE_ENABLED = "gta_voice_enabled"
    private const val KEY_FAMILY_MEMBERS = "covered_family_members_v11"
    private const val KEY_AUTH_TOKEN = "auth_jwt_token_v12"
    private const val KEY_SERVER_CFG = "server_endpoint_cfg_v12"
    private const val KEY_ACTIVE_TRIP = "active_ride_session_v12"
    private const val KEY_OUTBOX_QUEUE = "sync_outbox_queue_v12"

    fun saveUser(context: Context, user: VerifiedUser) {
        val json = JSONObject().apply {
            put("fullName", user.fullName)
            put("phoneNumber", user.phoneNumber)
            put("isPhoneVerified", user.isPhoneVerified)
            put("termsAcceptedAt", user.termsAcceptedAt)
            put("upiMandateLinked", user.upiMandateLinked)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER, json.toString())
            .apply()
    }

    fun loadUser(context: Context): VerifiedUser? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER, null) ?: return null
        return try {
            val json = JSONObject(raw)
            VerifiedUser(
                fullName = json.getString("fullName"),
                phoneNumber = json.getString("phoneNumber"),
                isPhoneVerified = json.optBoolean("isPhoneVerified", true),
                termsAcceptedAt = json.optString("termsAcceptedAt", "Verified & Signed"),
                upiMandateLinked = json.optBoolean("upiMandateLinked", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveMedicalId(context: Context, medId: EmergencyMedicalId) {
        val json = JSONObject().apply {
            put("bloodGroup", medId.bloodGroup)
            put("allergies", medId.allergies)
            put("emergencyContactName", medId.emergencyContactName)
            put("emergencyContactPhone", medId.emergencyContactPhone)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MED_ID, json.toString())
            .apply()
    }

    fun loadMedicalId(context: Context): EmergencyMedicalId {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MED_ID, null) ?: return EmergencyMedicalId()
        return try {
            val json = JSONObject(raw)
            EmergencyMedicalId(
                bloodGroup = json.optString("bloodGroup", "Not Set"),
                allergies = json.optString("allergies", "None listed"),
                emergencyContactName = json.optString("emergencyContactName", "Add Family Contact"),
                emergencyContactPhone = json.optString("emergencyContactPhone", "")
            )
        } catch (_: Exception) {
            EmergencyMedicalId()
        }
    }

    fun savePlanUsage(context: Context, usage: PlanUsageTracker) {
        val json = JSONObject().apply {
            put("activePlanId", usage.activePlanId)
            put("activeTenure", usage.activeTenure.name)
            put("ridesUsed", usage.ridesUsed)
            put("freeNursesUsed", usage.freeNursesUsed)
            put("freeBedsUsed", usage.freeBedsUsed)
            put("freeDoctorsUsed", usage.freeDoctorsUsed)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USAGE, json.toString())
            .apply()
    }

    fun loadPlanUsage(context: Context): PlanUsageTracker {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USAGE, null) ?: return PlanUsageTracker()
        return try {
            val json = JSONObject(raw)
            val tenure = try {
                BillingTenure.valueOf(json.optString("activeTenure", "MONTHLY"))
            } catch (_: Exception) {
                BillingTenure.MONTHLY
            }
            PlanUsageTracker(
                activePlanId = json.optString("activePlanId", "free_0"),
                activeTenure = tenure,
                ridesUsed = json.optInt("ridesUsed", 0),
                freeNursesUsed = json.optInt("freeNursesUsed", 0),
                freeBedsUsed = json.optInt("freeBedsUsed", 0),
                freeDoctorsUsed = json.optInt("freeDoctorsUsed", 0)
            )
        } catch (_: Exception) {
            PlanUsageTracker()
        }
    }

    fun saveInvoices(context: Context, invoices: List<PostPayInvoice>) {
        val arr = JSONArray()
        invoices.forEach { inv ->
            arr.put(JSONObject().apply {
                put("invoiceId", inv.invoiceId)
                put("bookingId", inv.bookingId)
                put("invoiceType", inv.invoiceType)
                put("createdAt", inv.createdAt)
                put("patientLabel", inv.patientLabel)
                put("city", inv.city)
                put("pickup", inv.pickup)
                put("hospitalName", inv.hospitalName)
                put("ambulanceTitle", inv.ambulanceTitle)
                put("vehiclePlate", inv.vehiclePlate)
                put("originalBaseFare", inv.originalBaseFare)
                put("ambulanceDiscount", inv.ambulanceDiscount)
                put("discountLabel", inv.discountLabel)
                put("includeNurse", inv.includeNurse)
                put("nurseCharge", inv.nurseCharge)
                put("includePriorityBed", inv.includePriorityBed)
                put("priorityBedCharge", inv.priorityBedCharge)
                put("includeCriticalDoctor", inv.includeCriticalDoctor)
                put("doctorCharge", inv.doctorCharge)
                put("planName", inv.planName)
                put("totalAmount", inv.totalAmount)
                put("dueWindowHours", inv.dueWindowHours)
                put("isPaid", inv.isPaid)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_INVOICES, arr.toString())
            .apply()
    }

    fun loadInvoices(context: Context): List<PostPayInvoice> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_INVOICES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<PostPayInvoice>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    PostPayInvoice(
                        invoiceId = obj.getString("invoiceId"),
                        bookingId = obj.getString("bookingId"),
                        invoiceType = obj.optString("invoiceType", "DISPATCH"),
                        createdAt = obj.optString("createdAt", "Today"),
                        patientLabel = obj.optString("patientLabel", "Self"),
                        city = obj.getString("city"),
                        pickup = obj.optString("pickup", ""),
                        hospitalName = obj.getString("hospitalName"),
                        ambulanceTitle = obj.getString("ambulanceTitle"),
                        vehiclePlate = obj.optString("vehiclePlate", ""),
                        originalBaseFare = obj.optInt("originalBaseFare", obj.getInt("totalAmount")),
                        ambulanceDiscount = obj.optInt("ambulanceDiscount", 0),
                        discountLabel = obj.optString("discountLabel", ""),
                        includeNurse = obj.optBoolean("includeNurse", false),
                        nurseCharge = obj.optInt("nurseCharge", 0),
                        includePriorityBed = obj.optBoolean("includePriorityBed", false),
                        priorityBedCharge = obj.optInt("priorityBedCharge", 0),
                        includeCriticalDoctor = obj.optBoolean("includeCriticalDoctor", false),
                        doctorCharge = obj.optInt("doctorCharge", 0),
                        planName = obj.optString("planName", "Rapid Free"),
                        totalAmount = obj.getInt("totalAmount"),
                        dueWindowHours = obj.optInt("dueWindowHours", 24),
                        isPaid = obj.optBoolean("isPaid", false)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveVoiceEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_VOICE_ENABLED, enabled)
            .apply()
    }

    fun isVoiceEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_VOICE_ENABLED, true)
    }

    fun saveFamilyMembers(context: Context, members: List<FamilyMember>) {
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
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FAMILY_MEMBERS, arr.toString())
            .apply()
    }

    fun loadFamilyMembers(context: Context): List<FamilyMember> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FAMILY_MEMBERS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<FamilyMember>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    FamilyMember(
                        id = obj.getString("id"),
                        fullName = obj.getString("fullName"),
                        relation = obj.optString("relation", "Family"),
                        age = obj.optString("age", ""),
                        phoneNumber = obj.optString("phoneNumber", ""),
                        bloodGroup = obj.optString("bloodGroup", "Not Set"),
                        medicalConditions = obj.optString("medicalConditions", "None")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveAuthToken(context: Context, token: String?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (token.isNullOrBlank()) prefs.remove(KEY_AUTH_TOKEN) else prefs.putString(KEY_AUTH_TOKEN, token)
        prefs.apply()
    }

    fun loadAuthToken(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_AUTH_TOKEN, null)
    }

    fun saveServerConfig(context: Context, cfg: ServerEndpointConfig) {
        val json = JSONObject().apply {
            put("useLiveBackend", cfg.useLiveBackend)
            put("baseUrl", cfg.baseUrl)
            put("wsBaseUrl", cfg.wsBaseUrl)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SERVER_CFG, json.toString())
            .apply()
    }

    fun loadServerConfig(context: Context): ServerEndpointConfig {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SERVER_CFG, null) ?: return ServerEndpointConfig()
        return try {
            val j = JSONObject(raw)
            ServerEndpointConfig(
                useLiveBackend = j.optBoolean("useLiveBackend", false),
                baseUrl = j.optString("baseUrl", "https://api.rapidmed.in/v1"),
                wsBaseUrl = j.optString("wsBaseUrl", "wss://api.rapidmed.in/v1")
            )
        } catch (_: Exception) {
            ServerEndpointConfig()
        }
    }

    fun saveActiveRideSession(context: Context, session: ActiveRideSession?) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (session == null || session.phase == TripPhase.IDLE) {
            editor.remove(KEY_ACTIVE_TRIP).apply()
            return
        }
        val inv = session.invoice
        val json = JSONObject().apply {
            put("phase", session.phase.name)
            put("triageSeverity", session.triageSeverity.name)
            put("boardingPin", session.boardingPin)
            put("driverName", session.driverName)
            put("driverRating", session.driverRating)
            put("driverPhone", session.driverPhone)
            put("pickupLat", session.pickupCoord.lat)
            put("pickupLon", session.pickupCoord.lon)
            put("hospLat", session.hospitalCoord.lat)
            put("hospLon", session.hospitalCoord.lon)
            put("ambLat", session.ambulanceStartCoord.lat)
            put("ambLon", session.ambulanceStartCoord.lon)
            put("driverStatus", session.multiAppSync.driverStatus)
            put("hospitalStatus", session.multiAppSync.hospitalStatus)
            put("reservedBedLabel", session.multiAppSync.reservedBedLabel ?: "")
            put("receivingDoctorName", session.multiAppSync.receivingDoctorName ?: "")
            put("nurseStatus", session.multiAppSync.nurseStatus)
            put("nurseName", session.multiAppSync.nurseName ?: "")
            put("doctorStatus", session.multiAppSync.doctorStatus)
            put("doctorName", session.multiAppSync.doctorName ?: "")
            put("escalatedMidTrip", session.multiAppSync.escalatedMidTrip)
            put("invoiceId", inv.invoiceId)
            put("bookingId", inv.bookingId)
            put("invoiceType", inv.invoiceType)
            put("createdAt", inv.createdAt)
            put("patientLabel", inv.patientLabel)
            put("city", inv.city)
            put("pickup", inv.pickup)
            put("hospitalName", inv.hospitalName)
            put("ambulanceTitle", inv.ambulanceTitle)
            put("vehiclePlate", inv.vehiclePlate)
            put("originalBaseFare", inv.originalBaseFare)
            put("ambulanceDiscount", inv.ambulanceDiscount)
            put("discountLabel", inv.discountLabel)
            put("includeNurse", inv.includeNurse)
            put("nurseCharge", inv.nurseCharge)
            put("includePriorityBed", inv.includePriorityBed)
            put("priorityBedCharge", inv.priorityBedCharge)
            put("includeCriticalDoctor", inv.includeCriticalDoctor)
            put("doctorCharge", inv.doctorCharge)
            put("planName", inv.planName)
            put("totalAmount", inv.totalAmount)
            put("dueWindowHours", inv.dueWindowHours)
            put("isPaid", inv.isPaid)
        }
        editor.putString(KEY_ACTIVE_TRIP, json.toString()).apply()
    }

    fun loadActiveRideSession(context: Context): ActiveRideSession? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVE_TRIP, null) ?: return null
        return try {
            val j = JSONObject(raw)
            val phase = TripPhase.valueOf(j.optString("phase", "ARRIVING_TO_PICKUP"))
            val severity = try {
                TriageSeverity.valueOf(j.optString("triageSeverity", "URGENT"))
            } catch (_: Exception) {
                TriageSeverity.URGENT
            }
            val inv = PostPayInvoice(
                invoiceId = j.getString("invoiceId"),
                bookingId = j.getString("bookingId"),
                invoiceType = j.optString("invoiceType", "DISPATCH"),
                createdAt = j.optString("createdAt", "Today"),
                patientLabel = j.optString("patientLabel", "Self"),
                city = j.getString("city"),
                pickup = j.optString("pickup", ""),
                hospitalName = j.getString("hospitalName"),
                ambulanceTitle = j.getString("ambulanceTitle"),
                vehiclePlate = j.optString("vehiclePlate", ""),
                originalBaseFare = j.optInt("originalBaseFare", 0),
                ambulanceDiscount = j.optInt("ambulanceDiscount", 0),
                discountLabel = j.optString("discountLabel", ""),
                includeNurse = j.optBoolean("includeNurse", false),
                nurseCharge = j.optInt("nurseCharge", 0),
                includePriorityBed = j.optBoolean("includePriorityBed", false),
                priorityBedCharge = j.optInt("priorityBedCharge", 0),
                includeCriticalDoctor = j.optBoolean("includeCriticalDoctor", false),
                doctorCharge = j.optInt("doctorCharge", 0),
                planName = j.optString("planName", "Rapid Free"),
                totalAmount = j.optInt("totalAmount", 0),
                dueWindowHours = j.optInt("dueWindowHours", 24),
                isPaid = j.optBoolean("isPaid", false)
            )
            ActiveRideSession(
                invoice = inv,
                phase = phase,
                triageSeverity = severity,
                boardingPin = j.optString("boardingPin", "1234"),
                driverName = j.optString("driverName", "R. Ahmed • Paramedic Crew"),
                driverRating = j.optString("driverRating", "4.9"),
                driverPhone = j.optString("driverPhone", SupportConfig.EMERGENCY_DISPATCH_PHONE),
                pickupCoord = LatLngPoint(j.getDouble("pickupLat"), j.getDouble("pickupLon")),
                hospitalCoord = LatLngPoint(j.getDouble("hospLat"), j.getDouble("hospLon")),
                ambulanceStartCoord = LatLngPoint(j.getDouble("ambLat"), j.getDouble("ambLon")),
                multiAppSync = MultiAppSyncState(
                    driverStatus = j.optString("driverStatus", "En Route"),
                    hospitalStatus = j.optString("hospitalStatus", "Pre-Alerted"),
                    reservedBedLabel = j.optString("reservedBedLabel").ifBlank { null },
                    receivingDoctorName = j.optString("receivingDoctorName").ifBlank { null },
                    nurseStatus = j.optString("nurseStatus", "Not Requested"),
                    nurseName = j.optString("nurseName").ifBlank { null },
                    doctorStatus = j.optString("doctorStatus", "Not Requested"),
                    doctorName = j.optString("doctorName").ifBlank { null },
                    socketConnected = false,
                    escalatedMidTrip = j.optBoolean("escalatedMidTrip", false)
                )
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveOutboxJson(context: Context, rawArrayJson: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_OUTBOX_QUEUE, rawArrayJson)
            .apply()
    }

    fun loadOutboxJson(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_OUTBOX_QUEUE, "[]") ?: "[]"
    }
}
