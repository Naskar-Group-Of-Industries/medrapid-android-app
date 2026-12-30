package com.rapidmed.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.rapidmed.app.data.*
import com.rapidmed.app.ui.components.LiveStreetMapView
import com.rapidmed.app.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale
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
    onInvoiceCreated: (PostPayInvoice) -> Unit
) {
    val context = LocalContext.current

    var pickupAddress by remember(selectedCity.name) { mutableStateOf(selectedCity.samplePickup) }
    var pickupCoord by remember(selectedCity.name) { mutableStateOf(selectedCity.defaultPickupCoord) }
    var mapCameraTarget by remember(selectedCity.name) { mutableStateOf(selectedCity.defaultPickupCoord) }
    var cameraTrigger by remember(selectedCity.name) { mutableIntStateOf(0) }

    var isPickOnMapMode by remember { mutableStateOf(false) }
    var draggedMapCenter by remember(selectedCity.name) { mutableStateOf(selectedCity.defaultPickupCoord) }

    var selectedFleet by remember { mutableStateOf(RapidMedRepository.fleet.first()) }
    var includeNurse by remember { mutableStateOf(false) }
    var includeCriticalDoctor by remember { mutableStateOf(false) }
    var isSheetExpanded by remember { mutableStateOf(false) }
    var showHospitalSheet by remember { mutableStateOf(false) }

    // Uber & Rapido Live Navigation State
    var rideSession by remember { mutableStateOf<ActiveRideSession?>(null) }
    var previewRoute by remember { mutableStateOf<RouteResult?>(null) }
    var activeNavRoute by remember { mutableStateOf<RouteResult?>(null) }
    var liveAmbulanceCoord by remember { mutableStateOf<LatLngPoint?>(null) }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    var remainingMeters by remember { mutableIntStateOf(0) }
    var remainingMins by remember { mutableIntStateOf(4) }
    var routeProgress by remember { mutableFloatStateOf(0f) }

    // Real GPS Permission Launcher
    val gpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val loc = getLastKnownLocation(context)
            if (loc != null) {
                pickupCoord = loc
                pickupAddress = "Live GPS (${String.format(Locale.US, "%.4f", loc.lat)}, ${String.format(Locale.US, "%.4f", loc.lon)})"
                mapCameraTarget = loc
                cameraTrigger++
            }
        }
    }

    // Fetch preview route whenever pickup or hospital changes while idle
    LaunchedEffect(pickupCoord, selectedHospital.id, rideSession == null) {
        if (rideSession == null) {
            previewRoute = RoutingEngine.fetchRoadRoute(pickupCoord, selectedHospital.location)
        }
    }

    // Uber & Rapido Trip Lifecycle Engine (Searching -> Arriving -> En Route to ER -> Arrived)
    LaunchedEffect(rideSession?.invoice?.bookingId, rideSession?.phase) {
        val session = rideSession ?: return@LaunchedEffect

        when (session.phase) {
            TripPhase.SEARCHING -> {
                delay(2400)
                rideSession = session.copy(phase = TripPhase.ARRIVING_TO_PICKUP)
            }

            TripPhase.ARRIVING_TO_PICKUP -> {
                val route = RoutingEngine.fetchRoadRoute(session.ambulanceStartCoord, session.pickupCoord)
                activeNavRoute = route
                val pts = route.points
                if (pts.isNotEmpty()) {
                    liveAmbulanceCoord = pts.first()
                    mapCameraTarget = pts.first()
                    cameraTrigger++
                    for (i in pts.indices) {
                        val frac = i.toFloat() / (pts.lastIndex.coerceAtLeast(1))
                        routeProgress = frac
                        liveAmbulanceCoord = pts[i]
                        if (i % 3 == 0 || i == pts.lastIndex) {
                            mapCameraTarget = pts[i]
                            cameraTrigger++
                        }
                        remainingMeters = (route.totalDistanceMeters * (1f - frac)).roundToInt()
                        remainingMins = ((route.durationSeconds * (1f - frac)) / 60f).roundToInt().coerceAtLeast(1)
                        val stepIdx = (frac * (route.steps.size - 1)).roundToInt().coerceIn(0, (route.steps.size - 1).coerceAtLeast(0))
                        currentStepIndex = stepIdx
                        delay(520)
                    }
                }
            }

            TripPhase.EN_ROUTE_TO_HOSPITAL -> {
                val route = RoutingEngine.fetchRoadRoute(session.pickupCoord, session.hospitalCoord)
                activeNavRoute = route
                val pts = route.points
                if (pts.isNotEmpty()) {
                    liveAmbulanceCoord = pts.first()
                    mapCameraTarget = pts.first()
                    cameraTrigger++
                    for (i in pts.indices) {
                        val frac = i.toFloat() / (pts.lastIndex.coerceAtLeast(1))
                        routeProgress = frac
                        liveAmbulanceCoord = pts[i]
                        if (i % 3 == 0 || i == pts.lastIndex) {
                            mapCameraTarget = pts[i]
                            cameraTrigger++
                        }
                        remainingMeters = (route.totalDistanceMeters * (1f - frac)).roundToInt()
                        remainingMins = ((route.durationSeconds * (1f - frac)) / 60f).roundToInt().coerceAtLeast(1)
                        val stepIdx = (frac * (route.steps.size - 1)).roundToInt().coerceIn(0, (route.steps.size - 1).coerceAtLeast(0))
                        currentStepIndex = stepIdx
                        delay(520)
                    }
                    rideSession = session.copy(phase = TripPhase.ARRIVED_AT_ER)
                }
            }

            else -> Unit
        }
    }

    val discountedBase = (selectedFleet.baseFare * (100 - activePlan.baseFareDiscountPct) / 100.0).roundToInt()
    val nurseCost = activePlan.nursePrice
    val erApptCost = activePlan.erAppointmentPrice
    val criticalDocCost = activePlan.criticalDoctorPrice

    val totalAmount = discountedBase +
        (if (includeNurse) nurseCost else 0) +
        (if (includeEmergencyAppt) erApptCost else 0) +
        (if (includeCriticalDoctor) criticalDocCost else 0)

    val displayedRoutePoints = when {
        rideSession != null && activeNavRoute != null -> activeNavRoute!!.points
        else -> previewRoute?.points ?: emptyList()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Real Interactive Street Map (CartoDB Positron Monochrome + OSRM Route)
        LiveStreetMapView(
            centerTarget = mapCameraTarget,
            cameraMoveTrigger = cameraTrigger,
            pickupCoord = pickupCoord,
            hospitalCoord = selectedHospital.location,
            hospitalLabel = selectedHospital.name,
            nearbyAmbulances = selectedCity.nearbyUnitOffsets,
            liveAmbulanceCoord = if (rideSession != null) liveAmbulanceCoord else null,
            routePoints = displayedRoutePoints,
            isPickOnMapMode = isPickOnMapMode,
            onMapCenterChanged = { draggedMapCenter = it },
            modifier = Modifier.fillMaxSize()
        )

        // Uber/Rapido Center Drag Pin Overlay (when Pick on Map mode is active)
        if (isPickOnMapMode && rideSession == null) {
            Column(
                modifier = Modifier.align(Alignment.Center).offset(y = (-24).dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = PureBlack,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.shadow(8.dp, RoundedCornerShape(999.dp))
                ) {
                    Text(
                        text = "Move map to set pickup",
                        color = PureWhite,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Icon(
                    Icons.Rounded.PinDrop,
                    contentDescription = "Pickup Pin",
                    tint = PureBlack,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        // 2. TOP OVERLAY: Either Turn-by-Turn Navigation Banner (During Active Ride) OR Clean Floating Controls (Idle)
        val activeSession = rideSession
        if (activeSession != null && (activeSession.phase == TripPhase.ARRIVING_TO_PICKUP || activeSession.phase == TripPhase.EN_ROUTE_TO_HOSPITAL)) {
            val steps = activeNavRoute?.steps.orEmpty()
            val currentStep = steps.getOrNull(currentStepIndex)
            val turnIcon = when (currentStep?.direction) {
                "left" -> Icons.Rounded.TurnLeft
                "right" -> Icons.Rounded.TurnRight
                "arrive" -> Icons.Rounded.Flag
                else -> Icons.Rounded.Straight
            }

            // Uber / Rapido Dark Turn-by-Turn Navigation HUD
            Surface(
                color = PureBlack,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .shadow(14.dp, RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(Charcoal, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(turnIcon, contentDescription = null, tint = PureWhite, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeSession.phase == TripPhase.ARRIVING_TO_PICKUP) {
                                "AMBULANCE ARRIVING • ${formatDistance(remainingMeters)}"
                            } else {
                                "TO ER BAY • ${formatDistance(remainingMeters)}"
                            },
                            color = MidGrey,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = currentStep?.instruction ?: "Navigating fastest emergency route",
                            color = PureWhite,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(color = PureWhite, shape = RoundedCornerShape(12.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("$remainingMins", color = PureBlack, fontSize = 16.sp, fontWeight = FontWeight.Black)
                            Text("min", color = DarkGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // Idle Top Floating Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                            Text(selectedCity.name, color = PureBlack, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1)
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = DarkGrey, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = PureWhite.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, HairlineGrey)
                    ) {
                        val distKmStr = previewRoute?.let { String.format(Locale.US, "%.1f km", it.totalDistanceMeters / 1000.0) }
                            ?: "${selectedHospital.distanceKm} km"
                        Text(
                            text = "${selectedCity.readyUnits} units • $distKmStr to ER • ${activePlan.name}",
                            color = Charcoal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = PureWhite, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("$pendingUnpaidCount Due", color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // 3. BOTTOM WORKSPACE: Either Active Uber/Rapido Trip Sheet OR Idle Booking Sheet
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            // Floating Map Action Buttons (Recenter, Pick on Map / Confirm Pin, Expand)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (rideSession == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = if (isPickOnMapMode) PureBlack else PureWhite,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .shadow(6.dp, RoundedCornerShape(999.dp))
                                .clickable {
                                    if (isPickOnMapMode) {
                                        pickupCoord = draggedMapCenter
                                        pickupAddress = "Pinned (${String.format(Locale.US, "%.4f", draggedMapCenter.lat)}, ${String.format(Locale.US, "%.4f", draggedMapCenter.lon)})"
                                        isPickOnMapMode = false
                                    } else {
                                        isPickOnMapMode = true
                                        isSheetExpanded = false
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.PinDrop,
                                    contentDescription = null,
                                    tint = if (isPickOnMapMode) PureWhite else PureBlack,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isPickOnMapMode) "Confirm Pin" else "Pick on Map",
                                    color = if (isPickOnMapMode) PureWhite else PureBlack,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        if (!isPickOnMapMode) {
                            Surface(
                                color = PureWhite,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .shadow(6.dp, RoundedCornerShape(999.dp))
                                    .clickable { isSheetExpanded = !isSheetExpanded }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (isSheetExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = null,
                                        tint = PureBlack,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isSheetExpanded) "Map" else "Care Options",
                                        color = PureBlack,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Active Trip: Launch Real Google Maps Turn-by-Turn
                    Surface(
                        color = PureWhite,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .shadow(6.dp, RoundedCornerShape(999.dp))
                            .clickable {
                                val dest = if (rideSession!!.phase == TripPhase.ARRIVING_TO_PICKUP) {
                                    rideSession!!.pickupCoord
                                } else {
                                    rideSession!!.hospitalCoord
                                }
                                openExternalNavigation(context, dest.lat, dest.lon)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = null, tint = PureBlack, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Google Maps Nav", color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                // GPS Locate / Recenter Button
                Surface(
                    color = PureWhite,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(6.dp, CircleShape)
                        .clickable {
                            if (rideSession != null && liveAmbulanceCoord != null) {
                                mapCameraTarget = liveAmbulanceCoord!!
                                cameraTrigger++
                            } else {
                                val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                if (fineGranted) {
                                    val loc = getLastKnownLocation(context)
                                    if (loc != null) {
                                        pickupCoord = loc
                                        pickupAddress = "Live GPS (${String.format(Locale.US, "%.4f", loc.lat)}, ${String.format(Locale.US, "%.4f", loc.lon)})"
                                        mapCameraTarget = loc
                                    } else {
                                        mapCameraTarget = pickupCoord
                                    }
                                    cameraTrigger++
                                } else {
                                    gpsLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "GPS Locate", tint = PureBlack, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Bottom Sheet Surface
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(18.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .animateContentSize()
            ) {
                val session = rideSession
                if (session != null) {
                    ActiveRideBottomSheet(
                        session = session,
                        remainingMins = remainingMins,
                        remainingMeters = remainingMeters,
                        progress = routeProgress,
                        onCallDriver = {
                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${session.driverPhone}"))
                            context.startActivity(dial)
                        },
                        onStartHospitalLeg = {
                            rideSession = session.copy(phase = TripPhase.EN_ROUTE_TO_HOSPITAL)
                        },
                        onCancelOrFinish = {
                            rideSession = null
                            activeNavRoute = null
                            liveAmbulanceCoord = null
                            routeProgress = 0f
                        }
                    )
                } else {
                    IdleBookingBottomSheet(
                        isExpanded = isSheetExpanded,
                        onToggleExpanded = { isSheetExpanded = !isSheetExpanded },
                        pickupAddress = pickupAddress,
                        onPickupAddressChange = { pickupAddress = it },
                        selectedHospital = selectedHospital,
                        onOpenHospitalPicker = { showHospitalSheet = true },
                        selectedFleet = selectedFleet,
                        onSelectFleet = { selectedFleet = it },
                        activePlan = activePlan,
                        includeNurse = includeNurse,
                        onToggleNurse = { includeNurse = it },
                        includeEmergencyAppt = includeEmergencyAppt,
                        onToggleEmergencyAppt = onToggleEmergencyAppt,
                        includeCriticalDoctor = includeCriticalDoctor,
                        onToggleCriticalDoctor = { includeCriticalDoctor = it },
                        totalAmount = totalAmount,
                        onDispatchClick = {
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
                            onInvoiceCreated(inv)
                            val startAmb = selectedCity.nearbyUnitOffsets.firstOrNull()
                                ?: LatLngPoint(pickupCoord.lat + 0.008, pickupCoord.lon - 0.006)
                            rideSession = ActiveRideSession(
                                invoice = inv,
                                phase = TripPhase.SEARCHING,
                                boardingPin = "${(1000..9999).random()}",
                                driverName = "R. Ahmed • Paramedic Crew",
                                driverRating = "4.9",
                                driverPhone = SupportConfig.EMERGENCY_DISPATCH_PHONE,
                                pickupCoord = pickupCoord,
                                hospitalCoord = selectedHospital.location,
                                ambulanceStartCoord = startAmb
                            )
                            isPickOnMapMode = false
                            isSheetExpanded = false
                        }
                    )
                }
            }
        }
    }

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
private fun IdleBookingBottomSheet(
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    pickupAddress: String,
    onPickupAddressChange: (String) -> Unit,
    selectedHospital: Hospital,
    onOpenHospitalPicker: () -> Unit,
    selectedFleet: AmbulanceTier,
    onSelectFleet: (AmbulanceTier) -> Unit,
    activePlan: MembershipPlan,
    includeNurse: Boolean,
    onToggleNurse: (Boolean) -> Unit,
    includeEmergencyAppt: Boolean,
    onToggleEmergencyAppt: (Boolean) -> Unit,
    includeCriticalDoctor: Boolean,
    onToggleCriticalDoctor: (Boolean) -> Unit,
    totalAmount: Int,
    onDispatchClick: () -> Unit
) {
    val nurseCost = activePlan.nursePrice
    val erApptCost = activePlan.erAppointmentPrice
    val criticalDocCost = activePlan.criticalDoctorPrice

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = if (isExpanded) 520.dp else 330.dp)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(42.dp)
                .height(4.dp)
                .background(HairlineGrey, RoundedCornerShape(99.dp))
                .clickable { onToggleExpanded() }
        )

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Large Rounded Hospital Search Field
            Surface(
                color = FieldGrey,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenHospitalPicker() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = PureBlack, modifier = Modifier.size(21.dp))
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
                            text = "${selectedHospital.erDoctors.size} ER Bay Docs Live • ${selectedHospital.icuBedsFree} ICU Beds Free",
                            color = DarkGrey,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(color = PureWhite, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = "Change",
                            color = PureBlack,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (isExpanded) {
                OutlinedTextField(
                    value = pickupAddress,
                    onValueChange = onPickupAddressChange,
                    placeholder = { Text("Pickup address or landmark", color = MidGrey) },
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

            // Fleet Horizontal Cards
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(RapidMedRepository.fleet) { unit ->
                    val isSelected = unit.id == selectedFleet.id
                    val unitPrice = (unit.baseFare * (100 - activePlan.baseFareDiscountPct) / 100.0).roundToInt()
                    Surface(
                        color = if (isSelected) PureBlack else SoftGreyBg,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, if (isSelected) PureBlack else HairlineGrey),
                        modifier = Modifier
                            .width(142.dp)
                            .clickable { onSelectFleet(unit) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${unit.etaMins} min",
                                    color = if (isSelected) PureWhite.copy(alpha = 0.78f) else DarkGrey,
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

            if (!isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickTogglePill(
                        label = if (nurseCost == 0) "Nurse Free" else "Nurse +₹$nurseCost",
                        selected = includeNurse,
                        onClick = { onToggleNurse(!includeNurse) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTogglePill(
                        label = if (erApptCost == 0) "ER Free" else "ER +₹$erApptCost",
                        selected = includeEmergencyAppt,
                        onClick = { onToggleEmergencyAppt(!includeEmergencyAppt) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTogglePill(
                        label = if (includeCriticalDoctor) "Doctor ON" else "+ Doctor",
                        selected = includeCriticalDoctor,
                        onClick = {
                            onToggleCriticalDoctor(!includeCriticalDoctor)
                            onToggleExpanded()
                        },
                        modifier = Modifier.weight(0.92f)
                    )
                }
            } else {
                Text("CLINICAL CARE & CRITICAL ESCALATION", color = MidGrey, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                ClinicalRowItem(
                    title = "Special On-Board Nurse",
                    subtitle = "IV, vitals & stabilization en route.",
                    priceLabel = if (nurseCost == 0) "FREE" else "+₹$nurseCost",
                    checked = includeNurse,
                    onToggle = onToggleNurse
                )
                ClinicalRowItem(
                    title = "Special Emergency Appointment",
                    subtitle = "Pre-reserved ER Bay bed • zero queue.",
                    priceLabel = if (erApptCost == 0) "FREE" else "+₹$erApptCost",
                    checked = includeEmergencyAppt,
                    onToggle = onToggleEmergencyAppt
                )
                ClinicalRowItem(
                    title = "Uncontrollable Patient — Send Doctor",
                    subtitle = "ER Physician rides inside ambulance immediately.",
                    priceLabel = if (criticalDocCost == 0) "FREE" else "+₹$criticalDocCost",
                    checked = includeCriticalDoctor,
                    onToggle = onToggleCriticalDoctor
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = HairlineGrey)
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "₹0 NOW • PAY WITHIN ${activePlan.settlementWindowHours}H",
                    color = MidGrey,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text("₹$totalAmount", color = PureBlack, fontSize = 22.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = onDispatchClick,
                colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 15.dp)
            ) {
                Text("Dispatch Now", color = PureWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ActiveRideBottomSheet(
    session: ActiveRideSession,
    remainingMins: Int,
    remainingMeters: Int,
    progress: Float,
    onCallDriver: () -> Unit,
    onStartHospitalLeg: () -> Unit,
    onCancelOrFinish: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(42.dp)
                .height(4.dp)
                .background(HairlineGrey, RoundedCornerShape(99.dp))
        )

        when (session.phase) {
            TripPhase.SEARCHING -> {
                Text("MATCHING NEAREST CREW", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Connecting to ${session.invoice.ambulanceTitle}...", color = PureBlack, fontSize = 20.sp, fontWeight = FontWeight.Black)
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = PureBlack,
                    trackColor = FieldGrey
                )
                Text("Pre-alerting ${session.invoice.hospitalName} Emergency Bay • ₹0 charged now.", color = DarkGrey, fontSize = 12.5.sp)
                OutlinedButton(
                    onClick = onCancelOrFinish,
                    border = BorderStroke(1.dp, PureBlack),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel Search", color = PureBlack, fontWeight = FontWeight.Bold)
                }
            }

            TripPhase.ARRIVING_TO_PICKUP, TripPhase.EN_ROUTE_TO_HOSPITAL -> {
                val isPickupLeg = session.phase == TripPhase.ARRIVING_TO_PICKUP
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPickupLeg) "ARRIVING IN $remainingMins MIN • ${formatDistance(remainingMeters)}" else "EN ROUTE TO ER BAY • $remainingMins MIN",
                            color = MidGrey,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = session.invoice.vehiclePlate,
                            color = PureBlack,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    // Rapido / Uber Style 4-Digit Boarding PIN
                    if (isPickupLeg) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("START PIN", color = MidGrey, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                session.boardingPin.forEach { digit ->
                                    Surface(color = PureBlack, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = digit.toString(),
                                            color = PureWhite,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(color = PureBlack, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "ER PRE-ALERTED",
                                color = PureWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { progress.coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = PureBlack,
                    trackColor = FieldGrey
                )

                // Driver & Clinical Crew Strip
                Surface(color = SoftGreyBg, shape = RoundedCornerShape(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).background(PureBlack, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.driverName, color = PureBlack, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val extras = buildList {
                                add(session.invoice.ambulanceTitle)
                                if (session.invoice.includeNurse) add("Nurse On-Board")
                                if (session.invoice.includeCriticalDoctor) add("MD Physician")
                            }.joinToString(" • ")
                            Text(extras, color = DarkGrey, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Surface(color = PureWhite, shape = RoundedCornerShape(8.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = PureBlack, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(session.driverRating, color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Bottom Action Row
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onCallDriver,
                        border = BorderStroke(1.dp, PureBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = PureBlack, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Call Crew", color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    if (isPickupLeg) {
                        Button(
                            onClick = onStartHospitalLeg,
                            colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.3f).height(48.dp)
                        ) {
                            Text("Boarded • Start ER Nav", color = PureWhite, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    } else {
                        Button(
                            onClick = onCancelOrFinish,
                            colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.3f).height(48.dp)
                        ) {
                            Text("Complete Handover", color = PureWhite, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            TripPhase.ARRIVED_AT_ER -> {
                Text("HANDOVER COMPLETE • ₹0 PAID NOW", color = MidGrey, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text("Arrived at ${session.invoice.hospitalName}", color = PureBlack, fontSize = 19.sp, fontWeight = FontWeight.Black)
                Text(
                    text = "Post-pay invoice #${session.invoice.invoiceId} for ₹${session.invoice.totalAmount} has been added to your Account tab (due within ${session.invoice.dueWindowHours}h).",
                    color = DarkGrey,
                    fontSize = 12.5.sp
                )
                Button(
                    onClick = onCancelOrFinish,
                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Done", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            }

            else -> Unit
        }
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

private fun formatDistance(meters: Int): String {
    return if (meters >= 1000) {
        String.format(Locale.US, "%.1f km", meters / 1000.0)
    } else {
        "${meters.coerceAtLeast(50)} m"
    }
}

private fun openExternalNavigation(context: Context, lat: Double, lon: Double) {
    val gmmUri = Uri.parse("google.navigation:q=$lat,$lon&mode=d")
    val mapIntent = Intent(Intent.ACTION_VIEW, gmmUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        context.startActivity(mapIntent)
    } catch (_: Exception) {
        val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lon"))
        context.startActivity(fallback)
    }
}

@SuppressLint("MissingPermission")
private fun getLastKnownLocation(context: Context): LatLngPoint? {
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        for (p in providers) {
            val loc = lm.getLastKnownLocation(p)
            if (loc != null) return LatLngPoint(loc.latitude, loc.longitude)
        }
        null
    } catch (_: Exception) {
        null
    }
}
