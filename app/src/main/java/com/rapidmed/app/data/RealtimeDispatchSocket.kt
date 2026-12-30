package com.rapidmed.app.data

import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

sealed class EcosystemDispatchEvent {
    data class ConnectionChanged(val connected: Boolean) : EcosystemDispatchEvent()
    data class DriverAccepted(
        val driverName: String,
        val driverPhone: String,
        val driverRating: String,
        val vehiclePlate: String,
        val location: LatLngPoint
    ) : EcosystemDispatchEvent()

    data class DriverLocationUpdate(
        val location: LatLngPoint,
        val speedKmh: Int,
        val remainingMeters: Int,
        val remainingMins: Int,
        val trafficLevel: String,
        val instruction: String,
        val direction: String
    ) : EcosystemDispatchEvent()

    data class HospitalAck(
        val status: String,
        val reservedBed: String?,
        val receivingDoctor: String?
    ) : EcosystemDispatchEvent()

    data class NurseUpdate(
        val nurseName: String,
        val status: String
    ) : EcosystemDispatchEvent()

    data class DoctorUpdate(
        val doctorName: String,
        val status: String
    ) : EcosystemDispatchEvent()

    data class PhaseChanged(val newPhase: TripPhase) : EcosystemDispatchEvent()
}

/**
 * Real-time WebSocket client bridging RapidMed Patient App with:
 * - RapidMed Driver App (live GPS, ETA, Start PIN verification)
 * - RapidMed Hospital Command App (pre-alert acknowledgment, bed reservation, handover)
 * - RapidMed Clinical Crew App (Nurse & Doctor acceptance and live status)
 */
class RealtimeDispatchSocket(
    private val onEvent: (EcosystemDispatchEvent) -> Unit
) {
    private var webSocket: WebSocket? = null

    fun connect(bookingId: String) {
        disconnect()
        if (!BackendConfig.USE_LIVE_BACKEND) return

        val token = BackendApiClient.getSessionToken().orEmpty()
        val url = "${BackendConfig.WS_BASE_URL}/ws/dispatch/$bookingId?role=${AppRole.PATIENT.code}&token=$token"
        val req = Request.Builder()
            .url(url)
            .header("X-RapidMed-Role", AppRole.PATIENT.code)
            .build()

        webSocket = BackendApiClient.httpClient.newWebSocket(
            req,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    onEvent(EcosystemDispatchEvent.ConnectionChanged(true))
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    parseIncomingEvent(text)?.let(onEvent)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    onEvent(EcosystemDispatchEvent.ConnectionChanged(false))
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    onEvent(EcosystemDispatchEvent.ConnectionChanged(false))
                }
            }
        )
    }

    fun sendPatientLocationPing(lat: Double, lon: Double) {
        val ws = webSocket ?: return
        val msg = JSONObject().apply {
            put("event", "PATIENT_LOCATION_PING")
            put("lat", lat)
            put("lon", lon)
            put("timestamp", System.currentTimeMillis())
        }
        try {
            ws.send(msg.toString())
        } catch (_: Exception) {
        }
    }

    fun disconnect() {
        try {
            webSocket?.close(1000, "Session finished")
        } catch (_: Exception) {
        }
        webSocket = null
    }

    private fun parseIncomingEvent(raw: String): EcosystemDispatchEvent? {
        return try {
            val j = JSONObject(raw)
            when (j.optString("event")) {
                "DRIVER_ACCEPTED" -> EcosystemDispatchEvent.DriverAccepted(
                    driverName = j.optString("driverName", "Assigned Driver"),
                    driverPhone = j.optString("driverPhone", SupportConfig.EMERGENCY_DISPATCH_PHONE),
                    driverRating = j.optString("driverRating", "4.9"),
                    vehiclePlate = j.optString("vehiclePlate", "AS-11-EM-0001"),
                    location = LatLngPoint(j.getDouble("lat"), j.getDouble("lon"))
                )

                "DRIVER_LOCATION_UPDATE" -> EcosystemDispatchEvent.DriverLocationUpdate(
                    location = LatLngPoint(j.getDouble("lat"), j.getDouble("lon")),
                    speedKmh = j.optInt("speedKmh", 32),
                    remainingMeters = j.optInt("remainingMeters", 500),
                    remainingMins = j.optInt("remainingMins", 2),
                    trafficLevel = j.optString("trafficLevel", "Light Traffic"),
                    instruction = j.optString("instruction", "Proceeding on fastest route"),
                    direction = j.optString("direction", "straight")
                )

                "HOSPITAL_ACK" -> EcosystemDispatchEvent.HospitalAck(
                    status = j.optString("status", "Hospital Confirmed"),
                    reservedBed = j.optString("reservedBed").ifBlank { null },
                    receivingDoctor = j.optString("receivingDoctor").ifBlank { null }
                )

                "NURSE_UPDATE" -> EcosystemDispatchEvent.NurseUpdate(
                    nurseName = j.optString("nurseName", "On-Board Nurse"),
                    status = j.optString("status", "Assigned")
                )

                "DOCTOR_UPDATE" -> EcosystemDispatchEvent.DoctorUpdate(
                    doctorName = j.optString("doctorName", "Emergency Physician"),
                    status = j.optString("status", "Dispatched")
                )

                "PHASE_CHANGE" -> {
                    val phase = TripPhase.valueOf(j.getString("phase"))
                    EcosystemDispatchEvent.PhaseChanged(phase)
                }

                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }
}
