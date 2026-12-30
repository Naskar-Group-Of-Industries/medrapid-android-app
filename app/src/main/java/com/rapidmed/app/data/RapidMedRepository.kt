package com.rapidmed.app.data

object ApiConfig {
    const val USE_LIVE_BACKEND = false
    const val BASE_URL = "https://api.rapidmed.in/v1/"
}

object RapidMedRepository {

    val regularPlan = MembershipPlan(
        id = "regular",
        name = "Pay-Per-Use",
        monthlyPrice = 0,
        coverageLabel = "Standard Account",
        badge = null,
        baseFareDiscountPct = 0,
        nursePrice = 699,
        erAppointmentPrice = 999,
        criticalDoctorPrice = 2499,
        settlementWindowHours = 24,
        perks = listOf(
            "Zero upfront emergency dispatch (24h post-pay)",
            "Special On-Board Nurse: ₹699 per trip",
            "Special Emergency Appointment: ₹999",
            "Critical Doctor-in-Ambulance: ₹2,499"
        )
    )

    // 6 Paid Memberships — Lowest starts at ₹500/month
    val memberships = listOf(
        MembershipPlan(
            id = "basic_500",
            name = "Rapid Basic",
            monthlyPrice = 500,
            coverageLabel = "1 Member",
            badge = "STARTER",
            baseFareDiscountPct = 0,
            nursePrice = 0,
            erAppointmentPrice = 749,
            criticalDoctorPrice = 1799,
            settlementWindowHours = 24,
            perks = listOf(
                "Special On-Board Nurse: FREE (₹0)",
                "25% off Special Emergency Appointment (₹749)",
                "Priority Doctor-in-Ambulance at ₹1,799",
                "24-hour zero-upfront emergency settlement"
            )
        ),
        MembershipPlan(
            id = "plus_999",
            name = "Rapid Plus",
            monthlyPrice = 999,
            coverageLabel = "Up to 2 Members",
            badge = null,
            baseFareDiscountPct = 5,
            nursePrice = 0,
            erAppointmentPrice = 499,
            criticalDoctorPrice = 1299,
            settlementWindowHours = 24,
            perks = listOf(
                "5% off all ambulance base fares",
                "Unlimited FREE On-Board Nurse (₹0)",
                "50% off Special ER Appointments (₹499)",
                "Priority Doctor-in-Ambulance at ₹1,299"
            )
        ),
        MembershipPlan(
            id = "family_1499",
            name = "Rapid Family",
            monthlyPrice = 1499,
            coverageLabel = "Up to 4 Members",
            badge = "POPULAR",
            baseFareDiscountPct = 10,
            nursePrice = 0,
            erAppointmentPrice = 499,
            criticalDoctorPrice = 999,
            settlementWindowHours = 24,
            perks = listOf(
                "10% off all ambulance dispatches",
                "Unlimited FREE On-Board Nurse for 4 members",
                "Priority ER Bay pre-alert & ₹499 ER slot",
                "Exclusive Doctor-in-Ambulance at ₹999"
            )
        ),
        MembershipPlan(
            id = "senior_2499",
            name = "Rapid Senior Care",
            monthlyPrice = 2499,
            coverageLabel = "2 Seniors + 2 Caregivers",
            badge = "CARDIAC PRIORITY",
            baseFareDiscountPct = 15,
            nursePrice = 0,
            erAppointmentPrice = 0,
            criticalDoctorPrice = 499,
            settlementWindowHours = 36,
            perks = listOf(
                "15% off Cardiac ICU & Trauma fleet",
                "Unlimited FREE On-Board Nurse & FREE ER Appointments",
                "Uncontrollable Patient Doctor Dispatch at ₹499",
                "Extended 36-hour post-emergency settlement"
            )
        ),
        MembershipPlan(
            id = "executive_4999",
            name = "Rapid Executive",
            monthlyPrice = 4999,
            coverageLabel = "Up to 6 Members",
            badge = "PRIORITY FLEET",
            baseFareDiscountPct = 20,
            nursePrice = 0,
            erAppointmentPrice = 0,
            criticalDoctorPrice = 0,
            settlementWindowHours = 48,
            perks = listOf(
                "20% off all ambulance tiers • Zero surge",
                "FREE On-Board Nurse & FREE ER Appointments",
                "FREE Doctor-in-Ambulance for critical cases",
                "Extended 48-hour post-emergency settlement"
            )
        ),
        MembershipPlan(
            id = "black_9999",
            name = "Rapid Black",
            monthlyPrice = 9999,
            coverageLabel = "Unlimited Household • VIP",
            badge = "BLACK TIER",
            baseFareDiscountPct = 35,
            nursePrice = 0,
            erAppointmentPrice = 0,
            criticalDoctorPrice = 0,
            settlementWindowHours = 72,
            perks = listOf(
                "35% off all ICU & Trauma dispatches",
                "Guaranteed Trauma Van + ER Physician on standby",
                "100% FREE Nurse, ER Appointments & Doctor Dispatch",
                "72-hour concierge post-emergency billing"
            )
        )
    )

    val fleet = listOf(
        AmbulanceTier(
            id = "bls",
            title = "Rapid Go (BLS)",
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
            specs = "Full Resuscitation • Doctor Bay",
            etaMins = 6,
            baseFare = 2299,
            platePrefix = "TRM"
        )
    )

    val cities = listOf(
        CityNetwork(
            name = "Silchar",
            samplePickup = "Rangirkhari Point, Hospital Road",
            readyUnits = 9,
            hospitals = listOf(
                Hospital(
                    id = "smch",
                    name = "Silchar Medical College (SMCH)",
                    area = "Ghungoor, Silchar",
                    distanceKm = 4.8,
                    icuBedsFree = 12,
                    erWaitMins = 3,
                    erDoctors = listOf(
                        ErDoctor("Dr. A. Debnath", "Emergency Trauma MD"),
                        ErDoctor("Dr. R. Choudhury", "Critical Care Physician"),
                        ErDoctor("Dr. S. Laskar", "Cardiac Emergency")
                    )
                ),
                Hospital(
                    id = "valley",
                    name = "Valley Hospital & Research Centre",
                    area = "Meherpur, Silchar",
                    distanceKm = 2.3,
                    icuBedsFree = 7,
                    erWaitMins = 2,
                    erDoctors = listOf(
                        ErDoctor("Dr. P. Bhattacharjee", "Emergency Medicine"),
                        ErDoctor("Dr. M. Das", "Cardiologist (ER Bay)")
                    )
                ),
                Hospital(
                    id = "greenheals",
                    name = "Green Heals Super Speciality",
                    area = "Hospital Road, Silchar",
                    distanceKm = 1.9,
                    icuBedsFree = 5,
                    erWaitMins = 2,
                    erDoctors = listOf(
                        ErDoctor("Dr. K. Roy", "Trauma & Ortho ER"),
                        ErDoctor("Dr. N. Paul", "Duty Medical Officer")
                    )
                )
            )
        ),
        CityNetwork(
            name = "Guwahati",
            samplePickup = "GS Road, Dispur",
            readyUnits = 18,
            hospitals = listOf(
                Hospital(
                    id = "apollo_ghy",
                    name = "Apollo Hospitals Guwahati",
                    area = "Christian Basti, GS Road",
                    distanceKm = 3.1,
                    icuBedsFree = 16,
                    erWaitMins = 2,
                    erDoctors = listOf(
                        ErDoctor("Dr. B. Kalita", "Head of Emergency"),
                        ErDoctor("Dr. T. Sarma", "Cardiac ICU Specialist")
                    )
                ),
                Hospital(
                    id = "gnrc_ghy",
                    name = "GNRC Hospitals Six Mile",
                    area = "Six Mile, Guwahati",
                    distanceKm = 4.5,
                    icuBedsFree = 11,
                    erWaitMins = 4,
                    erDoctors = listOf(
                        ErDoctor("Dr. H. Borah", "Neuro-Trauma ER"),
                        ErDoctor("Dr. D. Baruah", "Emergency Physician")
                    )
                )
            )
        ),
        CityNetwork(
            name = "Kolkata",
            samplePickup = "Park Street Crossing",
            readyUnits = 27,
            hospitals = listOf(
                Hospital(
                    id = "amri_kol",
                    name = "Manipal / AMRI Dhakuria",
                    area = "Dhakuria, Kolkata",
                    distanceKm = 3.8,
                    icuBedsFree = 19,
                    erWaitMins = 3,
                    erDoctors = listOf(
                        ErDoctor("Dr. S. Mukherjee", "Emergency Medicine"),
                        ErDoctor("Dr. A. Sen", "Critical Care MD")
                    )
                )
            )
        ),
        CityNetwork(
            name = "Delhi NCR",
            samplePickup = "Connaught Place Outer Circle",
            readyUnits = 34,
            hospitals = listOf(
                Hospital(
                    id = "aiims_del",
                    name = "AIIMS Trauma Centre",
                    area = "Safdarjung Enclave, Ring Road",
                    distanceKm = 5.4,
                    icuBedsFree = 22,
                    erWaitMins = 5,
                    erDoctors = listOf(
                        ErDoctor("Dr. V. Malhotra", "Trauma Surgery ER"),
                        ErDoctor("Dr. P. Verma", "Emergency Medicine")
                    )
                )
            )
        )
    )
}
