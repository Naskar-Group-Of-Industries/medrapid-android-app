package com.rapidmed.app.data

data class LatLngPoint(
    val lat: Double,
    val lon: Double
)

data class NavTurnStep(
    val instruction: String,
    val roadName: String,
    val distanceMeters: Int,
    val direction: String // "left", "right", "straight", "arrive"
)

data class RouteResult(
    val points: List<LatLngPoint>,
    val steps: List<NavTurnStep>,
    val totalDistanceMeters: Int,
    val durationSeconds: Int
)

data class ErDoctor(
    val name: String,
    val specialty: String,
    val shift: String = "On ER Bay"
)

data class Hospital(
    val id: String,
    val name: String,
    val area: String,
    val distanceKm: Double,
    val icuBedsFree: Int,
    val erWaitMins: Int,
    val location: LatLngPoint,
    val erDoctors: List<ErDoctor>
)

data class CityNetwork(
    val name: String,
    val samplePickup: String,
    val defaultPickupCoord: LatLngPoint,
    val readyUnits: Int,
    val nearbyUnitOffsets: List<LatLngPoint>,
    val hospitals: List<Hospital>
)

data class AmbulanceTier(
    val id: String,
    val title: String,
    val specs: String,
    val etaMins: Int,
    val baseFare: Int,
    val platePrefix: String
)

data class MembershipPlan(
    val id: String,
    val name: String,
    val monthlyPrice: Int,
    val coverageLabel: String,
    val badge: String?,
    val baseFareDiscountPct: Int,
    val nursePrice: Int,
    val erAppointmentPrice: Int,
    val criticalDoctorPrice: Int,
    val settlementWindowHours: Int,
    val perks: List<String>
)

data class VerifiedUser(
    val fullName: String,
    val phoneNumber: String,
    val isPhoneVerified: Boolean,
    val termsAcceptedAt: String,
    val upiMandateLinked: Boolean = false
)

enum class TripPhase {
    IDLE,
    SEARCHING,
    ARRIVING_TO_PICKUP,
    EN_ROUTE_TO_HOSPITAL,
    ARRIVED_AT_ER
}

data class ActiveRideSession(
    val invoice: PostPayInvoice,
    val phase: TripPhase,
    val boardingPin: String,
    val driverName: String,
    val driverRating: String,
    val driverPhone: String,
    val pickupCoord: LatLngPoint,
    val hospitalCoord: LatLngPoint,
    val ambulanceStartCoord: LatLngPoint
)

data class PostPayInvoice(
    val invoiceId: String,
    val bookingId: String,
    val city: String,
    val pickup: String,
    val hospitalName: String,
    val ambulanceTitle: String,
    val vehiclePlate: String,
    val includeNurse: Boolean,
    val includeEmergencyAppt: Boolean,
    val includeCriticalDoctor: Boolean,
    val planName: String,
    val totalAmount: Int,
    val dueWindowHours: Int,
    val isPaid: Boolean = false
)
