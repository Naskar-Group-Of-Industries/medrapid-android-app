package com.rapidmed.app.data

object SupportConfig {
    const val SUPPORT_EMAIL = "shahalamlaskar.official@gmail.com"
    const val EMERGENCY_DISPATCH_PHONE = "+91108"
    const val SUPPORT_HOURS = "24/7 Emergency & Billing Desk"
}

object ApiConfig {
    const val USE_LIVE_BACKEND = false
    const val BASE_URL = "https://api.rapidmed.in/v1/"
}

object RapidMedRepository {

    // Free Plan (₹0/month — Forever Free)
    val freePlan = MembershipPlan(
        id = "free_0",
        name = "Rapid Free",
        monthlyPrice = 0,
        coverageLabel = "1 Member • Forever Free",
        badge = "FREE FOREVER",
        baseFareDiscountPct = 0,
        nursePrice = 699,
        priorityBedPrice = 999,
        criticalDoctorPrice = 2499,
        settlementWindowHours = 24,
        perks = listOf(
            "Zero platform or booking fee on ambulance dispatch",
            "₹0 upfront emergency dispatch (24-hour post-pay)",
            "Live hospital ICU beds & emergency doctors directory",
            "Digital Emergency Medical ID + 1-tap SOS family sharing",
            "Pay-per-use Nurse (₹699), Priority Bed (₹999) & Doctor (₹2,499)"
        )
    )

    // 6 Paid Memberships starting from ₹500/month
    val paidMemberships = listOf(
        MembershipPlan(
            id = "basic_500",
            name = "Rapid Basic",
            monthlyPrice = 500,
            coverageLabel = "1 Member",
            badge = "STARTER",
            baseFareDiscountPct = 0,
            nursePrice = 0,
            priorityBedPrice = 749,
            criticalDoctorPrice = 1799,
            settlementWindowHours = 24,
            perks = listOf(
                "Special On-Board Nurse: FREE (₹0 — saves ₹699/trip)",
                "25% off Priority Hospital Admission (₹749)",
                "Priority Doctor-in-Ambulance at ₹1,799",
                "All Rapid Free benefits + priority dispatch queue"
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
            priorityBedPrice = 499,
            criticalDoctorPrice = 1299,
            settlementWindowHours = 24,
            perks = listOf(
                "5% off all ambulance base fares",
                "Unlimited FREE On-Board Nurse (₹0)",
                "50% off Priority Hospital Admission (₹499)",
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
            priorityBedPrice = 499,
            criticalDoctorPrice = 999,
            settlementWindowHours = 24,
            perks = listOf(
                "10% off all ambulance dispatches",
                "Unlimited FREE On-Board Nurse for 4 members",
                "Instant hospital pre-alert & ₹499 Priority Bed",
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
            priorityBedPrice = 0,
            criticalDoctorPrice = 499,
            settlementWindowHours = 36,
            perks = listOf(
                "15% off Cardiac ICU & Trauma fleet",
                "Unlimited FREE Nurse & FREE Priority Hospital Bed",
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
            priorityBedPrice = 0,
            criticalDoctorPrice = 0,
            settlementWindowHours = 48,
            perks = listOf(
                "20% off all ambulance tiers • Zero surge",
                "FREE On-Board Nurse & FREE Priority Admission",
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
            priorityBedPrice = 0,
            criticalDoctorPrice = 0,
            settlementWindowHours = 72,
            perks = listOf(
                "35% off all ICU & Trauma dispatches",
                "Guaranteed Trauma Van + Senior Doctor on standby",
                "100% FREE Nurse, Priority Bed & Doctor Dispatch",
                "72-hour concierge post-emergency billing"
            )
        )
    )

    val allPlans: List<MembershipPlan> = listOf(freePlan) + paidMemberships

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
