package com.rapidmed.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.MembershipPlan
import com.rapidmed.app.data.RapidMedRepository
import com.rapidmed.app.ui.theme.*

@Composable
fun MembershipScreen(
    activePlan: MembershipPlan,
    onSelectPlan: (MembershipPlan) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftGreyBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("RAPIDMED PASS", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Free & Membership Plans", color = PureBlack, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
                Text(
                    "Start free forever, or upgrade from ₹500/month to unlock free on-board nurses, priority hospital beds, and doctor dispatch.",
                    color = DarkGrey,
                    fontSize = 13.sp
                )
            }
        }

        // Active Plan Summary Banner
        item {
            Surface(color = PureBlack, shape = RoundedCornerShape(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("CURRENTLY ACTIVE", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(activePlan.name, color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    }
                    Surface(color = Charcoal, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = if (activePlan.monthlyPrice == 0) "₹0 / mo" else "₹${activePlan.monthlyPrice} / mo",
                            color = PureWhite,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // All 7 Plans: Rapid Free (₹0) + 6 Paid Plans (₹500 -> ₹9,999)
        items(RapidMedRepository.allPlans) { plan ->
            val isSelected = plan.id == activePlan.id
            val isBlackTier = plan.id == "black_9999"
            val isFreeTier = plan.monthlyPrice == 0

            val cardBg = if (isBlackTier) PureBlack else PureWhite
            val titleColor = if (isBlackTier) PureWhite else PureBlack
            val mutedColor = if (isBlackTier) PureWhite.copy(alpha = 0.74f) else DarkGrey

            Surface(
                color = cardBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) PureBlack else HairlineGrey
                )
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (plan.badge != null) {
                                Surface(
                                    color = if (isBlackTier) PureWhite else if (isFreeTier) PureBlack else FieldGrey,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = plan.badge,
                                        color = if (isFreeTier) PureWhite else PureBlack,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(plan.name, color = titleColor, fontSize = 19.sp, fontWeight = FontWeight.Black)
                            Text(plan.coverageLabel, color = mutedColor, fontSize = 12.sp)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isFreeTier) "₹0" else "₹${plan.monthlyPrice}",
                                color = titleColor,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(if (isFreeTier) "forever" else "/ month", color = mutedColor, fontSize = 11.sp)
                        }
                    }

                    HorizontalDivider(color = if (isBlackTier) PureWhite.copy(alpha = 0.16f) else HairlineGrey)

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        plan.perks.forEach { perk ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = titleColor,
                                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(perk, color = mutedColor, fontSize = 12.5.sp, lineHeight = 17.sp)
                            }
                        }
                    }

                    Button(
                        onClick = { onSelectPlan(plan) },
                        enabled = !isSelected,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBlackTier) PureWhite else PureBlack,
                            disabledContainerColor = if (isBlackTier) Charcoal else FieldGrey
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(
                            text = if (isSelected) "Current Plan" else if (isFreeTier) "Switch to Rapid Free" else "Activate ${plan.name}",
                            color = when {
                                isSelected && isBlackTier -> PureWhite
                                isSelected -> DarkGrey
                                isBlackTier -> PureBlack
                                else -> PureWhite
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }
}
