package com.rapidmed.app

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.*
import com.rapidmed.app.ui.screens.*
import com.rapidmed.app.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RapidMedTheme {
                RapidMedAppRoot()
            }
        }
    }
}

@Composable
fun RapidMedAppRoot() {
    var verifiedUser by remember { mutableStateOf<VerifiedUser?>(null) }

    if (verifiedUser == null) {
        VerificationGateScreen(onVerifiedComplete = { verifiedUser = it })
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCity by remember { mutableStateOf(RapidMedRepository.cities.first()) }
    var selectedHospital by remember(selectedCity.name) { mutableStateOf(selectedCity.hospitals.first()) }
    var activePlan by remember { mutableStateOf(RapidMedRepository.regularPlan) }
    var includeEmergencyAppt by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var invoices by remember { mutableStateOf(listOf<PostPayInvoice>()) }
    var activeTrackingInvoice by remember { mutableStateOf<PostPayInvoice?>(null) }

    Scaffold(
        containerColor = SoftGreyBg,
        bottomBar = {
            NavigationBar(
                containerColor = PureWhite,
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Map, contentDescription = "Map") },
                    label = { Text("Map", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PureBlack,
                        selectedTextColor = PureBlack,
                        unselectedIconColor = MidGrey,
                        unselectedTextColor = MidGrey,
                        indicatorColor = FieldGrey
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.LocalHospital, contentDescription = "ER Bay") },
                    label = { Text("ER Bay", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PureBlack,
                        selectedTextColor = PureBlack,
                        unselectedIconColor = MidGrey,
                        unselectedTextColor = MidGrey,
                        indicatorColor = FieldGrey
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.WorkspacePremium, contentDescription = "Pass") },
                    label = { Text("Pass", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PureBlack,
                        selectedTextColor = PureBlack,
                        unselectedIconColor = MidGrey,
                        unselectedTextColor = MidGrey,
                        indicatorColor = FieldGrey
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Rounded.Person, contentDescription = "Account") },
                    label = { Text("Account", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PureBlack,
                        selectedTextColor = PureBlack,
                        unselectedIconColor = MidGrey,
                        unselectedTextColor = MidGrey,
                        indicatorColor = FieldGrey
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()).fillMaxSize()) {
            when (selectedTab) {
                0 -> MapDispatchScreen(
                    selectedCity = selectedCity,
                    selectedHospital = selectedHospital,
                    activePlan = activePlan,
                    pendingUnpaidCount = invoices.count { !it.isPaid },
                    onOpenCityPicker = { showCityPicker = true },
                    onSelectHospital = { selectedHospital = it },
                    includeEmergencyAppt = includeEmergencyAppt,
                    onToggleEmergencyAppt = { includeEmergencyAppt = it },
                    onOpenAccountBills = { selectedTab = 3 },
                    onDispatchConfirmed = { newInvoice ->
                        invoices = listOf(newInvoice) + invoices
                        activeTrackingInvoice = newInvoice
                    }
                )
                1 -> HospitalsScreen(
                    selectedCity = selectedCity,
                    onBookToHospital = { hospital, withErAppt ->
                        selectedHospital = hospital
                        includeEmergencyAppt = withErAppt
                        selectedTab = 0
                    }
                )
                2 -> MembershipScreen(
                    activePlan = activePlan,
                    onSelectPlan = { activePlan = it }
                )
                3 -> AccountBillsScreen(
                    user = verifiedUser!!,
                    activePlan = activePlan,
                    invoices = invoices,
                    onPayInvoice = { invId ->
                        invoices = invoices.map { if (it.invoiceId == invId) it.copy(isPaid = true) else it }
                    }
                )
            }
        }
    }

    if (showCityPicker) {
        AlertDialog(
            onDismissRequest = { showCityPicker = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Select City", color = PureBlack, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RapidMedRepository.cities.forEach { city ->
                        val active = city.name == selectedCity.name
                        Surface(
                            color = if (active) PureBlack else SoftGreyBg,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (active) PureBlack else HairlineGrey),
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
                                Text(city.name, color = if (active) PureWhite else PureBlack, fontWeight = FontWeight.Bold)
                                Text(
                                    "${city.readyUnits} units",
                                    color = if (active) PureWhite.copy(alpha = 0.75f) else DarkGrey,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityPicker = false }) {
                    Text("Close", color = PureBlack, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    activeTrackingInvoice?.let { inv ->
        LiveTrackingDialog(
            invoice = inv,
            onDismiss = { activeTrackingInvoice = null }
        )
    }
}
