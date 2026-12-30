package com.rapidmed.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.*
import com.rapidmed.app.ui.screens.*
import com.rapidmed.app.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE)
        )
        setContent {
            RapidMedTheme {
                RapidMedAppRoot()
            }
        }
    }
}

@Composable
fun RapidMedAppRoot() {
    val context = LocalContext.current
    var verifiedUser by remember { mutableStateOf(LocalStorage.loadUser(context)) }

    if (verifiedUser == null) {
        VerificationGateScreen(
            onVerifiedComplete = { user ->
                LocalStorage.saveUser(context, user)
                verifiedUser = user
            }
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCity by remember { mutableStateOf(RapidMedRepository.cities.first()) }
    var selectedHospital by remember(selectedCity.name) { mutableStateOf(selectedCity.hospitals.first()) }
    var activePlan by remember { mutableStateOf(LocalStorage.loadPlan(context)) }
    var medicalId by remember { mutableStateOf(LocalStorage.loadMedicalId(context)) }
    var includePriorityBed by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var invoices by remember { mutableStateOf(LocalStorage.loadInvoices(context)) }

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
                    label = { Text("Map", fontWeight = FontWeight.SemiBold, maxLines = 1) },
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
                    icon = { Icon(Icons.Rounded.LocalHospital, contentDescription = "Hospitals") },
                    label = { Text("Hospitals", fontWeight = FontWeight.SemiBold, maxLines = 1) },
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
                    label = { Text("Pass", fontWeight = FontWeight.SemiBold, maxLines = 1) },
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
                    label = { Text("Account", fontWeight = FontWeight.SemiBold, maxLines = 1) },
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
                    includePriorityBed = includePriorityBed,
                    onTogglePriorityBed = { includePriorityBed = it },
                    onOpenAccountBills = { selectedTab = 3 },
                    onInvoiceCreated = { newInvoice ->
                        val updated = listOf(newInvoice) + invoices
                        invoices = updated
                        LocalStorage.saveInvoices(context, updated)
                    }
                )
                1 -> HospitalsScreen(
                    selectedCity = selectedCity,
                    onBookToHospital = { hospital, withPriorityBed ->
                        selectedHospital = hospital
                        includePriorityBed = withPriorityBed
                        selectedTab = 0
                    }
                )
                2 -> MembershipScreen(
                    activePlan = activePlan,
                    onSelectPlan = { plan ->
                        activePlan = plan
                        LocalStorage.savePlanId(context, plan.id)
                    }
                )
                3 -> AccountBillsScreen(
                    user = verifiedUser!!,
                    medicalId = medicalId,
                    onSaveMedicalId = { updatedId ->
                        medicalId = updatedId
                        LocalStorage.saveMedicalId(context, updatedId)
                    },
                    activePlan = activePlan,
                    invoices = invoices,
                    onPayInvoice = { invId ->
                        val updated = invoices.map { if (it.invoiceId == invId) it.copy(isPaid = true) else it }
                        invoices = updated
                        LocalStorage.saveInvoices(context, updated)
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
}
