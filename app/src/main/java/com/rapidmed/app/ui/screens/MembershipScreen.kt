package com.rapidmed.app.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.*
import com.rapidmed.app.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun MembershipScreen(
    activePlan: MembershipPlan,
    planUsage: PlanUsageTracker,
    onPurchasePlan: (MembershipPlan, BillingTenure, String, Int) -> Unit,
    onSwitchToFree: () -> Unit
) {
    var selectedTenure by remember { mutableStateOf(planUsage.activeTenure) }
    var checkoutPlan by remember { mutableStateOf<MembershipPlan?>(null) }

    val screenWidth = LocalConfiguration.current.screenWidthDp
    // Adaptive card height so every card stays a uniform, crisp size on front & back flip
    val uniformCardHeight = if (screenWidth < 370) 388.dp else 366.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftGreyBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("RAPIDMED PASS", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Affordable Protection Plans",
                    color = PureBlack,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Tap any plan card to flip & view full features + fair-use limits.",
                    color = DarkGrey,
                    fontSize = 12.5.sp
                )
            }
        }

        // Active Plan + Live Remaining Quota Strip
        item(key = "active_summary") {
            Surface(color = PureBlack, shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ACTIVE PLAN", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = activePlan.name,
                                color = PureWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Surface(color = Charcoal, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = if (activePlan.monthlyPrice == 0) {
                                    "FREE FOREVER"
                                } else {
                                    "${activePlan.baseFareDiscountPct}% OFF RIDES • ${planUsage.activeTenure.shortLabel}"
                                },
                                color = PureWhite,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (activePlan.monthlyPrice > 0) {
                        val ridesLeft = (activePlan.limits.maxDiscountedRidesPerCycle - planUsage.ridesUsed).coerceAtLeast(0)
                        val nursesLeft = (activePlan.limits.freeNurseQuota - planUsage.freeNursesUsed).coerceAtLeast(0)
                        val bedsLeft = (activePlan.limits.freeBedQuota - planUsage.freeBedsUsed).coerceAtLeast(0)

                        val nurseText = if (activePlan.limits.freeNurseQuota > 0) {
                            "$nursesLeft/${activePlan.limits.freeNurseQuota} Free"
                        } else {
                            "₹${activePlan.limits.nurseOverQuotaRate}"
                        }
                        val bedText = if (activePlan.limits.freeBedQuota > 0) {
                            "$bedsLeft/${activePlan.limits.freeBedQuota} Free"
                        } else {
                            "₹${activePlan.limits.bedMemberRate}"
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuotaPill("Rides", "$ridesLeft/${activePlan.limits.maxDiscountedRidesPerCycle}", Modifier.weight(1f))
                            QuotaPill("Nurse", nurseText, Modifier.weight(1f))
                            QuotaPill("Fast Bed", bedText, Modifier.weight(1f))
                            QuotaPill("Doc Fee", "₹${activePlan.limits.doctorMemberRate}", Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Adaptive Tenure Selector (Monthly | 3M -12% | 6M -20% | 1Y -30%)
        item(key = "tenure_selector") {
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineGrey),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BillingTenure.entries.forEach { tenure ->
                        val selected = tenure == selectedTenure
                        Surface(
                            color = if (selected) PureBlack else PureWhite,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTenure = tenure }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = tenure.shortLabel,
                                    color = if (selected) PureWhite else PureBlack,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (tenure.savingsPct > 0) "Save ${tenure.savingsPct}%" else "Base",
                                    color = if (selected) PureWhite.copy(alpha = 0.78f) else DarkGrey,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // All 7 Fixed-Height 3D Flip Membership Cards
        items(RapidMedRepository.allPlans, key = { it.id }) { plan ->
            FlippableMembershipCard(
                plan = plan,
                tenure = selectedTenure,
                isCurrentPlan = plan.id == activePlan.id,
                cardHeight = uniformCardHeight,
                onBuyNowClick = {
                    if (plan.monthlyPrice == 0) {
                        onSwitchToFree()
                    } else {
                        checkoutPlan = plan
                    }
                }
            )
        }
    }

    // Buy Now Checkout Modal
    checkoutPlan?.let { plan ->
        MembershipCheckoutDialog(
            plan = plan,
            tenure = selectedTenure,
            onDismiss = { checkoutPlan = null },
            onConfirmPurchase = { method, totalPaid ->
                onPurchasePlan(plan, selectedTenure, method, totalPaid)
                checkoutPlan = null
            }
        )
    }
}

@Composable
private fun QuotaPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = Charcoal, shape = RoundedCornerShape(10.dp), modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1)
            Text(label, color = MidGrey, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun FlippableMembershipCard(
    plan: MembershipPlan,
    tenure: BillingTenure,
    isCurrentPlan: Boolean,
    cardHeight: androidx.compose.ui.unit.Dp,
    onBuyNowClick: () -> Unit
) {
    var isFlipped by remember(plan.id) { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cardFlip"
    )
    val density = LocalDensity.current.density

    val isBlackTier = plan.id == "black_1299"
    val isFreeTier = plan.monthlyPrice == 0
    val cardBg = if (isBlackTier) PureBlack else PureWhite
    val titleColor = if (isBlackTier) PureWhite else PureBlack
    val mutedColor = if (isBlackTier) PureWhite.copy(alpha = 0.74f) else DarkGrey
    val dividerColor = if (isBlackTier) PureWhite.copy(alpha = 0.16f) else HairlineGrey

    val totalTenurePrice = plan.priceForTenure(tenure)
    val effectiveMonthly = plan.effectiveMonthlyPrice(tenure)

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = if (isCurrentPlan) 2.dp else 1.dp,
            color = if (isCurrentPlan) PureBlack else HairlineGrey
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clickable { isFlipped = !isFlipped }
    ) {
        if (rotation <= 90f) {
            // ================= FRONT FACE =================
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (plan.badge != null) {
                                    Surface(
                                        color = if (isBlackTier) PureWhite else if (isFreeTier) PureBlack else FieldGrey,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = plan.badge,
                                            color = if (isFreeTier) PureWhite else PureBlack,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (plan.baseFareDiscountPct > 0) {
                                    Surface(
                                        color = if (isBlackTier) Charcoal else SoftGreyBg,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "${plan.baseFareDiscountPct}% OFF RIDES",
                                            color = titleColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(plan.name, color = titleColor, fontSize = 19.sp, fontWeight = FontWeight.Black, maxLines = 1)
                            Text(plan.coverageLabel, color = mutedColor, fontSize = 11.5.sp, maxLines = 1)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isFreeTier) "₹0" else "₹$totalTenurePrice",
                                color = titleColor,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = when {
                                    isFreeTier -> "forever"
                                    tenure == BillingTenure.MONTHLY -> "/ month"
                                    else -> "/ ${tenure.fullLabel.lowercase()} (₹$effectiveMonthly/mo)"
                                },
                                color = mutedColor,
                                fontSize = 10.sp
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        plan.frontHighlights.forEach { perk ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = titleColor,
                                    modifier = Modifier.size(15.dp).padding(top = 2.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = perk,
                                    color = mutedColor,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Bottom Hint + Buy Now Button
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Flip, contentDescription = null, tint = mutedColor, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Tap card to flip for all features & limits",
                            color = mutedColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = onBuyNowClick,
                        enabled = !isCurrentPlan,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBlackTier) PureWhite else PureBlack,
                            disabledContainerColor = if (isBlackTier) Charcoal else FieldGrey
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(
                            text = when {
                                isCurrentPlan -> "Current Plan"
                                isFreeTier -> "Switch to Rapid Free"
                                else -> "Buy Now • ₹$totalTenurePrice"
                            },
                            color = when {
                                isCurrentPlan && isBlackTier -> PureWhite
                                isCurrentPlan -> DarkGrey
                                isBlackTier -> PureBlack
                                else -> PureWhite
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            // ================= BACK FACE (Counter-rotated 180° for crisp readability) =================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${plan.name.uppercase()} • DETAILS & LIMITS",
                            color = mutedColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Full Features & Fair-Use Caps",
                            color = titleColor,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Surface(
                        color = if (isBlackTier) Charcoal else FieldGrey,
                        shape = CircleShape,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Flip, contentDescription = "Flip Back", tint = titleColor, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Scrollable inner pane keeps outer card height 100% unchanged!
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (isBlackTier) Charcoal else SoftGreyBg,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text("FAIR-USE LIMITS (PER CYCLE)", color = mutedColor, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                            plan.limits.limitSummaryLines.forEach { limitLine ->
                                Text("• $limitLine", color = titleColor, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 15.sp)
                            }
                        }
                    }

                    Text("MORE FEATURES INCLUDED", color = mutedColor, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                    plan.backExtendedFeatures.forEach { extra ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = titleColor, modifier = Modifier.size(14.dp).padding(top = 2.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(extra, color = mutedColor, fontSize = 11.5.sp, lineHeight = 15.5.sp)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { isFlipped = false },
                        border = BorderStroke(1.dp, if (isBlackTier) PureWhite.copy(alpha = 0.5f) else PureBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.85f).height(44.dp)
                    ) {
                        Text("Flip Back", color = titleColor, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = onBuyNowClick,
                        enabled = !isCurrentPlan,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBlackTier) PureWhite else PureBlack,
                            disabledContainerColor = if (isBlackTier) Charcoal else FieldGrey
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.3f).height(44.dp)
                    ) {
                        Text(
                            text = if (isCurrentPlan) "Active" else if (isFreeTier) "Select Free" else "Buy Now • ₹$totalTenurePrice",
                            color = when {
                                isCurrentPlan && isBlackTier -> PureWhite
                                isCurrentPlan -> DarkGrey
                                isBlackTier -> PureBlack
                                else -> PureWhite
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MembershipCheckoutDialog(
    plan: MembershipPlan,
    tenure: BillingTenure,
    onDismiss: () -> Unit,
    onConfirmPurchase: (String, Int) -> Unit
) {
    var selectedPayment by remember { mutableStateOf("UPI Instant") }
    val subtotal = plan.priceForTenure(tenure)
    val gst = (subtotal * 0.18).roundToInt()
    val grandTotal = subtotal + gst

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text("CHECKOUT", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("${plan.name} (${tenure.fullLabel})", color = PureBlack, fontWeight = FontWeight.Black, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(color = SoftGreyBg, shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CheckoutRow("Plan Subtotal", "₹$subtotal")
                        CheckoutRow("GST (18%)", "₹$gst")
                        HorizontalDivider(color = HairlineGrey)
                        CheckoutRow("Total Payable Now", "₹$grandTotal", bold = true)
                    }
                }

                Text("SELECT PAYMENT METHOD", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("UPI Instant", "Card", "NetBank").forEach { method ->
                        val active = method == selectedPayment
                        Surface(
                            color = if (active) PureBlack else SoftGreyBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).clickable { selectedPayment = method }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(
                                    text = method,
                                    color = if (active) PureWhite else PureBlack,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Activates instantly with fresh cycle quotas and generates a downloadable PDF receipt in Account.",
                    color = DarkGrey,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmPurchase(selectedPayment, grandTotal) },
                colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Pay ₹$grandTotal & Buy Now", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PureBlack)
            }
        }
    )
}

@Composable
private fun CheckoutRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = if (bold) PureBlack else DarkGrey, fontSize = if (bold) 13.5.sp else 12.sp, fontWeight = if (bold) FontWeight.Black else FontWeight.Normal)
        Text(value, color = PureBlack, fontSize = if (bold) 14.sp else 12.5.sp, fontWeight = FontWeight.Bold)
    }
}
