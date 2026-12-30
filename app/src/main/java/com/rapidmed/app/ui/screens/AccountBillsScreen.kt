package com.rapidmed.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.MembershipPlan
import com.rapidmed.app.data.PostPayInvoice
import com.rapidmed.app.data.VerifiedUser
import com.rapidmed.app.ui.theme.*

@Composable
fun AccountBillsScreen(
    user: VerifiedUser,
    activePlan: MembershipPlan,
    invoices: List<PostPayInvoice>,
    onPayInvoice: (String) -> Unit
) {
    val pendingTotal = invoices.filter { !it.isPaid }.sumOf { it.totalAmount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftGreyBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("ACCOUNT & POST-PAY BILLING", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(user.fullName, color = PureBlack, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
        }

        // Verified Identity Card
        item {
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HairlineGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(40.dp).background(PureBlack, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(user.phoneNumber, color = PureBlack, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("OTP Verified • ${user.termsAcceptedAt}", color = DarkGrey, fontSize = 12.sp)
                        }
                    }

                    HorizontalDivider(color = HairlineGrey)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Membership", color = DarkGrey, fontSize = 12.5.sp)
                        Text(activePlan.name, color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("UPI AutoPay Safety Backup", color = DarkGrey, fontSize = 12.5.sp)
                        Text(if (user.upiMandateLinked) "Active (24h Backup)" else "Not Linked", color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("24-Hour Post-Pay T&C", color = DarkGrey, fontSize = 12.5.sp)
                        Text("Digitally Signed", color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Pending Dues Summary Card
        item {
            Surface(
                color = PureBlack,
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("PENDING POST-PAY BALANCE", color = MidGrey, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Text("₹$pendingTotal", color = PureWhite, fontSize = 28.sp, fontWeight = FontWeight.Black)
                        Text(
                            text = if (pendingTotal > 0) "Settle within 24 hours per signed terms" else "All clear • No pending emergency bills",
                            color = PureWhite.copy(alpha = 0.72f),
                            fontSize = 11.5.sp
                        )
                    }
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = PureWhite, modifier = Modifier.size(30.dp))
                }
            }
        }

        // Invoices List
        item {
            Text("EMERGENCY DISPATCH INVOICES", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        if (invoices.isEmpty()) {
            item {
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HairlineGrey)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(22.dp), contentAlignment = Alignment.Center) {
                        Text("No emergency dispatches recorded yet.", color = DarkGrey, fontSize = 13.sp)
                    }
                }
            }
        } else {
            items(invoices) { inv ->
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (inv.isPaid) HairlineGrey else PureBlack)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${inv.bookingId} • ${inv.ambulanceTitle}", color = PureBlack, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Surface(
                                color = if (inv.isPaid) FieldGrey else PureBlack,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (inv.isPaid) "PAID" else "DUE IN ${inv.dueWindowHours}H",
                                    color = if (inv.isPaid) DarkGrey else PureWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text("${inv.hospitalName} (${inv.city})", color = DarkGrey, fontSize = 12.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("₹${inv.totalAmount}", color = PureBlack, fontSize = 18.sp, fontWeight = FontWeight.Black)
                            if (!inv.isPaid) {
                                Button(
                                    onClick = { onPayInvoice(inv.invoiceId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text("Pay via UPI / Card", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Security Notice — NO self-delete button!
        item {
            Surface(
                color = FieldGrey,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Charcoal, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Account Protection Policy", color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Self-deletion is disabled to protect 24-hour emergency post-pay settlements. Account closure requests are processed exclusively by RapidMed Compliance Support after all dues are cleared.",
                            color = DarkGrey,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}
