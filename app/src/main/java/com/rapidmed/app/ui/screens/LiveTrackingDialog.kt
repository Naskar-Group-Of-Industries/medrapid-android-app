package com.rapidmed.app.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.rapidmed.app.data.PostPayInvoice
import com.rapidmed.app.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun LiveTrackingDialog(
    invoice: PostPayInvoice,
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }

    LaunchedEffect(invoice.bookingId) {
        while (step < 4) {
            delay(2200)
            step += 1
        }
    }

    val statusText = when (step) {
        1 -> "Ambulance assigned & moving"
        2 -> "Crew en route to pickup"
        3 -> "Hospital ER Bay pre-alerted"
        else -> "Ambulance arrived at pickup"
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = PureWhite,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, HairlineGrey)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("DISPATCH ACTIVE • ₹0 PAID NOW", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("Trip #${invoice.bookingId}", color = PureBlack, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = PureBlack)
                    }
                }

                // Black Minimalist ETA Banner
                Surface(color = PureBlack, shape = RoundedCornerShape(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ESTIMATED ARRIVAL", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (step >= 4) "ARRIVED" else "${(5 - step).coerceAtLeast(1)} mins",
                                color = PureWhite,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Surface(color = Charcoal, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = invoice.vehiclePlate,
                                color = PureWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(statusText, color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = { step / 4f },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = PureBlack,
                        trackColor = FieldGrey
                    )
                }

                Surface(color = SoftGreyBg, shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        TrackRow("Hospital", invoice.hospitalName)
                        TrackRow("Unit", invoice.ambulanceTitle)
                        TrackRow("Nurse", if (invoice.includeNurse) "Assigned On-Board" else "None")
                        TrackRow("ER Slot", if (invoice.includeEmergencyAppt) "Reserved Priority Bay" else "Standard")
                        TrackRow("Doctor Dispatch", if (invoice.includeCriticalDoctor) "Physician Riding On-Board" else "None")
                        HorizontalDivider(color = HairlineGrey)
                        TrackRow("24h Post-Pay Total", "₹${invoice.totalAmount} (Due in ${invoice.dueWindowHours}h)")
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Close Tracker (Bill Saved to Account)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TrackRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = DarkGrey, fontSize = 11.5.sp)
        Text(value, color = PureBlack, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}
