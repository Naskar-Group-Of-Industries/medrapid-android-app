package com.rapidmed.app.data

data class LatLngPoint(
    val lat: Double,
    val lon: Double
)

data class NavTurnStep(
    val instruction: String,
    val roadName: String,
    val distanceMeters: Int,
    val direction: String
)

data class RouteResult(
    val points: List<LatLngPoint>,
    val steps: List<NavTurnStep>,
    val totalDistanceMeters: Int,
    val durationSeconds: Int
)

data class EmergencyDoctor(
    val name: String,
    val specialty: String,
    val shift: String = "On Duty Now"
)

data class Hospital(
    val id: String,
    val name: String,
    val area: String,
    val distanceKm: Double,
    val icuBedsFree: Int,
    val emergencyWaitMins: Int,
    val location: LatLngPoint,
    val emergencyDoctors: List<EmergencyDoctor>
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
    val priorityBedPrice: Int,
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

data class EmergencyMedicalId(
    val bloodGroup: String = "Not Set",
    val allergies: String = "None listed",
    val emergencyContactName: String = "Add Family Contact",
    val emergencyContactPhone: String = ""
)

enum class TripPhase {
    IDLE,
    SEARCHING,
    ARRIVING_TO_PICKUP,
    EN_ROUTE_TO_HOSPITAL,
    ARRIVED_AT_HOSPITAL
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
    val includePriorityBed: Boolean,
    val includeCriticalDoctor: Boolean,
    val planName: String,
    val totalAmount: Int,
    val dueWindowHours: Int,
    val isPaid: Boolean = false
)
