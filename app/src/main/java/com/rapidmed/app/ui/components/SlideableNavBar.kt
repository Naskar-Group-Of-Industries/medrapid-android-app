package com.rapidmed.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.ui.theme.*
import kotlin.math.roundToInt

private data class NavTabItem(
    val label: String,
    val icon: ImageVector
)

private val rapidMedTabs = listOf(
    NavTabItem("Map", Icons.Rounded.Map),
    NavTabItem("Hospitals", Icons.Rounded.LocalHospital),
    NavTabItem("Pass", Icons.Rounded.WorkspacePremium),
    NavTabItem("Account", Icons.Rounded.Person)
)

/**
 * 120Hz Slideable Minimalist Monochrome Navigation Bar.
 * Supports both instant tap AND smooth horizontal thumb-sliding across tabs
 * with a spring-driven sliding active capsule and tactile haptic ticks.
 */
@Composable
fun SlideableNavBar(
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var barWidthPx by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    var dragIndexFloat by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var lastHapticTab by remember { mutableIntStateOf(selectedIndex) }

    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelectTab)

    LaunchedEffect(selectedIndex) {
        if (!isDragging) {
            dragIndexFloat = selectedIndex.toFloat()
            lastHapticTab = selectedIndex
        }
    }

    Surface(
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineGrey),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .height(58.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(SoftGreyBg)
                .onSizeChanged { barWidthPx = it.width }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (barWidthPx > 0) {
                                isDragging = true
                                val tabW = barWidthPx.toFloat() / rapidMedTabs.size
                                val idx = ((offset.x / tabW) - 0.5f).coerceIn(0f, (rapidMedTabs.size - 1).toFloat())
                                dragIndexFloat = idx
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            if (barWidthPx > 0) {
                                val tabW = barWidthPx.toFloat() / rapidMedTabs.size
                                val idx = ((change.position.x / tabW) - 0.5f).coerceIn(0f, (rapidMedTabs.size - 1).toFloat())
                                dragIndexFloat = idx
                                val snapped = idx.roundToInt().coerceIn(0, rapidMedTabs.lastIndex)
                                if (snapped != lastHapticTab) {
                                    lastHapticTab = snapped
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnSelect(snapped)
                                }
                            }
                        },
                        onDragEnd = {
                            isDragging = false
                            val snapped = dragIndexFloat.roundToInt().coerceIn(0, rapidMedTabs.lastIndex)
                            dragIndexFloat = snapped.toFloat()
                            if (snapped != currentSelected) {
                                currentOnSelect(snapped)
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            dragIndexFloat = currentSelected.toFloat()
                        }
                    )
                }
        ) {
            val tabWidthDp = with(density) {
                if (barWidthPx > 0) (barWidthPx.toFloat() / rapidMedTabs.size).toDp() else 84.dp
            }

            val targetOffsetDp = tabWidthDp * (if (isDragging) dragIndexFloat else selectedIndex.toFloat())
            val animatedOffsetDp by animateDpAsState(
                targetValue = targetOffsetDp,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = if (isDragging) Spring.StiffnessHigh else Spring.StiffnessMedium
                ),
                label = "navPillSlide"
            )

            // Sliding Jet-Black Capsule Indicator
            Box(
                modifier = Modifier
                    .offset(x = animatedOffsetDp)
                    .width(tabWidthDp)
                    .fillMaxHeight()
                    .padding(4.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(PureBlack)
            )

            // Tab Icons & Labels
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rapidMedTabs.forEachIndexed { index, tab ->
                    val isActive = (if (isDragging) dragIndexFloat.roundToInt() else selectedIndex) == index
                    val contentColor by animateColorAsState(
                        targetValue = if (isActive) PureWhite else DarkGrey,
                        label = "navColor_$index"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (index != selectedIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(index)
                                }
                            }
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = contentColor,
                            fontSize = 10.5.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
