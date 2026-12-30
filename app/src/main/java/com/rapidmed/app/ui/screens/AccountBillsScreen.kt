package com.rapidmed.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.*
import com.rapidmed.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AccountBillsScreen(
    user: VerifiedUser,
    medicalId: EmergencyMedicalId,
    onSaveMedicalId: (EmergencyMedicalId) -> Unit,
    activePlan: MembershipPlan,
    invoices: List<PostPayInvoice>,
    isVoiceEnabled: Boolean,
    isVoiceSpeaking: Boolean,
    lastVoiceLine: String,
    onToggleVoice: (Boolean) -> Unit,
    onTestVoiceRadio: () -> Unit,
    onPayInvoice: (String) -> Unit,
    onShowIslandNotice: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pendingTotal = invoices.filter { !it.isPaid }.sumOf { it.totalAmount }
    var copiedEmail by remember { mutableStateOf(false) }
    var showEditMedIdDialog by remember { mutableStateOf(false) }
    var exportingInvoiceId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftGreyBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "acc_head") {
            Text("ACCOUNT, MEDICAL ID & BILLS", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(user.fullName, color = PureBlack, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
        }

        // Verified Account Card
        item(key = "acc_identity") {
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

                    InfoLine("Active Plan", activePlan.name)
                    InfoLine("UPI AutoPay Safety Backup", if (user.upiMandateLinked) "Active (24h Backup)" else "Not Linked")
                    InfoLine("Backend Sync Mode", if (BackendConfig.USE_LIVE_BACKEND) "Live Server" else "Ready (Local Sandbox)")
                }
            }
        }

        // GTA-Style Female Dispatch Voice Radio Control Card
        item(key = "acc_dispatch_radio") {
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HairlineGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier.size(38.dp).background(if (isVoiceEnabled) PureBlack else FieldGrey, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isVoiceEnabled) Icons.Rounded.RecordVoiceOver else Icons.Rounded.VolumeOff,
                                    contentDescription = null,
                                    tint = if (isVoiceEnabled) PureWhite else DarkGrey,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Central Dispatch Radio", color = PureBlack, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (isVoiceSpeaking) "Female dispatcher transmitting..." else "Female tactical voice callouts + radio chirp",
                                    color = DarkGrey,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        Switch(
                            checked = isVoiceEnabled,
                            onCheckedChange = onToggleVoice,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = PureBlack,
                                uncheckedThumbColor = PureWhite,
                                uncheckedTrackColor = HairlineGrey
                            )
                        )
                    }

                    Surface(color = SoftGreyBg, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            text = "\"$lastVoiceLine\"",
                            color = Charcoal,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = onTestVoiceRadio,
                        border = BorderStroke(1.dp, PureBlack),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = PureBlack, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Dispatch Voice Radio", color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Digital Emergency Medical ID
        item(key = "acc_med_id") {
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HairlineGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Badge, contentDescription = null, tint = PureBlack, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Emergency Medical ID", color = PureBlack, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { showEditMedIdDialog = true }) {
                            Text("Edit", color = PureBlack, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }

                    InfoLine("Blood Group", medicalId.bloodGroup)
                    InfoLine("Allergies / Conditions", medicalId.allergies)
                    InfoLine(
                        "SOS Family Contact",
                        if (medicalId.emergencyContactPhone.isNotBlank()) {
                            "${medicalId.emergencyContactName} (${medicalId.emergencyContactPhone})"
                        } else {
                            medicalId.emergencyContactName
                        }
                    )
                }
            }
        }

        // Pending Balance Card
        item(key = "acc_balance") {
            Surface(color = PureBlack, shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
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

        // Invoices & PDF Downloads
        item(key = "acc_inv_header") {
            Text("BILLS & PDF RECEIPTS (${invoices.size})", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        if (invoices.isEmpty()) {
            item(key = "acc_inv_empty") {
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HairlineGrey)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        Text("Bills are generated automatically after every dispatch or plan purchase.", color = DarkGrey, fontSize = 12.5.sp)
                    }
                }
            }
        } else {
            items(invoices, key = { it.invoiceId }) { inv ->
                val isExporting = exportingInvoiceId == inv.invoiceId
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
                            Text(
                                text = "${inv.invoiceId} • ${inv.ambulanceTitle}",
                                color = PureBlack,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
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

                        Text("${inv.hospitalName} • ${inv.createdAt}", color = DarkGrey, fontSize = 11.5.sp)

                        if (inv.ambulanceDiscount > 0) {
                            Text(
                                text = "Saved ₹${inv.ambulanceDiscount} (${inv.discountLabel})",
                                color = Charcoal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (!inv.isPaid) {
                            Surface(color = SoftGreyBg, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "Overdue surcharge: +₹350 every 15 mins after ${inv.dueWindowHours}h • Non-payment triggers formal legal complaint & 10x–50x recovery claim.",
                                    color = Charcoal,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 14.5.sp,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("₹${inv.totalAmount}", color = PureBlack, fontSize = 19.sp, fontWeight = FontWeight.Black)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        exportingInvoiceId = inv.invoiceId
                                        scope.launch {
                                            val result = InvoicePdfGenerator.generateAndSavePdf(context, inv, user)
                                            exportingInvoiceId = null
                                            onShowIslandNotice(if (result.success) "PDF Bill Saved" else "PDF Error", result.message, "PDF")
                                            if (result.success && result.uri != null) {
                                                InvoicePdfGenerator.openPdfUri(context, result.uri)
                                            }
                                        }
                                    },
                                    enabled = !isExporting,
                                    border = BorderStroke(1.dp, PureBlack),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, tint = PureBlack, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isExporting) "Saving..." else "PDF Bill", color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                if (!inv.isPaid) {
                                    Button(
                                        onClick = { onPayInvoice(inv.invoiceId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text("Pay Now", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Contact Support
        item(key = "acc_support_head") {
            Text("CONTACT SUPPORT", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        item(key = "acc_support_card") {
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HairlineGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(40.dp).background(FieldGrey, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = PureBlack, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("RapidMed Help & Compliance Desk", color = PureBlack, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(SupportConfig.SUPPORT_HOURS, color = DarkGrey, fontSize = 12.sp)
                        }
                    }

                    Surface(
                        color = SoftGreyBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().clickable {
                            copyToClipboard(context, SupportConfig.SUPPORT_EMAIL)
                            copiedEmail = true
                            Toast.makeText(context, "Support email copied", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, tint = PureBlack, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Official Support Email", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = SupportConfig.SUPPORT_EMAIL,
                                    color = PureBlack,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = DarkGrey, modifier = Modifier.size(16.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                openSupportEmail(
                                    context = context,
                                    subject = "RapidMed Support Request — ${user.phoneNumber}",
                                    body = "Name: ${user.fullName}\nPhone: ${user.phoneNumber}\nActive Plan: ${activePlan.name}\nPending Balance: ₹$pendingTotal\n\nDescribe your issue:\n"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Email Support", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                openSupportEmail(
                                    context = context,
                                    subject = "Billing / Account Closure Review — ${user.phoneNumber}",
                                    body = "Request Type: Billing Help / Post-Settlement Account Closure\nName: ${user.fullName}\nVerified Phone: ${user.phoneNumber}\nPending Balance: ₹$pendingTotal\n"
                                )
                            },
                            border = BorderStroke(1.dp, PureBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Billing / Closure", color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    if (copiedEmail) {
                        Text("Copied ${SupportConfig.SUPPORT_EMAIL} to clipboard.", color = DarkGrey, fontSize = 11.5.sp)
                    }
                }
            }
        }

        // Security Notice
        item(key = "acc_policy") {
            Surface(color = FieldGrey, shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Charcoal, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Account Protection, Late Surcharge & Legal Enforcement", color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "All emergency invoices must be settled within the applicable due window (24h standard). Overdue balances automatically incur a ₹350 surcharge for every 15-minute delay past expiry. In the event of non-payment or default, the Company reserves the right to file a formal legal complaint and pursue civil recovery proceedings claiming 10x to 50x of the unpaid sum, at the sole discretion of the Company. Self-deletion is disabled until all dues are cleared via ${SupportConfig.SUPPORT_EMAIL}.",
                            color = DarkGrey,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }

    if (showEditMedIdDialog) {
        var blood by remember { mutableStateOf(if (medicalId.bloodGroup == "Not Set") "" else medicalId.bloodGroup) }
        var allergies by remember { mutableStateOf(if (medicalId.allergies == "None listed") "" else medicalId.allergies) }
        var contactName by remember { mutableStateOf(if (medicalId.emergencyContactName == "Add Family Contact") "" else medicalId.emergencyContactName) }
        var contactPhone by remember { mutableStateOf(medicalId.emergencyContactPhone) }

        AlertDialog(
            onDismissRequest = { showEditMedIdDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Edit Emergency Medical ID", color = PureBlack, fontWeight = FontWeight.Black, fontSize = 18.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = blood,
                        onValueChange = { blood = it },
                        label = { Text("Blood Group (e.g. O+, B+)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = allergies,
                        onValueChange = { allergies = it },
                        label = { Text("Allergies / Conditions") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contactName,
                        onValueChange = { contactName = it },
                        label = { Text("SOS Family Contact Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { Text("SOS Contact Phone") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveMedicalId(
                            EmergencyMedicalId(
                                bloodGroup = blood.trim().ifBlank { "Not Set" },
                                allergies = allergies.trim().ifBlank { "None listed" },
                                emergencyContactName = contactName.trim().ifBlank { "Add Family Contact" },
                                emergencyContactPhone = contactPhone.trim()
                            )
                        )
                        showEditMedIdDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Medical ID", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditMedIdDialog = false }) {
                    Text("Cancel", color = PureBlack)
                }
            }
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = DarkGrey, fontSize = 12.5.sp)
        Spacer(Modifier.width(10.dp))
        Text(value, color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun openSupportEmail(context: Context, subject: String, body: String) {
    val uri = Uri.parse(
        "mailto:${SupportConfig.SUPPORT_EMAIL}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
    )
    val intent = Intent(Intent.ACTION_SENDTO, uri)
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        copyToClipboard(context, SupportConfig.SUPPORT_EMAIL)
        Toast.makeText(context, "No email app found. Copied ${SupportConfig.SUPPORT_EMAIL}", Toast.LENGTH_LONG).show()
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Support Email", text))
}
