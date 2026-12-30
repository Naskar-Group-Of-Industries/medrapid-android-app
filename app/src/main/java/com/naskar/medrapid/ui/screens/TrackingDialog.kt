package com.naskar.medrapid.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.naskar.medrapid.data.ActiveBooking
import com.naskar.medrapid.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun TrackingDialog(
    booking: ActiveBooking,
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }

    LaunchedEffect(booking.bookingId) {
        while (step < 4) {
            delay(2200)
            step += 1
        }
    }

    val statusText = when (step) {
        1 -> "Ambulance Crew Assigned"
        2 -> "Ambulance En Route to Pickup"
        3 -> "Hospital ER Bay Pre-Alerted"
        else -> "Ambulance Arrived at Pickup"
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
            border = BorderStroke(1.dp, MedicalRed.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("LIVE DISPATCH CONFIRMED", color = MedicalRed, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        Text("Booking #${booking.bookingId}", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                    }
                }

                // ETA Banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MedicalRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MedicalRed.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ESTIMATED ARRIVAL", color = Color(0xFFFCA5A5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (step >= 4) "ARRIVED" else "${(booking.ambulance.etaMins - step + 1).coerceAtLeast(1)} mins",
                                color = TextPrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BgDark,
                            border = BorderStroke(1.dp, BorderGlass)
                        ) {
                            Text(
                                text = booking.vehiclePlate,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(statusText, color = EmeraldLive, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = { step / 4f },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = EmeraldLive,
                        trackColor = BorderGlass
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BgDark,
                    border = BorderStroke(1.dp, BorderGlass)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DetailLine("City", booking.city)
                        DetailLine("Destination", booking.hospitalName)
                        DetailLine("Unit", booking.ambulance.title)
                        DetailLine("On-Board Nurse", if (booking.includeNurse) "Assigned: Sr. Nurse P. Devi" else "Not Requested")
                        DetailLine("ER Appointment", if (booking.includeEmergencyAppt) "Priority ER Bay #2 Reserved" else "Standard ER")
                        DetailLine(
                            "Critical Doctor",
                            if (booking.includeCriticalDoctor) "DISPATCHED: Dr. A. Verma On-Board" else "Not Requested"
                        )
                        HorizontalDivider(color = BorderGlass)
                        DetailLine("Total Payable", "₹${booking.totalFare}", highlight = true)
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = MedicalRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Done / Close Tracker", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextMuted, fontSize = 11.5.sp)
        Text(
            text = value,
            color = if (highlight) GoldPremium else TextPrimary,
            fontSize = if (highlight) 14.sp else 11.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
