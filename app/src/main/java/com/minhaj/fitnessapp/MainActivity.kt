package com.minhaj.fitnessapp

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import org.json.JSONObject

// Design tokens from the Figma Home frame (412dp wide).
private val Bg = Color(0xFF050C10)
private val Surface01 = Color(0xFF101A20)
private val Surface02 = Color(0xFF16242B)
private val Surface03 = Color(0xFF1D3038)
private val Primary = Color(0xFF00F5EE)
private val PrimaryPressed = Color(0xFF00BDB8)
private val PrimarySoft = Color(0xFF003D40)
private val TextSecondary = Color(0xFFB4BEC7)
private val ProgressTrack = Color(0xFF35464F)
private val TextInverse = Color(0xFF041012)

class MainActivity : ComponentActivity() {
    // Deep-link callback from Google sign-in (fitnessapp://auth-callback).
    private var authCallbackUrl by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.takeIf { it.scheme == "fitnessapp" }?.let {
            authCallbackUrl = it.toString()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        authCallbackUrl = intent?.data
            ?.takeIf { it.scheme == "fitnessapp" }?.toString()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Primary,
                    background = Bg,
                    surface = Surface01,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
                    var onboardingDone by remember {
                        mutableStateOf(isOnboardingCompleted(this@MainActivity))
                    }
                    // Existing users who completed onboarding are treated as
                    // logged in, so an update never forces them through Auth.
                    // But after an explicit logout a returning user must log
                    // in again (straight to Google login, no onboarding).
                    var loggedIn by remember {
                        mutableStateOf(
                            isLoggedIn(this@MainActivity) ||
                                (isOnboardingCompleted(this@MainActivity) &&
                                    !hasExplicitlyLoggedOut(this@MainActivity))
                        )
                    }
                    var showSignedOut by remember { mutableStateOf(false) }
                    // Onboarding (incl. 01 Welcome) is first-time only:
                    // returning users (completed before, even logged out)
                    // open Google login directly.
                    var showWelcome by remember {
                        mutableStateOf(!loggedIn && !onboardingDone)
                    }
                    var authError by remember { mutableStateOf<String?>(null) }
                    // Complete Google sign-in when the browser redirects back.
                    LaunchedEffect(authCallbackUrl) {
                        val callback = authCallbackUrl ?: return@LaunchedEffect
                        SupabaseSync.handleOAuthCallback(
                            this@MainActivity, callback
                        ) { success, message ->
                            authCallbackUrl = null
                            if (success) {
                                authError = null
                                showSignedOut = false
                                showWelcome = false
                                loggedIn = true
                                onboardingDone =
                                    isOnboardingCompleted(this@MainActivity)
                            } else {
                                authError = message
                                showSignedOut = false
                                showWelcome = false
                            }
                        }
                    }
                    // Best-effort Supabase sync retry on every launch.
                    LaunchedEffect(Unit) {
                        SupabaseSync.syncOnLaunch(this@MainActivity)
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        when {
                            showSignedOut -> SignedOutScreen(
                                onLogin = {
                                    showSignedOut = false
                                    showWelcome = !onboardingDone
                                }
                            )
                            !loggedIn && showWelcome -> OnboardingWelcomeScreen(
                                onGetStarted = { showWelcome = false },
                                onSkip = { showWelcome = false }
                            )
                            !loggedIn -> AuthFlow(
                                externalError = authError,
                                onAuthenticated = {
                                    showWelcome = false
                                    loggedIn = true
                                    onboardingDone =
                                        isOnboardingCompleted(this@MainActivity)
                                }
                            )
                            !onboardingDone -> OnboardingFlow(
                                // Welcome (01) was already shown before
                                // login, so continue from step 02.
                                startStep = 2,
                                onFinished = { onboardingDone = true }
                            )
                            else -> HomeScreen(
                                initialGoalName = savedHomeGoalName(this@MainActivity),
                                onLogout = {
                                    logOut(this@MainActivity)
                                    loggedIn = false
                                    showSignedOut = true
                                }
                            )
                        }
                        UpdatePrompt()
                    }
                }
            }
        }
    }
}

@Composable
fun HomeScreen(initialGoalName: String? = null, onLogout: () -> Unit = {}) {
    var selectedTab by remember { mutableStateOf(0) }
    val hazeState = remember { HazeState() }
    val context = LocalContext.current
    var goalRefresh by remember { mutableIntStateOf(0) }
    var profileStartNotifications by remember { mutableStateOf(false) }
    // Re-read the saved goal whenever Profile edits it or the tab changes,
    // so the Home badge always reflects the onboarding/profile selection.
    val selectedGoal = remember(goalRefresh, selectedTab) {
        val saved = savedHomeGoalName(context) ?: initialGoalName
        Goals.firstOrNull { it.name == saved } ?: Goals.first()
    }
    // Real local data, re-read after Profile edits / tab changes.
    val profile = remember(goalRefresh, selectedTab) { loadUserProfile(context) }
    val nutrition = remember(profile) {
        computeNutrition(profile, loadNutritionConfig(context))
    }
    val todayWorkout = remember(profile) { todaysSuggestedWorkout(profile.frequency) }
    var completedMeals by remember {
        mutableStateOf(loadCompletedMeals(context))
    }
    var pendingWorkoutDay by remember { mutableStateOf<Int?>(null) }
    var showCalculate by remember { mutableStateOf(false) }
    var consumed by remember { mutableStateOf(loadConsumedNutrition(context)) }

    Box(modifier = Modifier.fillMaxSize().background(Bg)) {
        // Haze source wraps ALL tab content (Home/Meal, Workout, Profile)
        // so the bottom nav blur works on every tab, not just Home.
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
        when (selectedTab) {
            1 -> WorkoutFlow(
                initialSessionDay = pendingWorkoutDay,
                onInitialSessionConsumed = { pendingWorkoutDay = null }
            )
            2 -> MealFlow(onBackToHome = { selectedTab = 0 })
            3 -> ProfileFlow(
                onLogout = onLogout,
                startAtNotifications = profileStartNotifications,
                onDataChanged = { goalRefresh++ }
            )
            // Home (0).
            else -> Column(modifier = Modifier.fillMaxSize()) {
            // Sticky: greeting, notification and date selector stay fixed.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Bg)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp, bottom = 12.dp)
            ) {
                Header(
                    goal = selectedGoal,
                    onAvatarClick = { selectedTab = 3 },
                    onBellClick = {
                        profileStartNotifications = true
                        selectedTab = 3
                    }
                )
                Spacer(Modifier.height(18.dp))
                WeekSelector()
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 112.dp)
            ) {
            WorkoutCard(
                today = todayWorkout,
                durationMin = profile.durationMin,
                onStart = {
                    pendingWorkoutDay = todayWorkout.dayIndex
                    selectedTab = 1
                }
            )
            Spacer(Modifier.height(12.dp))
            GoalProgressCard(goal = selectedGoal, profile = profile, onWeightSaved = { goalRefresh++ })
            Spacer(Modifier.height(12.dp))
            NutritionCard(
                plan = nutrition,
                completedMeals = completedMeals,
                consumed = consumed,
                onCalculate = { showCalculate = true }
            )
            // Next meal section temporarily hidden at Minhaj's request (2026-12-26).
            if (false) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Next meal",
                    color = Color.White,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.16).sp,
                    modifier = Modifier.weight(1f)
                )
                OutlineActionButton(text = "View plan  ›")
            }
            Spacer(Modifier.height(16.dp))
            val mealKcal = mealCalories(nutrition.calorieGoal)
            val meals = listOf(
                Meal("Breakfast", "8:00 AM", "Eggs - Oats - Banana", mealKcal["Breakfast"] ?: 0, false, EmbeddedImages.mealBreakfast),
                Meal("Lunch", "1:00 PM", "Rice - Fish - Vegetable", mealKcal["Lunch"] ?: 0, false, EmbeddedImages.mealLunch),
                Meal("Pre Workout Snacks", "4:30 PM", "Chicken bowl", mealKcal["Pre Workout Snacks"] ?: 0, false, EmbeddedImages.mealSnacks),
                Meal("Dinner", "8:30 PM", "Chicken - Salad - Yogurt", mealKcal["Dinner"] ?: 0, false, EmbeddedImages.mealDinner)
            ).filter { it.mealType !in completedMeals }
            meals.forEach { meal ->
                key(meal.mealType) {
                    MealCard(
                        meal = meal,
                        onDismiss = {
                            completedMeals = completedMeals + meal.mealType
                            saveCompletedMeals(context, completedMeals)
                        }
                    )
                }
            }
            }
            }
            }
        }
        }

        if (showCalculate) {
            CalculateNutritionModal(
                onClose = { showCalculate = false },
                onEaten = { totals ->
                    consumed = addConsumedNutrition(context, totals)
                    showCalculate = false
                }
            )
        }

        BottomNav(
            hazeState = hazeState,
            selectedTab = selectedTab,
            onTabSelected = { profileStartNotifications = false; selectedTab = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun Header(goal: Goal, onAvatarClick: () -> Unit, onBellClick: () -> Unit) {
    // Real display name from Profile (Edit Profile saves "display_name" in
    // the "onboarding" prefs); first name only, Figma default until edited.
    val context = LocalContext.current
    val displayName = context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)
        .getString("display_name", "Rahim Ahmed") ?: "Rahim Ahmed"
    val firstName = displayName.trim().substringBefore(' ').ifBlank { "Rahim" }
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good Morning!"     // 5:00 AM - 11:59 AM
        in 12..16 -> "Good Afternoon!"  // 12:00 PM - 5:00 PM
        in 17..19 -> "Good Evening!"    // 5:00 PM - 8:00 PM
        else -> "Good Night!"           // 8:00 PM - 5:00 AM
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            bitmap = rememberEmbeddedImage(EmbeddedImages.avatar),
            contentDescription = "Profile photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(1.dp, PrimaryPressed, CircleShape)
                .clickable { onAvatarClick() }
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$greeting, $firstName",
                color = Color.White,
                fontSize = 18.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.36).sp,
                maxLines = 1
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(PrimarySoft)
                    .border(1.dp, PrimaryPressed, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${goal.emoji} ${goal.name}",
                    color = Primary,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Surface01)
                .clickable { onBellClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = "Notifications",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun WeekSelector() {
    val today = remember { LocalDate.now() }
    val selectedDate = today
    // Selected date always stays in the middle: 3 days before, 3 days after.
    // Each new day the whole strip shifts one step to the left.
    val windowStart = selectedDate.minusDays(3)
    val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (offset in 0..6) {
            val date = windowStart.plusDays(offset.toLong())
            val selected = date == selectedDate
            val shape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .clip(shape)
                    .background(
                        if (selected) {
                            Brush.verticalGradient(listOf(Primary, Color(0xFF00D4FF)))
                        } else {
                            Brush.verticalGradient(listOf(Surface01, Surface01))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = date.format(dayFormatter),
                        color = if (selected) ProgressTrack else TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Text(
                        text = date.dayOfMonth.toString(),
                        color = if (selected) Bg else Color.White,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkoutCard(today: TodayWorkout, durationMin: Int, onStart: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Surface03)
    ) {
        Image(
            bitmap = rememberEmbeddedImage(EmbeddedImages.workout),
            contentDescription = "Today's workout",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color(0xE61D3038),
                            0.57f to Color(0xE61D3038),
                            0.81f to Color.Transparent,
                            1f to Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (today.isRestDay) "NEXT WORKOUT" else "TODAY’S WORKOUT",
                color = Primary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = today.title,
                color = Color.White,
                fontSize = 18.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.36).sp,
                maxLines = 1
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "$durationMin min  •  ${today.exerciseCount} exercises  •  ${today.totalSets} Set",
                color = Color.White,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
            Spacer(Modifier.height(32.dp))
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Primary, Color(0xFF00D4FF)))
                    )
                    .clickable { onStart() }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Start workout",
                    color = TextInverse,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun NutritionCard(
    plan: NutritionPlan,
    completedMeals: Set<String>,
    consumed: ConsumedNutrition = ConsumedNutrition(),
    onCalculate: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(listOf(Surface02, Color(0xFF0C151A)))
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Nutrition",
                color = Color.White,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.16).sp,
                modifier = Modifier.weight(1f)
            )
            OutlineActionButton(text = "Calculate  ›", onClick = onCalculate)
        }
        // Consumed = completed meals' share of the goal + Calculate entries.
        val mealKcal = mealCalories(plan.calorieGoal)
        val mealConsumedKcal = completedMeals.sumOf { mealKcal[it] ?: 0 }
        val consumedKcal = mealConsumedKcal + consumed.kcal.toInt()
        val mealFraction = if (plan.calorieGoal > 0) {
            mealConsumedKcal.toFloat() / plan.calorieGoal
        } else {
            0f
        }
        val consumedFraction = if (plan.calorieGoal > 0) {
            consumedKcal.toFloat() / plan.calorieGoal
        } else {
            0f
        }
        val proteinConsumed = plan.proteinG * mealFraction + consumed.proteinG
        val carbsConsumed = plan.carbsG * mealFraction + consumed.carbsG
        val fatConsumed = plan.fatG * mealFraction + consumed.fatG
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            KcalRing(
                kcalLeft = (plan.calorieGoal - consumedKcal).coerceAtLeast(0),
                fraction = consumedFraction
            )
            Spacer(Modifier.width(20.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                MacroRow(
                    "Protein",
                    "${proteinConsumed.toInt()} / ${plan.proteinG} g",
                    Color(0xFF00E5FF),
                    if (plan.proteinG > 0) proteinConsumed / plan.proteinG else 0f
                )
                MacroRow(
                    "Carbs",
                    "${carbsConsumed.toInt()} / ${plan.carbsG} g",
                    Color(0xFFC084FC),
                    if (plan.carbsG > 0) carbsConsumed / plan.carbsG else 0f
                )
                MacroRow(
                    "Fat",
                    "${fatConsumed.toInt()} / ${plan.fatG} g",
                    Color(0xFFFFB547),
                    if (plan.fatG > 0) fatConsumed / plan.fatG else 0f
                )
            }
        }
    }
}

@Composable
private fun KcalRing(kcalLeft: Int, fraction: Float) {
    Box(modifier = Modifier.size(106.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = ProgressTrack,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = Primary,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format(Locale.US, "%,d", kcalLeft),
                color = Color.White,
                fontSize = 20.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp
            )
            Text(
                text = "kcal left",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun MacroRow(label: String, value: String, color: Color, fraction: Float) {
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.12).sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.12).sp
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(ProgressTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun OutlineActionButton(text: String, onClick: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, PrimaryPressed, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.12).sp
        )
    }
}

private data class Meal(
    val mealType: String,
    val time: String,
    val name: String,
    val kcal: Int,
    val done: Boolean,
    val image: String
)

@Composable
private fun MealCard(
    meal: Meal,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val cardAlpha = remember { Animatable(1f) }
    val containerHeight = remember { Animatable(112f) }
    var dismissing by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(containerHeight.value.dp)
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = offsetX.value
                alpha = cardAlpha.value
            }
            .clip(RoundedCornerShape(12.dp))
            .background(Surface01)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            bitmap = rememberEmbeddedImage(meal.image),
            contentDescription = meal.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${meal.mealType}  •  ${meal.time}",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.12).sp,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = meal.name,
                color = Color.White,
                fontSize = 16.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.16).sp,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${meal.kcal} kcal",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (meal.done) PrimarySoft else Surface03)
                .clickable {
                    if (!dismissing) {
                        dismissing = true
                        scope.launch {
                            launch {
                                cardAlpha.animateTo(
                                    0f,
                                    tween(durationMillis = 450, easing = FastOutLinearInEasing)
                                )
                            }
                            offsetX.animateTo(
                                1200f,
                                tween(durationMillis = 450, easing = FastOutLinearInEasing)
                            )
                            containerHeight.animateTo(
                                0f,
                                tween(durationMillis = 300, easing = FastOutLinearInEasing)
                            )
                            onDismiss()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Complete meal",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
    }
}

private data class NavItem(val label: String, val icon: ImageVector)

@Composable
private fun BottomNav(
    hazeState: HazeState,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NavItem("Home", Icons.Outlined.Home),
        NavItem("Workout", Icons.Outlined.FitnessCenter),
        NavItem("Meal", Icons.Outlined.Restaurant),
        NavItem("Profile", Icons.Outlined.Person)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(bottom = 16.dp)
            .clip(RoundedCornerShape(999.dp))
            .hazeEffect(hazeState) {
                blurRadius = 24.dp
                backgroundColor = Surface02
                tints = listOf(HazeTint(Surface02.copy(alpha = 0.55f)))
                noiseFactor = 0.05f
            }
            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(999.dp))
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onTabSelected(index) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (selected) Primary else TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        color = if (selected) Primary else TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// In-app update: checks GitHub Releases on launch. When a newer version is
// published, the user taps Update, the APK downloads, and Android shows the
// install confirmation. Publishing a release tagged v<versionName> with the
// APK attached is all that is needed to ship an update.
// ---------------------------------------------------------------------------

private data class UpdateInfo(val versionName: String, val downloadUrl: String)

@Composable
private fun UpdatePrompt() {
    val context = LocalContext.current
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var dismissed by remember { mutableStateOf(false) }

    // Check on launch and every time the app returns to the foreground.
    var checkKey by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) checkKey++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(checkKey) {
        if (checkKey > 0) {
            dismissed = false
            checkForUpdate(context) { info -> update = info }
        }
    }

    val info = update
    if (info != null && !dismissed) {
        AlertDialog(
            onDismissRequest = { if (!downloading) dismissed = true },
            containerColor = Surface02,
            title = {
                Text(
                    text = "Update available",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column {
                    Text(
                        text = if (downloading) {
                            "Downloading version ${info.versionName}... $downloadProgress%"
                        } else {
                            "Version ${info.versionName} is ready. Update now?"
                        },
                        color = TextSecondary
                    )
                    if (downloading) {
                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress / 100f },
                            color = Primary,
                            trackColor = ProgressTrack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !downloading,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                            !context.packageManager.canRequestPackageInstalls()
                        ) {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        } else {
                            downloading = true
                            downloadProgress = 0
                            downloadAndInstall(
                                context,
                                info.downloadUrl,
                                onProgress = { downloadProgress = it }
                            ) {
                                downloading = false
                            }
                        }
                    }
                ) {
                    Text(text = "Update", color = Primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !downloading,
                    onClick = { dismissed = true }
                ) {
                    Text(text = "Later", color = TextSecondary)
                }
            }
        )
    }
}

private fun checkForUpdate(context: Context, onResult: (UpdateInfo?) -> Unit) {
    Thread {
        var info: UpdateInfo? = null
        // Two attempts; uses the releases/latest redirect instead of the
        // GitHub API, which rate-limits unauthenticated requests per IP
        // and silently hid updates.
        for (attempt in 1..2) {
            info = try {
                val connection = URL(
                    "https://github.com/doloncj193-bit/Fitness-App/releases/latest"
                ).openConnection() as HttpURLConnection
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("User-Agent", "FitnessApp")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                val location = connection.getHeaderField("Location") ?: ""
                connection.disconnect()
                // Location looks like .../releases/tag/v2.6
                val latest = location.substringAfterLast("/tag/v", "")
                    .substringBefore("?").trim()
                val current = context.packageManager
                    .getPackageInfo(context.packageName, 0).versionName ?: "0"
                if (latest.isNotEmpty() && isNewerVersion(latest, current)) {
                    UpdateInfo(
                        latest,
                        "https://github.com/doloncj193-bit/Fitness-App" +
                            "/releases/download/v$latest/FitnessApp-debug.apk"
                    )
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
            if (info != null) break
            if (attempt == 1) Thread.sleep(3000)
        }
        Handler(Looper.getMainLooper()).post { onResult(info) }
    }.start()
}

private fun isNewerVersion(latest: String, current: String): Boolean {
    val latestParts = latest.split(".").map { it.toIntOrNull() ?: 0 }
    val currentParts = current.split(".").map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(latestParts.size, currentParts.size)) {
        val l = latestParts.getOrElse(i) { 0 }
        val c = currentParts.getOrElse(i) { 0 }
        if (l != c) return l > c
    }
    return false
}

private fun downloadAndInstall(
    context: Context,
    url: String,
    onProgress: (Int) -> Unit,
    onDone: () -> Unit
) {
    Thread {
        try {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apk = File(dir, "FitnessApp-update.apk")
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "FitnessApp")
            connection.connectTimeout = 15000
            connection.readTimeout = 60000
            val totalBytes = connection.contentLengthLong
            var downloadedBytes = 0L
            var lastReported = -1
            connection.inputStream.use { input ->
                apk.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0) {
                            val percent = (downloadedBytes * 100 / totalBytes).toInt()
                            if (percent != lastReported) {
                                lastReported = percent
                                Handler(Looper.getMainLooper()).post {
                                    onProgress(percent)
                                }
                            }
                        }
                    }
                }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apk
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            Handler(Looper.getMainLooper()).post {
                context.startActivity(intent)
                onDone()
            }
        } catch (e: Exception) {
            Handler(Looper.getMainLooper()).post { onDone() }
        }
    }.start()
}

// ---------------------------------------------------------------------------
// Goal badge and Goal Progress section (real weight-log progress).
// ---------------------------------------------------------------------------

private data class Goal(val name: String, val emoji: String)

private val Goals = listOf(
    Goal("Weight Loss", "🎯"),
    Goal("Muscle Gain", "💪"),
    Goal("Weight Gain", "⚖️"),
    Goal("Stay Fit", "🏃"),
    Goal("Flexibility", "🧘"),
    Goal("Maintain Weight", "⚡")
)

private data class GoalProgress(
    val title: String,
    val detail: String,
    val subDetail: String,
    val fraction: Float
)

/**
 * Real goal progress: starting (first input) -> current -> target.
 * e.g. 96 kg -> 80 kg, current 92: 4 kg lost, 12 kg to go.
 */
@Composable
private fun rememberGoalProgress(goal: Goal, profile: UserProfile): GoalProgress {
    val context = LocalContext.current
    return remember(goal, profile) {
        val startKg = ensureStartingWeight(context)
        val currentKg = profile.weightKg
        val targetKg = profile.targetKg
        when (goal.name) {
            "Weight Loss" -> {
                val lost = startKg - currentKg
                val total = startKg - targetKg
                val remaining = currentKg - targetKg
                GoalProgress(
                    title = "${formatKg(startKg)} kg → ${formatKg(targetKg)} kg",
                    detail = when {
                        remaining > 0f -> "${formatKg(remaining)} kg to go"
                        remaining == 0f -> "Target reached 🎉"
                        else -> "${formatKg(-remaining)} kg past target"
                    },
                    subDetail = when {
                        lost > 0f -> "Current ${formatKg(currentKg)} kg · ${formatKg(lost)} kg lost"
                        lost < 0f -> "Current ${formatKg(currentKg)} kg · ${formatKg(-lost)} kg gained"
                        else -> "Current ${formatKg(currentKg)} kg · Just started"
                    },
                    fraction = when {
                        total > 0f -> lost / total
                        currentKg <= targetKg -> 1f
                        else -> 0f
                    }.coerceIn(0f, 1f)
                )
            }
            "Weight Gain", "Muscle Gain" -> {
                val gained = currentKg - startKg
                val total = targetKg - startKg
                val remaining = targetKg - currentKg
                GoalProgress(
                    title = "${formatKg(startKg)} kg → ${formatKg(targetKg)} kg",
                    detail = when {
                        remaining > 0f -> "${formatKg(remaining)} kg to go"
                        remaining == 0f -> "Target reached 🎉"
                        else -> "${formatKg(-remaining)} kg past target"
                    },
                    subDetail = when {
                        gained > 0f -> "Current ${formatKg(currentKg)} kg · ${formatKg(gained)} kg gained"
                        gained < 0f -> "Current ${formatKg(currentKg)} kg · ${formatKg(-gained)} kg lost"
                        else -> "Current ${formatKg(currentKg)} kg · Just started"
                    },
                    fraction = when {
                        total > 0f -> gained / total
                        currentKg >= targetKg -> 1f
                        else -> 0f
                    }.coerceIn(0f, 1f)
                )
            }
            "Stay Fit", "Flexibility" -> {
                val completions = loadWorkoutCompletions(context)
                val week = currentWeekDays()
                val done = week.count { it in completions }
                GoalProgress(
                    title = "Weekly Workouts",
                    detail = "$done/${profile.frequency} completed",
                    subDetail = "Current ${formatKg(currentKg)} kg",
                    fraction = if (profile.frequency > 0) {
                        done.toFloat() / profile.frequency
                    } else {
                        0f
                    }.coerceIn(0f, 1f)
                )
            }
            else -> { // Maintain Weight: full inside a ±2 kg range of target
                val diff = kotlin.math.abs(currentKg - targetKg)
                GoalProgress(
                    title = "${formatKg(startKg)} kg → ${formatKg(targetKg)} kg",
                    detail = if (diff <= 2f) "On target" else "${formatKg(diff)} kg from target",
                    subDetail = "Current ${formatKg(currentKg)} kg · Target ${formatKg(targetKg - 2f)}–${formatKg(targetKg + 2f)} kg",
                    fraction = (1f - (diff - 2f).coerceAtLeast(0f) / 10f).coerceIn(0f, 1f)
                )
            }
        }
    }
}

@Composable
private fun GoalProgressCard(goal: Goal, profile: UserProfile, onWeightSaved: () -> Unit = {}) {
    val progress = rememberGoalProgress(goal, profile)
    val context = LocalContext.current
    var showWeightDialog by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(listOf(Surface02, Color(0xFF0C151A)))
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Goal Progress",
                color = Color.White,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.16).sp,
                modifier = Modifier.weight(1f)
            )
            OutlineActionButton(text = "Input current weight  ›", onClick = { showWeightDialog = true })
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = progress.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = progress.detail,
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ProgressTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.fraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Primary, Color(0xFF00D4FF)))
                    )
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${(progress.fraction * 100).toInt()}% of goal",
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = progress.subDetail,
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
    }
    if (showWeightDialog) {
        WeightInputDialog(
            initialKg = profile.weightKg,
            onDismiss = { showWeightDialog = false },
            onSave = { kg ->
                recordCurrentWeight(context, kg)
                showWeightDialog = false
                onWeightSaved()
            }
        )
    }
}

@Composable
private fun WeightInputDialog(initialKg: Float, onDismiss: () -> Unit, onSave: (Float) -> Unit) {
    var text by remember { mutableStateOf(formatKg(initialKg)) }
    val parsed = text.toDoubleOrNull()
    val valid = parsed != null && parsed in 30.0..300.0
    fun step(delta: Double) {
        val cur = text.toDoubleOrNull() ?: initialKg.toDouble()
        val next = (cur + delta).coerceIn(30.0, 300.0)
        text = if (next % 1.0 == 0.0) next.toInt().toString() else String.format("%.1f", next)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface02,
        title = { Text("Input current weight", color = Color.White, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape)
                            .background(Surface03).clickable { step(-0.5) },
                        contentAlignment = Alignment.Center
                    ) { Text("−", color = Color.White, fontSize = 22.sp) }
                    Spacer(Modifier.width(12.dp))
                    Row(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(Surface01)
                            .border(1.dp, if (valid || text.isEmpty()) ProgressTrack else Color(0xFFFF6B6B), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = text,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1 && filtered.length <= 6) text = filtered
                            },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                            cursorBrush = SolidColor(Primary),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        Text("kg", color = TextSecondary, fontSize = 14.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape)
                            .background(Surface03).clickable { step(0.5) },
                        contentAlignment = Alignment.Center
                    ) { Text("+", color = Color.White, fontSize = 22.sp) }
                }
                if (!valid && text.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Enter a weight between 30 and 300 kg", color = Color(0xFFFF6B6B), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { parsed?.let { onSave(roundKg(it.toFloat())) } }
            ) { Text("Save", color = if (valid) Primary else TextSecondary, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

// ---- Calculate Nutrition flow (Figma section 145:4035) ----

private data class CalcEntry(val food: FoodItem? = null, val gramsText: String = "100")

@Composable
private fun CalculateNutritionModal(
    onClose: () -> Unit,
    onEaten: (ConsumedNutrition) -> Unit
) {
    val context = LocalContext.current
    var foods by remember { mutableStateOf(loadFoods(context)) }
    var entries by remember { mutableStateOf(listOf(CalcEntry())) }
    var picking by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        SupabaseSync.fetchFoods(context) { foods = it }
    }

    val selected = entries.filter { it.food != null }
    val totals = selected.fold(ConsumedNutrition()) { acc, entry ->
        val grams = entry.gramsText.toFloatOrNull() ?: 0f
        if (grams > 0f) acc + nutritionFor(entry.food!!, grams) else acc
    }
    val canSubmit = selected.any { (it.gramsText.toFloatOrNull() ?: 0f) > 0f }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAD000000))
            .clickable { onClose() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Surface01)
                .clickable { }
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            if (picking) {
                FoodSearchContent(
                    foods = foods,
                    onClose = { picking = false },
                    onPick = { food ->
                        val idx = entries.indexOfFirst { it.food == null }
                        entries = if (idx >= 0) {
                            entries.mapIndexed { i, e ->
                                if (i == idx) e.copy(food = food) else e
                            } + CalcEntry()
                        } else {
                            entries + CalcEntry(food = food) + CalcEntry()
                        }
                        picking = false
                    }
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Calculate Nutrition",
                        color = Color.White,
                        fontSize = 20.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    CalcCloseButton(onClose)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Add the foods you ate and enter each quantity.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier.fillMaxWidth().height(1.dp).background(ProgressTrack)
                )
                Spacer(Modifier.height(16.dp))

                // Selected foods, numbered, quantity editable, remove icon.
                entries.withIndex().filter { it.value.food != null }
                    .forEachIndexed { index, indexed ->
                    val realIndex = indexed.index
                    val entry = indexed.value
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}. ${entry.food!!.name}",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        CalcQuantityField(
                            value = entry.gramsText,
                            width = 64.dp,
                            onChange = { v ->
                                entries = entries.mapIndexed { i, e ->
                                    if (i == realIndex) e.copy(gramsText = v) else e
                                }
                            }
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("gm", color = TextSecondary, fontSize = 13.sp)
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    entries = entries.filterIndexed { i, _ ->
                                        i != realIndex
                                    }.ifEmpty { listOf(CalcEntry()) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove ${entry.food.name}",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (selected.isNotEmpty()) Spacer(Modifier.height(12.dp))

                // New empty entry card (FOOD dropdown + QUANTITY).
                val pendingIndex = entries.indexOfFirst { it.food == null }
                if (pendingIndex >= 0) {
                    val pending = entries[pendingIndex]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Surface02)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "FOOD",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF091419))
                                .border(1.dp, Color(0xFF29404A), RoundedCornerShape(8.dp))
                                .clickable { picking = true }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Select food",
                                color = TextSecondary,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "QUANTITY",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CalcQuantityField(
                                value = pending.gramsText,
                                width = 96.dp,
                                onChange = { v ->
                                    entries = entries.mapIndexed { i, e ->
                                        if (i == pendingIndex) {
                                            e.copy(gramsText = v)
                                        } else {
                                            e
                                        }
                                    }
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("gm", color = TextSecondary, fontSize = 14.sp)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // Add another food (unlimited).
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, PrimaryPressed, RoundedCornerShape(10.dp))
                        .clickable {
                            if (entries.none { it.food == null }) {
                                entries = entries + CalcEntry()
                            } else {
                                picking = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Add another food",
                        color = Primary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Add every item you ate. Quantities are entered in grams.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                if (canSubmit) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Total: ${totals.kcal.toInt()} kcal · " +
                            "Protein ${totals.proteinG.toInt()}g · " +
                            "Carbs ${totals.carbsG.toInt()}g · " +
                            "Fat ${totals.fatG.toInt()}g",
                        color = Primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (canSubmit) Primary else ProgressTrack)
                        .clickable(enabled = canSubmit) { onEaten(totals) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Eaten Already",
                        color = if (canSubmit) TextInverse else TextSecondary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CalcCloseButton(onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Surface02)
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close",
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun CalcQuantityField(
    value: String,
    width: androidx.compose.ui.unit.Dp,
    onChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF091419))
            .border(1.dp, Color(0xFF29404A), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = { input ->
                onChange(input.filter { it.isDigit() || it == '.' }.take(6))
            },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
            cursorBrush = SolidColor(Primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun FoodSearchContent(
    foods: List<FoodItem>,
    onClose: () -> Unit,
    onPick: (FoodItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All foods") }
    val shown = foods.filter { food ->
        val matchesQuery = query.isBlank() ||
            food.name.contains(query.trim(), ignoreCase = true)
        val matchesFilter = when (filter) {
            "High protein" -> food.proteinPer100 >= 15f
            "Low carb" -> food.carbsPer100 <= 10f
            else -> true
        }
        matchesQuery && matchesFilter
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Select a food",
            color = Color.White,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        CalcCloseButton(onClose)
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Search the food",
        color = TextSecondary,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
    Spacer(Modifier.height(16.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF091419))
            .border(1.dp, Color(0xFF29404A), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Search rice, fish, chicken, beef...",
                    color = TextSecondary,
                    fontSize = 15.sp
                )
            }
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                cursorBrush = SolidColor(Primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("All foods", "High protein", "Low carb").forEach { pill ->
            val active = filter == pill
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) Primary else Surface02)
                    .clickable { filter = pill }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pill,
                    color = if (active) TextInverse else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 320.dp)
            .verticalScroll(rememberScrollState())
    ) {
        if (shown.isEmpty()) {
            Text(
                text = "No food found",
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }
        shown.forEach { food ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onPick(food) }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = food.name,
                    color = Color.White,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${food.kcalPer100.toInt()} kcal / 100g",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}
