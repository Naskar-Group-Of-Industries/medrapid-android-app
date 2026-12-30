package com.rapidmed.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rapidmed.app.data.SupportConfig
import com.rapidmed.app.data.VerifiedUser
import com.rapidmed.app.ui.theme.*
import kotlinx.coroutines.delay

private enum class OnboardingStep {
    WELCOME,
    AUTH_OTP,
    TERMS_UNDERTAKING
}

@Composable
fun VerificationGateScreen(
    onVerifiedComplete: (VerifiedUser) -> Unit
) {
    var step by remember { mutableStateOf(OnboardingStep.WELCOME) }
    var isSignUpMode by remember { mutableStateOf(true) }

    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var otpCode by remember { mutableStateOf("") }
    var resendSeconds by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var linkUpiMandate by remember { mutableStateOf(true) }
    var termsAccepted by remember { mutableStateOf(false) }
    var showFullTermsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1000)
            resendSeconds -= 1
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnimatedContent(
            targetState = step,
            label = "onboardingTransition"
        ) { currentStep ->
            when (currentStep) {
                OnboardingStep.WELCOME -> {
                    WelcomeHeroStep(
                        onSignUp = {
                            isSignUpMode = true
                            errorMsg = null
                            step = OnboardingStep.AUTH_OTP
                        },
                        onSignIn = {
                            isSignUpMode = false
                            errorMsg = null
                            step = OnboardingStep.AUTH_OTP
                        }
                    )
                }

                OnboardingStep.AUTH_OTP -> {
                    AuthAndOtpStep(
                        isSignUpMode = isSignUpMode,
                        onSwitchMode = { signUp ->
                            isSignUpMode = signUp
                            errorMsg = null
                        },
                        fullName = fullName,
                        onFullNameChange = { fullName = it; errorMsg = null },
                        phone = phone,
                        onPhoneChange = {
                            if (it.length <= 10) {
                                phone = it.filter { c -> c.isDigit() }
                                errorMsg = null
                            }
                        },
                        otpSent = otpSent,
                        otpCode = otpCode,
                        onOtpCodeChange = {
                            if (it.length <= 4) {
                                otpCode = it.filter { c -> c.isDigit() }
                                errorMsg = null
                            }
                        },
                        resendSeconds = resendSeconds,
                        errorMsg = errorMsg,
                        onBack = {
                            if (otpSent) {
                                otpSent = false
                                otpCode = ""
                                errorMsg = null
                            } else {
                                step = OnboardingStep.WELCOME
                            }
                        },
                        onSendOtp = {
                            when {
                                isSignUpMode && fullName.isBlank() -> errorMsg = "Enter your full name to create an account."
                                phone.length < 10 -> errorMsg = "Enter a valid 10-digit Indian mobile number."
                                else -> {
                                    otpSent = true
                                    resendSeconds = 30
                                    errorMsg = null
                                }
                            }
                        },
                        onVerifyOtp = {
                            if (otpCode.length == 4) {
                                errorMsg = null
                                step = OnboardingStep.TERMS_UNDERTAKING
                            } else {
                                errorMsg = "Enter the 4-digit OTP (Demo OTP: 1234)."
                            }
                        }
                    )
                }

                OnboardingStep.TERMS_UNDERTAKING -> {
                    TermsCommitmentStep(
                        userName = fullName.ifBlank { "Verified Member" },
                        phone = "+91 $phone",
                        linkUpiMandate = linkUpiMandate,
                        onToggleUpi = { linkUpiMandate = it },
                        termsAccepted = termsAccepted,
                        onToggleTerms = { termsAccepted = it; errorMsg = null },
                        errorMsg = errorMsg,
                        onBack = {
                            errorMsg = null
                            step = OnboardingStep.AUTH_OTP
                        },
                        onOpenFullTerms = { showFullTermsDialog = true },
                        onAcceptAndContinue = {
                            if (!termsAccepted) {
                                errorMsg = "Please confirm the 24-hour settlement terms to proceed."
                            } else {
                                onVerifiedComplete(
                                    VerifiedUser(
                                        fullName = fullName.trim().ifBlank { "RapidMed User" },
                                        phoneNumber = "+91 $phone",
                                        isPhoneVerified = true,
                                        termsAcceptedAt = "Verified & Signed",
                                        upiMandateLinked = linkUpiMandate
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    if (showFullTermsDialog) {
        AlertDialog(
            onDismissRequest = { showFullTermsDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text("RapidMed Terms & 24h Post-Pay Policy", color = PureBlack, fontWeight = FontWeight.Black, fontSize = 18.sp)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PolicyParagraph("1. Zero-Upfront Emergency Dispatch", "RapidMed dispatches ambulances, on-board nurses, priority hospital admission beds, and emergency doctors with ₹0 payment collected during an active medical emergency.")
                    PolicyParagraph("2. Mandatory 24-Hour Settlement Window", "By accepting these terms, you legally undertake to settle the total billed invoice within 24 hours (or within your active RapidMed Pass settlement window) via UPI, card, or partner hospital desk billing.")
                    PolicyParagraph("3. Overdue Surcharge (₹350 Every 15 Minutes)", "If an emergency invoice remains unpaid after the 24-hour (or applicable plan) due window expires, an automatic overdue surcharge of ₹350 will be charged for every 15-minute interval (or part thereof) of delay until the entire balance is paid in full.")
                    PolicyParagraph("4. Formal Legal Complaint & Civil Recovery (10x–50x Damages)", "In the event of non-payment, willful default, or payment evasion, the Company reserves the right to file a formal legal complaint with the appropriate legal, regulatory, and recovery authorities and initiate civil litigation seeking recovery of all dues, legal costs, and exemplary/liquidated damages ranging from 10x to 50x of the unpaid invoice amount, determined at the sole discretion of the Company.")
                    PolicyParagraph("5. Verified Identity & No Self-Deletion", "Your OTP-verified mobile number and device remain permanently bound to this account. Pre-authorized UPI AutoPay backup (if enabled) may auto-settle overdue balances. Self-deletion is disabled; account closure requires full clearance of dues via ${SupportConfig.SUPPORT_EMAIL}.")
                }
            },
            confirmButton = {
                Button(
                    onClick = { showFullTermsDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Understood", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun WelcomeHeroStep(
    onSignUp: () -> Unit,
    onSignIn: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Scrollable top & centerpiece so it NEVER clips on any phone or font scale
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(PureBlack, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = PureWhite, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("RapidMed", color = PureBlack, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
                }

                Surface(color = SoftGreyBg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = "24/7 LIVE",
                        color = PureBlack,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }

            Surface(
                color = PureBlack,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = Charcoal, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "INSTANT EMERGENCY RESPONSE",
                                color = PureWhite.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Icon(Icons.Rounded.LocalHospital, contentDescription = null, tint = PureWhite, modifier = Modifier.size(22.dp))
                    }

                    Text(
                        text = "Emergency care,\nzero delay.",
                        color = PureWhite,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 36.sp,
                        letterSpacing = (-1.0).sp
                    )

                    Text(
                        text = "Book an ambulance like a cab, check available hospital emergency doctors, and settle bills within 24 hours—never during a panic.",
                        color = PureWhite.copy(alpha = 0.72f),
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HighlightStrip(Icons.Rounded.Speed, "4-Minute Avg Dispatch", "Exact GPS pickup & live turn-by-turn tracking")
                HighlightStrip(Icons.Rounded.MedicalServices, "Emergency Doctors & On-Board Care", "Optional nurse, priority hospital bed & doctor dispatch")
                HighlightStrip(Icons.Rounded.VerifiedUser, "Free Plan Included • 24h Post-Pay", "Start free forever with ₹0 upfront emergency billing")
            }
        }

        // Fixed Bottom CTA Footer
        Surface(color = PureWhite) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSignUp,
                    colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("Create Verified Account", color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                }

                OutlinedButton(
                    onClick = onSignIn,
                    border = BorderStroke(1.2.dp, HairlineGrey),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Already registered? Sign In", color = PureBlack, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AuthAndOtpStep(
    isSignUpMode: Boolean,
    onSwitchMode: (Boolean) -> Unit,
    fullName: String,
    onFullNameChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    otpSent: Boolean,
    otpCode: String,
    onOtpCodeChange: (String) -> Unit,
    resendSeconds: Int,
    errorMsg: String?,
    onBack: () -> Unit,
    onSendOtp: () -> Unit,
    onVerifyOtp: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = SoftGreyBg,
                shape = CircleShape,
                modifier = Modifier.size(42.dp).clickable { onBack() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = PureBlack, modifier = Modifier.size(20.dp))
                }
            }

            StepIndicatorDots(activeIndex = 0, total = 2)
        }

        if (!otpSent) {
            Surface(color = FieldGrey, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(4.dp)) {
                    SegmentTab("Sign Up", selected = isSignUpMode, onClick = { onSwitchMode(true) }, modifier = Modifier.weight(1f))
                    SegmentTab("Sign In", selected = !isSignUpMode, onClick = { onSwitchMode(false) }, modifier = Modifier.weight(1f))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isSignUpMode) "Create your account" else "Welcome back",
                    color = PureBlack,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.7).sp
                )
                Text(
                    text = if (isSignUpMode) {
                        "We verify every mobile number once so emergency dispatches are instant and trusted."
                    } else {
                        "Enter your registered mobile number to receive a 4-digit login code."
                    },
                    color = DarkGrey,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (isSignUpMode) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("FULL NAME", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = onFullNameChange,
                            placeholder = { Text("Enter full name as per ID", color = MidGrey) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = PureBlack) },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SoftGreyBg,
                                unfocusedContainerColor = SoftGreyBg,
                                focusedBorderColor = PureBlack,
                                unfocusedBorderColor = HairlineGrey,
                                focusedTextColor = PureBlack,
                                unfocusedTextColor = PureBlack
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("MOBILE NUMBER", color = MidGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = phone,
                        onValueChange = onPhoneChange,
                        placeholder = { Text("10-digit mobile number", color = MidGrey) },
                        prefix = {
                            Text("+91  ", color = PureBlack, fontWeight = FontWeight.Black, fontSize = 15.sp)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SoftGreyBg,
                            unfocusedContainerColor = SoftGreyBg,
                            focusedBorderColor = PureBlack,
                            unfocusedBorderColor = HairlineGrey,
                            focusedTextColor = PureBlack,
                            unfocusedTextColor = PureBlack
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (errorMsg != null) {
                Surface(color = SoftGreyBg, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, PureBlack)) {
                    Text(
                        text = errorMsg,
                        color = PureBlack,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onSendOtp,
                colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("Send Verification Code", color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = SoftGreyBg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = "SMS VERIFICATION • DEMO OTP: 1234",
                        color = PureBlack,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = "Enter 4-digit code",
                    color = PureBlack,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.7).sp
                )
                Text(
                    text = "Sent to +91 $phone. Enter the code below to verify your number.",
                    color = DarkGrey,
                    fontSize = 14.sp
                )
            }

            BasicTextField(
                value = otpCode,
                onValueChange = onOtpCodeChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                cursorBrush = SolidColor(PureBlack),
                textStyle = TextStyle(color = PureBlack),
                decorationBox = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (i in 0 until 4) {
                            val ch = otpCode.getOrNull(i)?.toString() ?: ""
                            val isFocused = otpCode.length == i
                            Surface(
                                color = if (ch.isNotEmpty()) PureBlack else SoftGreyBg,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    width = if (isFocused || ch.isNotEmpty()) 2.dp else 1.dp,
                                    color = if (isFocused || ch.isNotEmpty()) PureBlack else HairlineGrey
                                ),
                                modifier = Modifier.weight(1f).height(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ch.ifEmpty { "•" },
                                        color = if (ch.isNotEmpty()) PureWhite else MidGrey,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Black,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (resendSeconds > 0) "Resend code in ${resendSeconds}s" else "Didn't receive code?",
                    color = DarkGrey,
                    fontSize = 12.5.sp
                )
                TextButton(onClick = onSendOtp, enabled = resendSeconds == 0) {
                    Text(
                        text = "Resend OTP",
                        color = if (resendSeconds == 0) PureBlack else MidGrey,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            if (errorMsg != null) {
                Text(errorMsg, color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onVerifyOtp,
                colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("Verify & Continue", color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.Check, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun TermsCommitmentStep(
    userName: String,
    phone: String,
    linkUpiMandate: Boolean,
    onToggleUpi: (Boolean) -> Unit,
    termsAccepted: Boolean,
    onToggleTerms: (Boolean) -> Unit,
    errorMsg: String?,
    onBack: () -> Unit,
    onOpenFullTerms: () -> Unit,
    onAcceptAndContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = SoftGreyBg,
                shape = CircleShape,
                modifier = Modifier.size(42.dp).clickable { onBack() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = PureBlack, modifier = Modifier.size(20.dp))
                }
            }
            StepIndicatorDots(activeIndex = 1, total = 2)
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("FINAL STEP • LEGAL COMMITMENT", color = MidGrey, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "24-Hour Post-Pay Agreement",
                color = PureBlack,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.6).sp
            )
            Text(
                text = "Because we never collect payment during a medical emergency, review and sign these three commitments once.",
                color = DarkGrey,
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            )
        }

        Surface(color = PureBlack, shape = RoundedCornerShape(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowBadge("₹0 Now", "Instant Dispatch")
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MidGrey, modifier = Modifier.size(18.dp))
                FlowBadge("Hospital", "Safe Handover")
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MidGrey, modifier = Modifier.size(18.dp))
                FlowBadge("24 Hours", "Settle Bill")
            }
        }

        Surface(
            color = SoftGreyBg,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineGrey)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CommitmentPoint(
                    icon = Icons.Rounded.Schedule,
                    title = "Mandatory 24-Hour Settlement",
                    body = "Settle your emergency dispatch bill within 24 hours. Past the due window, an overdue surcharge of ₹350 applies every 15 minutes until paid in full."
                )
                HorizontalDivider(color = HairlineGrey)
                CommitmentPoint(
                    icon = Icons.Rounded.Gavel,
                    title = "Formal Legal Complaint & 10x–50x Recovery",
                    body = "In case of non-payment or default, the Company will file a formal legal complaint and may initiate civil recovery proceedings claiming 10x to 50x of the unpaid amount, at the sole discretion of the Company."
                )
                HorizontalDivider(color = HairlineGrey)
                CommitmentPoint(
                    icon = Icons.Rounded.Lock,
                    title = "Verified Account • No Self-Deletion",
                    body = "Your verified mobile ($phone) remains bound to RapidMed. Self-deletion is disabled until all dues are cleared via support."
                )
                HorizontalDivider(color = HairlineGrey)
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenFullTerms() },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Read Complete Legal Terms & Policy", color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PureBlack, modifier = Modifier.size(18.dp))
                }
            }
        }

        Surface(
            color = PureWhite,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, HairlineGrey),
            modifier = Modifier.fillMaxWidth().clickable { onToggleUpi(!linkUpiMandate) }
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(38.dp).background(SoftGreyBg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = PureBlack, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("₹0 UPI AutoPay Safety Backup", color = PureBlack, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    Text("Auto-settles unpaid bill after 24h (₹0 charged today).", color = DarkGrey, fontSize = 11.5.sp)
                }
                Switch(
                    checked = linkUpiMandate,
                    onCheckedChange = onToggleUpi,
                    colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = PureBlack)
                )
            }
        }

        Surface(
            color = if (termsAccepted) SoftGreyBg else PureWhite,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(if (termsAccepted) 1.5.dp else 1.dp, if (termsAccepted) PureBlack else HairlineGrey),
            modifier = Modifier.fillMaxWidth().clickable { onToggleTerms(!termsAccepted) }
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Checkbox(
                    checked = termsAccepted,
                    onCheckedChange = onToggleTerms,
                    colors = CheckboxDefaults.colors(checkedColor = PureBlack, checkmarkColor = PureWhite)
                )
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text("Signed by $userName ($phone)", color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "I accept the RapidMed 24-Hour Post-Pay Agreement, including the ₹350 per 15-minute overdue surcharge, formal legal complaint & 10x–50x recovery terms for default, and non-deletable verified account policy.",
                        color = DarkGrey,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        if (errorMsg != null) {
            Text(errorMsg, color = PureBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = onAcceptAndContinue,
            colors = ButtonDefaults.buttonColors(containerColor = PureBlack),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("Agree & Open Dispatch Map", color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun HighlightStrip(icon: ImageVector, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(40.dp).background(SoftGreyBg, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PureBlack, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = PureBlack, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = DarkGrey, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SegmentTab(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = if (selected) PureWhite else FieldGrey,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 11.dp)) {
            Text(
                text = label,
                color = if (selected) PureBlack else DarkGrey,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StepIndicatorDots(activeIndex: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until total) {
            Box(
                modifier = Modifier
                    .width(if (i == activeIndex) 24.dp else 8.dp)
                    .height(6.dp)
                    .background(if (i <= activeIndex) PureBlack else HairlineGrey, RoundedCornerShape(99.dp))
            )
        }
    }
}

@Composable
private fun FlowBadge(top: String, bottom: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(top, color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.Black)
        Text(bottom, color = PureWhite.copy(alpha = 0.68f), fontSize = 10.5.sp)
    }
}

@Composable
private fun CommitmentPoint(icon: ImageVector, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = PureBlack, modifier = Modifier.size(19.dp).padding(top = 2.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = PureBlack, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(body, color = DarkGrey, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun PolicyParagraph(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = PureBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(body, color = DarkGrey, fontSize = 12.sp, lineHeight = 17.sp)
    }
}
