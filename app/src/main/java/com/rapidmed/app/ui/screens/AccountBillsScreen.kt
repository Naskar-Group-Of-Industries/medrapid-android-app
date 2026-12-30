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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
    familyMembers: List<FamilyMember>,
    onAddOrUpdateFamilyMember: (FamilyMember) -> Unit,
    onRemoveFamilyMember: (String) -> Unit,
    onOpenPassTab: () -> Unit,
    serverConfig: ServerEndpointConfig,
    pendingOutboxCount: Int,
    onSaveServerConfig: (ServerEndpointConfig) -> Unit,
    onFlushOutbox: () -> Unit,
    invoices: List<PostPayInvoice>,
    onPayInvoice: (String) -> Unit,
    onShowIslandNotice: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pendingTotal = invoices.filter { !it.isPaid }.sumOf { it.totalAmount }
    var copiedEmail by remember { mutableStateOf(false) }
    var showEditMedIdDialog by remember { mutableStateOf(false) }
    var exportingInvoiceId by remember { mutableStateOf<String?>(null) }

    // Family Member Add/Edit Dialog state
    var showFamilyDialog by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<FamilyMember?>(null) }

    val maxExtraSlots = activePlan.maxAdditionalFamilyMembers
    val canAddMoreFamily = familyMembers.size < maxExtraSlots

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftGreyBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "acc_head") {
            Text("ACCOUNT, FAMILY & BILLS", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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

                    InfoLine("Active Plan", "${activePlan.name} (${activePlan.coverageLabel})")
                    InfoLine("UPI AutoPay Safety Backup", if (user.upiMandateLinked) "Active (24h Backup)" else "Not Linked")
                    InfoLine("Backend Sync Mode", if (serverConfig.useLiveBackend) "Live 4-App Server" else "Sandbox (Server Ready)")
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showServerDialog = true }.padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (pendingOutboxCount > 0) "Server & Multi-App Sync ($pendingOutboxCount queued)" else "Configure Server & Ecosystem Sync",
                            color = PureBlack,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PureBlack, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // PLAN-BASED COVERED FAMILY MEMBERS CARD (Replaced Radio Card!)
        item(key = "acc_family_members") {
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HairlineGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier.size(38.dp).background(PureBlack, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Covered Family Members", color = PureBlack, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (maxExtraSlots == 0) {
                                        "1 Member (Self only on ${activePlan.name})"
                                    } else {
                                        "You + ${familyMembers.size} / $maxExtraSlots family slots used"
                                    },
                                    color = DarkGrey,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        Surface(color = SoftGreyBg, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "${1 + familyMembers.size}/${activePlan.maxMembers}",
                                color = PureBlack,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (maxExtraSlots == 0) {
                        Surface(color = SoftGreyBg, shape = RoundedCornerShape(14.dp)) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Your current plan (${activePlan.name}) covers 1 person (Self). Upgrade to Rapid Plus or higher to register family members, blood groups, and emergency conditions under one Pass.",
                                    color = DarkGrey,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                                Button(
                                    onClick = onOpenPassTab,
                                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Upgrade to Add Family", color = PureWhite, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        if (familyMembers.isEmpty()) {
                            Surface(color = SoftGreyBg, shape = RoundedCornerShape(14.dp)) {
                                Text(
                                    text = "Add up to $maxExtraSlots family members (parents, spouse, children, or caregivers) with their blood group & medical info for instant 1-tap ambulance booking.",
                                    color = DarkGrey,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                familyMembers.forEachIndexed { idx, member ->
                                    val isCoveredByPlan = idx < maxExtraSlots
                                    Surface(
                                        color = SoftGreyBg,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, if (isCoveredByPlan) HairlineGrey else PureBlack)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier.size(36.dp).background(PureBlack, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = member.bloodGroup.take(3),
                                                    color = PureWhite,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = member.fullName,
                                                        color = PureBlack,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Surface(color = PureWhite, shape = RoundedCornerShape(6.dp)) {
                                                        Text(
                                                            text = member.relation,
                                                            color = Charcoal,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                val details = buildList {
                                                    if (member.age.isNotBlank()) add("${member.age} yrs")
                                                    if (member.phoneNumber.isNotBlank()) add(member.phoneNumber)
                                                }.joinToString(" • ")
                                                if (details.isNotBlank()) {
                                                    Text(details, color = DarkGrey, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                if (member.medicalConditions.isNotBlank() && member.medicalConditions != "None") {
                                                    Text(
                                                        text = "Note: ${member.medicalConditions}",
                                                        color = Charcoal,
                                                        fontSize = 10.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    editingMember = member
                                                    showFamilyDialog = true
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = Charcoal, modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                onClick = { onRemoveFamilyMember(member.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = DarkGrey, modifier = Modifier.size(17.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    editingMember = null
                                    showFamilyDialog = true
                                },
                                enabled = canAddMoreFamily,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PureBlack,
                                    disabledContainerColor = FieldGrey
                                ),
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    tint = if (canAddMoreFamily) PureWhite else DarkGrey,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (canAddMoreFamily) "Add Family Member" else "Plan Limit Reached ($maxExtraSlots)",
                                    color = if (canAddMoreFamily) PureWhite else DarkGrey,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            if (!canAddMoreFamily) {
                                OutlinedButton(
                                    onClick = onOpenPassTab,
                                    border = BorderStroke(1.dp, PureBlack),
                                    shape = RoundedCornerShape(13.dp)
                                ) {
                                    Text("Upgrade", color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Digital Emergency Medical ID (Primary User)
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
                            Text("My Emergency Medical ID", color = PureBlack, fontSize = 15.sp, fontWeight = FontWeight.Bold)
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

                        Text("Patient: ${inv.patientLabel} • ${inv.hospitalName}", color = DarkGrey, fontSize = 11.5.sp)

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
                                            onShowIslandNotice(
                                                if (result.success) "PDF Bill Saved" else "PDF Error",
                                                result.message,
                                                "PDF"
                                            )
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
                            onShowIslandNotice("Email Copied", SupportConfig.SUPPORT_EMAIL, "COPY")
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


        // Life-Critical National Emergency Fail-Safe Backup (108 / 112)
        item(key = "acc_failsafe_108") {
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HairlineGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = PureBlack, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("National Emergency Backup", color = PureBlack, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            Text("1-tap direct dial if mobile internet is unavailable", color = DarkGrey, fontSize = 11.5.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:108"))) },
                            border = BorderStroke(1.dp, PureBlack),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, tint = PureBlack, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("108 Ambulance", color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))) },
                            border = BorderStroke(1.dp, PureBlack),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, tint = PureBlack, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("112 Emergency", color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Security & Legal Enforcement Policy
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

    // Add / Edit Covered Family Member Dialog
    if (showFamilyDialog) {
        FamilyMemberEditorDialog(
            initial = editingMember,
            onDismiss = { showFamilyDialog = false },
            onSave = { saved ->
                onAddOrUpdateFamilyMember(saved)
                showFamilyDialog = false
            }
        )
    }


    if (showServerDialog) {
        var useLive by remember { mutableStateOf(serverConfig.useLiveBackend) }
        var baseUrl by remember { mutableStateOf(serverConfig.baseUrl) }
        var wsUrl by remember { mutableStateOf(serverConfig.wsBaseUrl) }
        var healthResult by remember { mutableStateOf<String?>(null) }
        var isTesting by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = {
                Column {
                    Text("4-APP ECOSYSTEM SERVER", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Backend & Multi-App Sync", color = PureBlack, fontWeight = FontWeight.Black, fontSize = 18.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(color = SoftGreyBg, shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("CONNECTED ECOSYSTEM ROLES", color = MidGrey, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text("• App 1: RapidMed Patient (Active)", color = PureBlack, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text("• App 2: Driver & Fleet GPS App (DRIVER)", color = DarkGrey, fontSize = 11.5.sp)
                            Text("• App 3: Hospital Command App (HOSPITAL)", color = DarkGrey, fontSize = 11.5.sp)
                            Text("• App 4: Nurse & Doctor Crew App (NURSE/DOCTOR)", color = DarkGrey, fontSize = 11.5.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { useLive = !useLive },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Live Server Mode", color = PureBlack, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text("Off = Local Sandbox • On = Live REST + WebSocket", color = DarkGrey, fontSize = 11.sp)
                        }
                        Switch(
                            checked = useLive,
                            onCheckedChange = { useLive = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = PureBlack)
                        )
                    }

                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("REST API Base URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = wsUrl,
                        onValueChange = { wsUrl = it },
                        label = { Text("WebSocket Base URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                isTesting = true
                                scope.launch {
                                    BackendConfig.applyFrom(ServerEndpointConfig(useLive, baseUrl.trim(), wsUrl.trim()))
                                    val res = BackendApiClient.checkServerHealth()
                                    isTesting = false
                                    healthResult = when (res) {
                                        is ApiResult.Success -> "Connected: ${res.data}"
                                        is ApiResult.Error -> "Offline / Unreachable: ${res.message}"
                                    }
                                }
                            },
                            enabled = !isTesting,
                            border = BorderStroke(1.dp, PureBlack),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isTesting) "Testing..." else "Test Health", color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        if (pendingOutboxCount > 0) {
                            OutlinedButton(
                                onClick = { onFlushOutbox() },
                                border = BorderStroke(1.dp, PureBlack),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Retry ($pendingOutboxCount)", color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (healthResult != null) {
                        Text(healthResult!!, color = Charcoal, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveServerConfig(
                            ServerEndpointConfig(
                                useLiveBackend = useLive,
                                baseUrl = baseUrl.trim().ifBlank { "https://api.rapidmed.in/v1" },
                                wsBaseUrl = wsUrl.trim().ifBlank { "wss://api.rapidmed.in/v1" }
                            )
                        )
                        showServerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Config", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) {
                    Text("Cancel", color = PureBlack)
                }
            }
        )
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
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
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
private fun FamilyMemberEditorDialog(
    initial: FamilyMember?,
    onDismiss: () -> Unit,
    onSave: (FamilyMember) -> Unit
) {
    var name by remember { mutableStateOf(initial?.fullName ?: "") }
    var relation by remember { mutableStateOf(initial?.relation ?: "Parent") }
    var age by remember { mutableStateOf(initial?.age ?: "") }
    var phone by remember { mutableStateOf(initial?.phoneNumber ?: "") }
    var bloodGroup by remember { mutableStateOf(initial?.bloodGroup?.takeIf { it != "Not Set" } ?: "O+") }
    var conditions by remember { mutableStateOf(initial?.medicalConditions?.takeIf { it != "None" } ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val relations = listOf("Parent", "Spouse", "Child", "Sibling", "Senior", "Caregiver")
    val bloodGroups = listOf("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (initial == null) "Add Family Member" else "Edit Family Member",
                color = PureBlack,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("RELATION", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(relations) { rel ->
                        val active = rel == relation
                        Surface(
                            color = if (active) PureBlack else SoftGreyBg,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable { relation = rel }
                        ) {
                            Text(
                                text = rel,
                                color = if (active) PureWhite else PureBlack,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = age,
                        onValueChange = { if (it.length <= 3) age = it.filter { c -> c.isDigit() } },
                        label = { Text("Age *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.7f)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 10) phone = it.filter { c -> c.isDigit() } },
                        label = { Text("Mobile (10-digit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.3f)
                    )
                }

                Text("BLOOD GROUP", color = MidGrey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(bloodGroups) { bg ->
                        val active = bg == bloodGroup
                        Surface(
                            color = if (active) PureBlack else SoftGreyBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.clickable { bloodGroup = bg }
                        ) {
                            Text(
                                text = bg,
                                color = if (active) PureWhite else PureBlack,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = conditions,
                    onValueChange = { conditions = it },
                    label = { Text("Medical Conditions / Allergies") },
                    placeholder = { Text("e.g. Diabetic, Cardiac, Asthma, None") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, color = PureBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        name.isBlank() -> errorMsg = "Enter family member's full name."
                        age.isBlank() -> errorMsg = "Enter member's age."
                        else -> {
                            onSave(
                                FamilyMember(
                                    id = initial?.id ?: "FAM-${System.currentTimeMillis()}",
                                    fullName = name.trim(),
                                    relation = relation,
                                    age = age.trim(),
                                    phoneNumber = if (phone.length == 10) "+91 $phone" else phone.trim(),
                                    bloodGroup = bloodGroup,
                                    medicalConditions = conditions.trim().ifBlank { "None" }
                                )
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Member", color = PureWhite, fontWeight = FontWeight.Bold)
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
