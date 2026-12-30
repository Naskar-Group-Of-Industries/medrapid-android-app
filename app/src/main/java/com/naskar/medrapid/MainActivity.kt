package com.naskar.medrapid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.naskar.medrapid.data.ActiveBooking
import com.naskar.medrapid.data.MockRepository
import com.naskar.medrapid.ui.screens.HomeScreen
import com.naskar.medrapid.ui.screens.HospitalsScreen
import com.naskar.medrapid.ui.screens.MembershipScreen
import com.naskar.medrapid.ui.screens.TrackingDialog
import com.naskar.medrapid.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NaskarMedRapidTheme {
                NaskarMedRapidRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NaskarMedRapidRoot() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCity by remember { mutableStateOf(MockRepository.cities.first()) }
    var selectedHospital by remember(selectedCity.name) { mutableStateOf(selectedCity.hospitals.first()) }
    var isMember by remember { mutableStateOf(false) }
    var includeEmergencyAppt by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var activeBooking by remember { mutableStateOf<ActiveBooking?>(null) }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceGlass,
                    titleContentColor = TextPrimary
                ),
                title = {
                    Column {
                        Text(
                            text = "NASKAR MEDRAPID",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Naskar Group Of Industries",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BgDark,
                        border = BorderStroke(1.dp, BorderGlass),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clickable { showCityPicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MedicalRed, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(selectedCity.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceGlass,
                contentColor = TextPrimary
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.DirectionsCar, contentDescription = "Dispatch") },
                    label = { Text("Dispatch") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MedicalRed,
                        selectedTextColor = MedicalRed,
                        indicatorColor = MedicalRed.copy(alpha = 0.16f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.LocalHospital, contentDescription = "ER Bay") },
                    label = { Text("ER Bay") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldLive,
                        selectedTextColor = EmeraldLive,
                        indicatorColor = EmeraldLive.copy(alpha = 0.16f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Star, contentDescription = "MedPass") },
                    label = { Text("MedPass") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GoldPremium,
                        selectedTextColor = GoldPremium,
                        indicatorColor = GoldPremium.copy(alpha = 0.16f)
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> HomeScreen(
                    selectedCity = selectedCity,
                    selectedHospital = selectedHospital,
                    onSelectHospital = { selectedHospital = it },
                    isMember = isMember,
                    onToggleMember = { isMember = it },
                    includeEmergencyAppt = includeEmergencyAppt,
                    onToggleEmergencyAppt = { includeEmergencyAppt = it },
                    onDispatchConfirmed = { activeBooking = it }
                )
                1 -> HospitalsScreen(
                    selectedCity = selectedCity,
                    onBookAmbulanceToHospital = { hospital, withErAppt ->
                        selectedHospital = hospital
                        includeEmergencyAppt = withErAppt
                        selectedTab = 0
                    }
                )
                2 -> MembershipScreen(
                    isMember = isMember,
                    onToggleMember = { isMember = it }
                )
            }
        }
    }

    if (showCityPicker) {
        AlertDialog(
            onDismissRequest = { showCityPicker = false },
            containerColor = SurfaceGlass,
            title = { Text("Select City", color = TextPrimary, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MockRepository.cities.forEach { city ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (city.name == selectedCity.name) MedicalRed.copy(alpha = 0.16f) else BgDark,
                            border = BorderStroke(1.dp, if (city.name == selectedCity.name) MedicalRed else BorderGlass),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCity = city
                                    showCityPicker = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(city.name, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text("${city.hospitals.size} Hospitals • ${city.readyUnits} Units", color = EmeraldLive, fontSize = 11.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityPicker = false }) {
                    Text("Cancel", color = CyanAccent)
                }
            }
        )
    }

    activeBooking?.let { booking ->
        TrackingDialog(
            booking = booking,
            onDismiss = { activeBooking = null }
        )
    }
}
