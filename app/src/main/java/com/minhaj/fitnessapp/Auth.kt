package com.minhaj.fitnessapp

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// Auth-local tokens (same values as the app design tokens).
private val ABg = Color(0xFF050C10)
private val ASurface01 = Color(0xFF101A20)
private val ASurface02 = Color(0xFF16242B)
private val ASurface03 = Color(0xFF1D3038)
private val APrimary = Color(0xFF00F5EE)
private val APrimaryPressed = Color(0xFF00BDB8)
private val APrimarySoft = Color(0xFF003D40)
private val ASelectedBg = Color(0xFF0B2D31)
private val ATextSecondary = Color(0xFFB4BEC7)
private val AProgressTrack = Color(0xFF35464F)
private val ATextInverse = Color(0xFF041012)
private val ABorder = Color(0xFF26373F)
private val AGoogleText = Color(0xFF182126)

private const val AUTH_PREFS = "auth"

fun isLoggedIn(context: Context): Boolean =
    context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE)
        .getBoolean("logged_in", false)

fun logOut(context: Context) {
    SupabaseSync.logout(context)
}

private enum class AuthMode { Login, SignUp }


@Composable
fun AuthFlow(onAuthenticated: () -> Unit) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(AuthMode.Login) }
    var verifying by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun sendCode() {
        if (sending) return
        sending = true
        error = null
        SupabaseSync.sendEmailOtp(
            email = email.trim(),
            createUser = mode == AuthMode.SignUp
        ) { success, message ->
            sending = false
            if (success) {
                verifying = true
            } else {
                error = message
            }
        }
    }

    fun back() {
        when {
            verifying -> verifying = false
            mode == AuthMode.SignUp -> mode = AuthMode.Login
            // Login is the entry point; there is nowhere further back.
            else -> Unit
        }
    }

    BackHandler(enabled = verifying || mode == AuthMode.SignUp) { back() }

    if (verifying) {
        VerifyScreen(
            mode = mode,
            email = email.trim(),
            onBack = { back() },
            onChangeEmail = { verifying = false },
            onVerified = onAuthenticated
        )
    } else {
        EntryScreen(
            mode = mode,
            email = email,
            sending = sending,
            error = error,
            onEmailChange = { email = it; error = null },
            onBack = { back() },
            onToggleMode = {
                mode = if (mode == AuthMode.Login) AuthMode.SignUp else AuthMode.Login
                error = null
            },
            onGoogle = { error = "Google login coming soon. Use your email for now." },
            onSendCode = { sendCode() }
        )
    }
}

private fun isValidEmail(email: String): Boolean {
    val trimmed = email.trim()
    val at = trimmed.indexOf('@')
    return at > 0 && trimmed.indexOf('.', at) > at + 1 &&
        !trimmed.contains(' ') && trimmed.length >= 6
}

@Composable
private fun EntryScreen(
    mode: AuthMode,
    email: String,
    sending: Boolean,
    error: String?,
    onEmailChange: (String) -> Unit,
    onBack: () -> Unit,
    onToggleMode: () -> Unit,
    onGoogle: () -> Unit,
    onSendCode: () -> Unit
) {
    val isLogin = mode == AuthMode.Login
    val canSend = isValidEmail(email) && !sending
    var emailFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ABg)
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            AuthHeader(
                icon = Icons.Filled.FitnessCenter,
                title = if (isLogin) "Welcome back" else "Create your account",
                subtitle = if (isLogin) {
                    "Log in to pick up where you left off."
                } else {
                    "Set up your workout and meal plan."
                },
                onBack = onBack
            )
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(49.dp))

                // Continue with Google
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color.White)
                        .clickable { onGoogle() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GoogleGIcon(modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Continue with Google",
                        color = AGoogleText,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(34.dp))

                // "or" divider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(ABorder)
                    )
                    Text(
                        text = "or",
                        color = ATextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(46.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(ABorder)
                    )
                }

                Spacer(Modifier.height(36.dp))

                Text(
                    text = "Email address",
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))

                // Email input
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ASurface01)
                        .border(
                            1.dp,
                            if (emailFocused) APrimary else ABorder,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(start = 17.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = email,
                        onValueChange = { value -> onEmailChange(value.trim()) },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        ),
                        cursorBrush = SolidColor(APrimary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (canSend) onSendCode() }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { emailFocused = it.isFocused }
                            .semantics { contentDescription = "Email address" },
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (email.isEmpty()) {
                                    Text(
                                        text = "you@example.com",
                                        color = ATextSecondary,
                                        fontSize = 16.sp,
                                        lineHeight = 22.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = error ?: "We’ll send a 6-digit code to your email.",
                    color = if (error != null) Color(0xFFFF6B6B) else ATextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )

                Spacer(Modifier.height(35.dp))
                AuthPrimaryButton(
                    text = if (sending) "Sending code…" else "Send code",
                    enabled = canSend,
                    onClick = onSendCode
                )
                Spacer(Modifier.height(24.dp))
            }
        }

        // Login <-> Sign Up switch, pinned to the bottom.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onToggleMode() },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isLogin) "Don’t have an account?" else "Already have an account?",
                color = ATextSecondary,
                fontSize = 15.sp,
                lineHeight = 22.sp
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isLogin) "Sign up" else "Log in",
                color = APrimary,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun VerifyScreen(
    mode: AuthMode,
    email: String,
    onBack: () -> Unit,
    onChangeEmail: () -> Unit,
    onVerified: () -> Unit
) {
    val context = LocalContext.current
    val isLogin = mode == AuthMode.Login
    var otp by remember { mutableStateOf("") }
    var resendCountdown by remember { mutableIntStateOf(30) }
    var codeSent by remember { mutableStateOf(true) }
    var verifying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val otpFocus = remember { FocusRequester() }

    fun verify() {
        if (verifying || otp.length != 6) return
        verifying = true
        error = null
        SupabaseSync.verifyEmailOtp(context, email, otp) { success, message ->
            verifying = false
            if (success) {
                onVerified()
            } else {
                error = message
                otp = ""
                otpFocus.requestFocus()
            }
        }
    }

    fun resend() {
        if (resendCountdown > 0 || verifying) return
        error = null
        SupabaseSync.sendEmailOtp(
            email = email,
            createUser = mode == AuthMode.SignUp
        ) { success, message ->
            if (success) {
                otp = ""
                codeSent = true
                resendCountdown = 30
                otpFocus.requestFocus()
            } else {
                error = message
            }
        }
    }

    LaunchedEffect(Unit) { otpFocus.requestFocus() }

    LaunchedEffect(resendCountdown) {
        if (resendCountdown > 0) {
            delay(1000)
            resendCountdown--
            if (resendCountdown == 0) codeSent = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ABg)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        AuthHeader(
            icon = Icons.Filled.Email,
            title = "Verify your email",
            subtitle = "Enter the 6-digit code sent to",
            onBack = onBack
        )
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = email,
                    color = Color.White,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Change email",
                    color = APrimary,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onChangeEmail() }
                        .padding(horizontal = 4.dp, vertical = 10.dp)
                )
            }

            Spacer(Modifier.height(34.dp))

            // 6 OTP boxes driven by one hidden field (typing, paste, backspace).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    repeat(6) { index ->
                        val digit = otp.getOrNull(index)
                        val isActive = index == otp.length ||
                            (otp.length == 6 && index == 5)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(ASurface01)
                                .border(
                                    1.dp,
                                    when {
                                        isActive -> APrimary
                                        digit != null -> AProgressTrack
                                        else -> ABorder
                                    },
                                    RoundedCornerShape(13.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = digit?.toString() ?: "",
                                color = Color.White,
                                fontSize = 24.sp,
                                lineHeight = 34.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                BasicTextField(
                    value = otp,
                    onValueChange = { value ->
                        otp = value.filter { it.isDigit() }.take(6)
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.Transparent, fontSize = 24.sp),
                    cursorBrush = SolidColor(Color.Transparent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { verify() }
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0f)
                        .focusRequester(otpFocus)
                        .semantics { contentDescription = "Verification code" }
                )
            }

            if (error != null) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = error ?: "",
                    color = Color(0xFFFF6B6B),
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
            }

            Spacer(Modifier.height(40.dp))
            AuthPrimaryButton(
                text = when {
                    verifying -> "Verifying…"
                    isLogin -> "Verify and log in"
                    else -> "Verify and sign up"
                },
                enabled = otp.length == 6 && !verifying,
                onClick = { verify() }
            )

            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = resendCountdown == 0 && !verifying) {
                        resend()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        codeSent && resendCountdown > 0 ->
                            "Code sent · Resend in 0:" +
                                resendCountdown.toString().padStart(2, '0')
                        else -> "Resend code"
                    },
                    color = if (resendCountdown > 0) ATextSecondary else APrimary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AuthHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Column {
        Box(
            modifier = Modifier
                .padding(start = 16.dp, top = 16.dp)
                .size(42.dp)
                .clip(CircleShape)
                .background(ASurface02)
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(34.dp))
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ASelectedBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = APrimary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 32.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(11.dp))
            Text(
                text = subtitle,
                color = ATextSecondary,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )
        }
    }
}

@Composable
private fun AuthPrimaryButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val gradient = Brush.horizontalGradient(
        listOf(
            APrimary.copy(alpha = if (enabled) 1f else 0.35f),
            Color(0xFF00CCFF).copy(alpha = if (enabled) 1f else 0.35f)
        )
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(gradient)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) ABg else ATextSecondary,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Multicolor Google "G" drawn with arcs, no asset or dependency needed. */
@Composable
private fun GoogleGIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.22f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)
        fun arc(color: Color, startAngle: Float, sweepAngle: Float) {
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
        }
        // Angles run clockwise from 3 o'clock.
        arc(Color(0xFFEA4335), startAngle = 180f, sweepAngle = 135f) // red, top
        arc(Color(0xFFFBBC05), startAngle = 115f, sweepAngle = 65f) // yellow, left
        arc(Color(0xFF34A853), startAngle = 35f, sweepAngle = 80f) // green, bottom
        arc(Color(0xFF4285F4), startAngle = -50f, sweepAngle = 85f) // blue, right
        // Blue crossbar from the center to the right edge.
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width / 2f, size.height / 2f),
            end = Offset(size.width - inset / 2f, size.height / 2f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}
