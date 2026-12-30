package com.rapidmed.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.rapidmed.app.R
import kotlin.math.roundToInt

object LiveActivityNotificationHelper {
    private const val CHANNEL_ID = "rapidmed_live_dispatch"
    private const val NOTIFICATION_ID = 4109

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "RapidMed Live Ambulance Tracker",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Real-time ambulance ETA and hospital route progress"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    fun updateLiveTripNotification(
        context: Context,
        session: ActiveRideSession,
        metrics: LiveTripMetrics
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        try {
            ensureChannel(context)
            val title = when (session.phase) {
                TripPhase.SEARCHING -> "RapidMed • Matching Ambulance..."
                TripPhase.ARRIVING_TO_PICKUP -> "${session.invoice.vehiclePlate} • Arriving in ${metrics.remainingMins} min"
                TripPhase.EN_ROUTE_TO_HOSPITAL -> "Heading to ${session.invoice.hospitalName} • ${metrics.remainingMins} min"
                TripPhase.ARRIVED_AT_HOSPITAL -> "Arrived at ${session.invoice.hospitalName}"
                TripPhase.IDLE -> return
            }
            val subText = when (session.phase) {
                TripPhase.ARRIVING_TO_PICKUP -> "Start PIN: ${session.boardingPin} • ${metrics.currentInstruction}"
                TripPhase.EN_ROUTE_TO_HOSPITAL -> "Hospital Alerted • ${metrics.currentInstruction}"
                TripPhase.ARRIVED_AT_HOSPITAL -> "24h Post-Pay Bill ₹${session.invoice.totalAmount} ready in Account"
                else -> "Code 3 Emergency Dispatch Active"
            }

            val progressPct = (metrics.progress * 100f).roundToInt().coerceIn(5, 100)
            val ongoing = session.phase != TripPhase.ARRIVED_AT_HOSPITAL

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_rapidmed)
                .setContentTitle(title)
                .setContentText(subText)
                .setOnlyAlertOnce(true)
                .setOngoing(ongoing)
                .setPriority(NotificationCompat.PRIORITY_LOW)

            if (ongoing) {
                builder.setProgress(100, progressPct, session.phase == TripPhase.SEARCHING)
            } else {
                builder.setProgress(0, 0, false)
            }

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        } catch (_: Exception) {
            // Safe no-op if notification disabled by OS
        }
    }

    fun cancel(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
        }
    }
}
