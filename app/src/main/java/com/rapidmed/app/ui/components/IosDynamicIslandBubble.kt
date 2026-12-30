package com.rapidmed.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.*
import com.rapidmed.app.ui.theme.*
import java.util.Locale

private val IslandBorder = Color(0xFF2B2B2B)
private val IslandSurface = Color(0xFF141414)
private val IslandLiveGreen = Color(0xFF34D399)

@Composable
fun IosDynamicIslandBubble(
    rideSession: ActiveRideSession?,
    metrics: LiveTripMetrics,
    bannerNotice: IslandBannerNotice?,
    isVoiceEnabled: Boolean,
    isVoiceSpeaking: Boolean,
    isOnMapTab: Boolean,
    onToggleVoice: () -> Unit,
    onReplayVoice: () -> Unit,
    onCallCrew: () -> Unit,
    onOpenMapTab: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember(rideSession?.invoice?.bookingId) { mutableStateOf(false) }

    // Nothing active and no transient alert -> hide cleanly
    if (rideSession == null && bannerNotice == null) return

    // Subtle pulsing dot & live waveform animations
    val infinite = rememberInfiniteTransition(label = "islandPulse")
    val dotAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "liveDot"
    )
    val wave1 by infinite.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(320, easing = LinearEasing), RepeatMode.Reverse),
        label = "w1"
    )
    val wave2 by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(260, easing = LinearEasing), RepeatMode.Reverse),
        label = "w2"
    )
    val wave3 by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "w3"
    )

    val springSpec = spring<androidx.compose.ui.unit.IntSize>(
        dampingRatio = 0.78f,
        stiffness = 380f
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        if (rideSession != null) {
            // ================= ACTIVE RIDE LIVE ACTIVITY ISLAND =================
            val cornerRadius = if (isExpanded) 28.dp else 999.dp
            Surface(
                color = PureBlack,
                shape = RoundedCornerShape(cornerRadius),
                border = BorderStroke(1.dp, IslandBorder),
                modifier = Modifier
                    .fillMaxWidth(if (isExpanded) 1f else 0.94f)
                    .shadow(16.dp, RoundedCornerShape(cornerRadius))
                    .animateContentSize(animationSpec = springSpec)
                    .clickable { isExpanded = !isExpanded }
            ) {
                if (!isExpanded) {
                    // --- COMPACT iOS DYNAMIC ISLAND PILL ---
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left: Live Status Dot + Ambulance / Turn Icon + Phase
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(IslandLiveGreen.copy(alpha = dotAlpha), CircleShape)
                            )
                            Spacer(Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (rideSession.phase) {
                                        TripPhase.SEARCHING -> "Dispatching ${rideSession.invoice.ambulanceTitle}..."
                                        TripPhase.ARRIVING_TO_PICKUP -> "${rideSession.invoice.vehiclePlate} • ${formatMetersShort(metrics.remainingMeters)}"
                                        TripPhase.EN_ROUTE_TO_HOSPITAL -> "To ${rideSession.invoice.hospitalName}"
                                        TripPhase.ARRIVED_AT_HOSPITAL -> "Arrived • Bill Ready"
                                        else -> "RapidMed Live"
                                    },
                                    color = PureWhite,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (rideSession.phase) {
                                        TripPhase.SEARCHING -> "Code 3 • Tap to expand tracker"
                                        TripPhase.ARRIVING_TO_PICKUP -> "PIN ${rideSession.boardingPin} • ${metrics.speedKmh} km/h • ${metrics.trafficLevel}"
                                        TripPhase.EN_ROUTE_TO_HOSPITAL -> "${metrics.speedKmh} km/h • ${metrics.trafficLevel} • ${metrics.currentInstruction}"
                                        TripPhase.ARRIVED_AT_HOSPITAL -> "Tap to view summary • ₹${rideSession.invoice.totalAmount}"
                                        else -> ""
                                    },
                                    color = PureWhite.copy(alpha = 0.68f),
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        // Right: Live Radio Waveforms + ETA Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isVoiceSpeaking) {
                                RadioWaveIndicator(wave1, wave2, wave3)
                            } else {
                                Icon(
                                    imageVector = if (isVoiceEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = "Radio",
                                    tint = if (isVoiceEnabled) PureWhite.copy(alpha = 0.85f) else MidGrey,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Surface(
                                color = PureWhite,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = when (rideSession.phase) {
                                        TripPhase.SEARCHING -> "LIVE"
                                        TripPhase.ARRIVED_AT_HOSPITAL -> "DONE"
                                        else -> "${metrics.remainingMins}m"
                                    },
                                    color = PureBlack,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                } else {
                    // --- EXPANDED iOS LIVE ACTIVITY TRACKER CARD ---
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Row 1: Organized Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(IslandSurface, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = turnDirectionIcon(metrics.turnDirection, rideSession.phase),
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .background(IslandLiveGreen.copy(alpha = dotAlpha), CircleShape)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = when (rideSession.phase) {
                                                TripPhase.SEARCHING -> "MATCHING CREW"
                                                TripPhase.ARRIVING_TO_PICKUP -> "ON THE WAY • ${formatMetersShort(metrics.remainingMeters)} • ${metrics.speedKmh} km/h"
                                                TripPhase.EN_ROUTE_TO_HOSPITAL -> "TO HOSPITAL • ${formatMetersShort(metrics.remainingMeters)} • ${metrics.trafficLevel}"
                                                TripPhase.ARRIVED_AT_HOSPITAL -> "ARRIVED AT HOSPITAL"
                                                else -> "RAPIDMED"
                                            },
                                            color = MidGrey,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = when (rideSession.phase) {
                                            TripPhase.SEARCHING -> "Connecting to nearest unit..."
                                            TripPhase.ARRIVED_AT_HOSPITAL -> rideSession.invoice.hospitalName
                                            else -> metrics.currentInstruction
                                        },
                                        color = PureWhite,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(Modifier.width(8.dp))

                            Surface(color = PureWhite, shape = RoundedCornerShape(12.dp)) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = if (rideSession.phase == TripPhase.ARRIVED_AT_HOSPITAL) "OK" else "${metrics.remainingMins}",
                                        color = PureBlack,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = if (rideSession.phase == TripPhase.ARRIVED_AT_HOSPITAL) "done" else "min",
                                        color = DarkGrey,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Row 2: Live Visual Ambulance Progress Tracker
                        LiveRouteTrackerBar(
                            phase = rideSession.phase,
                            progress = metrics.progress,
                            hospitalShort = rideSession.invoice.hospitalName.split(" ").take(2).joinToString(" ")
                        )

                        // Row 3: Organized Multi-App Metadata Strip (Driver • Hospital Bed • Clinical Crew)
                        Surface(color = IslandSurface, shape = RoundedCornerShape(14.dp)) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${rideSession.invoice.vehiclePlate} • ${rideSession.triageSeverity.label.uppercase()}",
                                            color = PureWhite,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val hospLine = rideSession.multiAppSync.reservedBedLabel?.let {
                                            "${rideSession.multiAppSync.hospitalStatus} • $it"
                                        } ?: rideSession.multiAppSync.hospitalStatus
                                        Text(hospLine, color = MidGrey, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                if (rideSession.phase == TripPhase.ARRIVING_TO_PICKUP) {
                                    Surface(color = Charcoal, shape = RoundedCornerShape(9.dp)) {
                                        Text(
                                            text = "PIN ${rideSession.boardingPin}",
                                            color = PureWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                } else {
                                    Surface(color = Charcoal, shape = RoundedCornerShape(9.dp)) {
                                        Text(
                                            text = "₹${rideSession.invoice.totalAmount} (24h)",
                                            color = PureWhite,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                }
                                val syncSummary = buildList {
                                    add("Driver: ${rideSession.multiAppSync.driverStatus}")
                                    if (rideSession.invoice.includeNurse) {
                                        add("Nurse: ${rideSession.multiAppSync.nurseStatus}")
                                    }
                                    if (rideSession.invoice.includeCriticalDoctor || rideSession.multiAppSync.escalatedMidTrip) {
                                        add("Doctor: ${rideSession.multiAppSync.doctorStatus}")
                                    }
                                }.joinToString(" • ")
                                Text(
                                    text = syncSummary,
                                    color = PureWhite.copy(alpha = 0.72f),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Row 4: Organized Quick Controls (Radio Mute, Replay GTA Voice, Call Crew, Map)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IslandActionChip(
                                icon = if (isVoiceEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                label = if (isVoiceSpeaking) "Radio Live" else if (isVoiceEnabled) "Radio On" else "Muted",
                                highlight = isVoiceSpeaking,
                                onClick = onToggleVoice,
                                modifier = Modifier.weight(1f)
                            )
                            IslandActionChip(
                                icon = Icons.Rounded.Replay,
                                label = "Replay",
                                highlight = false,
                                onClick = onReplayVoice,
                                modifier = Modifier.weight(0.85f)
                            )
                            IslandActionChip(
                                icon = Icons.Rounded.Phone,
                                label = "Call",
                                highlight = false,
                                onClick = onCallCrew,
                                modifier = Modifier.weight(0.8f)
                            )
                            if (!isOnMapTab) {
                                IslandActionChip(
                                    icon = Icons.Rounded.Map,
                                    label = "Map",
                                    highlight = true,
                                    onClick = {
                                        isExpanded = false
                                        onOpenMapTab()
                                    },
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                        }
                    }
                }
            }
        } else if (bannerNotice != null) {
            // ================= TRANSIENT iOS DYNAMIC ISLAND NOTIFICATION PILL =================
            Surface(
                color = PureBlack,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, IslandBorder),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .shadow(14.dp, RoundedCornerShape(999.dp))
                    .clickable { onDismissBanner() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(IslandSurface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = PureWhite, modifier = Modifier.size(14.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bannerNotice.title,
                                color = PureWhite,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = bannerNotice.subtitle,
                                color = PureWhite.copy(alpha = 0.7f),
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(color = PureWhite, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = bannerNotice.badge,
                            color = PureBlack,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveRouteTrackerBar(
    phase: TripPhase,
    progress: Float,
    hospitalShort: String
) {
    val clamped = when (phase) {
        TripPhase.SEARCHING -> 0.08f
        TripPhase.ARRIVING_TO_PICKUP -> (progress * 0.5f).coerceIn(0.12f, 0.5f)
        TripPhase.EN_ROUTE_TO_HOSPITAL -> (0.5f + progress * 0.5f).coerceIn(0.52f, 0.98f)
        TripPhase.ARRIVED_AT_HOSPITAL -> 1f
        else -> 0f
    }
    val smoothProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(420),
        label = "trackerProgress"
    )

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val totalW = maxWidth
            // Background track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(IslandBorder)
            )
            // Active white track
            Box(
                modifier = Modifier
                    .fillMaxWidth(smoothProgress)
                    .height(4.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(PureWhite)
            )
            // Moving ambulance capsule dot
            val dotOffset = (totalW - 22.dp) * smoothProgress
            Box(
                modifier = Modifier
                    .offset(x = dotOffset)
                    .size(22.dp)
                    .background(PureWhite, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DirectionsCar,
                    contentDescription = null,
                    tint = PureBlack,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Dispatch", color = if (smoothProgress >= 0.05f) PureWhite else MidGrey, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Text("Pickup", color = if (smoothProgress >= 0.5f) PureWhite else MidGrey, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Text(hospitalShort, color = if (smoothProgress >= 0.98f) PureWhite else MidGrey, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RadioWaveIndicator(w1: Float, w2: Float, w3: Float) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(16.dp)
    ) {
        Box(modifier = Modifier.width(2.5.dp).height((14 * w1).dp).background(IslandLiveGreen, RoundedCornerShape(99.dp)))
        Box(modifier = Modifier.width(2.5.dp).height((14 * w2).dp).background(IslandLiveGreen, RoundedCornerShape(99.dp)))
        Box(modifier = Modifier.width(2.5.dp).height((14 * w3).dp).background(IslandLiveGreen, RoundedCornerShape(99.dp)))
    }
}

@Composable
private fun IslandActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (highlight) PureWhite else IslandSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(36.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlight) PureBlack else PureWhite,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = if (highlight) PureBlack else PureWhite,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun turnDirectionIcon(direction: String, phase: TripPhase): androidx.compose.ui.graphics.vector.ImageVector {
    return when {
        phase == TripPhase.SEARCHING -> Icons.Rounded.TrackChanges
        phase == TripPhase.ARRIVED_AT_HOSPITAL -> Icons.Rounded.CheckCircle
        direction == "left" -> Icons.Rounded.TurnLeft
        direction == "right" -> Icons.Rounded.TurnRight
        direction == "arrive" -> Icons.Rounded.Flag
        else -> Icons.Rounded.Straight
    }
}

private fun formatMetersShort(meters: Int): String {
    return if (meters >= 1000) {
        String.format(Locale.US, "%.1f km", meters / 1000.0)
    } else {
        "${meters.coerceAtLeast(50)} m"
    }
}
