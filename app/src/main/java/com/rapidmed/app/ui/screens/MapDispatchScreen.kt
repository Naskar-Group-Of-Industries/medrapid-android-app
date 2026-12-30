package com.rapidmed.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.*
import com.rapidmed.app.ui.components.MonochromeMapCanvas
import com.rapidmed.app.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun MapDispatchScreen(
    selectedCity: CityNetwork,
    selectedHospital: Hospital,
    activePlan: MembershipPlan,
    pendingUnpaidCount: Int,
    onOpenCityPicker: () -> Unit,
    onSelectHospital: (Hospital) -> Unit,
    includeEmergencyAppt: Boolean,
    onToggleEmergencyAppt: (Boolean) -> Unit,
    onOpenAccountBills: () -> Unit,
    onDispatchConfirmed: (PostPayInvoice) -> Unit
) {
    var pickupAddress by remember(selectedCity.name) { mutableStateOf(selectedCity.samplePickup) }
    var selectedFleet by remember { mutableStateOf(RapidMedRepository.fleet.first()) }
    var includeNurse by remember { mutableStateOf(false) }
    var includeCriticalDoctor by remember { mutableStateOf(false) }
    var isSheetExpanded by remember { mutableStateOf(false) }
    var showHospitalSheet by remember { mutableStateOf(false) }

    val discountedBase = (selectedFleet.baseFare * (100 - activePlan.baseFareDiscountPct) / 100.0).roundToInt()
    val nurseCost = activePlan.nursePrice
    val erApptCost = activePlan.erAppointmentPrice
    val criticalDocCost = activePlan.criticalDoctorPrice

    val totalAmount = discountedBase +
        (if (includeNurse) nurseCost else 0) +
        (if (includeEmergencyAppt) erApptCost else 0) +
        (if (includeCriticalDoctor) criticalDocCost else 0)

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-bleed Monochrome Map
        MonochromeMapCanvas(
            hospitalShortName = selectedHospital.name.split(" ").take(2).joinToString(" "),
            etaMins = selectedFleet.etaMins,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top Floating Minimalist Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Brand Floating Pill (Only "RapidMed" — company name hidden)
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.shadow(8.dp, RoundedCornerShape(999.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(PureBlack, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = PureWhite, modifier = Modifier.size(13.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("RapidMed", color = PureBlack, fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = (-0.4).sp)
                    }
                }

                // Floating City Selector Pill
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .shadow(8.dp, RoundedCornerShape(999.dp))
                        .clickable { onOpenCityPicker() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = PureBlack, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(selectedCity.name, color = PureBlack, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = DarkGrey, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Floating Status Strip (Unpaid 24h invoice reminder or active plan pill)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = PureWhite.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, HairlineGrey)
                ) {
                    Text(
                        text = "${selectedCity.readyUnits} units nearby • ${activePlan.name}",
                        color = Charcoal,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                if (pendingUnpaidCount > 0) {
                    Surface(
                        color = PureBlack,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable { onOpenAccountBills() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = PureWhite, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("$pendingUnpaidCount Due (24h)", color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. Floating Map Recenter & Expand Sheet Controls above the Sheet
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .shadow(6.dp, RoundedCornerShape(999.dp))
                        .clickable { isSheetExpanded = !isSheetExpanded }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isSheetExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = PureBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isSheetExpanded) "Show Map" else "Clinical Options",
                            color = PureBlack,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    color = PureWhite,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(42.dp)
                        .shadow(6.dp, CircleShape)
                        .clickable { pickupAddress = selectedCity.samplePickup }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "Locate", tint = PureBlack, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // 4. Uber-Style Minimalist White Bottom Sheet
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(18.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .animateContentSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = if (isSheetExpanded) 520.dp else 325.dp)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    // Drag Handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .background(HairlineGrey, RoundedCornerShape(99.dp))
                            .clickable { isSheetExpanded = !isSheetExpanded }
                    )

                    Spacer(Modifier.height(12.dp))

                    // Scrollable Sheet Content
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Large Rounded Search Field (Hospital / Destination)
                        Surface(
                            color = FieldGrey,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showHospitalSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = PureBlack, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedHospital.name,
                                        color = PureBlack,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${selectedHospital.distanceKm} km • ${selectedHospital.erDoctors.size} ER Bay Docs Live",
                                        color = DarkGrey,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(color = PureWhite, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = "Change",
                                        color = PureBlack,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // Compact Pickup Input when Expanded
                        if (isSheetExpanded) {
                            OutlinedTextField(
                                value = pickupAddress,
                                onValueChange = { pickupAddress = it },
                                placeholder = { Text("Pickup street or landmark", color = MidGrey) },
                                leadingIcon = { Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = PureBlack, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = FieldGrey,
                                    unfocusedContainerColor = FieldGrey,
                                    focusedBorderColor = PureBlack,
                                    unfocusedBorderColor = FieldGrey,
                                    focusedTextColor = PureBlack,
                                    unfocusedTextColor = PureBlack
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Cab-Style Minimalist Fleet Selector
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(RapidMedRepository.fleet) { unit ->
                                val isSelected = unit.id == selectedFleet.id
                                val unitPrice = (unit.baseFare * (100 - activePlan.baseFareDiscountPct) / 100.0).roundToInt()
                                Surface(
                                    color = if (isSelected) PureBlack else SoftGreyBg,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, if (isSelected) PureBlack else HairlineGrey),
                                    modifier = Modifier
                                        .width(148.dp)
                                        .clickable { selectedFleet = unit }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${unit.etaMins} min",
                                                color = if (isSelected) PureWhite.copy(alpha = 0.8f) else DarkGrey,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Icon(
                                                Icons.Rounded.DirectionsCar,
                                                contentDescription = null,
                                                tint = if (isSelected) PureWhite else PureBlack,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = unit.title,
                                            color = if (isSelected) PureWhite else PureBlack,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "₹$unitPrice",
                                            color = if (isSelected) PureWhite else PureBlack,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }

                        // Quick Add-On Chips (Visible Always) or Full Cards (When Expanded)
                        if (!isSheetExpanded) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickTogglePill(
                                    label = if (nurseCost == 0) "Nurse (Free)" else "Nurse +₹$nurseCost",
                                    selected = includeNurse,
                                    onClick = { includeNurse = !includeNurse },
                                    modifier = Modifier.weight(1f)
                                )
                                QuickTogglePill(
                                    label = if (erApptCost == 0) "ER Slot (Free)" else "ER Slot +₹$erApptCost",
                                    selected = includeEmergencyAppt,
                                    onClick = { onToggleEmergencyAppt(!includeEmergencyAppt) },
                                    modifier = Modifier.weight(1f)
                                )
                                QuickTogglePill(
                                    label = "Doctor +",
                                    selected = includeCriticalDoctor,
                                    onClick = {
                                        includeCriticalDoctor = !includeCriticalDoctor
                                        isSheetExpanded = true
                                    },
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        } else {
                            // Full Clinical Care Options
                            Text("CLINICAL CARE & CRITICAL ESCALATION", color = MidGrey, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)

                            ClinicalRowItem(
                                title = "Special On-Board Nurse",
                                subtitle = "IV, vitals & en-route stabilization.",
                                priceLabel = if (nurseCost == 0) "FREE" else "+₹$nurseCost",
                                checked = includeNurse,
                                onToggle = { includeNurse = it }
                            )
                            ClinicalRowItem(
                                title = "Special Emergency Appointment",
                                subtitle = "Pre-reserved ER Bay bed • Zero queue.",
                                priceLabel = if (erApptCost == 0) "FREE" else "+₹$erApptCost",
                                checked = includeEmergencyAppt,
                                onToggle = onToggleEmergencyAppt
                            )
                            ClinicalRowItem(
                                title = "Uncontrollable Patient — Send Doctor",
                                subtitle = "Dispatches ER Physician inside ambulance immediately.",
                                priceLabel = if (criticalDocCost == 0) "FREE" else "+₹$criticalDocCost",
                                checked = includeCriticalDoctor,
                                onToggle = { includeCriticalDoctor = it }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = HairlineGrey)
                    Spacer(Modifier.height(10.dp))

                    // Bottom Action Bar — Zero Upfront Payment (24h Post-Pay)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("₹0 NOW • PAY WITHIN ${activePlan.settlementWindowHours}H", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("₹$totalAmount", color = PureBlack, fontSize = 22.sp, fontWeight = FontWeight.Black)
                        }

                        Button(
                            onClick = {
                                val inv = PostPayInvoice(
                                    invoiceId = "INV-${(10000..99999).random()}",
                                    bookingId = "RM-${(1000..9999).random()}",
                                    city = selectedCity.name,
                                    pickup = pickupAddress.ifBlank { selectedCity.samplePickup },
                                    hospitalName = selectedHospital.name,
                                    ambulanceTitle = selectedFleet.title,
                                    vehiclePlate = "AS-11-${selectedFleet.platePrefix}-${(1000..9999).random()}",
                                    includeNurse = includeNurse,
                                    includeEmergencyAppt = includeEmergencyAppt,
                                    includeCriticalDoctor = includeCriticalDoctor,
                                    planName = activePlan.name,
                                    totalAmount = totalAmount,
                                    dueWindowHours = activePlan.settlementWindowHours,
                                    isPaid = false
                                )
                                onDispatchConfirmed(inv)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 15.dp)
                        ) {
                            Text("Dispatch Now", color = PureWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    // Minimalist Hospital Selector Modal
    if (showHospitalSheet) {
        AlertDialog(
            onDismissRequest = { showHospitalSheet = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text("Select Listed Hospital", color = PureBlack, fontWeight = FontWeight.Black, fontSize = 18.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    selectedCity.hospitals.forEach { hosp ->
                        val active = hosp.id == selectedHospital.id
                        Surface(
                            color = if (active) PureBlack else SoftGreyBg,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectHospital(hosp)
                                    showHospitalSheet = false
                                }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = hosp.name,
                                    color = if (active) PureWhite else PureBlack,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "${hosp.area} • ${hosp.distanceKm} km • ${hosp.erDoctors.size} ER Docs Live",
                                    color = if (active) PureWhite.copy(alpha = 0.75f) else DarkGrey,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHospitalSheet = false }) {
                    Text("Close", color = PureBlack, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun QuickTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) PureBlack else FieldGrey,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier.clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                color = if (selected) PureWhite else Charcoal,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ClinicalRowItem(
    title: String,
    subtitle: String,
    priceLabel: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        color = if (checked) SoftGreyBg else PureWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (checked) PureBlack else HairlineGrey),
        modifier = Modifier.fillMaxWidth().clickable { onToggle(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = PureBlack, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = DarkGrey, fontSize = 11.5.sp)
            }
            Spacer(Modifier.width(10.dp))
            Text(priceLabel, color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PureWhite,
                    checkedTrackColor = PureBlack,
                    uncheckedThumbColor = PureWhite,
                    uncheckedTrackColor = HairlineGrey
                )
            )
        }
    }
}
