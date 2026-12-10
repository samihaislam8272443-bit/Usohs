package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SocialBlue
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

data class CountryCodeOption(
    val flag: String,
    val countryName: String,
    val dialCode: String,
    val sampleHint: String
)

private val supportedCountries = listOf(
    CountryCodeOption("🇧🇩", "Bangladesh", "+880", "1712345678"),
    CountryCodeOption("🇺🇸", "United States", "+1", "4155550199"),
    CountryCodeOption("🇬🇧", "United Kingdom", "+44", "7700900077"),
    CountryCodeOption("🇮🇳", "India", "+91", "9876543210"),
    CountryCodeOption("🇸🇦", "Saudi Arabia", "+966", "501234567"),
    CountryCodeOption("🇦🇪", "UAE", "+971", "501234567"),
    CountryCodeOption("🇲🇾", "Malaysia", "+60", "123456789"),
    CountryCodeOption("🇸🇬", "Singapore", "+65", "81234567")
)

private enum class PhoneAuthStep {
    ENTER_PHONE,
    ENTER_OTP
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

fun formatE164PhoneNumber(dialCode: String, rawInput: String): String {
    val trimmed = rawInput.trim()
    if (trimmed.startsWith("+")) {
        val digits = trimmed.drop(1).filter { it.isDigit() }
        return if (digits.isNotEmpty()) "+$digits" else ""
    }
    var digits = trimmed.filter { it.isDigit() }
    if (dialCode == "+880" && digits.startsWith("880")) {
        digits = digits.removePrefix("880")
    }
    if (digits.startsWith("0")) {
        digits = digits.trimStart('0')
    }
    return if (digits.isNotEmpty()) "$dialCode$digits" else ""
}

fun isValidPhoneForCountry(dialCode: String, rawInput: String): Boolean {
    val e164 = formatE164PhoneNumber(dialCode, rawInput)
    if (!e164.startsWith("+")) return false
    val nationalDigits = e164.removePrefix(dialCode)
    return if (e164.startsWith("+880")) {
        val bdDigits = e164.removePrefix("+880")
        bdDigits.length == 10 && bdDigits.startsWith("1")
    } else {
        nationalDigits.length in 6..15 && e164.drop(1).length in 8..15
    }
}

@Composable
fun PhoneAuthSection(
    onAuthSuccess: () -> Unit,
    onError: (String) -> Unit,
    onBeforeStart: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCountry by remember { mutableStateOf(supportedCountries.first()) }
    var countryMenuExpanded by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(PhoneAuthStep.ENTER_PHONE) }

    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var activeE164Number by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var isSendingCode by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }
    var resendSecondsRemaining by remember { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(step, resendSecondsRemaining) {
        if (step == PhoneAuthStep.ENTER_OTP && resendSecondsRemaining > 0) {
            delay(1000)
            resendSecondsRemaining -= 1
        }
    }

    fun signInWithPhoneCredential(credential: PhoneAuthCredential) {
        scope.launch {
            isVerifyingOtp = true
            statusMessage = null
            try {
                Firebase.auth.signInWithCredential(credential).await()
                isVerifyingOtp = false
                isSendingCode = false
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                isVerifyingOtp = false
                onError("Invalid verification code. Please check the 6-digit OTP and try again.")
            } catch (e: Exception) {
                isVerifyingOtp = false
                Log.e("PhoneAuth", "Credential sign-in failed", e)
                onError(e.localizedMessage ?: "Failed to verify OTP code. Please try again.")
            }
        }
    }

    fun startPhoneVerification(isResend: Boolean = false) {
        val activity = context.findHostActivity()
        if (activity == null) {
            onError("Unable to launch phone verification from this screen.")
            return
        }
        val formattedNumber = if (isResend && activeE164Number.isNotBlank()) {
            activeE164Number
        } else {
            formatE164PhoneNumber(selectedCountry.dialCode, phoneInput)
        }
        if (formattedNumber.isBlank() || (!isResend && !isValidPhoneForCountry(selectedCountry.dialCode, phoneInput))) {
            onError(
                if (selectedCountry.dialCode == "+880") {
                    "Enter a valid Bangladesh mobile number (e.g. 1712345678 or 01712345678)."
                } else {
                    "Enter a valid phone number for ${selectedCountry.countryName}."
                }
            )
            return
        }

        onBeforeStart()
        activeE164Number = formattedNumber
        isSendingCode = true
        statusMessage = null

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.d("PhoneAuth", "Auto-verification completed for $formattedNumber")
                isSendingCode = false
                credential.smsCode?.let { otpCode = it }
                signInWithPhoneCredential(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                isSendingCode = false
                Log.e("PhoneAuth", "Verification failed", e)
                val friendly = when (e) {
                    is FirebaseAuthInvalidCredentialsException ->
                        "Invalid phone number format or Phone Auth not configured in Firebase Console."
                    is FirebaseTooManyRequestsException ->
                        "Too many SMS requests from this device. Please wait and try again."
                    else -> e.localizedMessage
                        ?: "Phone verification failed. Ensure Phone Sign-In is enabled in Firebase Console."
                }
                onError(friendly)
            }

            override fun onCodeSent(
                verId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                isSendingCode = false
                verificationId = verId
                resendToken = token
                otpCode = ""
                resendSecondsRemaining = 60
                statusMessage = "OTP code sent to $formattedNumber"
                step = PhoneAuthStep.ENTER_OTP
            }
        }

        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(formattedNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (isResend) {
            resendToken?.let { builder.setForceResendingToken(it) }
        }

        try {
            PhoneAuthProvider.verifyPhoneNumber(builder.build())
        } catch (e: Exception) {
            isSendingCode = false
            onError(e.localizedMessage ?: "Couldn't initiate phone verification.")
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (fadeIn() + slideInHorizontally { width ->
                    if (targetState == PhoneAuthStep.ENTER_OTP) width / 4 else -width / 4
                }) togetherWith (fadeOut() + slideOutHorizontally { width ->
                    if (targetState == PhoneAuthStep.ENTER_OTP) -width / 4 else width / 4
                })
            },
            label = "phone_auth_step_transition"
        ) { currentStep ->
            when (currentStep) {
                PhoneAuthStep.ENTER_PHONE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .height(56.dp)
                                        .clickable(enabled = !isSendingCode) { countryMenuExpanded = true }
                                        .testTag("country_code_selector")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = "${selectedCountry.flag} ${selectedCountry.dialCode}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = "Select country code",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = countryMenuExpanded,
                                    onDismissRequest = { countryMenuExpanded = false }
                                ) {
                                    supportedCountries.forEach { country ->
                                        DropdownMenuItem(
                                            text = {
                                                Text("${country.flag}  ${country.countryName} (${country.dialCode})")
                                            },
                                            onClick = {
                                                selectedCountry = country
                                                countryMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { raw ->
                                    val filtered = raw.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
                                    if (filtered.length <= 16) phoneInput = filtered
                                },
                                label = { Text("Phone Number") },
                                placeholder = { Text(selectedCountry.sampleHint) },
                                leadingIcon = {
                                    Icon(Icons.Default.Phone, contentDescription = null, tint = SocialBlue)
                                },
                                singleLine = true,
                                enabled = !isSendingCode,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("phone_number_input")
                            )
                        }

                        val previewE164 = formatE164PhoneNumber(selectedCountry.dialCode, phoneInput)
                        AnimatedVisibility(
                            visible = previewE164.isNotBlank(),
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Text(
                                text = "Verification SMS will be sent to $previewE164",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isValidPhoneForCountry(selectedCountry.dialCode, phoneInput)) {
                                    OnlineGreen
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        Button(
                            onClick = { startPhoneVerification(isResend = false) },
                            enabled = !isSendingCode && phoneInput.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SocialBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("send_otp_button")
                        ) {
                            if (isSendingCode) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Sending OTP...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Continue with Phone (${selectedCountry.dialCode})", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                PhoneAuthStep.ENTER_OTP -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SocialBlue.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = OnlineGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = statusMessage ?: "Code sent to $activeE164Number",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        step = PhoneAuthStep.ENTER_PHONE
                                        otpCode = ""
                                    },
                                    enabled = !isVerifyingOtp && !isSendingCode,
                                    modifier = Modifier.testTag("change_phone_button")
                                ) {
                                    Text("Change", color = SocialBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(6)
                                otpCode = digits
                            },
                            label = { Text("6-Digit OTP Code") },
                            placeholder = { Text("123456") },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = SocialBlue)
                            },
                            singleLine = true,
                            enabled = !isVerifyingOtp,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_code_input")
                        )

                        Button(
                            onClick = {
                                val verId = verificationId
                                if (verId.isNullOrBlank()) {
                                    onError("Verification session expired. Please request a new OTP.")
                                } else {
                                    val cred = PhoneAuthProvider.getCredential(verId, otpCode)
                                    signInWithPhoneCredential(cred)
                                }
                            },
                            enabled = !isVerifyingOtp && otpCode.length == 6,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SocialBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("verify_otp_button")
                        ) {
                            if (isVerifyingOtp) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Verifying OTP...", fontWeight = FontWeight.Bold)
                            } else {
                                Text("Verify & Continue", fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { startPhoneVerification(isResend = true) },
                                enabled = resendSecondsRemaining == 0 && !isSendingCode && !isVerifyingOtp,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("resend_otp_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (resendSecondsRemaining > 0) {
                                        "Resend OTP in ${resendSecondsRemaining}s"
                                    } else {
                                        "Resend OTP"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
