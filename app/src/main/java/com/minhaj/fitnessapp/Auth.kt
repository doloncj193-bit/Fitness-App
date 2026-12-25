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
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
fun AuthFlow(onAuthenticated: () -> Unit, externalError: String? = null) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(AuthMode.Login) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(externalError) }
    androidx.compose.runtime.LaunchedEffect(externalError) {
        if (externalError != null) error = externalError
    }

    fun submit() {
        if (submitting) return
        submitting = true
        error = null
        val done: (Boolean, String?) -> Unit = { success, message ->
            submitting = false
            if (success) onAuthenticated() else error = message
        }
        if (mode == AuthMode.SignUp) {
            SupabaseSync.signUp(context, email.trim(), password, done)
        } else {
            SupabaseSync.signIn(context, email.trim(), password, done)
        }
    }

    BackHandler(enabled = mode == AuthMode.SignUp) { mode = AuthMode.Login }

    EntryScreen(
        mode = mode,
        email = email,
        password = password,
        confirmPassword = confirmPassword,
        submitting = submitting,
        error = error,
        onEmailChange = { email = it; error = null },
        onPasswordChange = { password = it; error = null },
        onConfirmPasswordChange = { confirmPassword = it; error = null },
        onBack = { if (mode == AuthMode.SignUp) mode = AuthMode.Login },
        onToggleMode = {
            mode = if (mode == AuthMode.Login) AuthMode.SignUp else AuthMode.Login
            error = null
        },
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
        onSubmit = { submit() }
    )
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
    password: String,
    confirmPassword: String,
    submitting: Boolean,
    error: String?,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onBack: () -> Unit,
    onToggleMode: () -> Unit,
    onGoogle: () -> Unit,
    onSubmit: () -> Unit
) {
    val isLogin = mode == AuthMode.Login
    val passwordsMatch = isLogin || password == confirmPassword
    val canSubmit = isValidEmail(email) && password.length >= 6 &&
        passwordsMatch && !submitting
    val hint = when {
        error != null -> error
        email.isNotEmpty() && !isValidEmail(email) -> "Enter a valid email address."
        password.isNotEmpty() && password.length < 6 ->
            "Password must be at least 6 characters."
        !isLogin && confirmPassword.isNotEmpty() && !passwordsMatch ->
            "Passwords do not match."
        isLogin -> "Log in with your email and password."
        else -> "Create a password with at least 6 characters."
    }
    val hintIsError = error != null ||
        (email.isNotEmpty() && !isValidEmail(email)) ||
        (password.isNotEmpty() && password.length < 6) ||
        (!isLogin && confirmPassword.isNotEmpty() && !passwordsMatch)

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

                AuthFieldLabel("Email address")
                Spacer(Modifier.height(10.dp))
                AuthTextField(
                    value = email,
                    placeholder = "you@example.com",
                    contentDescription = "Email address",
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                    onValueChange = { onEmailChange(it.trim()) },
                    onImeAction = {}
                )

                Spacer(Modifier.height(20.dp))
                AuthFieldLabel("Password")
                Spacer(Modifier.height(10.dp))
                AuthPasswordField(
                    value = password,
                    placeholder = "Your password",
                    contentDescription = "Password",
                    imeAction = if (isLogin) ImeAction.Done else ImeAction.Next,
                    onValueChange = onPasswordChange,
                    onImeAction = { if (canSubmit) onSubmit() }
                )

                if (!isLogin) {
                    Spacer(Modifier.height(20.dp))
                    AuthFieldLabel("Confirm password")
                    Spacer(Modifier.height(10.dp))
                    AuthPasswordField(
                        value = confirmPassword,
                        placeholder = "Repeat your password",
                        contentDescription = "Confirm password",
                        imeAction = ImeAction.Done,
                        onValueChange = onConfirmPasswordChange,
                        onImeAction = { if (canSubmit) onSubmit() }
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = hint,
                    color = if (hintIsError) Color(0xFFFF6B6B) else ATextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )

                Spacer(Modifier.height(35.dp))
                AuthPrimaryButton(
                    text = when {
                        submitting && isLogin -> "Logging in…"
                        submitting -> "Creating account…"
                        isLogin -> "Log in"
                        else -> "Create account"
                    },
                    enabled = canSubmit,
                    onClick = onSubmit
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
private fun AuthPasswordField(
    value: String,
    placeholder: String,
    contentDescription: String,
    imeAction: ImeAction,
    onValueChange: (String) -> Unit,
    onImeAction: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    AuthTextField(
        value = value,
        placeholder = placeholder,
        contentDescription = contentDescription,
        keyboardType = KeyboardType.Password,
        imeAction = imeAction,
        onValueChange = onValueChange,
        onImeAction = onImeAction,
        visualTransformation = if (visible) {
            androidx.compose.ui.text.input.VisualTransformation.None
        } else {
            androidx.compose.ui.text.input.PasswordVisualTransformation()
        },
        trailing = {
            Icon(
                imageVector = if (visible) {
                    Icons.Filled.VisibilityOff
                } else {
                    Icons.Filled.Visibility
                },
                contentDescription = if (visible) "Hide password" else "Show password",
                tint = ATextSecondary,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable { visible = !visible }
                    .padding(2.dp)
            )
        }
    )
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
