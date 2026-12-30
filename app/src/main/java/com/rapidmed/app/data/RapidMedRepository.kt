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

    // 1. FREE FOREVER PLAN (₹0)
    val freePlan = MembershipPlan(
        id = "free_0",
        name = "Rapid Free",
        monthlyPrice = 0,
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
            "Standard ambulance fares with transparent breakdown",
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
                "Ambulance Discount: Standard Fare (0% off)",
                "On-Board Nurse: ₹699 per trip (pay-per-use)",
                "Priority Hospital Bed: ₹999 per admission",
                "Doctor in Ambulance: ₹2,499 per escalation"
            )
        )
    )

    // 6 AFFORDABLE INDIAN PAID PLANS (₹79/mo -> ₹1,299/mo with Quarterly/Half-Yearly/Yearly discounts)
    val paidMemberships = listOf(
        MembershipPlan(
            id = "lite_79",
            name = "Rapid Lite",
            monthlyPrice = 79,
            coverageLabel = "1 Member • Individual",
            badge = "STARTER",
            baseFareDiscountPct = 5,
            settlementWindowHours = 24,
            frontHighlights = listOf(
                "5% OFF ambulance fares (up to ₹150/trip)",
                "1 FREE On-Board Nurse included in cycle",
                "Priority Hospital Bed at ₹699 (save ₹300)",
                "Doctor-in-Ambulance at ₹1,999 (save ₹500)"
            ),
            backExtendedFeatures = listOf(
                "Faster matching in standard dispatch queue",
                "1 Free On-Board Nurse, then ₹499 per extra trip",
                "Hospital pre-arrival alert sent automatically",
                "Instant downloadable PDF GST/Trip invoices",
                "All Rapid Free Medical ID & SOS tools included"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 2,
                maxAmbulanceDiscountCapInr = 150,
                freeNurseQuota = 1,
                nurseOverQuotaRate = 499,
                freeBedQuota = 0,
                bedMemberRate = 699,
                freeDoctorQuota = 0,
                doctorMemberRate = 1999,
                limitSummaryLines = listOf(
                    "Rides: 5% off up to 2 trips/cycle (cap ₹150/trip)",
                    "Nurse: 1 free/cycle, then ₹499/trip",
                    "Fast Bed: ₹699/visit (up to 2/cycle)",
                    "Doctor Dispatch: ₹1,999/visit"
                )
            )
        ),
        MembershipPlan(
            id = "plus_149",
            name = "Rapid Plus",
            monthlyPrice = 149,
            coverageLabel = "Up to 2 Members",
            badge = "VALUE",
            baseFareDiscountPct = 10,
            settlementWindowHours = 24,
            frontHighlights = listOf(
                "10% OFF ambulance fares (up to ₹300/trip)",
                "2 FREE On-Board Nurses included in cycle",
                "Priority Hospital Bed at ₹499 (50% OFF)",
                "Doctor-in-Ambulance at ₹1,499 (save ₹1,000)"
            ),
            backExtendedFeatures = listOf(
                "Covers you + 1 partner/parent under one Pass",
                "10% instant discount on BLS, Cardiac & Trauma units",
                "2 Free Nurse trips, then ₹399 per extra trip",
                "Direct hospital reception pre-registration",
                "Zero surge pricing during night hours (11 PM–6 AM)"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 4,
                maxAmbulanceDiscountCapInr = 300,
                freeNurseQuota = 2,
                nurseOverQuotaRate = 399,
                freeBedQuota = 0,
                bedMemberRate = 499,
                freeDoctorQuota = 0,
                doctorMemberRate = 1499,
                limitSummaryLines = listOf(
                    "Rides: 10% off up to 4 trips/cycle (cap ₹300/trip)",
                    "Nurse: 2 free/cycle, then ₹399/trip",
                    "Fast Bed: ₹499/visit",
                    "Doctor Dispatch: ₹1,499/visit"
                )
            )
        ),
        MembershipPlan(
            id = "family_249",
            name = "Rapid Family",
            monthlyPrice = 249,
            coverageLabel = "Up to 4 Family Members",
            badge = "MOST POPULAR",
            baseFareDiscountPct = 15,
            settlementWindowHours = 24,
            frontHighlights = listOf(
                "15% OFF ambulance fares (up to ₹500/trip)",
                "3 FREE On-Board Nurses included in cycle",
                "Priority Hospital Bed at ₹349 (65% OFF)",
                "Doctor-in-Ambulance at ₹1,199 (save ₹1,300)"
            ),
            backExtendedFeatures = listOf(
                "Protects up to 4 family members across cities",
                "Priority ambulance allocation during peak traffic",
                "3 Free Nurse trips, then ₹299 per extra trip",
                "1-tap live SOS tracking link sent to family",
                "Hospital desk cashless/discharge bill coordination"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 6,
                maxAmbulanceDiscountCapInr = 500,
                freeNurseQuota = 3,
                nurseOverQuotaRate = 299,
                freeBedQuota = 0,
                bedMemberRate = 349,
                freeDoctorQuota = 0,
                doctorMemberRate = 1199,
                limitSummaryLines = listOf(
                    "Rides: 15% off up to 6 trips/cycle (cap ₹500/trip)",
                    "Nurse: 3 free/cycle, then ₹299/trip",
                    "Fast Bed: ₹349/visit",
                    "Doctor Dispatch: ₹1,199/visit"
                )
            )
        ),
        MembershipPlan(
            id = "senior_399",
            name = "Rapid Senior Care",
            monthlyPrice = 399,
            coverageLabel = "2 Seniors + 2 Caregivers",
            badge = "CARDIAC PRIORITY",
            baseFareDiscountPct = 20,
            settlementWindowHours = 36,
            frontHighlights = listOf(
                "20% OFF ambulance fares (up to ₹700/trip)",
                "4 FREE Nurses + 2 FREE Priority Beds/cycle",
                "Doctor-in-Ambulance at ₹799 (68% OFF)",
                "Extended 36-hour post-emergency billing"
            ),
            backExtendedFeatures = listOf(
                "Dedicated Cardiac ICU & Oxygen ambulance priority",
                "4 Free Nurse trips (then ₹199) + 2 Free Fast Beds",
                "Automatic caregiver alert when ambulance dispatches",
                "Medical ID vitals & allergy sheet shared with crew",
                "Extended 36-hour settlement window for peace of mind"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 8,
                maxAmbulanceDiscountCapInr = 700,
                freeNurseQuota = 4,
                nurseOverQuotaRate = 199,
                freeBedQuota = 2,
                bedMemberRate = 299,
                freeDoctorQuota = 0,
                doctorMemberRate = 799,
                limitSummaryLines = listOf(
                    "Rides: 20% off up to 8 trips/cycle (cap ₹700/trip)",
                    "Nurse: 4 free/cycle, then ₹199/trip",
                    "Fast Bed: 2 free/cycle, then ₹299/visit",
                    "Doctor Dispatch: ₹799/visit"
                )
            )
        ),
        MembershipPlan(
            id = "prime_699",
            name = "Rapid Prime",
            monthlyPrice = 699,
            coverageLabel = "Up to 6 Members",
            badge = "PRIORITY FLEET",
            baseFareDiscountPct = 25,
            settlementWindowHours = 48,
            frontHighlights = listOf(
                "25% OFF ambulance fares (up to ₹1,000/trip)",
                "6 FREE Nurses + 4 FREE Priority Beds/cycle",
                "2 FREE Critical Doctor Dispatches/cycle",
                "Extended 48-hour post-emergency billing"
            ),
            backExtendedFeatures = listOf(
                "Covers joint families up to 6 verified members",
                "2 Free Critical Doctor dispatches (then ₹599/visit)",
                "Zero night/rain/festival surge pricing guaranteed",
                "Dedicated emergency coordinator on phone",
                "Priority ICU bed reservation across listed hospitals"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 10,
                maxAmbulanceDiscountCapInr = 1000,
                freeNurseQuota = 6,
                nurseOverQuotaRate = 149,
                freeBedQuota = 4,
                bedMemberRate = 199,
                freeDoctorQuota = 2,
                doctorMemberRate = 599,
                limitSummaryLines = listOf(
                    "Rides: 25% off up to 10 trips/cycle (cap ₹1,000/trip)",
                    "Nurse: 6 free/cycle, then ₹149/trip",
                    "Fast Bed: 4 free/cycle, then ₹199/visit",
                    "Doctor: 2 free/cycle, then ₹599/visit"
                )
            )
        ),
        MembershipPlan(
            id = "black_1299",
            name = "Rapid Black",
            monthlyPrice = 1299,
            coverageLabel = "Household VIP • Up to 8",
            badge = "BLACK TIER",
            baseFareDiscountPct = 35,
            settlementWindowHours = 72,
            frontHighlights = listOf(
                "35% OFF ambulance fares (up to ₹1,500/trip)",
                "10 FREE Nurses + 6 FREE Priority Beds/cycle",
                "3 FREE Critical Doctor Dispatches/cycle",
                "72-hour concierge post-emergency billing"
            ),
            backExtendedFeatures = listOf(
                "Top-tier Trauma Pro & Cardiac ICU standby priority",
                "3 Free Doctor-in-Ambulance escalations (then ₹399)",
                "Covers up to 8 household members across all cities",
                "Dedicated admission concierge at partner hospitals",
                "72-hour flexible settlement + priority support desk"
            ),
            limits = PlanQuotaLimits(
                maxDiscountedRidesPerCycle = 15,
                maxAmbulanceDiscountCapInr = 1500,
                freeNurseQuota = 10,
                nurseOverQuotaRate = 99,
                freeBedQuota = 6,
                bedMemberRate = 149,
                freeDoctorQuota = 3,
                doctorMemberRate = 399,
                limitSummaryLines = listOf(
                    "Rides: 35% off up to 15 trips/cycle (cap ₹1,500/trip)",
                    "Nurse: 10 free/cycle, then ₹99/trip",
                    "Fast Bed: 6 free/cycle, then ₹149/visit",
                    "Doctor: 3 free/cycle, then ₹399/visit"
                )
            )
        )
    )

    val allPlans: List<MembershipPlan> = listOf(freePlan) + paidMemberships

    fun findPlan(planId: String): MembershipPlan =
        allPlans.find { it.id == planId } ?: freePlan

    /**
     * Loss-proof fare engine: enforces per-trip rupee caps and fair-use cycle quotas.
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

        val freeDocsLeft = (plan.limits.freeDoctorQuota - usage.freeDoctorsUsed).coerceAtLeast(0)
        val docQuotaUsed = includeCriticalDoctor && freeDocsLeft > 0
        val docCost = when {
            !includeCriticalDoctor -> 0
            docQuotaUsed -> 0
            else -> plan.limits.doctorMemberRate
        }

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
            doctorQuotaUsed = docQuotaUsed,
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
