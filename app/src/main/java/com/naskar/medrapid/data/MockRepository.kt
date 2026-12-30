package com.naskar.medrapid.data

/**
 * Modular Data Layer for Naskar MedRapid (Naskar Group Of Industries).
 * Replace mock data calls with Retrofit / Firebase calls in the backend integration phase.
 */
object ApiConfig {
    const val USE_LIVE_BACKEND = false
    const val BASE_URL = "https://api.naskargroup.com/v1/medrapid/"
}

object PricingRules {
    const val NURSE_REGULAR = 699
    const val NURSE_MEMBER = 0

    const val ER_APPT_REGULAR = 999
    const val ER_APPT_MEMBER = 499

    const val CRITICAL_DOC_REGULAR = 2499
    const val CRITICAL_DOC_MEMBER = 999
}

object MockRepository {

    val fleet = listOf(
        AmbulanceType(
            id = "bls",
            title = "BLS Rapid",
            subtitle = "Oxygen • Stretcher • First Aid",
            etaMins = 4,
            baseFare = 799,
            platePrefix = "BLS"
        ),
        AmbulanceType(
            id = "acls",
            title = "Cardiac ICU",
            subtitle = "Ventilator • Defib • ECG",
            etaMins = 5,
            baseFare = 1699,
            platePrefix = "ICU"
        ),
        AmbulanceType(
            id = "trauma",
            title = "Trauma Pro",
            subtitle = "Resuscitation • Doctor Bay",
            etaMins = 6,
            baseFare = 2299,
            platePrefix = "TRM"
        )
    )

    val cities = listOf(
        CityNetwork(
            name = "Silchar",
            samplePickup = "Rangirkhari Point, Hospital Road, Silchar",
            readyUnits = 9,
            hospitals = listOf(
                Hospital(
                    id = "smch",
                    name = "Silchar Medical College (SMCH)",
                    area = "Ghungoor, Silchar",
                    distanceKm = 4.8,
                    icuBedsFree = 12,
                    erStatus = "ER Bay Open • Fast Triage",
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
                    erStatus = "24/7 Cardiac & ER Ready",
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
                    erStatus = "ER Bay Ready",
                    erDoctors = listOf(
                        ErDoctor("Dr. K. Roy", "Trauma & Ortho ER"),
                        ErDoctor("Dr. N. Paul", "Duty Medical Officer")
                    )
                )
            )
        ),
        CityNetwork(
            name = "Guwahati",
            samplePickup = "GS Road, Dispur, Guwahati",
            readyUnits = 18,
            hospitals = listOf(
                Hospital(
                    id = "apollo_ghy",
                    name = "Apollo Hospitals Guwahati",
                    area = "GS Road, Christian Basti",
                    distanceKm = 3.1,
                    icuBedsFree = 16,
                    erStatus = "Level-1 Trauma ER Open",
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
                    erStatus = "Neuro & Cardiac ER Live",
                    erDoctors = listOf(
                        ErDoctor("Dr. H. Borah", "Neuro-Trauma ER"),
                        ErDoctor("Dr. D. Baruah", "Emergency Physician")
                    )
                )
            )
        ),
        CityNetwork(
            name = "Kolkata",
            samplePickup = "Park Street Crossing, Kolkata",
            readyUnits = 27,
            hospitals = listOf(
                Hospital(
                    id = "amri_kol",
                    name = "Manipal / AMRI Dhakuria",
                    area = "Dhakuria, Kolkata",
                    distanceKm = 3.8,
                    icuBedsFree = 19,
                    erStatus = "24/7 Rapid ER Active",
                    erDoctors = listOf(
                        ErDoctor("Dr. S. Mukherjee", "Emergency Medicine"),
                        ErDoctor("Dr. A. Sen", "Critical Care MD")
                    )
                )
            )
        ),
        CityNetwork(
            name = "Delhi NCR",
            samplePickup = "Connaught Place Outer Circle, New Delhi",
            readyUnits = 34,
            hospitals = listOf(
                Hospital(
                    id = "aiims_del",
                    name = "AIIMS Trauma Centre",
                    area = "Ring Road, Safdarjung Enclave",
                    distanceKm = 5.4,
                    icuBedsFree = 22,
                    erStatus = "Red Zone ER Active",
                    erDoctors = listOf(
                        ErDoctor("Dr. V. Malhotra", "Trauma Surgery ER"),
                        ErDoctor("Dr. P. Verma", "Emergency Medicine")
                    )
                )
            )
        )
    )
}
