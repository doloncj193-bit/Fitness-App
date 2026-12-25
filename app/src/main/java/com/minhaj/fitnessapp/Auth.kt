package com.minhaj.fitnessapp

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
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


@Composable
fun AuthFlow(onAuthenticated: () -> Unit, externalError: String? = null) {
    val context = LocalContext.current
    var phoneDigits by remember { mutableStateOf("") }
    var verifyPhone by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(externalError) }
    LaunchedEffect(externalError) {
        if (externalError != null) error = externalError
    }

    fun e164(): String = "+880" + phoneDigits.removePrefix("0")

    fun sendCode() {
        if (sending) return
        sending = true
        error = null
        val phone = e164()
        SupabaseSync.sendPhoneOtp(context, phone) { success, message ->
            sending = false
            if (success) verifyPhone = phone else error = message
        }
    }

    BackHandler(enabled = verifyPhone != null) { verifyPhone = null }

    val currentVerify = verifyPhone
    if (currentVerify != null) {
        VerifyScreen(
            phone = currentVerify,
            onBack = { verifyPhone = null },
            onVerified = onAuthenticated,
            onResend = { done ->
                SupabaseSync.sendPhoneOtp(context, currentVerify) { success, message ->
                    done(success, message)
                }
            }
        )
    } else {
        EntryScreen(
            phoneDigits = phoneDigits,
            sending = sending,
            error = error,
            onPhoneChange = { phoneDigits = it; error = null },
            onGoogle = {
                error = null
                runCatching {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(SupabaseSync.googleAuthorizeUrl())
                        )
                    )
                }.onFailure {
                    error = "Could not open the browser for Google sign-in."
                }
            },
            onSendCode = { sendCode() }
        )
    }
}

private fun formatPhone(digits: String): String {
    // 01XXX-XXXXXX grouping for Bangladeshi numbers.
    return when {
        digits.length <= 5 -> digits
        else -> digits.substring(0, 5) + "-" + digits.substring(5)
    }
}

@Composable
private fun EntryScreen(
    phoneDigits: String,
    sending: Boolean,
    error: String?,
    onPhoneChange: (String) -> Unit,
    onGoogle: () -> Unit,
    onSendCode: () -> Unit
) {
    val canSend = phoneDigits.length >= 10 && !sending
    val hint = when {
        error != null -> error
        phoneDigits.isNotEmpty() && phoneDigits.length < 10 ->
            "Enter your 11-digit mobile number."
        else -> "We will SMS you a 6-digit code. No password needed."
    }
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
                title = "Welcome back",
                subtitle = "Log in to pick up where you left off.",
                onBack = {}
            )
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(49.dp))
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f).height(1.dp).background(ABorder))
                    Text(
                        text = "or",
                        color = ATextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(46.dp)
                    )
                    Box(Modifier.weight(1f).height(1.dp).background(ABorder))
                }
                Spacer(Modifier.height(36.dp))
                AuthFieldLabel("Phone number")
                Spacer(Modifier.height(10.dp))
                PhoneField(
                    digits = phoneDigits,
                    onDigitsChange = onPhoneChange,
                    onDone = { if (canSend) onSendCode() }
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = hint,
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
    }
}

@Composable
private fun PhoneField(
    digits: String,
    onDigitsChange: (String) -> Unit,
    onDone: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ASurface01)
            .border(1.dp, if (focused) APrimary else ABorder, RoundedCornerShape(14.dp))
            .padding(start = 17.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "+880",
            color = Color.White,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.width(1.dp).height(24.dp).background(ABorder))
        Spacer(Modifier.width(12.dp))
        BasicTextField(
            value = formatPhone(digits),
            onValueChange = { input ->
                onDigitsChange(input.filter { it.isDigit() }.take(11))
            },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 22.sp),
            cursorBrush = SolidColor(APrimary),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = "Phone number" },
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (digits.isEmpty()) {
                        Text(
                            text = "01XXX-XXXXXX",
                            color = ATextSecondary,
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@Composable
private fun VerifyScreen(
    phone: String,
    onBack: () -> Unit,
    onVerified: () -> Unit,
    onResend: ((Boolean, String?) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var code by remember { mutableStateOf(List(6) { "" }) }
    var verifying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var resendIn by remember { mutableStateOf(30) }
    val focusRequesters = remember { List(6) { FocusRequester() } }

    LaunchedEffect(resendIn) {
        if (resendIn > 0) {
            kotlinx.coroutines.delay(1000)
            resendIn -= 1
        }
    }
    LaunchedEffect(Unit) { focusRequesters[0].requestFocus() }

    fun verify(fullCode: String) {
        if (verifying || fullCode.length != 6) return
        verifying = true
        error = null
        SupabaseSync.verifyPhoneOtp(context, phone, fullCode) { success, message ->
            verifying = false
            if (success) onVerified() else error = message
        }
    }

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
                title = "Verify phone",
                subtitle = "Enter the 6-digit code sent to $phone.",
                onBack = onBack
            )
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(40.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (i in 0 until 6) {
                        var focused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .size(width = 50.dp, height = 60.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ASurface01)
                                .border(
                                    1.dp,
                                    if (focused) APrimary else ABorder,
                                    RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = code[i],
                                onValueChange = { input ->
                                    val digitsOnly = input.filter { it.isDigit() }
                                    when {
                                        digitsOnly.length >= 6 -> {
                                            val pasted = digitsOnly.take(6)
                                            code = pasted.map { it.toString() }
                                            focusRequesters[5].requestFocus()
                                            verify(pasted)
                                        }
                                        digitsOnly.isNotEmpty() -> {
                                            val next = code.toMutableList()
                                            next[i] = digitsOnly.last().toString()
                                            code = next
                                            error = null
                                            if (i < 5) {
                                                focusRequesters[i + 1].requestFocus()
                                            } else {
                                                verify(next.joinToString(""))
                                            }
                                        }
                                        else -> {
                                            val next = code.toMutableList()
                                            next[i] = ""
                                            code = next
                                        }
                                    }
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(APrimary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.NumberPassword
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequesters[i])
                                    .onFocusChanged { focused = it.isFocused }
                                    .onPreviewKeyEvent { event ->
                                        if (event.key == Key.Backspace &&
                                            code[i].isEmpty() && i > 0
                                        ) {
                                            val next = code.toMutableList()
                                            next[i - 1] = ""
                                            code = next
                                            focusRequesters[i - 1].requestFocus()
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    .semantics {
                                        contentDescription = "Code digit ${i + 1}"
                                    }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = error ?: if (verifying) "Verifying…" else
                        "Didn't get the code? Check the number or resend.",
                    color = if (error != null) Color(0xFFFF6B6B) else ATextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
                Spacer(Modifier.height(28.dp))
                AuthPrimaryButton(
                    text = if (verifying) "Verifying…" else "Verify",
                    enabled = code.all { it.isNotEmpty() } && !verifying,
                    onClick = { verify(code.joinToString("")) }
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Change number",
                        color = APrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onBack() }
                            .padding(8.dp)
                    )
                    Spacer(Modifier.width(16.dp))
                    if (resendIn > 0) {
                        Text(
                            text = "Resend in ${resendIn}s",
                            color = ATextSecondary,
                            fontSize = 15.sp
                        )
                    } else {
                        Text(
                            text = "Resend code",
                            color = APrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    resendIn = 30
                                    error = null
                                    onResend { success, message ->
                                        if (!success) error = message
                                    }
                                }
                                .padding(8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun AuthFieldLabel(text: String) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun AuthTextField(
    value: String,
    placeholder: String,
    contentDescription: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    onValueChange: (String) -> Unit,
    onImeAction: () -> Unit,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation =
        androidx.compose.ui.text.input.VisualTransformation.None,
    trailing: @Composable (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ASurface01)
            .border(
                1.dp,
                if (focused) APrimary else ABorder,
                RoundedCornerShape(14.dp)
            )
            .padding(start = 17.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = Color.White,
                fontSize = 16.sp,
                lineHeight = 22.sp
            ),
            cursorBrush = SolidColor(APrimary),
            visualTransformation = visualTransformation,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction() },
                onNext = { onImeAction() }
            ),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { focused = it.isFocused }
                .semantics { this.contentDescription = contentDescription },
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = ATextSecondary,
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        )
                    }
                    innerTextField()
                }
            }
        )
        trailing?.invoke()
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
