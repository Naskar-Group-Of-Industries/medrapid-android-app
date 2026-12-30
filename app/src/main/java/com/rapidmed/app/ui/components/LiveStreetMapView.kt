package com.rapidmed.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.rapidmed.app.data.LatLngPoint
import com.rapidmed.app.data.SupportConfig
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.infowindow.InfoWindow
import java.io.File

@Composable
fun LiveStreetMapView(
    centerTarget: LatLngPoint,
    targetZoom: Double,
    cameraMoveTrigger: Int,
    zoomDeltaTrigger: Int,
    zoomDeltaValue: Double,
    pickupCoord: LatLngPoint,
    userExactGpsCoord: LatLngPoint?,
    hospitalCoord: LatLngPoint,
    hospitalLabel: String,
    nearbyAmbulances: List<LatLngPoint>,
    liveAmbulanceCoord: LatLngPoint?,
    routePoints: List<LatLngPoint>,
    isPickOnMapMode: Boolean,
    onMapCenterChanged: (LatLngPoint) -> Unit,
    onMapSingleTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pickupIcon = remember { createCirclePinDrawable(context) }
    val userGpsIcon = remember { createLiveUserDotDrawable(context) }
    val hospitalIcon = remember { createHospitalPinDrawable(context) }
    val ambIcon = remember { createAmbulancePinDrawable(context, isLive = false) }
    val liveAmbIcon = remember { createAmbulancePinDrawable(context, isLive = true) }

    var lastCameraTrigger by remember { mutableIntStateOf(-1) }
    var lastZoomDeltaTrigger by remember { mutableIntStateOf(0) }
    var lastOverlaySignature by remember { mutableIntStateOf(0) }

    val currentPickMode by rememberUpdatedState(isPickOnMapMode)
    val currentCenterCallback by rememberUpdatedState(onMapCenterChanged)
    val currentTapCallback by rememberUpdatedState(onMapSingleTap)

    val mapEventsOverlay = remember {
        MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                if (!currentPickMode) {
                    currentTapCallback()
                }
                return true
            }

            override fun longPressHelper(p: GeoPoint?): Boolean = false
        })
    }

    val mapView = remember {
        val osmdroidBase = File(context.cacheDir, "osmdroid")
        val osmdroidTiles = File(osmdroidBase, "tiles")
        osmdroidTiles.mkdirs()

        Configuration.getInstance().apply {
            userAgentValue = "RapidMedApp/6.0 (Android; ${SupportConfig.SUPPORT_EMAIL})"
            osmdroidBasePath = osmdroidBase
            osmdroidTileCache = osmdroidTiles
        }

        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)

            val satMatrix = ColorMatrix().apply { setSaturation(0f) }
            val contrast = 1.06f
            val brightness = 16f
            val toneMatrix = ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, brightness,
                    0f, contrast, 0f, 0f, brightness,
                    0f, 0f, contrast, 0f, brightness,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            satMatrix.postConcat(toneMatrix)
            overlayManager.tilesOverlay.setColorFilter(ColorMatrixColorFilter(satMatrix))
            overlayManager.tilesOverlay.loadingBackgroundColor = android.graphics.Color.parseColor("#EFEFEF")
            overlayManager.tilesOverlay.loadingLineColor = android.graphics.Color.parseColor("#E0E0E0")

            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 10.5
            maxZoomLevel = 19.5
            controller.setZoom(targetZoom)
            controller.setCenter(GeoPoint(centerTarget.lat, centerTarget.lon))

            // Keep tap listener permanently attached at index 0
            overlays.add(mapEventsOverlay)

            addMapListener(object : MapListener {
                override fun onScroll(event: ScrollEvent?): Boolean {
                    if (currentPickMode) {
                        val c = mapCenter
                        currentCenterCallback(LatLngPoint(c.latitude, c.longitude))
                    }
                    return false
                }

                override fun onZoom(event: ZoomEvent?): Boolean = false
            })
            onResume()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    // Compute signature of map objects so we only redraw when markers/routes actually change
    val overlaySignature = remember(
        pickupCoord,
        userExactGpsCoord,
        hospitalCoord,
        nearbyAmbulances,
        liveAmbulanceCoord,
        routePoints,
        isPickOnMapMode
    ) {
        var h = pickupCoord.hashCode()
        h = 31 * h + (userExactGpsCoord?.hashCode() ?: 0)
        h = 31 * h + hospitalCoord.hashCode()
        h = 31 * h + nearbyAmbulances.hashCode()
        h = 31 * h + (liveAmbulanceCoord?.hashCode() ?: 0)
        h = 31 * h + routePoints.hashCode()
        h = 31 * h + isPickOnMapMode.hashCode()
        h
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            if (lastCameraTrigger != cameraMoveTrigger) {
                lastCameraTrigger = cameraMoveTrigger
                view.controller.animateTo(GeoPoint(centerTarget.lat, centerTarget.lon), targetZoom, 420L)
            }

            if (lastZoomDeltaTrigger != zoomDeltaTrigger) {
                lastZoomDeltaTrigger = zoomDeltaTrigger
                val nextZoom = (view.zoomLevelDouble + zoomDeltaValue).coerceIn(10.5, 19.5)
                view.controller.setZoom(nextZoom)
            }

            if (lastOverlaySignature != overlaySignature) {
                lastOverlaySignature = overlaySignature
                InfoWindow.closeAllInfoWindowsOn(view)
                view.overlays.removeAll { it !== mapEventsOverlay }

                // 1. Road Route Polyline
                if (routePoints.size >= 2) {
                    val geoPts = routePoints.map { GeoPoint(it.lat, it.lon) }

                    val haloLine = Polyline().apply {
                        setPoints(geoPts)
                        setInfoWindow(null)
                        setOnClickListener { _, _, _ ->
                            if (!currentPickMode) currentTapCallback()
                            true
                        }
                        outlinePaint.color = android.graphics.Color.argb(46, 0, 0, 0)
                        outlinePaint.strokeWidth = 18f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                    }
                    view.overlays.add(haloLine)

                    val mainLine = Polyline().apply {
                        setPoints(geoPts)
                        setInfoWindow(null)
                        setOnClickListener { _, _, _ ->
                            if (!currentPickMode) currentTapCallback()
                            true
                        }
                        outlinePaint.color = android.graphics.Color.parseColor("#0A0A0A")
                        outlinePaint.strokeWidth = 10f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                    }
                    view.overlays.add(mainLine)
                }

                // 2. Live User GPS Dot
                if (userExactGpsCoord != null) {
                    val userDot = Marker(view).apply {
                        position = GeoPoint(userExactGpsCoord.lat, userExactGpsCoord.lon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = userGpsIcon
                        title = "Your Exact Location"
                        setInfoWindow(null)
                        setOnMarkerClickListener { _, _ -> true }
                    }
                    view.overlays.add(userDot)
                }

                // 3. Pickup Pin
                if (!isPickOnMapMode) {
                    val pickupMarker = Marker(view).apply {
                        position = GeoPoint(pickupCoord.lat, pickupCoord.lon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = pickupIcon
                        title = "Pickup Point"
                        setInfoWindow(null)
                        setOnMarkerClickListener { _, _ -> true }
                    }
                    view.overlays.add(pickupMarker)
                }

                // 4. Hospital Marker
                val hospitalMarker = Marker(view).apply {
                    position = GeoPoint(hospitalCoord.lat, hospitalCoord.lon)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = hospitalIcon
                    title = hospitalLabel
                    setInfoWindow(null)
                        setOnMarkerClickListener { _, _ -> true }
                }
                view.overlays.add(hospitalMarker)

                // 5. Idle Ambulances OR Live Moving Ambulance
                if (liveAmbulanceCoord != null) {
                    val liveMarker = Marker(view).apply {
                        position = GeoPoint(liveAmbulanceCoord.lat, liveAmbulanceCoord.lon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = liveAmbIcon
                        title = "Assigned RapidMed Unit"
                        setInfoWindow(null)
                        setOnMarkerClickListener { _, _ -> true }
                    }
                    view.overlays.add(liveMarker)
                } else {
                    nearbyAmbulances.forEach { pt ->
                        val m = Marker(view).apply {
                            position = GeoPoint(pt.lat, pt.lon)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = ambIcon
                            setInfoWindow(null)
                        setOnMarkerClickListener { _, _ -> true }
                        }
                        view.overlays.add(m)
                    }
                }

                view.invalidate()
            }
        }
    )
}

private fun createLiveUserDotDrawable(context: Context): BitmapDrawable {
    val size = 76
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f

    val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(42, 10, 10, 10)
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 34f, halo)

    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(95, 10, 10, 10)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    c.drawCircle(cx, cy, 33f, ring)

    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 14f, white)

    val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#0A0A0A")
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 9f, core)

    return BitmapDrawable(context.resources, bmp)
}

private fun createCirclePinDrawable(context: Context): BitmapDrawable {
    val size = 56
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(38, 10, 10, 10)
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 25f, haloPaint)

    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 15f, whitePaint)

    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#0A0A0A")
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 9f, corePaint)

    return BitmapDrawable(context.resources, bmp)
}

private fun createHospitalPinDrawable(context: Context): BitmapDrawable {
    val size = 64
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 26f, borderPaint)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#0A0A0A")
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 22f, bgPaint)

    val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    c.drawRect(cx - 4f, cy - 11f, cx + 4f, cy + 11f, crossPaint)
    c.drawRect(cx - 11f, cy - 4f, cx + 11f, cy + 4f, crossPaint)

    return BitmapDrawable(context.resources, bmp)
}

private fun createAmbulancePinDrawable(context: Context, isLive: Boolean): BitmapDrawable {
    val size = if (isLive) 72 else 52
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f

    if (isLive) {
        val outerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(55, 10, 10, 10)
            style = Paint.Style.FILL
        }
        c.drawCircle(cx, cy, 34f, outerRing)
    }

    val whiteRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, if (isLive) 24f else 18f, whiteRing)

    val blackBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#0A0A0A")
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, if (isLive) 20f else 14f, blackBody)

    val innerCross = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val arm = if (isLive) 8f else 5.5f
    val thick = if (isLive) 3f else 2f
    c.drawRect(cx - thick, cy - arm, cx + thick, cy + arm, innerCross)
    c.drawRect(cx - arm, cy - thick, cx + arm, cy + thick, innerCross)

    return BitmapDrawable(context.resources, bmp)
}
