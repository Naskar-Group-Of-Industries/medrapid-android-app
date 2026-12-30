package com.naskar.medrapid.data

data class ErDoctor(
    val name: String,
    val specialty: String,
    val bayStatus: String = "On ER Bay"
)

data class Hospital(
    val id: String,
    val name: String,
    val area: String,
    val distanceKm: Double,
    val icuBedsFree: Int,
    val erStatus: String,
    val erDoctors: List<ErDoctor>
)

data class CityNetwork(
    val name: String,
    val samplePickup: String,
    val readyUnits: Int,
    val hospitals: List<Hospital>
)

data class AmbulanceType(
    val id: String,
    val title: String,
    val subtitle: String,
    val etaMins: Int,
    val baseFare: Int,
    val platePrefix: String
)

data class ActiveBooking(
    val bookingId: String,
    val city: String,
    val pickup: String,
    val hospitalName: String,
    val ambulance: AmbulanceType,
    val vehiclePlate: String,
    val includeNurse: Boolean,
    val includeEmergencyAppt: Boolean,
    val includeCriticalDoctor: Boolean,
    val isMember: Boolean,
    val totalFare: Int
)
