package com.rapidmed.app.data

import kotlin.math.min
import kotlin.math.roundToInt

object SupportConfig {
    const val SUPPORT_EMAIL = "shahalamlaskar.official@gmail.com"
    const val EMERGENCY_DISPATCH_PHONE = "+91108"
    const val SUPPORT_HOURS = "24/7 Emergency & Billing Desk"
}

object RapidMedRepository {

    const val STANDARD_NURSE_RATE = 699
    const val STANDARD_BED_RATE = 999
    const val STANDARD_DOCTOR_RATE = 2499

    // 1. RAPID FREE (₹0 Forever)
    val freePlan = MembershipPlan(
        id = "free_0",
        name = "Rapid Free",
        monthlyPrice = 0,
        maxMembers = 1,
        coverageLabel = "1 Member • Forever Free",
        badge = "FREE FOREVER",
        baseFareDiscountPct = 0,
        settlementWindowHours = 24,
        frontHighlights = listOf(
            "Zero booking or platform fee on ambulances",
            "₹0 upfront dispatch • Pay within 24 hours",
            "Live hospital ICU beds & emergency doctors",
            "Emergency Medical ID + 1-tap SOS family share"
        ),
        backExtendedFeatures = listOf(
            "Standard ambulance fares with transparent billing",
            "Instant itemized PDF bills saved after every trip",
            "Access to Rapid Go, Cardiac ICU & Trauma Pro units",
            "Verified OTP security with 24/7 email support",
            "On-demand Nurse, Priority Bed & Doctor anytime"
        ),
        limits = PlanQuotaLimits(
            maxDiscountedRidesPerCycle = 0,
            maxAmbulanceDiscountCapInr = 0,
            freeNurseQuota = 0,
            nurseOverQuotaRate = STANDARD_NURSE_RATE,
            freeBedQuota = 0,
            bedMemberRate = STANDARD_BED_RATE,
            freeDoctorQuota = 0,
            doctorMemberRate = STANDARD_DOCTOR_RATE,
            limitSummaryLines = listOf(
                "Ambulance: Standard fare (0% off)",
                "On-Board Nurse: ₹699/trip (no free quota)",
                "Priority Bed: ₹999/admission",
                "Doctor Fee (Mandatory): ₹2,499/visit"
            )
        )
    )

    // 6 SUSTAINABLE INDIAN PAID PLANS (Zero Free Nurses on Starting Plans • Max 3 Nurses • Doctor Fee ALWAYS Paid by User)
    val paidMemberships = listOf(
        MembershipPlan(
            id = "lite_79",
            name = "Rapid Lite",
            monthlyPrice = 79,
            maxMembers = 1,
            coverageLabel = "1 Member • Individual",
            badge = "STARTER",
            baseFareDiscountPct = 5,
            settlementWindowHours = 24,
            frontHighlights = listOf(
                "5% OFF ambulance fares (up to ₹100/trip)",
                "On-Board Nurse at ₹599 (save ₹100/trip)",
                "Priority Hospital Bed at ₹799 (save ₹200)",
                "Priority Doctor Access • ₹2,299 doc fee"
            ),
            backExtendedFeatures = listOf(
                "Faster matching in standard dispatch queue",
                "Zero night-hour convenience fee (11 PM–6 AM)",
                "Automatic hospital reception pre-arrival alert",
                "Instant downloadable PDF GST/Trip invoices",
                "All Rapid Free Medical ID & SOS tools included"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 1,
                maxAmbulanceDiscountCapInr = 100,
                freeNurseQuota = 0,
                nurseOverQuotaRate = 599,
                freeBedQuota = 0,
                bedMemberRate = 799,
                freeDoctorQuota = 0,
                doctorMemberRate = 2299,
                limitSummaryLines = listOf(
                    "Rides: 5% off (1 trip/cycle, cap ₹100)",
                    "On-Board Nurse: ₹599/trip (paid member rate)",
                    "Priority Bed: ₹799/visit",
                    "Doctor Fee (Mandatory): ₹2,299/visit"
                )
            )
        ),
        MembershipPlan(
            id = "plus_149",
            name = "Rapid Plus",
            monthlyPrice = 149,
            maxMembers = 2,
            coverageLabel = "Up to 2 Members",
            badge = "VALUE",
            baseFareDiscountPct = 8,
            settlementWindowHours = 24,
            frontHighlights = listOf(
                "8% OFF ambulance fares (up to ₹150/trip)",
                "On-Board Nurse at ₹549 (save ₹150/trip)",
                "Priority Hospital Bed at ₹649 (save ₹350)",
                "Priority Doctor Access • ₹2,149 doc fee"
            ),
            backExtendedFeatures = listOf(
                "Covers you + 1 partner or parent under one Pass",
                "8% instant discount on BLS, Cardiac & Trauma units",
                "Zero night & rain surge pricing on bookings",
                "Pre-filled Medical ID shared directly with crew",
                "Live family trip link + PDF bills after every use"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 2,
                maxAmbulanceDiscountCapInr = 150,
                freeNurseQuota = 0,
                nurseOverQuotaRate = 549,
                freeBedQuota = 0,
                bedMemberRate = 649,
                freeDoctorQuota = 0,
                doctorMemberRate = 2149,
                limitSummaryLines = listOf(
                    "Rides: 8% off (2 trips/cycle, cap ₹150/trip)",
                    "On-Board Nurse: ₹549/trip (paid member rate)",
                    "Priority Bed: ₹649/visit",
                    "Doctor Fee (Mandatory): ₹2,149/visit"
                )
            )
        ),
        MembershipPlan(
            id = "family_249",
            name = "Rapid Family",
            monthlyPrice = 249,
            maxMembers = 4,
            coverageLabel = "Up to 4 Family Members",
            badge = "MOST POPULAR",
            baseFareDiscountPct = 10,
            settlementWindowHours = 24,
            frontHighlights = listOf(
                "10% OFF ambulance fares (up to ₹250/trip)",
                "On-Board Nurse at ₹499 (save ₹200/trip)",
                "Priority Hospital Bed at ₹499 (50% OFF)",
                "Priority Doctor Dispatch • ₹1,999 doc fee"
            ),
            backExtendedFeatures = listOf(
                "Protects up to 4 family members across cities",
                "Priority ambulance queue during peak traffic",
                "Hospital desk cashless/admission pre-coordination",
                "1-tap automated SOS broadcast to family contacts",
                "Zero platform markup on priority bed coordination"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 3,
                maxAmbulanceDiscountCapInr = 250,
                freeNurseQuota = 0,
                nurseOverQuotaRate = 499,
                freeBedQuota = 0,
                bedMemberRate = 499,
                freeDoctorQuota = 0,
                doctorMemberRate = 1999,
                limitSummaryLines = listOf(
                    "Rides: 10% off (3 trips/cycle, cap ₹250/trip)",
                    "On-Board Nurse: ₹499/trip (paid member rate)",
                    "Priority Bed: ₹499/visit",
                    "Doctor Fee (Mandatory): ₹1,999/visit"
                )
            )
        ),
        MembershipPlan(
            id = "senior_399",
            name = "Rapid Senior Care",
            monthlyPrice = 399,
            maxMembers = 4,
            coverageLabel = "2 Seniors + 2 Caregivers",
            badge = "CARDIAC PRIORITY",
            baseFareDiscountPct = 12,
            settlementWindowHours = 36,
            frontHighlights = listOf(
                "12% OFF ambulance fares (up to ₹350/trip)",
                "1 FREE On-Board Nurse/cycle (then ₹449)",
                "1 FREE Priority Bed/cycle (then ₹399)",
                "Cardiac Doctor Priority • ₹1,899 doc fee"
            ),
            backExtendedFeatures = listOf(
                "Priority Cardiac ICU & Oxygen ambulance routing",
                "Automatic caregiver alert the second a trip starts",
                "Vitals & allergy Medical ID pre-sent to hospital",
                "Extended 36-hour post-emergency billing window",
                "Dedicated senior admission desk coordination"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 4,
                maxAmbulanceDiscountCapInr = 350,
                freeNurseQuota = 1,
                nurseOverQuotaRate = 449,
                freeBedQuota = 1,
                bedMemberRate = 399,
                freeDoctorQuota = 0,
                doctorMemberRate = 1899,
                limitSummaryLines = listOf(
                    "Rides: 12% off (4 trips/cycle, cap ₹350/trip)",
                    "Nurse: Max 1 FREE/cycle, then ₹449/trip",
                    "Priority Bed: 1 FREE/cycle, then ₹399/visit",
                    "Doctor Fee (Mandatory): ₹1,899/visit"
                )
            )
        ),
        MembershipPlan(
            id = "prime_699",
            name = "Rapid Prime",
            monthlyPrice = 699,
            maxMembers = 6,
            coverageLabel = "Up to 6 Members",
            badge = "PRIORITY FLEET",
            baseFareDiscountPct = 15,
            settlementWindowHours = 48,
            frontHighlights = listOf(
                "15% OFF ambulance fares (up to ₹500/trip)",
                "2 FREE On-Board Nurses/cycle (then ₹399)",
                "2 FREE Priority Beds/cycle (then ₹299)",
                "Fast-Track Doctor Dispatch • ₹1,799 doc fee"
            ),
            backExtendedFeatures = listOf(
                "Covers joint families up to 6 verified members",
                "Zero night, rain, or peak-hour surge guaranteed",
                "Dedicated phone coordinator during active trips",
                "Priority ICU bed coordination at listed hospitals",
                "Extended 48-hour post-emergency settlement"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 5,
                maxAmbulanceDiscountCapInr = 500,
                freeNurseQuota = 2,
                nurseOverQuotaRate = 399,
                freeBedQuota = 2,
                bedMemberRate = 299,
                freeDoctorQuota = 0,
                doctorMemberRate = 1799,
                limitSummaryLines = listOf(
                    "Rides: 15% off (5 trips/cycle, cap ₹500/trip)",
                    "Nurse: Max 2 FREE/cycle, then ₹399/trip",
                    "Priority Bed: 2 FREE/cycle, then ₹299/visit",
                    "Doctor Fee (Mandatory): ₹1,799/visit"
                )
            )
        ),
        MembershipPlan(
            id = "black_1299",
            name = "Rapid Black",
            monthlyPrice = 1299,
            maxMembers = 8,
            coverageLabel = "Household VIP • Up to 8",
            badge = "BLACK TIER",
            baseFareDiscountPct = 20,
            settlementWindowHours = 72,
            frontHighlights = listOf(
                "20% OFF ambulance fares (up to ₹750/trip)",
                "3 FREE On-Board Nurses/cycle (Max • then ₹349)",
                "3 FREE Priority Beds/cycle (then ₹199)",
                "Direct Doctor Fee ₹1,699 (₹0 platform fee)"
            ),
            backExtendedFeatures = listOf(
                "Highest Trauma Pro & Cardiac ICU dispatch priority",
                "Zero platform markup on Doctor-in-Ambulance fees",
                "Covers up to 8 household members across all cities",
                "VIP hospital admission & billing concierge desk",
                "72-hour flexible post-emergency settlement"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 6,
                maxAmbulanceDiscountCapInr = 750,
                freeNurseQuota = 3,
                nurseOverQuotaRate = 349,
                freeBedQuota = 3,
                bedMemberRate = 199,
                freeDoctorQuota = 0,
                doctorMemberRate = 1699,
                limitSummaryLines = listOf(
                    "Rides: 20% off (6 trips/cycle, cap ₹750/trip)",
                    "Nurse: Max 3 FREE/cycle, then ₹349/trip",
                    "Priority Bed: 3 FREE/cycle, then ₹199/visit",
                    "Doctor Fee (Direct, Mandatory): ₹1,699/visit"
                )
            )
        )
    )

    val allPlans: List<MembershipPlan> = listOf(freePlan) + paidMemberships

    fun findPlan(planId: String): MembershipPlan =
        allPlans.find { it.id == planId } ?: freePlan

    /**
     * Profit-protected fare engine:
     * - Enforces per-cycle ride caps & rupee ceilings on ambulance discounts
     * - Enforces strict max 1–3 free nurse caps on upper tiers only (0 free on starting plans)
     * - Doctor fee is ALWAYS charged to the user (0 free doctors — zero out-of-pocket loss!)
     */
    fun calculateFleetFare(
        fleet: AmbulanceTier,
        plan: MembershipPlan,
        usage: PlanUsageTracker
    ): Pair<Int, Int> {
        if (plan.baseFareDiscountPct <= 0) return fleet.baseFare to 0
        val ridesLeft = (plan.limits.maxDiscountedRidesPerCycle - usage.ridesUsed).coerceAtLeast(0)
        if (ridesLeft <= 0) return fleet.baseFare to 0

        val rawDiscount = (fleet.baseFare * plan.baseFareDiscountPct / 100.0).roundToInt()
        val cappedDiscount = min(rawDiscount, plan.limits.maxAmbulanceDiscountCapInr)
        return (fleet.baseFare - cappedDiscount).coerceAtLeast(0) to cappedDiscount
    }

    fun calculateDispatchPricing(
        fleet: AmbulanceTier,
        plan: MembershipPlan,
        usage: PlanUsageTracker,
        includeNurse: Boolean,
        includePriorityBed: Boolean,
        includeCriticalDoctor: Boolean
    ): CalculatedDispatchPricing {
        val (discountedBase, ambSavings) = calculateFleetFare(fleet, plan, usage)
        val discountLabel = if (ambSavings > 0) "${plan.baseFareDiscountPct}% OFF (${plan.name})" else null

        val freeNursesLeft = (plan.limits.freeNurseQuota - usage.freeNursesUsed).coerceAtLeast(0)
        val nurseQuotaUsed = includeNurse && freeNursesLeft > 0
        val nurseCost = when {
            !includeNurse -> 0
            nurseQuotaUsed -> 0
            else -> plan.limits.nurseOverQuotaRate
        }

        val freeBedsLeft = (plan.limits.freeBedQuota - usage.freeBedsUsed).coerceAtLeast(0)
        val bedQuotaUsed = includePriorityBed && freeBedsLeft > 0
        val bedCost = when {
            !includePriorityBed -> 0
            bedQuotaUsed -> 0
            else -> plan.limits.bedMemberRate
        }

        // Doctor fee is ALWAYS required — never subsidized out-of-pocket!
        val docCost = if (includeCriticalDoctor) plan.limits.doctorMemberRate else 0

        val standardTotal = fleet.baseFare +
            (if (includeNurse) STANDARD_NURSE_RATE else 0) +
            (if (includePriorityBed) STANDARD_BED_RATE else 0) +
            (if (includeCriticalDoctor) STANDARD_DOCTOR_RATE else 0)

        val payable = discountedBase + nurseCost + bedCost + docCost
        val savings = (standardTotal - payable).coerceAtLeast(0)

        return CalculatedDispatchPricing(
            originalBaseFare = fleet.baseFare,
            discountedBaseFare = discountedBase,
            ambulanceSavings = ambSavings,
            discountAppliedLabel = discountLabel,
            nurseCost = nurseCost,
            nurseQuotaUsed = nurseQuotaUsed,
            priorityBedCost = bedCost,
            bedQuotaUsed = bedQuotaUsed,
            doctorCost = docCost,
            doctorQuotaUsed = false,
            totalPayable = payable,
            totalSavings = savings
        )
    }

    val fleet = listOf(
        AmbulanceTier(
            id = "bls",
            title = "Rapid Go",
            specs = "Oxygen • Stretcher • Paramedic",
            etaMins = 4,
            baseFare = 799,
            platePrefix = "BLS"
        ),
        AmbulanceTier(
            id = "icu",
            title = "Cardiac ICU",
            specs = "Ventilator • Defib • ECG",
            etaMins = 5,
            baseFare = 1699,
            platePrefix = "ICU"
        ),
        AmbulanceTier(
            id = "trauma",
            title = "Trauma Pro",
            specs = "Resuscitation • Doctor Bay",
            etaMins = 6,
            baseFare = 2299,
            platePrefix = "TRM"
        )
    )

    val cities = listOf(
        CityNetwork(
            name = "Silchar",
            samplePickup = "Rangirkhari Point, Hospital Road",
            defaultPickupCoord = LatLngPoint(24.8165, 92.7982),
            readyUnits = 9,
            nearbyUnitOffsets = listOf(
                LatLngPoint(24.8235, 92.7920),
                LatLngPoint(24.8110, 92.7895),
                LatLngPoint(24.8205, 92.8055)
            ),
            hospitals = listOf(
                Hospital(
                    id = "smch",
                    name = "Silchar Medical College (SMCH)",
                    area = "Ghungoor, Silchar",
                    distanceKm = 4.8,
                    icuBedsFree = 12,
                    emergencyWaitMins = 3,
                    location = LatLngPoint(24.7758, 92.7945),
                    emergencyDoctors = listOf(
                        EmergencyDoctor("Dr. A. Debnath", "Emergency Trauma MD"),
                        EmergencyDoctor("Dr. R. Choudhury", "Critical Care Physician"),
                        EmergencyDoctor("Dr. S. Laskar", "Cardiac Emergency")
                    )
                ),
                Hospital(
                    id = "valley",
                    name = "Valley Hospital & Research Centre",
                    area = "Meherpur, Silchar",
                    distanceKm = 2.3,
                    icuBedsFree = 7,
                    emergencyWaitMins = 2,
                    location = LatLngPoint(24.8055, 92.8012),
                    emergencyDoctors = listOf(
                        EmergencyDoctor("Dr. P. Bhattacharjee", "Emergency Medicine"),
                        EmergencyDoctor("Dr. M. Das", "Emergency Cardiologist")
                    )
                ),
                Hospital(
                    id = "greenheals",
                    name = "Green Heals Super Speciality",
                    area = "Hospital Road, Silchar",
                    distanceKm = 1.9,
                    icuBedsFree = 5,
                    emergencyWaitMins = 2,
                    location = LatLngPoint(24.8195, 92.7925),
                    emergencyDoctors = listOf(
                        EmergencyDoctor("Dr. K. Roy", "Trauma & Ortho Specialist"),
                        EmergencyDoctor("Dr. N. Paul", "Duty Medical Officer")
                    )
                )
            )
        ),
        CityNetwork(
            name = "Guwahati",
            samplePickup = "GS Road, Dispur",
            defaultPickupCoord = LatLngPoint(26.1445, 91.7898),
            readyUnits = 18,
            nearbyUnitOffsets = listOf(
                LatLngPoint(26.1502, 91.7845),
                LatLngPoint(26.1398, 91.7955),
                LatLngPoint(26.1485, 91.7980)
            ),
            hospitals = listOf(
                Hospital(
                    id = "apollo_ghy",
                    name = "Apollo Hospitals Guwahati",
                    area = "Christian Basti, GS Road",
                    distanceKm = 3.1,
                    icuBedsFree = 16,
                    emergencyWaitMins = 2,
                    location = LatLngPoint(26.1560, 91.7815),
                    emergencyDoctors = listOf(
                        EmergencyDoctor("Dr. B. Kalita", "Head of Emergency"),
                        EmergencyDoctor("Dr. T. Sarma", "Cardiac ICU Specialist")
                    )
                ),
                Hospital(
                    id = "gnrc_ghy",
                    name = "GNRC Hospitals Six Mile",
                    area = "Six Mile, Guwahati",
                    distanceKm = 4.5,
                    icuBedsFree = 11,
                    emergencyWaitMins = 4,
                    location = LatLngPoint(26.1325, 91.8054),
                    emergencyDoctors = listOf(
                        EmergencyDoctor("Dr. H. Borah", "Neuro-Trauma Specialist"),
                        EmergencyDoctor("Dr. D. Baruah", "Emergency Physician")
                    )
                )
            )
        ),
        CityNetwork(
            name = "Kolkata",
            samplePickup = "Park Street Crossing",
            defaultPickupCoord = LatLngPoint(22.5535, 88.3520),
            readyUnits = 27,
            nearbyUnitOffsets = listOf(
                LatLngPoint(22.5590, 88.3480),
                LatLngPoint(22.5465, 88.3595),
                LatLngPoint(22.5560, 88.3620)
            ),
            hospitals = listOf(
                Hospital(
                    id = "amri_kol",
                    name = "Manipal / AMRI Dhakuria",
                    area = "Dhakuria, Kolkata",
                    distanceKm = 3.8,
                    icuBedsFree = 19,
                    emergencyWaitMins = 3,
                    location = LatLngPoint(22.5094, 88.3662),
                    emergencyDoctors = listOf(
                        EmergencyDoctor("Dr. S. Mukherjee", "Emergency Medicine"),
                        EmergencyDoctor("Dr. A. Sen", "Critical Care MD")
                    )
                )
            )
        ),
        CityNetwork(
            name = "Delhi NCR",
            samplePickup = "Connaught Place Outer Circle",
            defaultPickupCoord = LatLngPoint(28.6315, 77.2167),
            readyUnits = 34,
            nearbyUnitOffsets = listOf(
                LatLngPoint(28.6365, 77.2110),
                LatLngPoint(28.6250, 77.2225),
                LatLngPoint(28.6285, 77.2090)
            ),
            hospitals = listOf(
                Hospital(
                    id = "aiims_del",
                    name = "AIIMS Trauma Centre",
                    area = "Safdarjung Enclave, Ring Road",
                    distanceKm = 5.4,
                    icuBedsFree = 22,
                    emergencyWaitMins = 5,
                    location = LatLngPoint(28.5672, 77.2100),
                    emergencyDoctors = listOf(
                        EmergencyDoctor("Dr. V. Malhotra", "Trauma Surgery Specialist"),
                        EmergencyDoctor("Dr. P. Verma", "Emergency Medicine")
                    )
                )
            )
        )
    )
}
