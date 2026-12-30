package com.rapidmed.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.ui.theme.*

@Composable
fun MonochromeMapCanvas(
    hospitalShortName: String,
    etaMins: Int,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mapMotion")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 16f,
        targetValue = 54f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )
    val unitShift by infiniteTransition.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambDrift"
    )

    Box(modifier = modifier.background(Color(0xFFEDEDED))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Minimalist monochrome park & water geometry
            drawRoundRect(
                color = Color(0xFFE3E3E3),
                topLeft = Offset(w * 0.04f, h * 0.14f),
                size = Size(w * 0.24f, h * 0.19f),
                cornerRadius = CornerRadius(24f, 24f)
            )
            drawRoundRect(
                color = Color(0xFFE1E1E1),
                topLeft = Offset(w * 0.68f, h * 0.42f),
                size = Size(w * 0.28f, h * 0.22f),
                cornerRadius = CornerRadius(28f, 28f)
            )

            // Secondary grid streets (crisp white)
            val minorColor = Color(0xFFF9F9F9)
            for (i in 1..6) {
                val y = h * (i / 7f)
                drawLine(minorColor, Offset(0f, y), Offset(w, y), strokeWidth = 5f)
            }
            for (i in 1..5) {
                val x = w * (i / 6f)
                drawLine(minorColor, Offset(x, 0f), Offset(x, h), strokeWidth = 5f)
            }

            // Arterial highways (pure white with faint border)
            val majorStroke = 18f
            drawLine(Color(0xFFDCDCDC), Offset(0f, h * 0.36f), Offset(w, h * 0.28f), strokeWidth = majorStroke + 3f)
            drawLine(PureWhite, Offset(0f, h * 0.36f), Offset(w, h * 0.28f), strokeWidth = majorStroke)

            drawLine(Color(0xFFDCDCDC), Offset(w * 0.32f, 0f), Offset(w * 0.46f, h), strokeWidth = majorStroke + 3f)
            drawLine(PureWhite, Offset(w * 0.32f, 0f), Offset(w * 0.46f, h), strokeWidth = majorStroke)

            drawLine(Color(0xFFDCDCDC), Offset(w * 0.72f, 0f), Offset(w * 0.60f, h), strokeWidth = 14f)
            drawLine(PureWhite, Offset(w * 0.72f, 0f), Offset(w * 0.60f, h), strokeWidth = 11f)

            // Route Path from Pickup -> Hospital (Uber-style crisp jet black line)
            val pickupPos = Offset(w * 0.38f, h * 0.44f)
            val hospitalPos = Offset(w * 0.70f, h * 0.25f)

            val routePath = Path().apply {
                moveTo(pickupPos.x, pickupPos.y)
                lineTo(w * 0.40f, h * 0.33f)
                lineTo(hospitalPos.x, hospitalPos.y)
            }
            drawPath(
                path = routePath,
                color = PureBlack,
                style = Stroke(width = 7f, cap = StrokeCap.Round)
            )

            // Nearby ambulance approach dotted line
            val ambPos = Offset(w * 0.24f + unitShift, h * 0.35f)
            drawLine(
                color = DarkGrey.copy(alpha = 0.7f),
                start = ambPos,
                end = pickupPos,
                strokeWidth = 4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )

            // Pickup Pulse Ring & Pin
            drawCircle(
                color = PureBlack.copy(alpha = pulseAlpha),
                radius = pulseRadius,
                center = pickupPos
            )
            drawCircle(color = PureWhite, radius = 15f, center = pickupPos)
            drawCircle(color = PureBlack, radius = 9f, center = pickupPos)

            // Nearby Ambulance Markers (Sleek Black Circles with White Core)
            val ambPoints = listOf(
                ambPos,
                Offset(w * 0.63f - unitShift * 0.7f, h * 0.46f),
                Offset(w * 0.48f, h * 0.22f + unitShift * 0.4f)
            )
            ambPoints.forEach { pt ->
                drawCircle(color = PureBlack.copy(alpha = 0.14f), radius = 19f, center = pt)
                drawCircle(color = PureBlack, radius = 11f, center = pt)
                drawCircle(color = PureWhite, radius = 4f, center = pt)
            }

            // Hospital Destination Anchor
            drawCircle(color = PureBlack, radius = 13f, center = hospitalPos)
            drawCircle(color = PureWhite, radius = 5f, center = hospitalPos)
        }

        // Floating ETA Pill near Pickup
        Surface(
            color = PureBlack,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 42.dp, top = 165.dp)
                .shadow(8.dp, RoundedCornerShape(999.dp))
        ) {
            Text(
                text = "$etaMins min • Pickup",
                color = PureWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        // Floating Hospital Marker Tag
        Surface(
            color = PureWhite,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 26.dp, top = 112.dp)
                .shadow(6.dp, RoundedCornerShape(12.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(PureBlack, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.LocalHospital,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = hospitalShortName,
                    color = PureBlack,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
