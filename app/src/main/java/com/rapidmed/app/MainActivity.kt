package com.rapidmed.app

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val scope = rememberCoroutineScope()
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
    var planUsage by remember { mutableStateOf(LocalStorage.loadPlanUsage(context)) }
    val activePlan = remember(planUsage.activePlanId) { RapidMedRepository.findPlan(planUsage.activePlanId) }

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
            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(durationMillis = 170),
                label = "tabCrossfade"
            ) { tab ->
                when (tab) {
                    0 -> MapDispatchScreen(
                        verifiedUser = verifiedUser!!,
                        selectedCity = selectedCity,
                        selectedHospital = selectedHospital,
                        activePlan = activePlan,
                        planUsage = planUsage,
                        pendingUnpaidCount = invoices.count { !it.isPaid },
                        onOpenCityPicker = { showCityPicker = true },
                        onSelectHospital = { selectedHospital = it },
                        includePriorityBed = includePriorityBed,
                        onTogglePriorityBed = { includePriorityBed = it },
                        onOpenAccountBills = { selectedTab = 3 },
                        onDispatchCreated = { newInvoice, pricing ->
                            val updatedInvoices = listOf(newInvoice) + invoices
                            invoices = updatedInvoices
                            LocalStorage.saveInvoices(context, updatedInvoices)

                            // Decrement anti-loss fair-use quotas cleanly
                            val nextUsage = planUsage.copy(
                                ridesUsed = planUsage.ridesUsed + (if (pricing.ambulanceSavings > 0) 1 else 0),
                                freeNursesUsed = planUsage.freeNursesUsed + (if (pricing.nurseQuotaUsed) 1 else 0),
                                freeBedsUsed = planUsage.freeBedsUsed + (if (pricing.bedQuotaUsed) 1 else 0),
                                freeDoctorsUsed = planUsage.freeDoctorsUsed + (if (pricing.doctorQuotaUsed) 1 else 0)
                            )
                            planUsage = nextUsage
                            LocalStorage.savePlanUsage(context, nextUsage)

                            scope.launch {
                                BackendApiClient.syncDispatchInvoice(verifiedUser!!, newInvoice)
                            }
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
                        planUsage = planUsage,
                        onPurchasePlan = { plan, tenure, paymentMethod, amountPaid ->
                            val freshUsage = PlanUsageTracker(
                                activePlanId = plan.id,
                                activeTenure = tenure,
                                ridesUsed = 0,
                                freeNursesUsed = 0,
                                freeBedsUsed = 0,
                                freeDoctorsUsed = 0
                            )
                            planUsage = freshUsage
                            LocalStorage.savePlanUsage(context, freshUsage)

                            // Automatically generate a paid Membership Receipt Bill (PDF downloadable in Account!)
                            val nowStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                            val receipt = PostPayInvoice(
                                invoiceId = "MEM-${(10000..99999).random()}",
                                bookingId = "PASS-${(1000..9999).random()}",
                                invoiceType = "MEMBERSHIP",
                                createdAt = nowStr,
                                city = selectedCity.name,
                                pickup = "",
                                hospitalName = "${tenure.fullLabel} Plan • Paid via $paymentMethod (incl. 18% GST)",
                                ambulanceTitle = plan.name,
                                vehiclePlate = tenure.shortLabel,
                                originalBaseFare = amountPaid,
                                ambulanceDiscount = 0,
                                discountLabel = "",
                                includeNurse = false,
                                nurseCharge = 0,
                                includePriorityBed = false,
                                priorityBedCharge = 0,
                                includeCriticalDoctor = false,
                                doctorCharge = 0,
                                planName = plan.name,
                                totalAmount = amountPaid,
                                dueWindowHours = 0,
                                isPaid = true
                            )
                            val updatedInvoices = listOf(receipt) + invoices
                            invoices = updatedInvoices
                            LocalStorage.saveInvoices(context, updatedInvoices)

                            Toast.makeText(
                                context,
                                "${plan.name} (${tenure.fullLabel}) activated! Receipt PDF ready in Account.",
                                Toast.LENGTH_LONG
                            ).show()

                            scope.launch {
                                BackendApiClient.syncMembershipCheckout(
                                    verifiedUser!!,
                                    plan,
                                    tenure,
                                    paymentMethod,
                                    amountPaid
                                )
                            }
                        },
                        onSwitchToFree = {
                            val freeUsage = PlanUsageTracker(
                                activePlanId = RapidMedRepository.freePlan.id,
                                activeTenure = BillingTenure.MONTHLY
                            )
                            planUsage = freeUsage
                            LocalStorage.savePlanUsage(context, freeUsage)
                            Toast.makeText(context, "Switched to Rapid Free.", Toast.LENGTH_SHORT).show()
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
                            scope.launch {
                                BackendApiClient.syncInvoiceSettlement(verifiedUser!!, invId)
                            }
                            Toast.makeText(context, "Invoice $invId marked paid.", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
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
