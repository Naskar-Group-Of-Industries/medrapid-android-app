package com.rapidmed.app

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.*
import com.rapidmed.app.ui.components.IosDynamicIslandBubble
import com.rapidmed.app.ui.components.SlideableNavBar
import com.rapidmed.app.ui.screens.*
import com.rapidmed.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableHighRefreshRate()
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

    override fun onResume() {
        super.onResume()
        enableHighRefreshRate()
    }

    /**
     * Unlocks 120Hz (or highest supported refresh rate) matching the device's native display resolution.
     */
    private fun enableHighRefreshRate() {
        try {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
            val modes = currentDisplay?.supportedModes ?: return
            val activeMode = currentDisplay.mode
            val bestMode = modes
                .filter {
                    it.physicalWidth == activeMode.physicalWidth &&
                        it.physicalHeight == activeMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: modes.maxByOrNull { it.refreshRate }

            if (bestMode != null) {
                val params = window.attributes
                params.preferredDisplayModeId = bestMode.modeId
                params.preferredRefreshRate = bestMode.refreshRate
                window.attributes = params
            }
        } catch (_: Exception) {
            // Safe fallback on 60Hz or restricted OEM devices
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

    // Realistic DSP GTA-Style Female Dispatch Voice Engine
    val voiceEngine = remember { DispatchVoiceEngine(context) }
    var isVoiceEnabled by remember { mutableStateOf(voiceEngine.isEnabled()) }
    val isVoiceSpeaking by voiceEngine.isSpeaking.collectAsState()

    DisposableEffect(Unit) {
        onDispose {
            voiceEngine.shutdown()
            LiveActivityNotificationHelper.cancel(context)
        }
    }

    // 120Hz Smooth HorizontalPager paired with SlideableNavBar
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })

    fun navigateToTab(index: Int) {
        scope.launch {
            pagerState.animateScrollToPage(index)
        }
    }

    // Core App State
    var selectedCity by remember { mutableStateOf(RapidMedRepository.cities.first()) }
    var selectedHospital by remember(selectedCity.name) { mutableStateOf(selectedCity.hospitals.first()) }
    var planUsage by remember { mutableStateOf(LocalStorage.loadPlanUsage(context)) }
    val activePlan = remember(planUsage.activePlanId) { RapidMedRepository.findPlan(planUsage.activePlanId) }

    var medicalId by remember { mutableStateOf(LocalStorage.loadMedicalId(context)) }
    var familyMembers by remember { mutableStateOf(LocalStorage.loadFamilyMembers(context)) }
    var includePriorityBed by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var invoices by remember { mutableStateOf(LocalStorage.loadInvoices(context)) }

    // Transient iOS Dynamic Island Alert Pill
    var islandBanner by remember { mutableStateOf<IslandBannerNotice?>(null) }
    LaunchedEffect(islandBanner?.id) {
        if (islandBanner != null) {
            delay(3400)
            islandBanner = null
        }
    }

    fun showIslandNotice(title: String, subtitle: String, badge: String = "LIVE") {
        islandBanner = IslandBannerNotice(
            id = System.currentTimeMillis(),
            title = title,
            subtitle = subtitle,
            badge = badge
        )
    }

    // Lifted Active Ride & Live Telemetry State (persists across all 4 tabs!)
    var rideSession by remember { mutableStateOf<ActiveRideSession?>(null) }
    var activeNavRoute by remember { mutableStateOf<RouteResult?>(null) }
    var liveAmbulanceCoord by remember { mutableStateOf<LatLngPoint?>(null) }
    var liveMetrics by remember { mutableStateOf(LiveTripMetrics()) }

    // 1. Live Route Progression Loop (Moves ambulance smoothly + updates Speed, Distance & Traffic)
    LaunchedEffect(rideSession?.invoice?.bookingId, rideSession?.phase) {
        val session = rideSession ?: return@LaunchedEffect

        when (session.phase) {
            TripPhase.SEARCHING -> {
                liveMetrics = LiveTripMetrics(
                    remainingMins = 4,
                    remainingMeters = 1200,
                    progress = 0.08f,
                    speedKmh = 0,
                    trafficLevel = "Scanning Traffic",
                    currentInstruction = "Assigning nearest ${session.invoice.ambulanceTitle} unit",
                    turnDirection = "straight"
                )
                voiceEngine.announceSearching(session.invoice.city, session.invoice.ambulanceTitle)
                LiveActivityNotificationHelper.updateLiveTripNotification(context, session, liveMetrics)
                delay(2400)
                if (rideSession?.invoice?.bookingId == session.invoice.bookingId && rideSession?.phase == TripPhase.SEARCHING) {
                    rideSession = session.copy(phase = TripPhase.ARRIVING_TO_PICKUP)
                }
            }

            TripPhase.ARRIVING_TO_PICKUP -> {
                val route = RoutingEngine.fetchRoadRoute(session.ambulanceStartCoord, session.pickupCoord)
                activeNavRoute = route
                val initialReport = TrafficAnalyzer.analyze(route, route.totalDistanceMeters, 0f)
                voiceEngine.announceUnitDispatched(
                    vehiclePlate = session.invoice.vehiclePlate,
                    unitTitle = session.invoice.ambulanceTitle,
                    distanceMeters = route.totalDistanceMeters,
                    trafficReport = initialReport,
                    hasNurse = session.invoice.includeNurse,
                    hasDoctor = session.invoice.includeCriticalDoctor
                )

                val pts = route.points
                if (pts.isNotEmpty()) {
                    // Pace route cleanly so users can experience real 30-second periodic radio & traffic updates
                    val stepDelayMs = (65000L / pts.size.coerceAtLeast(1)).coerceIn(850L, 2600L)
                    for (i in pts.indices) {
                        val frac = i.toFloat() / (pts.lastIndex.coerceAtLeast(1))
                        liveAmbulanceCoord = pts[i]
                        val remMeters = (route.totalDistanceMeters * (1f - frac)).roundToInt()
                        val traffic = TrafficAnalyzer.analyze(route, remMeters, frac)
                        val stepIdx = (frac * (route.steps.size - 1)).roundToInt().coerceIn(0, (route.steps.size - 1).coerceAtLeast(0))
                        val stepObj = route.steps.getOrNull(stepIdx)

                        liveMetrics = LiveTripMetrics(
                            remainingMins = traffic.adjustedEtaMins,
                            remainingMeters = remMeters,
                            progress = frac,
                            speedKmh = traffic.speedKmh,
                            trafficLevel = traffic.trafficLevel,
                            currentInstruction = stepObj?.instruction ?: "Navigating fastest route to pickup",
                            turnDirection = stepObj?.direction ?: "straight"
                        )

                        if (i % 3 == 0 || i == pts.lastIndex) {
                            LiveActivityNotificationHelper.updateLiveTripNotification(context, session, liveMetrics)
                        }
                        delay(stepDelayMs)
                    }
                    voiceEngine.announceArrivedAtPickup(session.boardingPin)
                }
            }

            TripPhase.EN_ROUTE_TO_HOSPITAL -> {
                val route = RoutingEngine.fetchRoadRoute(session.pickupCoord, session.hospitalCoord)
                activeNavRoute = route
                val initialReport = TrafficAnalyzer.analyze(route, route.totalDistanceMeters, 0f)
                voiceEngine.announceEnRouteHospital(
                    hospitalName = session.invoice.hospitalName,
                    distanceMeters = route.totalDistanceMeters,
                    trafficReport = initialReport,
                    hasPriorityBed = session.invoice.includePriorityBed
                )

                val pts = route.points
                if (pts.isNotEmpty()) {
                    val stepDelayMs = (75000L / pts.size.coerceAtLeast(1)).coerceIn(850L, 2600L)
                    for (i in pts.indices) {
                        val frac = i.toFloat() / (pts.lastIndex.coerceAtLeast(1))
                        liveAmbulanceCoord = pts[i]
                        val remMeters = (route.totalDistanceMeters * (1f - frac)).roundToInt()
                        val traffic = TrafficAnalyzer.analyze(route, remMeters, frac)
                        val stepIdx = (frac * (route.steps.size - 1)).roundToInt().coerceIn(0, (route.steps.size - 1).coerceAtLeast(0))
                        val stepObj = route.steps.getOrNull(stepIdx)

                        liveMetrics = LiveTripMetrics(
                            remainingMins = traffic.adjustedEtaMins,
                            remainingMeters = remMeters,
                            progress = frac,
                            speedKmh = traffic.speedKmh,
                            trafficLevel = traffic.trafficLevel,
                            currentInstruction = stepObj?.instruction ?: "Proceeding to ${session.invoice.hospitalName}",
                            turnDirection = stepObj?.direction ?: "straight"
                        )

                        if (i % 3 == 0 || i == pts.lastIndex) {
                            LiveActivityNotificationHelper.updateLiveTripNotification(context, session, liveMetrics)
                        }
                        delay(stepDelayMs)
                    }
                    if (rideSession?.invoice?.bookingId == session.invoice.bookingId) {
                        rideSession = session.copy(phase = TripPhase.ARRIVED_AT_HOSPITAL)
                    }
                }
            }

            TripPhase.ARRIVED_AT_HOSPITAL -> {
                liveMetrics = LiveTripMetrics(
                    remainingMins = 0,
                    remainingMeters = 0,
                    progress = 1f,
                    speedKmh = 0,
                    trafficLevel = "Arrived",
                    currentInstruction = "Arrived at ${session.invoice.hospitalName}",
                    turnDirection = "arrive"
                )
                voiceEngine.announceArrivedAtHospital(session.invoice.hospitalName, session.invoice.totalAmount)
                LiveActivityNotificationHelper.updateLiveTripNotification(context, session, liveMetrics)
            }

            else -> Unit
        }
    }

    // 2. DEDICATED 30-SECOND LOCATION & TRAFFIC VOICE TELEMETRY LOOP
    LaunchedEffect(rideSession?.invoice?.bookingId, rideSession?.phase) {
        val session = rideSession ?: return@LaunchedEffect
        if (session.phase != TripPhase.ARRIVING_TO_PICKUP && session.phase != TripPhase.EN_ROUTE_TO_HOSPITAL) {
            return@LaunchedEffect
        }

        while (true) {
            delay(30_000L) // Exact 30-second interval!
            val currentSession = rideSession ?: break
            if (currentSession.phase != TripPhase.ARRIVING_TO_PICKUP &&
                currentSession.phase != TripPhase.EN_ROUTE_TO_HOSPITAL
            ) {
                break
            }
            val route = activeNavRoute ?: continue
            val remM = liveMetrics.remainingMeters
            if (remM <= 60) continue

            val report = TrafficAnalyzer.analyze(route, remM, liveMetrics.progress)
            liveMetrics = liveMetrics.copy(
                remainingMins = report.adjustedEtaMins,
                speedKmh = report.speedKmh,
                trafficLevel = report.trafficLevel
            )
            voiceEngine.announcePeriodicTelemetryUpdate(
                isHeadingToHospital = currentSession.phase == TripPhase.EN_ROUTE_TO_HOSPITAL,
                destinationLabel = currentSession.invoice.hospitalName,
                remainingMeters = remM,
                trafficReport = report
            )
        }
    }

    Scaffold(
        containerColor = SoftGreyBg,
        bottomBar = {
            SlideableNavBar(
                selectedIndex = pagerState.currentPage,
                onSelectTab = ::navigateToTab
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()).fillMaxSize()) {
            // Smooth 120Hz HorizontalPager (Map keeps free street panning; swipe freely across Hospitals / Pass / Account, or slide on the bottom bar!)
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = pagerState.currentPage != 0,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> MapDispatchScreen(
                        verifiedUser = verifiedUser!!,
                        selectedCity = selectedCity,
                        selectedHospital = selectedHospital,
                        activePlan = activePlan,
                        planUsage = planUsage,
                        familyMembers = familyMembers,
                        pendingUnpaidCount = invoices.count { !it.isPaid },
                        rideSession = rideSession,
                        activeNavRoute = activeNavRoute,
                        liveAmbulanceCoord = liveAmbulanceCoord,
                        liveMetrics = liveMetrics,
                        onOpenCityPicker = { showCityPicker = true },
                        onSelectHospital = { selectedHospital = it },
                        includePriorityBed = includePriorityBed,
                        onTogglePriorityBed = { includePriorityBed = it },
                        onOpenAccountBills = { navigateToTab(3) },
                        onStartRideDispatch = { newInvoice, pricing, pickupCoord, hospCoord ->
                            val updatedInvoices = listOf(newInvoice) + invoices
                            invoices = updatedInvoices
                            LocalStorage.saveInvoices(context, updatedInvoices)

                            val nextUsage = planUsage.copy(
                                ridesUsed = planUsage.ridesUsed + (if (pricing.ambulanceSavings > 0) 1 else 0),
                                freeNursesUsed = planUsage.freeNursesUsed + (if (pricing.nurseQuotaUsed) 1 else 0),
                                freeBedsUsed = planUsage.freeBedsUsed + (if (pricing.bedQuotaUsed) 1 else 0),
                                freeDoctorsUsed = planUsage.freeDoctorsUsed
                            )
                            planUsage = nextUsage
                            LocalStorage.savePlanUsage(context, nextUsage)

                            val startAmb = LatLngPoint(pickupCoord.lat + 0.0075, pickupCoord.lon - 0.0055)
                            rideSession = ActiveRideSession(
                                invoice = newInvoice,
                                phase = TripPhase.SEARCHING,
                                boardingPin = "${(1000..9999).random()}",
                                driverName = "R. Ahmed • Paramedic Crew",
                                driverRating = "4.9",
                                driverPhone = SupportConfig.EMERGENCY_DISPATCH_PHONE,
                                pickupCoord = pickupCoord,
                                hospitalCoord = hospCoord,
                                ambulanceStartCoord = startAmb
                            )

                            scope.launch {
                                BackendApiClient.syncDispatchInvoice(verifiedUser!!, newInvoice)
                            }
                        },
                        onStartHospitalLeg = {
                            rideSession = rideSession?.copy(phase = TripPhase.EN_ROUTE_TO_HOSPITAL)
                        },
                        onCompleteHandover = {
                            rideSession = rideSession?.copy(phase = TripPhase.ARRIVED_AT_HOSPITAL)
                        },
                        onCloseRideSession = {
                            rideSession = null
                            activeNavRoute = null
                            liveAmbulanceCoord = null
                            voiceEngine.stop()
                            LiveActivityNotificationHelper.cancel(context)
                        },
                        onShowIslandNotice = ::showIslandNotice
                    )

                    1 -> HospitalsScreen(
                        selectedCity = selectedCity,
                        onBookToHospital = { hospital, withPriorityBed ->
                            selectedHospital = hospital
                            includePriorityBed = withPriorityBed
                            navigateToTab(0)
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

                            val nowStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                            val receipt = PostPayInvoice(
                                invoiceId = "MEM-${(10000..99999).random()}",
                                bookingId = "PASS-${(1000..9999).random()}",
                                invoiceType = "MEMBERSHIP",
                                createdAt = nowStr,
                                patientLabel = "Account Holder",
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

                            showIslandNotice(
                                "${plan.name} Activated",
                                "Covers up to ${plan.maxMembers} member(s) • Receipt in Account",
                                "PASS"
                            )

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
                            showIslandNotice("Rapid Free Active", "Standard pay-per-use fares enabled", "FREE")
                        }
                    )

                    3 -> AccountBillsScreen(
                        user = verifiedUser!!,
                        medicalId = medicalId,
                        onSaveMedicalId = { updatedId ->
                            medicalId = updatedId
                            LocalStorage.saveMedicalId(context, updatedId)
                            showIslandNotice("Medical ID Updated", "Blood Group: ${updatedId.bloodGroup}", "SAVED")
                        },
                        activePlan = activePlan,
                        familyMembers = familyMembers,
                        onAddOrUpdateFamilyMember = { member ->
                            val exists = familyMembers.any { it.id == member.id }
                            val updated = if (exists) {
                                familyMembers.map { if (it.id == member.id) member else it }
                            } else {
                                familyMembers + member
                            }
                            familyMembers = updated
                            LocalStorage.saveFamilyMembers(context, updated)
                            showIslandNotice(
                                if (exists) "Family Member Updated" else "Family Member Added",
                                "${member.fullName} (${member.relation} • ${member.bloodGroup})",
                                "FAMILY"
                            )
                        },
                        onRemoveFamilyMember = { memberId ->
                            val updated = familyMembers.filterNot { it.id == memberId }
                            familyMembers = updated
                            LocalStorage.saveFamilyMembers(context, updated)
                            showIslandNotice("Member Removed", "Family coverage slot freed", "FAMILY")
                        },
                        onOpenPassTab = { navigateToTab(2) },
                        invoices = invoices,
                        onPayInvoice = { invId ->
                            val updated = invoices.map { if (it.invoiceId == invId) it.copy(isPaid = true) else it }
                            invoices = updated
                            LocalStorage.saveInvoices(context, updated)
                            scope.launch {
                                BackendApiClient.syncInvoiceSettlement(verifiedUser!!, invId)
                            }
                            showIslandNotice("Invoice Settled", "Bill $invId marked paid • PDF updated", "PAID")
                        },
                        onShowIslandNotice = ::showIslandNotice
                    )
                }
            }

            // GLOBAL iOS-STYLE DYNAMIC ISLAND NOTIFICATION BUBBLE (Live across ALL 4 tabs!)
            IosDynamicIslandBubble(
                rideSession = rideSession,
                metrics = liveMetrics,
                bannerNotice = islandBanner,
                isVoiceEnabled = isVoiceEnabled,
                isVoiceSpeaking = isVoiceSpeaking,
                isOnMapTab = pagerState.currentPage == 0,
                onToggleVoice = {
                    val next = !isVoiceEnabled
                    isVoiceEnabled = next
                    voiceEngine.setEnabled(next)
                },
                onReplayVoice = {
                    if (!isVoiceEnabled) {
                        isVoiceEnabled = true
                        voiceEngine.setEnabled(true)
                    }
                    voiceEngine.replayLast()
                },
                onCallCrew = {
                    val phone = rideSession?.driverPhone ?: SupportConfig.EMERGENCY_DISPATCH_PHONE
                    val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                    context.startActivity(dial)
                },
                onOpenMapTab = { navigateToTab(0) },
                onDismissBanner = { islandBanner = null },
                modifier = Modifier.align(Alignment.TopCenter)
            )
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
