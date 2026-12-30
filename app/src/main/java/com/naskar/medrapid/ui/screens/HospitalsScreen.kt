package com.naskar.medrapid.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.naskar.medrapid.data.CityNetwork
import com.naskar.medrapid.data.Hospital
import com.naskar.medrapid.ui.theme.*

@Composable
fun HospitalsScreen(
    selectedCity: CityNetwork,
    onBookAmbulanceToHospital: (Hospital, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "LISTED HOSPITALS • ${selectedCity.name.uppercase()}",
                color = MedicalRed,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Live Emergency Bay Doctors",
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Verify on-duty ER physicians and pre-book priority emergency slots.",
                color = TextMuted,
                fontSize = 12.5.sp
            )
        }

        items(selectedCity.hospitals) { hospital ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
                border = BorderStroke(1.dp, BorderGlass)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hospital.name, color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Text("${hospital.area} • ${hospital.distanceKm} km • ${hospital.icuBedsFree} ICU Beds Free", color = TextMuted, fontSize = 11.5.sp)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldLive.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "ER LIVE",
                                color = EmeraldLive,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Live Emergency Bay Doctors Panel
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BgDark,
                        border = BorderStroke(1.dp, BorderGlass)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MedicalServices, contentDescription = null, tint = EmeraldLive, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "DOCTORS AVAILABLE ON EMERGENCY BAY (${hospital.erDoctors.size})",
                                    color = EmeraldLive,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            hospital.erDoctors.forEachIndexed { idx, doc ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(doc.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(doc.specialty, color = TextMuted, fontSize = 11.sp)
                                    }
                                    Text(
                                        text = "● ${doc.bayStatus}",
                                        color = EmeraldLive,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (idx < hospital.erDoctors.lastIndex) {
                                    HorizontalDivider(color = BorderGlass.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onBookAmbulanceToHospital(hospital, false) },
                            colors = ButtonDefaults.buttonColors(containerColor = MedicalRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LocalHospital, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Book Ambulance", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onBookAmbulanceToHospital(hospital, true) },
                            border = BorderStroke(1.dp, CyanAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ER Appointment", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
