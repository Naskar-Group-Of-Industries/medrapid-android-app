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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.rapidmed.app.data.*
import com.rapidmed.app.ui.components.LiveStreetMapView
import com.rapidmed.app.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MapDispatchScreen(
    verifiedUser: VerifiedUser,
    selectedCity: CityNetwork,
    selectedHospital: Hospital,
    activePlan: MembershipPlan,
    planUsage: PlanUsageTracker,
    familyMembers: List<FamilyMember>,
    pendingUnpaidCount: Int,
    rideSession: ActiveRideSession?,
    activeNavRoute: RouteResult?,
    liveAmbulanceCoord: LatLngPoint?,
    liveMetrics: LiveTripMetrics,
    onOpenCityPicker: () -> Unit,
    onSelectHospital: (Hospital) -> Unit,
    includePriorityBed: Boolean,
    onTogglePriorityBed: (Boolean) -> Unit,
    onOpenAccountBills: () -> Unit,
    onStartRideDispatch: (PostPayInvoice, CalculatedDispatchPricing, TriageSeverity, LatLngPoint, LatLngPoint) -> Unit,
    onEscalateDoctorMidTrip: () -> Unit,
    onTriggerSosPanic: (LatLngPoint) -> Unit,
    onStartHospitalLeg: () -> Unit,
    onCompleteHandover: () -> Unit,
    onCloseRideSession: () -> Unit,
    onShowIslandNotice: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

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
    var showCareModal by remember { mutableStateOf(false) }
    var showHospitalSheet by remember { mutableStateOf(false) }
    var showPickupEditDialog by remember { mutableStateOf(false) }
    var selectedPatientLabel by remember { mutableStateOf("Self") }
    var selectedTriage by remember { mutableStateOf(TriageSeverity.URGENT) }
    var showPatientPicker by remember { mutableStateOf(false) }

    var previewRoute by remember { mutableStateOf<RouteResult?>(null) }

    // Smoothly follow moving ambulance during live dispatch
    var lastFollowedCoord by remember { mutableStateOf<LatLngPoint?>(null) }
    LaunchedEffect(liveAmbulanceCoord) {
        if (liveAmbulanceCoord != null && rideSession != null && liveAmbulanceCoord != lastFollowedCoord) {
            lastFollowedCoord = liveAmbulanceCoord
            mapCameraTarget = liveAmbulanceCoord
            targetZoom = 16.0
            cameraTrigger++
        }
    }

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
                        val addr = LocationHelper.reverseGeocodeAddress(context, fix.point)
                        pickupAddress = addr
                        onShowIslandNotice("Exact GPS Locked", addr, "GPS")
                    }
                }
                mapCameraTarget = fix.point
                targetZoom = 17.0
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
        hasLocationPermission = granted
        if (granted) {
            triggerExactGpsLock(movePickupToGps = true)
        } else {
            Toast.makeText(context, "Allow location permission to locate your exact position.", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(hasLocationPermission) {
        var stopTracking: (() -> Unit)? = null
        if (hasLocationPermission) {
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

    val livePricing = remember(selectedFleet, activePlan, planUsage, includeNurse, includePriorityBed, includeCriticalDoctor) {
        RapidMedRepository.calculateDispatchPricing(
            fleet = selectedFleet,
            plan = activePlan,
            usage = planUsage,
            includeNurse = includeNurse,
            includePriorityBed = includePriorityBed,
            includeCriticalDoctor = includeCriticalDoctor
        )
    }

    val freeNursesLeft = (activePlan.limits.freeNurseQuota - planUsage.freeNursesUsed).coerceAtLeast(0)
    val freeBedsLeft = (activePlan.limits.freeBedQuota - planUsage.freeBedsUsed).coerceAtLeast(0)

    val displayedRoutePoints = when {
        rideSession != null && activeNavRoute != null -> activeNavRoute.points
        else -> previewRoute?.points ?: emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        // 1. TRUE VISIBLE MAP VIEWPORT
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(SoftGreyBg)
        ) {
            LiveStreetMapView(
                centerTarget = mapCameraTarget,
                targetZoom = targetZoom,
                cameraMoveTrigger = cameraTrigger,
                zoomDeltaTrigger = zoomDeltaTrigger,
                zoomDeltaValue = zoomDeltaValue,
                pickupCoord = rideSession?.pickupCoord ?: pickupCoord,
                userExactGpsCoord = userExactGpsCoord,
                hospitalCoord = rideSession?.hospitalCoord ?: selectedHospital.location,
                hospitalLabel = rideSession?.invoice?.hospitalName ?: selectedHospital.name,
                nearbyAmbulances = selectedCity.nearbyUnitOffsets,
                liveAmbulanceCoord = if (rideSession != null) liveAmbulanceCoord else null,
                routePoints = displayedRoutePoints,
                isPickOnMapMode = isPickOnMapMode && rideSession == null,
                onMapCenterChanged = { draggedMapCenter = it },
                onMapSingleTap = { isMapEnlarged = !isMapEnlarged },
                modifier = Modifier.fillMaxSize()
            )

            if (isPickOnMapMode && rideSession == null) {
                Column(
                    modifier = Modifier.align(Alignment.Center).offset(y = (-22).dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = PureBlack,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.shadow(8.dp, RoundedCornerShape(999.dp))
                    ) {
                        Text(
                            text = "Drag map to set pickup",
                            color = PureWhite,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Icon(Icons.Rounded.PinDrop, contentDescription = "Pickup Pin", tint = PureBlack, modifier = Modifier.size(36.dp))
                }
            }

            // TOP FLOATING HEADER (Hidden during active ride because the iOS Dynamic Island Bubble occupies the top cleanly!)
            if (rideSession == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                            modifier = Modifier.shadow(5.dp, RoundedCornerShape(999.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(20.dp).background(PureBlack, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = PureWhite, modifier = Modifier.size(13.dp))
                                }
                                Spacer(Modifier.width(7.dp))
                                Text("RapidMed", color = PureBlack, fontWeight = FontWeight.Black, fontSize = 14.5.sp, letterSpacing = (-0.4).sp)
                            }
                        }

                        Surface(
                            color = PureWhite,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .shadow(5.dp, RoundedCornerShape(999.dp))
                                .clickable { onOpenCityPicker() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = PureBlack, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(selectedCity.name, color = PureBlack, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = DarkGrey, modifier = Modifier.size(17.dp))
                            }
                        }
                    }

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
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(7.dp).background(PureBlack, CircleShape))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isLocatingGps -> "Finding your exact GPS..."
                                        isMapEnlarged -> "Full Map • Tap map to return"
                                        else -> "${selectedCity.readyUnits} units • $distKmStr • ${activePlan.name}"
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
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = PureWhite, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("$pendingUnpaidCount Due", color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Zoom Controls when Map is Enlarged
            if (isMapEnlarged) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 14.dp)
                ) {
                    FloatingCircleMapBtn(icon = Icons.Rounded.Add, contentDesc = "Zoom In") {
                        zoomDeltaValue = 1.0
                        zoomDeltaTrigger++
                    }
                    FloatingCircleMapBtn(icon = Icons.Rounded.Remove, contentDesc = "Zoom Out") {
                        zoomDeltaValue = -1.0
                        zoomDeltaTrigger++
                    }
                }
            }

            // BOTTOM FLOATING MAP CONTROLS
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMapEnlarged) {
                    Surface(
                        color = PureBlack,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .shadow(8.dp, RoundedCornerShape(999.dp))
                            .clickable { isMapEnlarged = false }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (rideSession != null) "Show Trip (${liveMetrics.remainingMins} min)" else "Show Booking Panel",
                                color = PureWhite,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                } else if (rideSession == null) {
                    Surface(
                        color = if (isPickOnMapMode) PureBlack else PureWhite,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .shadow(5.dp, RoundedCornerShape(999.dp))
                            .clickable {
                                if (isPickOnMapMode) {
                                    pickupCoord = draggedMapCenter
                                    isPickOnMapMode = false
                                    scope.launch {
                                        val addr = LocationHelper.reverseGeocodeAddress(context, draggedMapCenter)
                                        pickupAddress = addr
                                        onShowIslandNotice("Pickup Pin Set", addr, "PIN")
                                    }
                                } else {
                                    isPickOnMapMode = true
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
                                text = if (isPickOnMapMode) "Confirm Pickup Pin" else "Pin on Map",
                                color = if (isPickOnMapMode) PureWhite else PureBlack,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Surface(
                        color = PureWhite,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .shadow(5.dp, RoundedCornerShape(999.dp))
                            .clickable {
                                val dest = if (rideSession.phase == TripPhase.ARRIVING_TO_PICKUP) {
                                    rideSession.pickupCoord
                                } else {
                                    rideSession.hospitalCoord
                                }
                                openExternalNavigation(context, dest.lat, dest.lon)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = null, tint = PureBlack, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Google Maps", color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FloatingCircleMapBtn(
                        icon = if (isMapEnlarged) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                        contentDesc = if (isMapEnlarged) "Minimize Map" else "Enlarge Map"
                    ) {
                        isMapEnlarged = !isMapEnlarged
                    }

                    Surface(
                        color = if (isLocatingGps) PureBlack else PureWhite,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(6.dp, CircleShape)
                            .clickable {
                                if (hasLocationPermission) {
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
                                CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Rounded.MyLocation, contentDescription = "Locate Exact Position", tint = PureBlack, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }

        // 2. CRISP BOTTOM SHEET
        AnimatedVisibility(
            visible = !isMapEnlarged,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                color = PureWhite,
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = HairlineGrey)

                    if (rideSession != null) {
                        ActiveRideBottomSheet(
                            session = rideSession,
                            metrics = liveMetrics,
                            onCallDriver = {
                                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${rideSession.driverPhone}"))
                                context.startActivity(dial)
                            },
                            onShareSos = {
                                onTriggerSosPanic(liveAmbulanceCoord ?: rideSession.pickupCoord)
                                shareSosTrip(context, rideSession)
                            },
                            onEscalateDoctor = onEscalateDoctorMidTrip,
                            onDialNational108 = {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:108")))
                            },
                            onDownloadPdfBill = {
                                scope.launch {
                                    val res = InvoicePdfGenerator.generateAndSavePdf(context, rideSession.invoice, verifiedUser)
                                    onShowIslandNotice(
                                        if (res.success) "PDF Bill Saved" else "PDF Error",
                                        res.message,
                                        "PDF"
                                    )
                                    if (res.success && res.uri != null) {
                                        InvoicePdfGenerator.openPdfUri(context, res.uri)
                                    }
                                }
                            },
                            onStartHospitalLeg = onStartHospitalLeg,
                            onCompleteHandover = onCompleteHandover,
                            onCloseSession = onCloseRideSession
                        )
                    } else {
                        CompactUberBookingSheet(
                            pickupAddress = pickupAddress,
                            onEditPickupClick = { showPickupEditDialog = true },
                            selectedPatientLabel = selectedPatientLabel,
                            hasCoveredFamily = familyMembers.isNotEmpty(),
                            onOpenPatientPicker = { showPatientPicker = true },
                            selectedTriage = selectedTriage,
                            onSelectTriage = { selectedTriage = it },
                            selectedHospital = selectedHospital,
                            onOpenHospitalPicker = { showHospitalSheet = true },
                            selectedFleet = selectedFleet,
                            onSelectFleet = { selectedFleet = it },
                            activePlan = activePlan,
                            planUsage = planUsage,
                            livePricing = livePricing,
                            includeNurse = includeNurse,
                            onToggleNurse = { includeNurse = it },
                            includePriorityBed = includePriorityBed,
                            onTogglePriorityBed = onTogglePriorityBed,
                            includeCriticalDoctor = includeCriticalDoctor,
                            onToggleCriticalDoctor = { includeCriticalDoctor = it },
                            onOpenCareDetails = { showCareModal = true },
                            onDispatchClick = {
                                val timestamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                                val inv = PostPayInvoice(
                                    invoiceId = "INV-${(10000..99999).random()}",
                                    bookingId = "RM-${(1000..9999).random()}",
                                    invoiceType = "DISPATCH",
                                    createdAt = timestamp,
                                    patientLabel = selectedPatientLabel,
                                    city = selectedCity.name,
                                    pickup = pickupAddress.ifBlank { selectedCity.samplePickup },
                                    hospitalName = selectedHospital.name,
                                    ambulanceTitle = selectedFleet.title,
                                    vehiclePlate = "AS-11-${selectedFleet.platePrefix}-${(1000..9999).random()}",
                                    originalBaseFare = livePricing.originalBaseFare,
                                    ambulanceDiscount = livePricing.ambulanceSavings,
                                    discountLabel = livePricing.discountAppliedLabel ?: "",
                                    includeNurse = includeNurse,
                                    nurseCharge = livePricing.nurseCost,
                                    includePriorityBed = includePriorityBed,
                                    priorityBedCharge = livePricing.priorityBedCost,
                                    includeCriticalDoctor = includeCriticalDoctor,
                                    doctorCharge = livePricing.doctorCost,
                                    planName = activePlan.name,
                                    totalAmount = livePricing.totalPayable,
                                    dueWindowHours = activePlan.settlementWindowHours,
                                    isPaid = false
                                )
                                isPickOnMapMode = false
                                onStartRideDispatch(inv, livePricing, selectedTriage, pickupCoord, selectedHospital.location)
                            }
                        )
                    }
                }
            }
        }
    }

    // Care Options Detailed Modal
    if (showCareModal) {
        AlertDialog(
            onDismissRequest = { showCareModal = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = {
                Column {
                    Text("Medical Care Add-Ons", color = PureBlack, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text("${activePlan.name} rates & remaining quotas", color = DarkGrey, fontSize = 12.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClinicalRowItem(
                        title = "Special On-Board Nurse",
                        subtitle = if (freeNursesLeft > 0) "FREE quota available ($freeNursesLeft left)" else "IV, vitals & stabilization en route.",
                        priceLabel = if (freeNursesLeft > 0) "FREE" else "+₹${activePlan.limits.nurseOverQuotaRate}",
                        checked = includeNurse,
                        onToggle = { includeNurse = it }
                    )
                    ClinicalRowItem(
                        title = "Priority Hospital Admission",
                        subtitle = if (freeBedsLeft > 0) "FREE quota available ($freeBedsLeft left)" else "Pre-reserved bed, zero waiting queue.",
                        priceLabel = if (freeBedsLeft > 0) "FREE" else "+₹${activePlan.limits.bedMemberRate}",
                        checked = includePriorityBed,
                        onToggle = onTogglePriorityBed
                    )
                    ClinicalRowItem(
                        title = "Critical Patient — Send Doctor",
                        subtitle = "Mandatory doctor fee (priority dispatch included).",
                        priceLabel = "+₹${activePlan.limits.doctorMemberRate}",
                        checked = includeCriticalDoctor,
                        onToggle = { includeCriticalDoctor = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showCareModal = false },
                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Done", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Edit Pickup Address Dialog
    if (showPickupEditDialog) {
        var tempPickup by remember { mutableStateOf(pickupAddress) }
        AlertDialog(
            onDismissRequest = { showPickupEditDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Pickup Location", color = PureBlack, fontWeight = FontWeight.Black, fontSize = 18.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tempPickup,
                        onValueChange = { tempPickup = it },
                        placeholder = { Text("Street, landmark, or house number", color = MidGrey) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = FieldGrey,
                            unfocusedContainerColor = FieldGrey,
                            focusedBorderColor = PureBlack,
                            unfocusedBorderColor = FieldGrey
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            showPickupEditDialog = false
                            isPickOnMapMode = true
                        },
                        border = BorderStroke(1.dp, PureBlack),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PinDrop, contentDescription = null, tint = PureBlack, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pin Exact Spot on Map", color = PureBlack, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempPickup.isNotBlank()) pickupAddress = tempPickup.trim()
                        showPickupEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPickupEditDialog = false }) {
                    Text("Cancel", color = PureBlack)
                }
            }
        )
    }

    if (showGpsOffDialog) {
        AlertDialog(
            onDismissRequest = { showGpsOffDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Turn On Location (GPS)", color = PureBlack, fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "Your phone's GPS is off. Enable Location so RapidMed can trace your exact position automatically.",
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


    if (showPatientPicker) {
        AlertDialog(
            onDismissRequest = { showPatientPicker = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Select Covered Patient", color = PureBlack, fontWeight = FontWeight.Black, fontSize = 18.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = listOf("Self (${verifiedUser.fullName})" to "Self") +
                        familyMembers.take(activePlan.maxAdditionalFamilyMembers).map { m ->
                            "${m.fullName} (${m.relation} • ${m.bloodGroup})" to "${m.fullName} (${m.relation})"
                        }
                    options.forEach { (display, value) ->
                        val active = selectedPatientLabel == value
                        Surface(
                            color = if (active) PureBlack else SoftGreyBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedPatientLabel = value
                                showPatientPicker = false
                            }
                        ) {
                            Text(
                                text = display,
                                color = if (active) PureWhite else PureBlack,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPatientPicker = false }) {
                    Text("Close", color = PureBlack, fontWeight = FontWeight.Bold)
                }
            }
        )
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
private fun FloatingCircleMapBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    onClick: () -> Unit
) {
    Surface(
        color = PureWhite,
        shape = CircleShape,
        modifier = Modifier
            .size(42.dp)
            .shadow(6.dp, CircleShape)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDesc, tint = PureBlack, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun CompactUberBookingSheet(
    pickupAddress: String,
    onEditPickupClick: () -> Unit,
    selectedPatientLabel: String,
    hasCoveredFamily: Boolean,
    onOpenPatientPicker: () -> Unit,
    selectedTriage: TriageSeverity,
    onSelectTriage: (TriageSeverity) -> Unit,
    selectedHospital: Hospital,
    onOpenHospitalPicker: () -> Unit,
    selectedFleet: AmbulanceTier,
    onSelectFleet: (AmbulanceTier) -> Unit,
    activePlan: MembershipPlan,
    planUsage: PlanUsageTracker,
    livePricing: CalculatedDispatchPricing,
    includeNurse: Boolean,
    onToggleNurse: (Boolean) -> Unit,
    includePriorityBed: Boolean,
    onTogglePriorityBed: (Boolean) -> Unit,
    includeCriticalDoctor: Boolean,
    onToggleCriticalDoctor: (Boolean) -> Unit,
    onOpenCareDetails: () -> Unit,
    onDispatchClick: () -> Unit
) {
    val freeNursesLeft = (activePlan.limits.freeNurseQuota - planUsage.freeNursesUsed).coerceAtLeast(0)
    val freeBedsLeft = (activePlan.limits.freeBedQuota - planUsage.freeBedsUsed).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (hasCoveredFamily) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("DISPATCH FOR", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Surface(
                    color = SoftGreyBg,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, HairlineGrey),
                    modifier = Modifier.clickable { onOpenPatientPicker() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = PureBlack, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(selectedPatientLabel, color = PureBlack, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = DarkGrey, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        // Compact Life-Critical Triage Selector (Transmits urgency to Driver, Hospital & Crew Apps)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TriageSeverity.entries.forEach { sev ->
                val active = sev == selectedTriage
                Surface(
                    color = if (active) PureBlack else SoftGreyBg,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, if (active) PureBlack else HairlineGrey),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectTriage(sev) }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp)
                    ) {
                        Text(
                            text = if (sev == TriageSeverity.CRITICAL) "Critical SOS" else sev.label,
                            color = if (active) PureWhite else Charcoal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Surface(
            color = SoftGreyBg,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineGrey),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(end = 12.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).background(PureBlack, CircleShape))
                    Box(modifier = Modifier.width(1.5.dp).height(24.dp).background(MidGrey))
                    Box(modifier = Modifier.size(8.dp).background(PureBlack, RoundedCornerShape(2.dp)))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditPickupClick() }
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pickupAddress,
                            color = Charcoal,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Edit", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider(color = HairlineGrey, modifier = Modifier.padding(vertical = 5.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenHospitalPicker() }
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedHospital.name,
                                color = PureBlack,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedHospital.emergencyDoctors.size} Doctors On Duty • ${selectedHospital.icuBedsFree} ICU Beds",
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
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Ambulance Selector with Strikethrough Original Price & Explicit % OFF Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RapidMedRepository.fleet.forEach { unit ->
                val isSelected = unit.id == selectedFleet.id
                val (finalPrice, savedAmt) = RapidMedRepository.calculateFleetFare(unit, activePlan, planUsage)
                val hasDiscount = savedAmt > 0

                Surface(
                    color = if (isSelected) PureBlack else SoftGreyBg,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (isSelected) PureBlack else HairlineGrey),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectFleet(unit) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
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
                            if (hasDiscount) {
                                Surface(
                                    color = if (isSelected) PureWhite else PureBlack,
                                    shape = RoundedCornerShape(5.dp)
                                ) {
                                    Text(
                                        text = "${activePlan.baseFareDiscountPct}% OFF",
                                        color = if (isSelected) PureBlack else PureWhite,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    Icons.Rounded.DirectionsCar,
                                    contentDescription = null,
                                    tint = if (isSelected) PureWhite else PureBlack,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        Text(
                            text = unit.title,
                            color = if (isSelected) PureWhite else PureBlack,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "₹$finalPrice",
                                color = if (isSelected) PureWhite else PureBlack,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                            if (hasDiscount) {
                                Text(
                                    text = "₹${unit.baseFare}",
                                    color = if (isSelected) PureWhite.copy(alpha = 0.55f) else MidGrey,
                                    fontSize = 10.sp,
                                    textDecoration = TextDecoration.LineThrough,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quota-Aware Care Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CareMiniChip(
                title = "Nurse",
                priceText = if (freeNursesLeft > 0) "FREE ($freeNursesLeft)" else "+₹${activePlan.limits.nurseOverQuotaRate}",
                selected = includeNurse,
                onClick = { onToggleNurse(!includeNurse) },
                modifier = Modifier.weight(1f)
            )
            CareMiniChip(
                title = "Fast Bed",
                priceText = if (freeBedsLeft > 0) "FREE ($freeBedsLeft)" else "+₹${activePlan.limits.bedMemberRate}",
                selected = includePriorityBed,
                onClick = { onTogglePriorityBed(!includePriorityBed) },
                modifier = Modifier.weight(1f)
            )
            CareMiniChip(
                title = "Doctor",
                priceText = "+₹${activePlan.limits.doctorMemberRate}",
                selected = includeCriticalDoctor,
                onClick = { onToggleCriticalDoctor(!includeCriticalDoctor) },
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = FieldGrey,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(44.dp)
                    .width(40.dp)
                    .clickable { onOpenCareDetails() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Care Details", tint = PureBlack, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Fare Footer
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (livePricing.totalSavings > 0) {
                        "SAVE ₹${livePricing.totalSavings} • PAY IN ${activePlan.settlementWindowHours}H"
                    } else {
                        "₹0 NOW • PAY IN ${activePlan.settlementWindowHours}H"
                    },
                    color = if (livePricing.totalSavings > 0) PureBlack else MidGrey,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("₹${livePricing.totalPayable}", color = PureBlack, fontSize = 22.sp, fontWeight = FontWeight.Black, maxLines = 1)
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onDispatchClick,
                colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
            ) {
                Text("Dispatch Now", color = PureWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun CareMiniChip(
    title: String,
    priceText: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) PureBlack else SoftGreyBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (selected) PureBlack else HairlineGrey),
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                color = if (selected) PureWhite else PureBlack,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = priceText,
                color = if (selected) PureWhite.copy(alpha = 0.78f) else DarkGrey,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ActiveRideBottomSheet(
    session: ActiveRideSession,
    metrics: LiveTripMetrics,
    onCallDriver: () -> Unit,
    onShareSos: () -> Unit,
    onEscalateDoctor: () -> Unit,
    onDialNational108: () -> Unit,
    onDownloadPdfBill: () -> Unit,
    onStartHospitalLeg: () -> Unit,
    onCompleteHandover: () -> Unit,
    onCloseSession: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        when (session.phase) {
            TripPhase.SEARCHING -> {
                Text("MATCHING NEAREST CREW • CODE 3", color = MidGrey, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text("Connecting to ${session.invoice.ambulanceTitle}...", color = PureBlack, fontSize = 19.sp, fontWeight = FontWeight.Black)
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = PureBlack,
                    trackColor = FieldGrey
                )
                Text("Alerting ${session.invoice.hospitalName} • ₹0 charged now.", color = DarkGrey, fontSize = 12.5.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCloseSession,
                        border = BorderStroke(1.dp, PureBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = PureBlack, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onDialNational108,
                        border = BorderStroke(1.dp, HairlineGrey),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = PureBlack, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Dial 108 Backup", color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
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
                                "${metrics.remainingMins} MIN • ${formatDistance(metrics.remainingMeters)} • ${metrics.speedKmh} km/h"
                            } else {
                                "TO HOSPITAL • ${metrics.remainingMins} MIN • ${metrics.trafficLevel}"
                            },
                            color = MidGrey,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = session.invoice.vehiclePlate,
                            color = PureBlack,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    if (isPickupLeg) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("START PIN", color = MidGrey, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                session.boardingPin.forEach { digit ->
                                    Surface(color = PureBlack, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = digit.toString(),
                                            color = PureWhite,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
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
                    progress = { metrics.progress.coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = PureBlack,
                    trackColor = FieldGrey
                )

                Surface(color = SoftGreyBg, shape = RoundedCornerShape(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp).background(PureBlack, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = PureWhite, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.driverName, color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val extras = buildList {
                                add(session.invoice.ambulanceTitle)
                                if (session.invoice.includeNurse) add("Nurse")
                                if (session.invoice.includeCriticalDoctor) add("Doctor")
                                if (session.invoice.includePriorityBed) add("Priority Bed")
                            }.joinToString(" • ")
                            Text(extras, color = DarkGrey, fontSize = 11.5.sp, maxLines = 2)
                        }
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = PureWhite,
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp).clickable { onShareSos() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share SOS", tint = PureBlack, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }

                // Multi-App Live Ecosystem Sync Strip (Driver App + Hospital App + Nurse/Doctor App)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EcosystemStatusChip(
                        label = "Hospital",
                        value = session.multiAppSync.reservedBedLabel ?: session.multiAppSync.hospitalStatus,
                        modifier = Modifier.weight(1f)
                    )
                    EcosystemStatusChip(
                        label = if (session.invoice.includeCriticalDoctor || session.multiAppSync.escalatedMidTrip) "Doctor" else if (session.invoice.includeNurse) "Nurse" else "Driver",
                        value = when {
                            session.invoice.includeCriticalDoctor || session.multiAppSync.escalatedMidTrip ->
                                session.multiAppSync.doctorName ?: session.multiAppSync.doctorStatus
                            session.invoice.includeNurse ->
                                session.multiAppSync.nurseName ?: session.multiAppSync.nurseStatus
                            else -> session.multiAppSync.driverStatus
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Life-Critical Mid-Trip Doctor Escalation (if user didn't book Doctor initially)
                if (!session.invoice.includeCriticalDoctor && !session.multiAppSync.escalatedMidTrip) {
                    Surface(
                        color = FieldGrey,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PureBlack),
                        modifier = Modifier.fillMaxWidth().clickable { onEscalateDoctor() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.MedicalServices, contentDescription = null, tint = PureBlack, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Patient Uncontrollable? Escalate Doctor Now",
                                    color = PureBlack,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text("SOS", color = PureBlack, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onCallDriver,
                        border = BorderStroke(1.dp, PureBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = PureBlack, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Call Crew", color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    if (isPickupLeg) {
                        Button(
                            onClick = onStartHospitalLeg,
                            colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.35f).height(46.dp)
                        ) {
                            Text("Start Hospital Ride", color = PureWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    } else {
                        Button(
                            onClick = onCompleteHandover,
                            colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.35f).height(46.dp)
                        ) {
                            Text("Reached Hospital", color = PureWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            TripPhase.ARRIVED_AT_HOSPITAL -> {
                Text("BILL GENERATED • ₹0 PAID NOW", color = MidGrey, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text("Arrived at ${session.invoice.hospitalName}", color = PureBlack, fontSize = 18.sp, fontWeight = FontWeight.Black)

                Surface(color = SoftGreyBg, shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BillLine("Invoice #${session.invoice.invoiceId}", "Due in ${session.invoice.dueWindowHours}h")
                        BillLine("${session.invoice.ambulanceTitle} Base", "₹${session.invoice.originalBaseFare}")
                        if (session.invoice.ambulanceDiscount > 0) {
                            BillLine("Plan Discount", "-₹${session.invoice.ambulanceDiscount}")
                        }
                        if (session.invoice.includeNurse) {
                            BillLine("On-Board Nurse", if (session.invoice.nurseCharge == 0) "FREE" else "₹${session.invoice.nurseCharge}")
                        }
                        if (session.invoice.includePriorityBed) {
                            BillLine("Priority Bed", if (session.invoice.priorityBedCharge == 0) "FREE" else "₹${session.invoice.priorityBedCharge}")
                        }
                        if (session.invoice.includeCriticalDoctor) {
                            BillLine("Doctor On-Board (Fee)", "₹${session.invoice.doctorCharge}")
                        }
                        HorizontalDivider(color = HairlineGrey, modifier = Modifier.padding(vertical = 3.dp))
                        BillLine("Total Post-Pay Bill", "₹${session.invoice.totalAmount}", bold = true)
                    }
                }

                Text(
                    text = "Settle within ${session.invoice.dueWindowHours}h to avoid ₹350/15-min overdue surcharge & formal legal recovery (10x–50x).",
                    color = DarkGrey,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDownloadPdfBill,
                        border = BorderStroke(1.2.dp, PureBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.2f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = PureBlack, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Download PDF", color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Button(
                        onClick = onCloseSession,
                        colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Done", color = PureWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            else -> Unit
        }
    }
}

@Composable
private fun BillLine(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = if (bold) PureBlack else DarkGrey, fontSize = if (bold) 13.sp else 11.5.sp, fontWeight = if (bold) FontWeight.Black else FontWeight.Normal)
        Text(value, color = PureBlack, fontSize = if (bold) 13.5.sp else 11.5.sp, fontWeight = FontWeight.Bold)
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = DarkGrey, fontSize = 11.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(priceLabel, color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(6.dp))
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

private fun shareSosTrip(context: Context, session: ActiveRideSession) {
    val msg = "SOS RapidMed Alert: Ambulance ${session.invoice.vehiclePlate} (${session.invoice.ambulanceTitle}) " +
        "is dispatched from ${session.invoice.pickup} to ${session.invoice.hospitalName}. " +
        "Hospital pin: https://maps.google.com/?q=${session.hospitalCoord.lat},${session.hospitalCoord.lon}"
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, msg)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share Live SOS Details"))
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

@Composable
private fun EcosystemStatusChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SoftGreyBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, HairlineGrey),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(label.uppercase(), color = MidGrey, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(value, color = PureBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
