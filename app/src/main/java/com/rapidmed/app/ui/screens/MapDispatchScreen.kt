package com.rapidmed.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import kotlinx.coroutines.launch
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
    includePriorityBed: Boolean,
    onTogglePriorityBed: (Boolean) -> Unit,
    onOpenAccountBills: () -> Unit,
    onInvoiceCreated: (PostPayInvoice) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pickupAddress by remember(selectedCity.name) { mutableStateOf(selectedCity.samplePickup) }
    var pickupCoord by remember(selectedCity.name) { mutableStateOf(selectedCity.defaultPickupCoord) }
    var userExactGpsCoord by remember { mutableStateOf<LatLngPoint?>(null) }
    var isLocatingGps by remember { mutableStateOf(false) }
    var showGpsOffDialog by remember { mutableStateOf(false) }

    var mapCameraTarget by remember(selectedCity.name) { mutableStateOf(selectedCity.defaultPickupCoord) }
    var targetZoom by remember { mutableDoubleStateOf(15.2) }
    var cameraTrigger by remember(selectedCity.name) { mutableIntStateOf(0) }
    var zoomDeltaTrigger by remember { mutableIntStateOf(0) }
    var zoomDeltaValue by remember { mutableDoubleStateOf(0.0) }

    var isPickOnMapMode by remember { mutableStateOf(false) }
    var draggedMapCenter by remember(selectedCity.name) { mutableStateOf(selectedCity.defaultPickupCoord) }
    var isMapEnlarged by remember { mutableStateOf(false) }

    var selectedFleet by remember { mutableStateOf(RapidMedRepository.fleet.first()) }
    var includeNurse by remember { mutableStateOf(false) }
    var includeCriticalDoctor by remember { mutableStateOf(false) }
    var isSheetExpanded by remember { mutableStateOf(false) }
    var showHospitalSheet by remember { mutableStateOf(false) }

    // Live Uber/Rapido Navigation State
    var rideSession by remember { mutableStateOf<ActiveRideSession?>(null) }
    var previewRoute by remember { mutableStateOf<RouteResult?>(null) }
    var activeNavRoute by remember { mutableStateOf<RouteResult?>(null) }
    var liveAmbulanceCoord by remember { mutableStateOf<LatLngPoint?>(null) }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    var remainingMeters by remember { mutableIntStateOf(0) }
    var remainingMins by remember { mutableIntStateOf(4) }
    var routeProgress by remember { mutableFloatStateOf(0f) }

    fun triggerExactGpsLock(movePickupToGps: Boolean = true) {
        isLocatingGps = true
        LocationHelper.requestExactLocation(
            context = context,
            onFix = { fix ->
                isLocatingGps = false
                userExactGpsCoord = fix.point
                if (movePickupToGps && rideSession == null) {
                    pickupCoord = fix.point
                    scope.launch {
                        pickupAddress = LocationHelper.reverseGeocodeAddress(context, fix.point)
                    }
                }
                mapCameraTarget = fix.point
                targetZoom = 17.2
                cameraTrigger++
            },
            onError = { msg ->
                isLocatingGps = false
                if (msg == "GPS_OFF") {
                    showGpsOffDialog = true
                } else {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    val gpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerExactGpsLock(movePickupToGps = true)
        } else {
            Toast.makeText(context, "Allow location permission to find your exact position.", Toast.LENGTH_SHORT).show()
        }
    }

    // Continuous background live GPS dot tracking while permission is granted
    DisposableEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        var stopTracking: (() -> Unit)? = null
        if (hasFine || hasCoarse) {
            stopTracking = LocationHelper.startLiveTracking(context) { fix ->
                val isFirstFix = userExactGpsCoord == null
                userExactGpsCoord = fix.point
                if (isFirstFix && rideSession == null) {
                    pickupCoord = fix.point
                    mapCameraTarget = fix.point
                    targetZoom = 16.5
                    cameraTrigger++
                    scope.launch {
                        pickupAddress = LocationHelper.reverseGeocodeAddress(context, fix.point)
                    }
                }
            }
        }
        onDispose {
            stopTracking?.invoke()
        }
    }

    LaunchedEffect(pickupCoord, selectedHospital.id, rideSession == null) {
        if (rideSession == null) {
            previewRoute = RoutingEngine.fetchRoadRoute(pickupCoord, selectedHospital.location)
        }
    }

    LaunchedEffect(rideSession?.invoice?.bookingId, rideSession?.phase) {
        val session = rideSession ?: return@LaunchedEffect

        when (session.phase) {
            TripPhase.SEARCHING -> {
                delay(2200)
                rideSession = session.copy(phase = TripPhase.ARRIVING_TO_PICKUP)
            }

            TripPhase.ARRIVING_TO_PICKUP -> {
                val route = RoutingEngine.fetchRoadRoute(session.ambulanceStartCoord, session.pickupCoord)
                activeNavRoute = route
                val pts = route.points
                if (pts.isNotEmpty()) {
                    liveAmbulanceCoord = pts.first()
                    mapCameraTarget = pts.first()
                    targetZoom = 16.0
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
                    targetZoom = 16.0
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
                    rideSession = session.copy(phase = TripPhase.ARRIVED_AT_HOSPITAL)
                }
            }

            else -> Unit
        }
    }

    val discountedBase = (selectedFleet.baseFare * (100 - activePlan.baseFareDiscountPct) / 100.0).roundToInt()
    val nurseCost = activePlan.nursePrice
    val priorityBedCost = activePlan.priorityBedPrice
    val criticalDocCost = activePlan.criticalDoctorPrice

    val totalAmount = discountedBase +
        (if (includeNurse) nurseCost else 0) +
        (if (includePriorityBed) priorityBedCost else 0) +
        (if (includeCriticalDoctor) criticalDocCost else 0)

    val displayedRoutePoints = when {
        rideSession != null && activeNavRoute != null -> activeNavRoute!!.points
        else -> previewRoute?.points ?: emptyList()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-bleed Monochrome Street Map (Tap anywhere on map to enlarge/restore!)
        LiveStreetMapView(
            centerTarget = mapCameraTarget,
            targetZoom = targetZoom,
            cameraMoveTrigger = cameraTrigger,
            zoomDeltaTrigger = zoomDeltaTrigger,
            zoomDeltaValue = zoomDeltaValue,
            pickupCoord = pickupCoord,
            userExactGpsCoord = userExactGpsCoord,
            hospitalCoord = selectedHospital.location,
            hospitalLabel = selectedHospital.name,
            nearbyAmbulances = selectedCity.nearbyUnitOffsets,
            liveAmbulanceCoord = if (rideSession != null) liveAmbulanceCoord else null,
            routePoints = displayedRoutePoints,
            isPickOnMapMode = isPickOnMapMode,
            onMapCenterChanged = { draggedMapCenter = it },
            onMapSingleTap = {
                isMapEnlarged = !isMapEnlarged
                if (isMapEnlarged) {
                    isSheetExpanded = false
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Pick-on-Map Center Drag Pin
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
                        text = "Move map to set exact pickup",
                        color = PureWhite,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Icon(Icons.Rounded.PinDrop, contentDescription = "Pickup Pin", tint = PureBlack, modifier = Modifier.size(38.dp))
            }
        }

        // 2. TOP OVERLAY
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
                                "HEADING TO HOSPITAL • ${formatDistance(remainingMeters)}"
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
                        modifier = Modifier.shadow(6.dp, RoundedCornerShape(999.dp))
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
                            .shadow(6.dp, RoundedCornerShape(999.dp))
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

                // Live status strip (shows exact GPS status & hospital distance)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = PureWhite.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, HairlineGrey)
                    ) {
                        val distKmStr = previewRoute?.let { String.format(Locale.US, "%.1f km", it.totalDistanceMeters / 1000.0) }
                            ?: "${selectedHospital.distanceKm} km"
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(7.dp).background(PureBlack, CircleShape))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isLocatingGps -> "Finding your exact GPS location..."
                                    isMapEnlarged -> "Full Map • Tap map to return"
                                    else -> "${selectedCity.readyUnits} ambulances • $distKmStr to Hospital"
                                },
                                color = Charcoal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (pendingUnpaidCount > 0 && !isMapEnlarged) {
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

        // 3. FLOATING ZOOM + / - CONTROLS (Visible when Map is Enlarged)
        AnimatedVisibility(
            visible = isMapEnlarged,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = PureWhite,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(6.dp, CircleShape)
                        .clickable {
                            zoomDeltaValue = 1.0
                            zoomDeltaTrigger++
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Zoom In", tint = PureBlack)
                    }
                }
                Surface(
                    color = PureWhite,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(6.dp, CircleShape)
                        .clickable {
                            zoomDeltaValue = -1.0
                            zoomDeltaTrigger++
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Zoom Out", tint = PureBlack)
                    }
                }
            }
        }

        // 4. BOTTOM WORKSPACE (Collapses smoothly when Map is Enlarged)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            // Floating Controls Row above Sheet (or floating at bottom when enlarged)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isMapEnlarged) 16.dp else 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMapEnlarged) {
                    // Restore Sheet Button
                    Surface(
                        color = PureBlack,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .shadow(10.dp, RoundedCornerShape(999.dp))
                            .clickable { isMapEnlarged = false }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (rideSession != null) "Show Live Trip ($remainingMins min)" else "Show Booking Panel",
                                color = PureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                } else if (rideSession == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = if (isPickOnMapMode) PureBlack else PureWhite,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .shadow(6.dp, RoundedCornerShape(999.dp))
                                .clickable {
                                    if (isPickOnMapMode) {
                                        pickupCoord = draggedMapCenter
                                        isPickOnMapMode = false
                                        scope.launch {
                                            pickupAddress = LocationHelper.reverseGeocodeAddress(context, draggedMapCenter)
                                        }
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
                                        text = if (isSheetExpanded) "Close" else "Care Options",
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

                // High-Accuracy Exact GPS Button
                Surface(
                    color = if (isLocatingGps) PureBlack else PureWhite,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(46.dp)
                        .shadow(6.dp, CircleShape)
                        .clickable {
                            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                triggerExactGpsLock(movePickupToGps = rideSession == null)
                            } else {
                                gpsLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLocatingGps) {
                            CircularProgressIndicator(
                                color = PureWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.MyLocation, contentDescription = "Locate Exact Position", tint = PureBlack, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // Expandable / Collapsible Bottom Sheet
            AnimatedVisibility(
                visible = !isMapEnlarged,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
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
                            includePriorityBed = includePriorityBed,
                            onTogglePriorityBed = onTogglePriorityBed,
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
                                    includePriorityBed = includePriorityBed,
                                    includeCriticalDoctor = includeCriticalDoctor,
                                    planName = activePlan.name,
                                    totalAmount = totalAmount,
                                    dueWindowHours = activePlan.settlementWindowHours,
                                    isPaid = false
                                )
                                onInvoiceCreated(inv)
                                val startAmb = LatLngPoint(pickupCoord.lat + 0.0075, pickupCoord.lon - 0.0055)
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
    }

    // GPS Disabled Prompt Dialog
    if (showGpsOffDialog) {
        AlertDialog(
            onDismissRequest = { showGpsOffDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Turn On Location (GPS)", color = PureBlack, fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "Your phone's GPS is turned off. Enable Location so RapidMed can trace your exact position automatically.",
                    color = DarkGrey,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGpsOffDialog = false
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Open GPS Settings", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGpsOffDialog = false }) {
                    Text("Cancel", color = PureBlack)
                }
            }
        )
    }

    // Hospital Selector Dialog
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
                                    text = "${hosp.area} • ${hosp.emergencyDoctors.size} Emergency Doctors On Duty",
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
    includePriorityBed: Boolean,
    onTogglePriorityBed: (Boolean) -> Unit,
    includeCriticalDoctor: Boolean,
    onToggleCriticalDoctor: (Boolean) -> Unit,
    totalAmount: Int,
    onDispatchClick: () -> Unit
) {
    val nurseCost = activePlan.nursePrice
    val priorityBedCost = activePlan.priorityBedPrice
    val criticalDocCost = activePlan.criticalDoctorPrice

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = if (isExpanded) 545.dp else 405.dp)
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

        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Pickup Display / Quick Field
            Surface(
                color = SoftGreyBg,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().clickable { onToggleExpanded() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(8.dp).background(PureBlack, CircleShape))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = pickupAddress,
                        color = PureBlack,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text("Pickup", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Large Rounded Hospital Search Field
            Surface(
                color = FieldGrey,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenHospitalPicker() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = PureBlack, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedHospital.name,
                            color = PureBlack,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${selectedHospital.emergencyDoctors.size} Emergency Doctors Ready • ${selectedHospital.icuBedsFree} ICU Beds",
                            color = DarkGrey,
                            fontSize = 11.sp,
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
                    placeholder = { Text("Edit pickup street or landmark", color = MidGrey) },
                    leadingIcon = { Icon(Icons.Rounded.EditLocationAlt, contentDescription = null, tint = PureBlack, modifier = Modifier.size(18.dp)) },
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

            // All 3 Fleet Cards Side-by-Side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RapidMedRepository.fleet.forEach { unit ->
                    val isSelected = unit.id == selectedFleet.id
                    val unitPrice = (unit.baseFare * (100 - activePlan.baseFareDiscountPct) / 100.0).roundToInt()
                    Surface(
                        color = if (isSelected) PureBlack else SoftGreyBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isSelected) PureBlack else HairlineGrey),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectFleet(unit) }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${unit.etaMins}m",
                                    color = if (isSelected) PureWhite.copy(alpha = 0.78f) else DarkGrey,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    Icons.Rounded.DirectionsCar,
                                    contentDescription = null,
                                    tint = if (isSelected) PureWhite else PureBlack,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = unit.title,
                                color = if (isSelected) PureWhite else PureBlack,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "₹$unitPrice",
                                color = if (isSelected) PureWhite else PureBlack,
                                fontSize = 14.5.sp,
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
                        label = if (priorityBedCost == 0) "Fast Bed Free" else "Fast Bed",
                        selected = includePriorityBed,
                        onClick = { onTogglePriorityBed(!includePriorityBed) },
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
                Text("EXTRA MEDICAL CARE & DOCTOR ESCALATION", color = MidGrey, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                ClinicalRowItem(
                    title = "Special On-Board Nurse",
                    subtitle = "Certified nurse for IV, vitals & care inside ambulance.",
                    priceLabel = if (nurseCost == 0) "FREE" else "+₹$nurseCost",
                    checked = includeNurse,
                    onToggle = onToggleNurse
                )
                ClinicalRowItem(
                    title = "Priority Hospital Admission",
                    subtitle = "Pre-reserved emergency bed with zero waiting queue.",
                    priceLabel = if (priorityBedCost == 0) "FREE" else "+₹$priorityBedCost",
                    checked = includePriorityBed,
                    onToggle = onTogglePriorityBed
                )
                ClinicalRowItem(
                    title = "Critical Patient — Send Doctor",
                    subtitle = "Emergency Doctor rides inside ambulance immediately.",
                    priceLabel = if (criticalDocCost == 0) "FREE" else "+₹$criticalDocCost",
                    checked = includeCriticalDoctor,
                    onToggle = onToggleCriticalDoctor
                )
            }
        }

        Spacer(Modifier.height(10.dp))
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
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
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
                Text("Alerting ${session.invoice.hospitalName} • ₹0 charged now.", color = DarkGrey, fontSize = 12.5.sp)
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
                            text = if (isPickupLeg) {
                                "ARRIVING IN $remainingMins MIN • ${formatDistance(remainingMeters)}"
                            } else {
                                "GOING TO HOSPITAL • $remainingMins MIN"
                            },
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
                                text = "HOSPITAL ALERTED",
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
                                if (session.invoice.includeNurse) add("Nurse")
                                if (session.invoice.includeCriticalDoctor) add("Doctor")
                                if (session.invoice.includePriorityBed) add("Priority Bed")
                            }.joinToString(" • ")
                            Text(extras, color = DarkGrey, fontSize = 11.5.sp, maxLines = 2)
                        }
                        Spacer(Modifier.width(8.dp))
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

                // Clear, non-truncated action buttons (Zero "ER" jargon)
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
                            modifier = Modifier.weight(1.35f).height(48.dp)
                        ) {
                            Text("Start Hospital Ride", color = PureWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    } else {
                        Button(
                            onClick = onCancelOrFinish,
                            colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.35f).height(48.dp)
                        ) {
                            Text("Reached Hospital", color = PureWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            TripPhase.ARRIVED_AT_HOSPITAL -> {
                Text("HANDOVER COMPLETE • ₹0 PAID NOW", color = MidGrey, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text("Arrived at ${session.invoice.hospitalName}", color = PureBlack, fontSize = 19.sp, fontWeight = FontWeight.Black)
                Text(
                    text = "Post-pay invoice #${session.invoice.invoiceId} for ₹${session.invoice.totalAmount} has been saved in your Account tab (due within ${session.invoice.dueWindowHours}h).",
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
