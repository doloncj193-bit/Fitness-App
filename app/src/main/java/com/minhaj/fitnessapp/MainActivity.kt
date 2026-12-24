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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.graphics.vector.ImageVector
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
    override fun onCreate(savedInstanceState: Bundle?) {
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
                    var loggedIn by remember {
                        mutableStateOf(
                            isLoggedIn(this@MainActivity) ||
                                isOnboardingCompleted(this@MainActivity)
                        )
                    }
                    var showSignedOut by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxSize()) {
                        when {
                            showSignedOut -> SignedOutScreen(
                                onLogin = { showSignedOut = false }
                            )
                            !loggedIn -> AuthFlow(
                                onAuthenticated = { loggedIn = true }
                            )
                            !onboardingDone -> OnboardingFlow(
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

    Box(modifier = Modifier.fillMaxSize().background(Bg)) {
        when (selectedTab) {
            1 -> WorkoutFlow()
            3 -> ProfileFlow(
                onLogout = onLogout,
                startAtNotifications = profileStartNotifications,
                onDataChanged = { goalRefresh++ }
            )
            // Home (0) and Meal (2, no Figma design yet) show the Home content.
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
                    .hazeSource(hazeState)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 112.dp)
            ) {
            WorkoutCard()
            Spacer(Modifier.height(12.dp))
            NutritionCard()
            Spacer(Modifier.height(12.dp))
            GoalProgressCard(goal = selectedGoal)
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
            var meals by remember {
                mutableStateOf(
                    listOf(
                        Meal("Breakfast", "8:00 AM", "Eggs - Oats - Banana", "480 kcal", false, EmbeddedImages.mealBreakfast),
                        Meal("Lunch", "1:00 PM", "Rice - Fish - Vegetable", "480 kcal", false, EmbeddedImages.mealLunch),
                        Meal("Pre Workout Snacks", "4:30 PM", "Chicken bowl", "480 kcal", false, EmbeddedImages.mealSnacks),
                        Meal("Dinner", "8:30 PM", "Chicken - Salad - Yogurt", "480 kcal", false, EmbeddedImages.mealDinner)
                    )
                )
            }
            meals.forEach { meal ->
                key(meal.mealType) {
                    MealCard(
                        meal = meal,
                        onDismiss = { meals = meals - meal }
                    )
                }
            }
            }
            }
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
                text = "$greeting, Rahim",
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
private fun WorkoutCard() {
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
                text = "TODAY’S WORKOUT",
                color = Primary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Chest, Shoulder, Triceps",
                color = Color.White,
                fontSize = 18.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.36).sp,
                maxLines = 1
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "35 min  •  12 exercises  •  48 Set",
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
                    .clickable { }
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
private fun NutritionCard() {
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
            OutlineActionButton(text = "Calculate  ›")
        }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            KcalRing()
            Spacer(Modifier.width(20.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                MacroRow("Protein", "25 / 140 g", Color(0xFF00E5FF))
                MacroRow("Carbs", "53 / 225 g", Color(0xFFC084FC))
                MacroRow("Fat", "12 / 60 g", Color(0xFFFFB547))
            }
        }
    }
}

@Composable
private fun KcalRing() {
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
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "1,580",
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
private fun MacroRow(label: String, value: String, color: Color) {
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
            // Completed width is 33dp for every macro in the Figma frame.
            Box(
                modifier = Modifier
                    .width(33.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun OutlineActionButton(text: String) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, PrimaryPressed, RoundedCornerShape(8.dp))
            .clickable { }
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
    val kcal: String,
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
                text = meal.kcal,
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
// Goal badge, Goal Progress section and Goal Details dialog.
// ---------------------------------------------------------------------------

private data class Goal(
    val name: String,
    val emoji: String,
    val progressTitle: String,
    val progressDetail: String,
    val fraction: Float
)

private val Goals = listOf(
    Goal("Weight Loss", "🎯", "82 kg → 75 kg", "3 kg lost", 3f / 7f),
    Goal("Muscle Gain", "💪", "Strength Progress", "Personal Records", 0.6f),
    Goal("Weight Gain", "⚖️", "55 kg → 65 kg", "2 kg gained", 0.2f),
    Goal("Stay Fit", "🏃", "Weekly Workouts", "4/5 completed", 0.8f),
    Goal("Flexibility", "🧘", "Mobility Progress", "Sessions Completed", 0.5f),
    Goal("Maintain Weight", "⚡", "Current Weight", "Target Range", 0.9f)
)

@Composable
private fun GoalProgressCard(goal: Goal) {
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
            Text(
                text = "${goal.emoji} ${goal.name}",
                color = Primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = goal.progressTitle,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = goal.progressDetail,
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
                    .fillMaxWidth(goal.fraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Primary, Color(0xFF00D4FF)))
                    )
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${(goal.fraction * 100).toInt()}% of goal",
            color = TextSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun GoalDetailsDialog(
    selectedGoal: Goal,
    onGoalSelected: (Goal) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface02,
        title = {
            Text(
                text = "Goal Details",
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column {
                Text(
                    text = "${selectedGoal.emoji} ${selectedGoal.name}",
                    color = Primary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${selectedGoal.progressTitle} · ${selectedGoal.progressDetail}",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Change goal",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Goals.forEach { goal ->
                    val selected = goal == selectedGoal
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) PrimarySoft else Surface01)
                            .border(
                                1.dp,
                                if (selected) PrimaryPressed else Surface03,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onGoalSelected(goal) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "${goal.emoji}  ${goal.name}",
                            color = if (selected) Primary else Color.White,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Done", color = Primary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
