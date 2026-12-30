package com.rapidmed.app.data

import androidx.compose.runtime.Immutable

@Immutable
data class LatLngPoint(
    val lat: Double,
    val lon: Double
)

@Immutable
data class NavTurnStep(
    val instruction: String,
    val roadName: String,
    val distanceMeters: Int,
    val direction: String
)

@Immutable
data class RouteResult(
    val points: List<LatLngPoint>,
    val steps: List<NavTurnStep>,
    val totalDistanceMeters: Int,
    val durationSeconds: Int
)

@Immutable
data class EmergencyDoctor(
    val name: String,
    val specialty: String,
    val shift: String = "On Duty Now"
)

@Immutable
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

@Immutable
data class CityNetwork(
    val name: String,
    val samplePickup: String,
    val defaultPickupCoord: LatLngPoint,
    val readyUnits: Int,
    val nearbyUnitOffsets: List<LatLngPoint>,
    val hospitals: List<Hospital>
)

@Immutable
data class AmbulanceTier(
    val id: String,
    val title: String,
    val specs: String,
    val etaMins: Int,
    val baseFare: Int,
    val platePrefix: String
)

enum class BillingTenure(
    val shortLabel: String,
    val fullLabel: String,
    val months: Int,
    val savingsPct: Int
) {
    MONTHLY("1M", "Monthly", 1, 0),
    QUARTERLY("3M", "3 Months", 3, 12),
    HALF_YEARLY("6M", "6 Months", 6, 20),
    YEARLY("1Y", "Yearly", 12, 30)
}

@Immutable
data class PlanQuotaLimits(
    val maxDiscountedRidesPerCycle: Int,
    val maxAmbulanceDiscountCapInr: Int,
    val freeNurseQuota: Int,
    val nurseOverQuotaRate: Int,
    val freeBedQuota: Int,
    val bedMemberRate: Int,
    val freeDoctorQuota: Int,
    val doctorMemberRate: Int,
    val limitSummaryLines: List<String>
)

@Immutable
data class MembershipPlan(
    val id: String,
    val name: String,
    val monthlyPrice: Int,
    val maxMembers: Int,
    val coverageLabel: String,
    val badge: String?,
    val baseFareDiscountPct: Int,
    val settlementWindowHours: Int,
    val frontHighlights: List<String>,
    val backExtendedFeatures: List<String>,
    val limits: PlanQuotaLimits
) {
    /** Extra family members allowed beyond the primary account holder */
    val maxAdditionalFamilyMembers: Int
        get() = (maxMembers - 1).coerceAtLeast(0)

    fun priceForTenure(tenure: BillingTenure): Int {
        if (monthlyPrice == 0) return 0
        val gross = monthlyPrice * tenure.months
        val net = gross * (100 - tenure.savingsPct) / 100.0
        return kotlin.math.round(net).toInt()
    }

    fun effectiveMonthlyPrice(tenure: BillingTenure): Int {
        if (monthlyPrice == 0) return 0
        return kotlin.math.round(priceForTenure(tenure).toDouble() / tenure.months).toInt()
    }
}

@Immutable
data class FamilyMember(
    val id: String,
    val fullName: String,
    val relation: String,
    val age: String,
    val phoneNumber: String,
    val bloodGroup: String,
    val medicalConditions: String
)

@Immutable
data class PlanUsageTracker(
    val activePlanId: String = "free_0",
    val activeTenure: BillingTenure = BillingTenure.MONTHLY,
    val ridesUsed: Int = 0,
    val freeNursesUsed: Int = 0,
    val freeBedsUsed: Int = 0,
    val freeDoctorsUsed: Int = 0
)

@Immutable
data class CalculatedDispatchPricing(
    val originalBaseFare: Int,
    val discountedBaseFare: Int,
    val ambulanceSavings: Int,
    val discountAppliedLabel: String?,
    val nurseCost: Int,
    val nurseQuotaUsed: Boolean,
    val priorityBedCost: Int,
    val bedQuotaUsed: Boolean,
    val doctorCost: Int,
    val doctorQuotaUsed: Boolean,
    val totalPayable: Int,
    val totalSavings: Int
)

@Immutable
data class VerifiedUser(
    val fullName: String,
    val phoneNumber: String,
    val isPhoneVerified: Boolean,
    val termsAcceptedAt: String,
    val upiMandateLinked: Boolean = false
)

@Immutable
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

@Immutable
data class ActiveRideSession(
    val invoice: PostPayInvoice,
    val phase: TripPhase,
    val triageSeverity: TriageSeverity = TriageSeverity.URGENT,
    val boardingPin: String,
    val driverName: String,
    val driverRating: String,
    val driverPhone: String,
    val pickupCoord: LatLngPoint,
    val hospitalCoord: LatLngPoint,
    val ambulanceStartCoord: LatLngPoint,
    val multiAppSync: MultiAppSyncState = MultiAppSyncState()
)

@Immutable
data class PostPayInvoice(
    val invoiceId: String,
    val bookingId: String,
    val invoiceType: String = "DISPATCH",
    val createdAt: String,
    val patientLabel: String = "Self",
    val city: String,
    val pickup: String,
    val hospitalName: String,
    val ambulanceTitle: String,
    val vehiclePlate: String,
    val originalBaseFare: Int,
    val ambulanceDiscount: Int,
    val discountLabel: String,
    val includeNurse: Boolean,
    val nurseCharge: Int,
    val includePriorityBed: Boolean,
    val priorityBedCharge: Int,
    val includeCriticalDoctor: Boolean,
    val doctorCharge: Int,
    val planName: String,
    val totalAmount: Int,
    val dueWindowHours: Int,
    val isPaid: Boolean = false
)

@Immutable
data class IslandBannerNotice(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val subtitle: String,
    val badge: String = "LIVE"
)

@Immutable
data class TrafficReport(
    val speedKmh: Int,
    val trafficLevel: String,      // "Clear Roads", "Light Traffic", "Moderate Traffic", "Heavy Traffic"
    val spokenTrafficDesc: String, // Natural spoken phrasing for radio voice
    val adjustedEtaMins: Int
)

@Immutable
data class LiveTripMetrics(
    val remainingMins: Int = 4,
    val remainingMeters: Int = 0,
    val progress: Float = 0f,
    val speedKmh: Int = 34,
    val trafficLevel: String = "Light Traffic",
    val currentInstruction: String = "Navigating fastest emergency route",
    val turnDirection: String = "straight"
)

enum class AppRole(val code: String) {
    PATIENT("PATIENT"),
    DRIVER("DRIVER"),
    HOSPITAL("HOSPITAL"),
    NURSE("NURSE"),
    DOCTOR("DOCTOR")
}

enum class TriageSeverity(
    val label: String,
    val code: String,
    val crewBrief: String
) {
    STANDARD("Standard", "STANDARD", "Stable transport"),
    URGENT("Urgent", "URGENT", "Priority emergency"),
    CRITICAL("Critical", "CRITICAL", "Life-threatening • Code 3 Max")
}

@Immutable
data class MultiAppSyncState(
    val driverStatus: String = "Matching Driver App...",
    val hospitalStatus: String = "Pre-alerting Hospital Desk...",
    val reservedBedLabel: String? = null,
    val receivingDoctorName: String? = null,
    val nurseStatus: String = "Not Requested",
    val nurseName: String? = null,
    val doctorStatus: String = "Not Requested",
    val doctorName: String? = null,
    val socketConnected: Boolean = false,
    val escalatedMidTrip: Boolean = false
)

@Immutable
data class ServerEndpointConfig(
    val useLiveBackend: Boolean = false,
    val baseUrl: String = "https://api.rapidmed.in/v1",
    val wsBaseUrl: String = "wss://api.rapidmed.in/v1"
)
