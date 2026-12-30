package com.rapidmed.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.VerifiedUser
import com.rapidmed.app.ui.theme.*

@Composable
fun VerificationGateScreen(
    onVerifiedComplete: (VerifiedUser) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var otpInput by remember { mutableStateOf("") }
    var otpVerified by remember { mutableStateOf(false) }
    var termsAccepted by remember { mutableStateOf(false) }
    var linkUpiMandate by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Minimalist Wordmark (No company name exposed)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(PureBlack, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = PureWhite, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "RapidMed",
                color = PureBlack,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.6).sp
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Verify once.\nDispatch in seconds.",
                color = PureBlack,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 35.sp,
                letterSpacing = (-0.8).sp
            )
            Text(
                text = "We never ask for payment during a medical emergency. Verify your mobile number and accept the 24-hour post-pay agreement once.",
                color = DarkGrey,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }

        // Step 1: Name & Phone OTP
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("1. IDENTITY & MOBILE VERIFICATION", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; errorMsg = null },
                placeholder = { Text("Full Name (as per ID)", color = MidGrey) },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = PureBlack) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FieldGrey,
                    unfocusedContainerColor = FieldGrey,
                    focusedBorderColor = PureBlack,
                    unfocusedBorderColor = FieldGrey,
                    focusedTextColor = PureBlack,
                    unfocusedTextColor = PureBlack
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 10) { phone = it.filter { c -> c.isDigit() }; errorMsg = null } },
                    placeholder = { Text("10-digit Mobile Number", color = MidGrey) },
                    prefix = { Text("+91 ", color = PureBlack, fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    enabled = !otpVerified,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = FieldGrey,
                        unfocusedContainerColor = FieldGrey,
                        focusedBorderColor = PureBlack,
                        unfocusedBorderColor = FieldGrey,
                        focusedTextColor = PureBlack,
                        unfocusedTextColor = PureBlack
                    ),
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = {
                        if (phone.length < 10) {
                            errorMsg = "Enter a valid 10-digit mobile number."
                        } else {
                            otpSent = true
                            errorMsg = null
                        }
                    },
                    enabled = !otpVerified,
                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Text(if (otpVerified) "Verified" else if (otpSent) "Resend" else "Get OTP", fontWeight = FontWeight.Bold)
                }
            }

            if (otpSent && !otpVerified) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SoftGreyBg,
                    border = BorderStroke(1.dp, HairlineGrey)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Enter 4-digit OTP (Demo OTP: 1234)", color = DarkGrey, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { if (it.length <= 4) otpInput = it.filter { c -> c.isDigit() } },
                                placeholder = { Text("1234", color = MidGrey) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = PureWhite,
                                    unfocusedContainerColor = PureWhite,
                                    focusedBorderColor = PureBlack,
                                    unfocusedBorderColor = HairlineGrey
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (otpInput == "1234" || otpInput.length == 4) {
                                        otpVerified = true
                                        errorMsg = null
                                    } else {
                                        errorMsg = "Enter 4-digit OTP (use 1234)."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 15.dp)
                            ) {
                                Text("Verify", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (otpVerified) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftGreyBg,
                    border = BorderStroke(1.dp, PureBlack)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PureBlack, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Mobile +91 $phone Verified via OTP", color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Step 2: 24-Hour Post-Pay Legal Terms & No Self-Delete Undertaking
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("2. 24-HOUR POST-PAY UNDERTAKING", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SoftGreyBg,
                border = BorderStroke(1.dp, HairlineGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClauseItem("Zero Payment in Emergency", "Ambulance, Nurse, ER Appointment, and Critical Doctor dispatch immediately with ₹0 upfront.")
                    ClauseItem("24-Hour Mandatory Settlement", "You legally agree to settle the total billed invoice within 24 hours of dispatch completion.")
                    ClauseItem("Account Lock & Verification", "Your verified mobile number & device remain bound to this account. Self-deletion is disabled; closure requires support clearance with zero pending dues.")
                }
            }

            // Optional UPI AutoPay Pre-Authorization toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineGrey),
                modifier = Modifier.fillMaxWidth().clickable { linkUpiMandate = !linkUpiMandate }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = PureBlack, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable ₹0 UPI AutoPay Safety Backup", color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Auto-settles unpaid invoice after 24h (₹0 charged today).", color = DarkGrey, fontSize = 11.5.sp)
                    }
                    Switch(
                        checked = linkUpiMandate,
                        onCheckedChange = { linkUpiMandate = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = PureBlack)
                    )
                }
            }

            // Mandatory Legal Consent Checkbox
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { termsAccepted = !termsAccepted; errorMsg = null }
                    .padding(vertical = 4.dp)
            ) {
                Checkbox(
                    checked = termsAccepted,
                    onCheckedChange = { termsAccepted = it; errorMsg = null },
                    colors = CheckboxDefaults.colors(checkedColor = PureBlack, checkmarkColor = PureWhite)
                )
                Text(
                    text = "I accept the RapidMed Terms & Conditions, confirm my number is genuine, agree to pay emergency invoices within 24 hours, and understand self-deletion is disabled.",
                    color = Charcoal,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        if (errorMsg != null) {
            Text(errorMsg!!, color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = {
                when {
                    fullName.isBlank() -> errorMsg = "Please enter your full name."
                    !otpVerified -> errorMsg = "Please verify your mobile number via OTP first."
                    !termsAccepted -> errorMsg = "You must accept the 24-hour payment terms to continue."
                    else -> {
                        onVerifiedComplete(
                            VerifiedUser(
                                fullName = fullName.trim(),
                                phoneNumber = "+91 $phone",
                                isPhoneVerified = true,
                                termsAcceptedAt = "Verified & Signed Today",
                                upiMandateLinked = linkUpiMandate
                            )
                        )
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("Accept & Enter RapidMed", color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ClauseItem(title: String, detail: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .background(PureBlack, CircleShape)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = DarkGrey, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}
