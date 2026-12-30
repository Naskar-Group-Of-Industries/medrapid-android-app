package com.rapidmed.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.rapidmed.app.data.LatLngPoint
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@Composable
fun LiveStreetMapView(
    centerTarget: LatLngPoint,
    cameraMoveTrigger: Int,
    pickupCoord: LatLngPoint,
    hospitalCoord: LatLngPoint,
    hospitalLabel: String,
    nearbyAmbulances: List<LatLngPoint>,
    liveAmbulanceCoord: LatLngPoint?,
    routePoints: List<LatLngPoint>,
    isPickOnMapMode: Boolean,
    onMapCenterChanged: (LatLngPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pickupIcon = remember { createCirclePinDrawable(context, isBlackCore = true, label = null) }
    val hospitalIcon = remember { createHospitalPinDrawable(context) }
    val ambIcon = remember { createAmbulancePinDrawable(context, isLive = false) }
    val liveAmbIcon = remember { createAmbulancePinDrawable(context, isLive = true) }

    var lastTrigger by remember { mutableIntStateOf(-1) }
    val currentPickMode by rememberUpdatedState(isPickOnMapMode)
    val currentCenterCallback by rememberUpdatedState(onMapCenterChanged)

    val mapView = remember {
        Configuration.getInstance().userAgentValue = context.packageName
        MapView(context).apply {
            val cartoPositron = XYTileSource(
                "CartoPositron",
                1,
                19,
                256,
                ".png",
                arrayOf(
                    "https://a.basemaps.cartocdn.com/light_all/",
                    "https://b.basemaps.cartocdn.com/light_all/",
                    "https://c.basemaps.cartocdn.com/light_all/"
                )
            )
            setTileSource(cartoPositron)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 11.0
            maxZoomLevel = 19.0
            controller.setZoom(15.2)
            controller.setCenter(GeoPoint(centerTarget.lat, centerTarget.lon))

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

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            if (lastTrigger != cameraMoveTrigger) {
                lastTrigger = cameraMoveTrigger
                view.controller.animateTo(GeoPoint(centerTarget.lat, centerTarget.lon))
            }

            view.overlays.clear()

            // 1. Real Road Route Polyline (Uber-style crisp black road line with subtle halo)
            if (routePoints.size >= 2) {
                val geoPts = routePoints.map { GeoPoint(it.lat, it.lon) }

                val haloLine = Polyline(view).apply {
                    setPoints(geoPts)
                    outlinePaint.color = android.graphics.Color.argb(48, 0, 0, 0)
                    outlinePaint.strokeWidth = 18f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                }
                view.overlays.add(haloLine)

                val mainLine = Polyline(view).apply {
                    setPoints(geoPts)
                    outlinePaint.color = android.graphics.Color.parseColor("#0A0A0A")
                    outlinePaint.strokeWidth = 10f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                }
                view.overlays.add(mainLine)
            }

            // 2. Pickup Pin (hidden when center drag pin is active)
            if (!isPickOnMapMode) {
                val pickupMarker = Marker(view).apply {
                    position = GeoPoint(pickupCoord.lat, pickupCoord.lon)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = pickupIcon
                    title = "Pickup Point"
                    setInfoWindow(null)
                }
                view.overlays.add(pickupMarker)
            }

            // 3. Hospital Marker
            val hospitalMarker = Marker(view).apply {
                position = GeoPoint(hospitalCoord.lat, hospitalCoord.lon)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = hospitalIcon
                title = hospitalLabel
                setInfoWindow(null)
            }
            view.overlays.add(hospitalMarker)

            // 4. Nearby Idle Ambulances OR Live Moving Ambulance
            if (liveAmbulanceCoord != null) {
                val liveMarker = Marker(view).apply {
                    position = GeoPoint(liveAmbulanceCoord.lat, liveAmbulanceCoord.lon)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = liveAmbIcon
                    title = "Assigned RapidMed Unit"
                    setInfoWindow(null)
                }
                view.overlays.add(liveMarker)
            } else {
                nearbyAmbulances.forEach { pt ->
                    val m = Marker(view).apply {
                        position = GeoPoint(pt.lat, pt.lon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = ambIcon
                        setInfoWindow(null)
                    }
                    view.overlays.add(m)
                }
            }

            view.invalidate()
        }
    )
}

private fun createCirclePinDrawable(context: Context, isBlackCore: Boolean, label: String?): BitmapDrawable {
    val size = 56
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(38, 10, 10, 10)
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 26f, haloPaint)

    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 16f, whitePaint)

    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isBlackCore) android.graphics.Color.parseColor("#0A0A0A") else android.graphics.Color.DKGRAY
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 10f, corePaint)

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
