package com.minhaj.fitnessapp

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// Auth-local tokens (same values as the app design tokens).
private val ABg = Color(0xFF050C10)
private val APrimary = Color(0xFF00F5EE)
private val ASelectedBg = Color(0xFF0B2D31)
private val ATextSecondary = Color(0xFFB4BEC7)
private val AGoogleText = Color(0xFF182126)

private const val AUTH_PREFS = "auth"

fun isLoggedIn(context: Context): Boolean =
    context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE)
        .getBoolean("logged_in", false)

fun hasExplicitlyLoggedOut(context: Context): Boolean =
    context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE)
        .getBoolean("explicit_logout", false)

fun logOut(context: Context) {
    SupabaseSync.logout(context)
}

/**
 * Google-only sign-in. Tapping the button opens the browser for Supabase
 * Google OAuth; the fitnessapp://auth-callback deep link completes login
 * in MainActivity. [onAuthenticated] is kept for the existing call site.
 */
@Composable
fun AuthFlow(onAuthenticated: () -> Unit, externalError: String? = null) {
    val context = LocalContext.current
    var opening by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(externalError) }

    LaunchedEffect(externalError) {
        if (externalError != null) {
            error = externalError
            opening = false
        }
    }
    // If the user comes back without finishing OAuth, re-enable the button.
    LaunchedEffect(opening) {
        if (opening) {
            delay(4000)
            opening = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ABg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ASelectedBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.FitnessCenter,
                contentDescription = null,
                tint = APrimary,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(Modifier.height(26.dp))
        Text(
            text = "Welcome back",
            color = Color.White,
            fontSize = 32.sp,
            lineHeight = 44.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(11.dp))
        Text(
            text = "Log in to pick up where you left off.",
            color = ATextSecondary,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(44.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    if (opening) Color.White.copy(alpha = 0.6f) else Color.White
                )
                .clickable(enabled = !opening) {
                    error = null
                    opening = true
                    runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(SupabaseSync.googleAuthorizeUrl())
                            )
                        )
                    }.onFailure {
                        opening = false
                        error = "Could not open the browser for Google sign-in."
                    }
                },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GoogleGIcon(modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (opening) "Opening Google…" else "Continue with Google",
                color = AGoogleText,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (error != null) {
            Spacer(Modifier.height(18.dp))
            Text(
                text = error!!,
                color = Color(0xFFFF6B6B),
                fontSize = 14.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center
            )
        }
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
