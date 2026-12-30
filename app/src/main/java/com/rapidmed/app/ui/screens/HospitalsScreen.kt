package com.rapidmed.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.CityNetwork
import com.rapidmed.app.data.Hospital
import com.rapidmed.app.ui.theme.*

@Composable
fun HospitalsScreen(
    selectedCity: CityNetwork,
    onBookToHospital: (Hospital, Boolean) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = selectedCity.hospitals.filter {
        searchQuery.isBlank() ||
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.area.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftGreyBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("LISTED HOSPITALS • ${selectedCity.name.uppercase()}", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Hospitals & Emergency Doctors", color = PureBlack, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search hospitals or area...", color = MidGrey) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PureBlack) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PureWhite,
                    unfocusedContainerColor = PureWhite,
                    focusedBorderColor = PureBlack,
                    unfocusedBorderColor = HairlineGrey,
                    focusedTextColor = PureBlack,
                    unfocusedTextColor = PureBlack
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered) { hospital ->
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, HairlineGrey)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hospital.name, color = PureBlack, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("${hospital.area} • ${hospital.distanceKm} km", color = DarkGrey, fontSize = 12.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(color = SoftGreyBg, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "${hospital.icuBedsFree} ICU Beds",
                                color = PureBlack,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Surface(color = SoftGreyBg, shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "EMERGENCY DOCTORS ON DUTY (${hospital.emergencyDoctors.size})",
                                color = MidGrey,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            hospital.emergencyDoctors.forEachIndexed { idx, doc ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.name, color = PureBlack, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(doc.specialty, color = DarkGrey, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).background(PureBlack, CircleShape))
                                        Spacer(Modifier.width(5.dp))
                                        Text(doc.shift, color = PureBlack, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                                if (idx < hospital.emergencyDoctors.lastIndex) {
                                    HorizontalDivider(color = HairlineGrey)
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onBookToHospital(hospital, false) },
                            colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Book Ambulance", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onBookToHospital(hospital, true) },
                            border = BorderStroke(1.dp, PureBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Priority Bed", color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
