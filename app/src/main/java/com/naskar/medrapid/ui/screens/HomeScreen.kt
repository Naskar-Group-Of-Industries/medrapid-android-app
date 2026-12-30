package com.naskar.medrapid.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.naskar.medrapid.data.*
import com.naskar.medrapid.ui.theme.*

@Composable
fun HomeScreen(
    selectedCity: CityNetwork,
    selectedHospital: Hospital,
    onSelectHospital: (Hospital) -> Unit,
    isMember: Boolean,
    onToggleMember: (Boolean) -> Unit,
    includeEmergencyAppt: Boolean,
    onToggleEmergencyAppt: (Boolean) -> Unit,
    onDispatchConfirmed: (ActiveBooking) -> Unit
) {
    var pickupAddress by remember(selectedCity.name) { mutableStateOf(selectedCity.samplePickup) }
    var selectedFleet by remember { mutableStateOf(MockRepository.fleet.first()) }
    var includeNurse by remember { mutableStateOf(false) }
    var includeCriticalDoctor by remember { mutableStateOf(false) }
    var showHospitalPicker by remember { mutableStateOf(false) }

    val nursePrice = if (isMember) PricingRules.NURSE_MEMBER else PricingRules.NURSE_REGULAR
    val erApptPrice = if (isMember) PricingRules.ER_APPT_MEMBER else PricingRules.ER_APPT_REGULAR
    val criticalDocPrice = if (isMember) PricingRules.CRITICAL_DOC_MEMBER else PricingRules.CRITICAL_DOC_REGULAR

    val totalFare = selectedFleet.baseFare +
        (if (includeNurse) nursePrice else 0) +
        (if (includeEmergencyAppt) erApptPrice else 0) +
        (if (includeCriticalDoctor) criticalDocPrice else 0)

    Column(modifier = Modifier.fillMaxSize().background(BgDark)) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Radar Banner Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
                    border = BorderStroke(1.dp, BorderGlass)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF1A0D18), SurfaceGlass, Color(0xFF0A1B2E))
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldLive)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${selectedCity.readyUnits} AMBULANCES LIVE IN ${selectedCity.name.uppercase()}",
                                    color = EmeraldLive,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isMember) GoldPremium.copy(alpha = 0.2f) else BorderGlass,
                                modifier = Modifier.clickable { onToggleMember(!isMember) }
                            ) {
                                Text(
                                    text = if (isMember) "MEDPASS ★" else "REGULAR",
                                    color = if (isMember) GoldPremium else TextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Cab-Style Instant Dispatch",
                            color = TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Avg arrival ${selectedFleet.etaMins} mins • ${selectedCity.hospitals.sumOf { it.erDoctors.size }} ER Bay Doctors on duty",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Route Box (Pickup & Listed Hospital)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
                    border = BorderStroke(1.dp, BorderGlass)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "PICKUP & DESTINATION HOSPITAL",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = pickupAddress,
                            onValueChange = { pickupAddress = it },
                            label = { Text("Pickup Location") },
                            leadingIcon = {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = CyanAccent)
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MedicalRed,
                                unfocusedBorderColor = BorderGlass,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BgDark,
                            border = BorderStroke(1.dp, BorderGlass),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showHospitalPicker = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.LocalHospital, contentDescription = null, tint = MedicalRed)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = selectedHospital.name,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "${selectedHospital.distanceKm} km • ${selectedHospital.erDoctors.size} Doctors on ER Bay",
                                            color = EmeraldLive,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = TextMuted)
                            }
                        }
                    }
                }
            }

            // Fleet Selection (Cab-Style Horizontal Cards)
            item {
                Text(
                    text = "SELECT AMBULANCE UNIT",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(MockRepository.fleet) { unit ->
                        val isSelected = unit.id == selectedFleet.id
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MedicalRed.copy(alpha = 0.16f) else SurfaceGlass
                            ),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MedicalRed else BorderGlass
                            ),
                            modifier = Modifier
                                .width(154.dp)
                                .clickable { selectedFleet = unit }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.DirectionsCar,
                                        contentDescription = null,
                                        tint = if (isSelected) MedicalRed else TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "${unit.etaMins} min",
                                        color = EmeraldLive,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(unit.title, color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                Text(unit.subtitle, color = TextMuted, fontSize = 10.sp, lineHeight = 14.sp)
                                Spacer(Modifier.height(8.dp))
                                Text("₹${unit.baseFare}", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 16.sp)
                            }
                        }
                    }
                }
            }

            // Clinical Add-ons & Critical Escalation
            item {
                Text(
                    text = "CLINICAL SERVICES & CRITICAL ESCALATION",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // 1. Special Nurse Service
                    AddonToggleCard(
                        title = "Special On-Board Nurse",
                        badge = if (isMember) "FREE FOR MEMBER" else "MEMBER FREE",
                        badgeColor = GoldPremium,
                        description = "Certified ER nurse for IV, vitals & stabilization en route.",
                        priceText = if (nursePrice == 0) "FREE" else "+₹$nursePrice",
                        priceColor = if (nursePrice == 0) EmeraldLive else TextPrimary,
                        checked = includeNurse,
                        isCritical = false,
                        onCheckedChange = { includeNurse = it }
                    )

                    // 2. Special Emergency Appointment
                    AddonToggleCard(
                        title = "Special Emergency Appointment",
                        badge = "ZERO ER QUEUE",
                        badgeColor = CyanAccent,
                        description = "Pre-booked ER Bay bed & immediate doctor handover on arrival.",
                        priceText = "+₹$erApptPrice",
                        priceColor = TextPrimary,
                        checked = includeEmergencyAppt,
                        isCritical = false,
                        onCheckedChange = onToggleEmergencyAppt
                    )

                    // 3. Uncontrollable Patient -> Send Doctor With Ambulance
                    AddonToggleCard(
                        title = "Patient Uncontrollable — Send Doctor With Ambulance",
                        badge = if (isMember) "MEMBER PRIORITY" else "CRITICAL ESCALATION",
                        badgeColor = MedicalRed,
                        description = "Dispatches an ER Physician inside the ambulance immediately. Priority & lower rate for MedPass Members.",
                        priceText = "+₹$criticalDocPrice",
                        priceColor = MedicalRed,
                        checked = includeCriticalDoctor,
                        isCritical = true,
                        onCheckedChange = { includeCriticalDoctor = it }
                    )
                }
            }
        }

        // Sticky Instant Dispatch Bottom Bar
        Surface(
            color = SurfaceGlass,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, BorderGlass)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("TOTAL ESTIMATED", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("₹$totalFare", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text(
                        text = if (isMember) "MedPass Member Savings Applied" else "Regular Pay-Per-Use Fare",
                        color = if (isMember) GoldPremium else TextMuted,
                        fontSize = 10.sp
                    )
                }

                Button(
                    onClick = {
                        val booking = ActiveBooking(
                            bookingId = "NMR-${(1000..9999).random()}",
                            city = selectedCity.name,
                            pickup = pickupAddress.ifBlank { selectedCity.samplePickup },
                            hospitalName = selectedHospital.name,
                            ambulance = selectedFleet,
                            vehiclePlate = "AS-11-${selectedFleet.platePrefix}-${(1000..9999).random()}",
                            includeNurse = includeNurse,
                            includeEmergencyAppt = includeEmergencyAppt,
                            includeCriticalDoctor = includeCriticalDoctor,
                            isMember = isMember,
                            totalFare = totalFare
                        )
                        onDispatchConfirmed(booking)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MedicalRed),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("DISPATCH NOW", fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
            }
        }
    }

    if (showHospitalPicker) {
        AlertDialog(
            onDismissRequest = { showHospitalPicker = false },
            containerColor = SurfaceGlass,
            title = { Text("Select Listed Hospital (${selectedCity.name})", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    selectedCity.hospitals.forEach { hospital ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (hospital.id == selectedHospital.id) MedicalRed.copy(alpha = 0.16f) else BgDark,
                            border = BorderStroke(1.dp, if (hospital.id == selectedHospital.id) MedicalRed else BorderGlass),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectHospital(hospital)
                                    showHospitalPicker = false
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(hospital.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "${hospital.area} • ${hospital.erDoctors.size} ER Bay Docs Live",
                                    color = EmeraldLive,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHospitalPicker = false }) {
                    Text("Close", color = CyanAccent)
                }
            }
        )
    }
}

@Composable
private fun AddonToggleCard(
    title: String,
    badge: String,
    badgeColor: Color,
    description: String,
    priceText: String,
    priceColor: Color,
    checked: Boolean,
    isCritical: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val borderColor = when {
        checked && isCritical -> MedicalRed
        checked -> CyanAccent
        isCritical -> MedicalRed.copy(alpha = 0.45f)
        else -> BorderGlass
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCritical && checked) MedicalRed.copy(alpha = 0.14f) else SurfaceGlass
        ),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = badge,
                        color = badgeColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                Spacer(Modifier.height(2.dp))
                Text(description, color = TextMuted, fontSize = 11.sp, lineHeight = 15.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(priceText, color = priceColor, fontWeight = FontWeight.Black, fontSize = 13.sp)
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = if (isCritical) MedicalRed else EmeraldLive
                    )
                )
            }
        }
    }
}
