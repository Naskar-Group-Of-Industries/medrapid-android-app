package com.rapidmed.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object BackendConfig {
    // Flip to true and set your deployed server URL when ready for live server integration.
    const val USE_LIVE_BACKEND = false
    const val BASE_URL = "https://api.rapidmed.in/v1"
    const val CONNECT_TIMEOUT_MS = 8000
    const val READ_TIMEOUT_MS = 8000
}

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int = -1) : ApiResult<Nothing>()
}

/**
 * Clean, zero-dependency REST client wired to RapidMed's server contract.
 * Automatically executes safely on Dispatchers.IO and falls back gracefully in offline/sandbox mode.
 */
object BackendApiClient {

    private var authToken: String? = null

    fun setSessionToken(token: String?) {
        authToken = token
    }

    suspend fun syncDispatchInvoice(
        user: VerifiedUser,
        invoice: PostPayInvoice
    ): ApiResult<String> {
        if (!BackendConfig.USE_LIVE_BACKEND) {
            return ApiResult.Success("LOCAL_SYNC_${invoice.invoiceId}")
        }
        val payload = JSONObject().apply {
            put("invoiceId", invoice.invoiceId)
            put("bookingId", invoice.bookingId)
            put("invoiceType", invoice.invoiceType)
            put("phone", user.phoneNumber)
            put("city", invoice.city)
            put("pickup", invoice.pickup)
            put("hospitalName", invoice.hospitalName)
            put("ambulanceTitle", invoice.ambulanceTitle)
            put("originalBaseFare", invoice.originalBaseFare)
            put("ambulanceDiscount", invoice.ambulanceDiscount)
            put("nurseCharge", invoice.nurseCharge)
            put("priorityBedCharge", invoice.priorityBedCharge)
            put("doctorCharge", invoice.doctorCharge)
            put("totalAmount", invoice.totalAmount)
            put("dueWindowHours", invoice.dueWindowHours)
        }
        return postJson("/dispatch/create", payload)
    }

    suspend fun syncMembershipCheckout(
        user: VerifiedUser,
        plan: MembershipPlan,
        tenure: BillingTenure,
        paymentMethod: String,
        amountPaid: Int
    ): ApiResult<String> {
        if (!BackendConfig.USE_LIVE_BACKEND) {
            return ApiResult.Success("LOCAL_ORDER_${plan.id}_${tenure.name}")
        }
        val payload = JSONObject().apply {
            put("phone", user.phoneNumber)
            put("planId", plan.id)
            put("tenure", tenure.name)
            put("paymentMethod", paymentMethod)
            put("amountPaidInr", amountPaid)
        }
        return postJson("/memberships/checkout", payload)
    }

    suspend fun syncInvoiceSettlement(
        user: VerifiedUser,
        invoiceId: String
    ): ApiResult<String> {
        if (!BackendConfig.USE_LIVE_BACKEND) {
            return ApiResult.Success("SETTLED_$invoiceId")
        }
        val payload = JSONObject().apply {
            put("phone", user.phoneNumber)
            put("invoiceId", invoiceId)
        }
        return postJson("/invoices/$invoiceId/pay", payload)
    }

    private suspend fun postJson(endpoint: String, body: JSONObject): ApiResult<String> =
        withContext(Dispatchers.IO) {
            try {
                val url = URL("${BackendConfig.BASE_URL}$endpoint")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = BackendConfig.CONNECT_TIMEOUT_MS
                    readTimeout = BackendConfig.READ_TIMEOUT_MS
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                    authToken?.let { setRequestProperty("Authorization", "Bearer $it") }
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                    writer.flush()
                }
                val status = conn.responseCode
                val stream = if (status in 200..299) conn.inputStream else conn.errorStream
                val resp = stream?.bufferedReader()?.use { it.readText() } ?: ""
                conn.disconnect()
                if (status in 200..299) {
                    ApiResult.Success(resp)
                } else {
                    ApiResult.Error("Server error ($status): $resp", status)
                }
            } catch (e: Exception) {
                ApiResult.Error(e.message ?: "Network error")
            }
        }
}
