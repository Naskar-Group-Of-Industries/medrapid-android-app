package com.naskar.medrapid.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.naskar.medrapid.ui.theme.*

@Composable
fun MembershipScreen(
    isMember: Boolean,
    onToggleMember: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("NASKAR GROUP OF INDUSTRIES", color = GoldPremium, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            Text("Naskar MedPass Premium", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Black)
            Text(
                "Priority clinical care, free on-board nurses, and exclusive doctor-in-ambulance dispatch.",
                color = TextMuted,
                fontSize = 13.sp
            )
        }

        // Premium Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, GoldPremium.copy(alpha = 0.65f)),
                colors = CardDefaults.cardColors(containerColor = SurfaceGlass)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF281C06), SurfaceGlass)
                            )
                        )
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = GoldPremium)
                            Spacer(Modifier.width(6.dp))
                            Text("MEDPASS ELITE", color = GoldPremium, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isMember) EmeraldLive.copy(alpha = 0.2f) else BorderGlass
                        ) {
                            Text(
                                text = if (isMember) "ACTIVE" else "INACTIVE",
                                color = if (isMember) EmeraldLive else TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text("₹499 / month (Covers Family of 4)", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)

                    BenefitRow("Special On-Board Nurse: FREE ₹0 (Regular pays ₹699)")
                    BenefitRow("Priority Doctor-With-Ambulance for uncontrollable patients (₹999 vs ₹2,499)")
                    BenefitRow("50% Off Special Emergency Appointments (₹499 vs ₹999)")
                    BenefitRow("Zero Surge Pricing & Direct ER Bay Pre-Alert")

                    Button(
                        onClick = { onToggleMember(!isMember) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMember) BorderGlass else GoldPremium
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = if (isMember) TextPrimary else Color(0xFF1A1000)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isMember) "Switch Back to Regular Mode (Demo)" else "Activate MedPass Premium (Demo)",
                            color = if (isMember) TextPrimary else Color(0xFF1A1000),
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BenefitRow(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = GoldPremium,
            modifier = Modifier.size(18.dp).padding(top = 2.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(text, color = TextPrimary, fontSize = 13.sp, lineHeight = 18.sp)
    }
}
