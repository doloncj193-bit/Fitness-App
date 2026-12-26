package com.minhaj.fitnessapp

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

// Profile-local tokens (same values as MainActivity / Onboarding design tokens).
private val PBg = Color(0xFF050C10)
private val PSurface01 = Color(0xFF101A20)
private val PSurface02 = Color(0xFF16242B)
private val PSurface03 = Color(0xFF1D3038)
private val PPrimary = Color(0xFF00F5EE)
private val PPrimaryPressed = Color(0xFF00BDB8)
private val PPrimarySoft = Color(0xFF003D40)
private val PSelectedBg = Color(0xFF0B2D31)
private val PTextSecondary = Color(0xFFB4BEC7)
private val PProgressTrack = Color(0xFF35464F)
private val PTextInverse = Color(0xFF041012)
private val PDivider = Color(0xFF26373F)
private val PDanger = Color(0xFFFF8587)
private val PGradientEnd = Color(0xFF00CCFF)

private const val P_PREFS = "onboarding"
private const val P_SETTINGS_PREFS = "settings"

private val PMonthNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

private val PAllergyOptions = listOf(
    "Milk", "Eggs", "Peanuts", "Tree nuts", "Wheat",
    "Soy", "Fish", "Shellfish", "Other", "None"
)

private enum class PRoute {
    Main, Personal, FitnessGoals, Progress, WorkoutPrefs, MealPrefs,
    Settings, Notifications, Units, Privacy, Help,
    EditProfile, EditGender, EditDob, EditHeight, EditWeight, EditStartingWeight,
    EditGoal, EditTarget, EditLevel, EditLocation, EditFrequency,
    EditDuration, EditMealPlan, EditAllergies
}

/** Real saved profile values from the "onboarding" SharedPreferences. */
private class PData {
    var displayName by mutableStateOf("Rahim Ahmed")
    var gender by mutableStateOf("Male")
    var dob by mutableStateOf("22 Jun 1998")
    var heightCm by mutableIntStateOf(178)
    var weightKg by mutableStateOf(72f)
    var startingWeightKg by mutableStateOf(72f)
    var goal by mutableStateOf("Build muscle")
    var targetKg by mutableStateOf(76f)
    var level by mutableStateOf("Intermediate")
    var location by mutableStateOf("Both")
    var frequency by mutableIntStateOf(4)
    var durationMin by mutableIntStateOf(40)
    var mealPlan by mutableStateOf("Everyday Balance")
    var allergies by mutableStateOf("None")

    fun load(prefs: SharedPreferences) {
        displayName = prefs.getString("display_name", "Rahim Ahmed") ?: "Rahim Ahmed"
        gender = prefs.getString("gender", "Male") ?: "Male"
        dob = prefs.getString("dob", "22 Jun 1998") ?: "22 Jun 1998"
        heightCm = prefs.getInt("height_cm", 178)
        weightKg = prefs.getWeightKg("weight_kg", 72f)
        startingWeightKg = prefs.getWeightKg("starting_weight_kg", weightKg)
        goal = prefs.getString("goal", "Build muscle") ?: "Build muscle"
        targetKg = prefs.getWeightKg("target_kg", 76f)
        level = prefs.getString("level", "Intermediate") ?: "Intermediate"
        location = prefs.getString("location", "Both") ?: "Both"
        frequency = prefs.getInt("frequency", 4)
        durationMin = prefs.getInt("duration_min", 40)
        mealPlan = prefs.getString("meal_plan", "Everyday Balance") ?: "Everyday Balance"
        allergies = prefs.getString("allergies", "None") ?: "None"
    }
}

/** Toggles / units persisted in the "settings" SharedPreferences. */
private class PSettings {
    var notifWorkout by mutableStateOf(true)
    var notifMeal by mutableStateOf(true)
    var notifStreaks by mutableStateOf(true)
    var notifWeekly by mutableStateOf(false)
    var heightUnit by mutableStateOf("cm")
    var weightUnit by mutableStateOf("kg")
    var appLock by mutableStateOf(false)
    var hidePreviews by mutableStateOf(false)
    var shareActivity by mutableStateOf(false)

    fun load(prefs: SharedPreferences) {
        notifWorkout = prefs.getBoolean("notif_workout", true)
        notifMeal = prefs.getBoolean("notif_meal", true)
        notifStreaks = prefs.getBoolean("notif_streaks", true)
        notifWeekly = prefs.getBoolean("notif_weekly", false)
        heightUnit = prefs.getString("height_unit", "cm") ?: "cm"
        weightUnit = prefs.getString("weight_unit", "kg") ?: "kg"
        appLock = prefs.getBoolean("app_lock", false)
        hidePreviews = prefs.getBoolean("hide_notification_previews", false)
        shareActivity = prefs.getBoolean("share_activity", false)
    }
}

private fun pHomeGoal(goal: String): String = when (goal) {
    "Lose weight" -> "Weight Loss"
    "Gain weight" -> "Weight Gain"
    "Maintain weight" -> "Maintain Weight"
    else -> "Muscle Gain"
}

private fun pFtText(heightCm: Int): String {
    val totalInches = (heightCm / 2.54).roundToInt()
    return "${totalInches / 12}' ${totalInches % 12}\""
}

private fun pLbs(kg: Float): String = formatKg(kg * 2.20462f)

private fun pHeightText(data: PData, settings: PSettings): String =
    if (settings.heightUnit == "ft") pFtText(data.heightCm) else "${data.heightCm} cm"

private fun pWeightText(kg: Float, settings: PSettings): String =
    if (settings.weightUnit == "lbs") "${pLbs(kg)} lbs" else "${formatKg(kg)} kg"

private fun pCalorieGoal(data: PData): Int = computeNutrition(
    UserProfile(
        gender = data.gender,
        dob = data.dob,
        heightCm = data.heightCm,
        weightKg = data.weightKg,
        goal = data.goal,
        targetKg = data.targetKg,
        level = data.level,
        frequency = data.frequency,
        durationMin = data.durationMin,
        mealPlan = data.mealPlan
    )
).calorieGoal

/**
 * Profile tab flow: main profile, account/preference sub-screens, settings
 * sub-screens and all Edit screens, with an internal navigation stack.
 * Does not render a bottom nav — the coordinator's tab bar overlays it.
 */
@Composable
fun ProfileFlow(
    onLogout: () -> Unit,
    startAtNotifications: Boolean = false,
    onDataChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(P_PREFS, Context.MODE_PRIVATE) }
    val settingsPrefs = remember {
        context.getSharedPreferences(P_SETTINGS_PREFS, Context.MODE_PRIVATE)
    }
    val data = remember {
        ensureStartingWeight(context)
        PData().apply { load(prefs) }
    }
    val settings = remember { PSettings().apply { load(settingsPrefs) } }
    var stack by remember { mutableStateOf(listOf(PRoute.Main)) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        data.load(prefs)
        settings.load(settingsPrefs)
    }
    LaunchedEffect(startAtNotifications) {
        if (startAtNotifications) stack = listOf(PRoute.Main, PRoute.Notifications)
    }

    fun push(route: PRoute) {
        stack = stack + route
    }

    fun pop() {
        if (stack.size > 1) stack = stack.dropLast(1)
    }

    // At the root, system back does nothing — the tab bar handles leaving.
    BackHandler { pop() }

    fun saveAndPop(block: (SharedPreferences.Editor) -> Unit) {
        prefs.edit().apply(block).apply()
        data.load(prefs)
        SupabaseSync.pushAll(context)
        onDataChanged()
        pop()
    }

    fun saveSetting(block: (SharedPreferences.Editor) -> Unit) {
        settingsPrefs.edit().apply(block).apply()
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = PSurface02,
            title = {
                Text(
                    text = "Log out of your account?",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "You’ll need to sign in again to see your plan.",
                    color = PTextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogout()
                }) {
                    Text(text = "Log out", color = PDanger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(text = "Cancel", color = PTextSecondary)
                }
            }
        )
    }

    when (stack.last()) {
        PRoute.Main -> PProfileMain(
            data = data,
            settings = settings,
            onOpen = { push(it) },
            onLogoutClick = { showLogoutDialog = true }
        )
        PRoute.Personal -> PPersonalScreen(
            data = data,
            settings = settings,
            onBack = { pop() },
            onOpen = { push(it) }
        )
        PRoute.FitnessGoals -> PFitnessGoalsScreen(
            data = data,
            settings = settings,
            onBack = { pop() },
            onOpen = { push(it) }
        )
        PRoute.Progress -> PProgressScreen(data = data, onBack = { pop() })
        PRoute.WorkoutPrefs -> PWorkoutPrefsScreen(
            data = data,
            onBack = { pop() },
            onOpen = { push(it) }
        )
        PRoute.MealPrefs -> PMealPrefsScreen(
            data = data,
            onBack = { pop() },
            onOpen = { push(it) }
        )
        PRoute.Settings -> PSettingsScreen(
            onBack = { pop() },
            onOpen = { push(it) },
            onLogoutClick = { showLogoutDialog = true }
        )
        PRoute.Notifications -> PNotificationsScreen(
            settings = settings,
            onBack = { pop() },
            onSave = { saveSetting(it) }
        )
        PRoute.Units -> PUnitsScreen(
            settings = settings,
            onBack = { pop() },
            onSave = { saveSetting(it) }
        )
        PRoute.Privacy -> PPrivacyScreen(
            settings = settings,
            onBack = { pop() },
            onSave = { saveSetting(it) }
        )
        PRoute.Help -> PHelpScreen(onBack = { pop() }, onOpen = { push(it) })
        PRoute.EditProfile -> PEditProfileScreen(
            initialName = data.displayName,
            onBack = { pop() },
            onSave = { name -> saveAndPop { it.putString("display_name", name) } }
        )
        PRoute.EditGender -> PEditOptionsScreen(
            title = "Gender",
            question = "What’s your gender?",
            subtitle = "Choose the option that fits you best.",
            options = listOf(
                Triple("👨", "Male", null),
                Triple("👩", "Female", null),
                Triple("🧑", "Other", null),
                Triple("🤐", "Prefer not to say", null)
            ),
            initial = data.gender,
            onBack = { pop() },
            onDone = { saveAndPop { e -> e.putString("gender", it) } }
        )
        PRoute.EditDob -> PEditDobScreen(
            initialDob = data.dob,
            onBack = { pop() },
            onDone = { saveAndPop { e -> e.putString("dob", it) } }
        )
        PRoute.EditHeight -> PEditHeightScreen(
            initialCm = data.heightCm,
            initialUnit = settings.heightUnit,
            onBack = { pop() },
            onDone = { saveAndPop { e -> e.putInt("height_cm", it) } }
        )
        PRoute.EditWeight -> PEditWeightScreen(
            title = "Current weight",
            question = "What do you weigh?",
            subtitle = "Updates your profile, goal progress and nutrition.",
            initialKg = data.weightKg,
            initialUnit = settings.weightUnit,
            onBack = { pop() },
            onDone = { kg ->
                recordCurrentWeight(context, kg)
                saveAndPop { e -> e.putFloat("weight_kg", kg) }
            }
        )
        PRoute.EditStartingWeight -> PEditWeightScreen(
            title = "Input weight",
            question = "What was your starting weight?",
            subtitle = "Your first input weight. Goal progress is measured from here.",
            initialKg = data.startingWeightKg,
            initialUnit = settings.weightUnit,
            onBack = { pop() },
            onDone = { kg ->
                setStartingWeight(context, kg)
                saveAndPop { e -> e.putFloat("starting_weight_kg", kg) }
            }
        )
        PRoute.EditGoal -> PEditOptionsScreen(
            title = "Fitness goal",
            question = "What’s your main goal?",
            subtitle = "Pick one focus for your workouts and meals.",
            options = listOf(
                Triple("🎯", "Lose weight", "Focus on reducing body weight."),
                Triple("⚖️", "Gain weight", "Work toward a higher weight."),
                Triple("🧘", "Maintain weight", "Keep your weight steady."),
                Triple("💪", "Build muscle", "Prioritize strength and muscle growth.")
            ),
            initial = data.goal,
            onBack = { pop() },
            onDone = { goal ->
                saveAndPop { e ->
                    e.putString("goal", goal)
                    e.putString("home_goal", pHomeGoal(goal))
                }
            }
        )
        PRoute.EditTarget -> PEditWeightScreen(
            title = "Target weight",
            question = "What’s your target weight?",
            subtitle = "Choose a target you can update as you go.",
            initialKg = data.targetKg,
            initialUnit = settings.weightUnit,
            onBack = { pop() },
            onDone = { saveAndPop { e -> e.putFloat("target_kg", it) } }
        )
        PRoute.EditLevel -> PEditOptionsScreen(
            title = "Fitness level",
            question = "How experienced are you?",
            subtitle = "We’ll match the exercises to your experience.",
            options = listOf(
                Triple("🌱", "Beginner", "I’m new to structured workouts."),
                Triple("🔥", "Intermediate", "I train regularly and know the basics."),
                Triple("🏆", "Advanced", "I’m comfortable with complex routines.")
            ),
            initial = data.level,
            onBack = { pop() },
            onDone = { saveAndPop { e -> e.putString("level", it) } }
        )
        PRoute.EditLocation -> PEditOptionsScreen(
            title = "Workout location",
            question = "Where do you work out?",
            subtitle = "We’ll suggest workouts that fit your space.",
            options = listOf(
                Triple("🏠", "Home", "I train in my own space."),
                Triple("🏋️", "Gym", "I use a gym or fitness studio."),
                Triple("🔀", "Both", "I switch between home and the gym.")
            ),
            initial = data.location,
            onBack = { pop() },
            onDone = { saveAndPop { e -> e.putString("location", it) } }
        )
        PRoute.EditFrequency -> PEditFrequencyScreen(
            initial = data.frequency,
            onBack = { pop() },
            onDone = { saveAndPop { e -> e.putInt("frequency", it) } }
        )
        PRoute.EditDuration -> PEditDurationScreen(
            initial = data.durationMin,
            onBack = { pop() },
            onDone = { saveAndPop { e -> e.putInt("duration_min", it) } }
        )
        PRoute.EditMealPlan -> PEditOptionsScreen(
            title = "Meal plan",
            question = "Choose your meal plan",
            subtitle = "Pick the plan that matches your goal.",
            options = listOf(
                Triple("🥗", "Light & Lean", "Lower-calorie meals to support fat loss."),
                Triple("🍽️", "Everyday Balance", "Balanced meals for steady energy."),
                Triple("🍗", "Extra Fuel", "Higher-calorie, protein-rich meals.")
            ),
            initial = data.mealPlan,
            onBack = { pop() },
            onDone = { saveAndPop { e -> e.putString("meal_plan", it) } }
        )
        PRoute.EditAllergies -> PEditAllergiesScreen(
            initial = data.allergies,
            onBack = { pop() },
            onDone = { saveAndPop { e -> e.putString("allergies", it) } }
        )
    }
}

/** Signed-out screen shown after log out (52:887). */
@Composable
fun SignedOutScreen(onLogin: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(PSurface01)
                .border(1.dp, PPrimaryPressed, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Logout,
                contentDescription = null,
                tint = PPrimary,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = "You’re logged out",
            color = Color.White,
            fontSize = 29.sp,
            lineHeight = 37.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Sign in to continue with your plan.",
            color = PTextSecondary,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1f))
        PPrimaryButton(text = "Log in", onClick = onLogin)
        Spacer(Modifier.height(24.dp))
    }
}

// ---------------------------------------------------------------------------
// Shared components (reimplemented from Onboarding.kt patterns)
// ---------------------------------------------------------------------------

@Composable
private fun PPrimaryButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(Brush.horizontalGradient(listOf(PPrimary, PGradientEnd)))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = PBg,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PBackButton(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(PSurface02)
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
}

/**
 * Sub-screen scaffold: back + title header, scrolling content and an
 * optional pinned Done button kept clear of the coordinator's tab bar.
 */
@Composable
private fun PSubScreen(
    title: String,
    onBack: () -> Unit,
    doneText: String? = null,
    onDone: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 20.dp, top = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PBackButton(onBack)
            Spacer(Modifier.width(13.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 21.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            content()
            Spacer(Modifier.height(if (doneText == null) 112.dp else 24.dp))
        }
        if (doneText != null) {
            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                PPrimaryButton(text = doneText, onClick = onDone)
            }
            Spacer(Modifier.height(112.dp))
        }
    }
}

@Composable
private fun PHeading(heading: String, subtitle: String) {
    Spacer(Modifier.height(26.dp))
    Text(
        text = heading,
        color = Color.White,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = subtitle,
        color = PTextSecondary,
        fontSize = 15.sp,
        lineHeight = 22.sp
    )
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun PCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PSurface01),
        content = content
    )
}

@Composable
private fun PDivider(startInset: Int = 52) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset.dp, end = 16.dp)
            .height(1.dp)
            .background(PDivider)
    )
}

/** Icon + title (+ subtitle) + chevron row, 50dp (or 74dp with subtitle). */
@Composable
private fun PNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    titleColor: Color = Color.White,
    iconTint: Color = PPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (subtitle == null) 50.dp else 74.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = PTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = PTextSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

/** Label + value + chevron editable row (Personal information pattern). */
@Composable
private fun PValueRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(start = 12.dp, end = 10.dp, top = 20.dp, bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = PTextSecondary,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            modifier = Modifier.width(113.dp)
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(5.dp))
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = PTextSecondary,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun PHintText() {
    Spacer(Modifier.height(20.dp))
    Text(
        text = "Tap a row to edit. Changes apply immediately.",
        color = PTextSecondary,
        fontSize = 14.sp,
        lineHeight = 21.sp
    )
}

@Composable
private fun PAvatar(size: Int) {
    Image(
        bitmap = rememberEmbeddedImage(EmbeddedImages.avatar),
        contentDescription = "Profile photo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .border(1.dp, PPrimaryPressed, CircleShape)
    )
}

@Composable
private fun PSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Box(
        modifier = Modifier
            .width(52.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (checked) PPrimary else PSurface03)
            .clickable { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (checked) PTextInverse else PTextSecondary)
        )
    }
}

@Composable
private fun PToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = PTextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
        Spacer(Modifier.width(12.dp))
        PSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PAllergyChips(
    selected: Set<String>,
    onToggle: ((String) -> Unit)? = null
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PAllergyOptions.forEach { option ->
            val isSelected = option in selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isSelected) PPrimary else PSurface01)
                    .border(
                        1.dp,
                        if (isSelected) PPrimary else PSurface03,
                        RoundedCornerShape(999.dp)
                    )
                    .then(
                        if (onToggle != null) Modifier.clickable { onToggle(option) }
                        else Modifier
                    )
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Text(
                    text = option,
                    color = if (isSelected) PTextInverse else Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun pAllergySet(raw: String): Set<String> =
    raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        .toSet().ifEmpty { setOf("None") }

// ---------------------------------------------------------------------------
// Profile main (52:513)
// ---------------------------------------------------------------------------

@Composable
private fun PProfileMain(
    data: PData,
    settings: PSettings,
    onOpen: (PRoute) -> Unit,
    onLogoutClick: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Profile",
                color = Color.White,
                fontSize = 24.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PSurface02)
                    .clickable { onOpen(PRoute.Settings) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.height(18.dp))

        // Identity + stats card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(listOf(PSurface02, Color(0xFF0C151A)))
                )
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.clickable { onOpen(PRoute.EditProfile) }
                ) {
                    PAvatar(66)
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = data.displayName,
                        color = Color.White,
                        fontSize = 20.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = data.goal,
                        color = PPrimary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PSurface02)
                        .clickable { onOpen(PRoute.EditProfile) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit profile",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(PDivider)
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PStat(
                    value = pWeightText(data.weightKg, settings),
                    label = "Weight",
                    modifier = Modifier.weight(1f)
                )
                PStatDivider()
                PStat(
                    value = pHeightText(data, settings),
                    label = "Height",
                    modifier = Modifier.weight(1f)
                )
                PStatDivider()
                PStat(
                    value = run {
                        val streak = workoutStreak(loadWorkoutCompletions(context))
                        if (streak == 1) "1 day" else "$streak days"
                    },
                    label = "Streak",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        // This week card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PSurface01)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "This week",
                    color = Color.White,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${currentWeekDays().count { it in loadWorkoutCompletions(context) }} of ${data.frequency} workouts completed",
                color = PTextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                val completions = loadWorkoutCompletions(context)
                currentWeekDays().forEachIndexed { index, date ->
                    val day = listOf("M", "T", "W", "T", "F", "S", "S")[index]
                    val done = date in completions
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(33.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (done) PPrimary else PSurface02),
                        contentAlignment = Alignment.Center
                    ) {
                        if (done) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = PTextInverse,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = day,
                                color = PTextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(22.dp))

        Text(
            text = "Account & preferences",
            color = Color.White,
            fontSize = 17.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(14.dp))
        PCard {
            PNavRow(Icons.Filled.Person, "Personal information") { onOpen(PRoute.Personal) }
            PDivider()
            PNavRow(Icons.Filled.Flag, "Fitness goals") { onOpen(PRoute.FitnessGoals) }
            PDivider()
            PNavRow(Icons.Filled.FitnessCenter, "Workout preferences") {
                onOpen(PRoute.WorkoutPrefs)
            }
            PDivider()
            PNavRow(Icons.Filled.Restaurant, "Meal preferences") { onOpen(PRoute.MealPrefs) }
            PDivider()
            PNavRow(Icons.Filled.Settings, "Settings") { onOpen(PRoute.Settings) }
            PDivider(startInset = 16)
            PNavRow(
                icon = Icons.Filled.Logout,
                title = "Log out",
                titleColor = PDanger,
                iconTint = PDanger,
                onClick = onLogoutClick
            )
        }
        Spacer(Modifier.height(112.dp))
    }
}

@Composable
private fun PStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = Color.White,
            fontSize = 18.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = PTextSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun PStatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(36.dp)
            .background(PDivider)
    )
}

// ---------------------------------------------------------------------------
// Personal information (52:540) / Fitness goals (52:572)
// Workout preferences (52:636) / Meal preferences (52:668)
// ---------------------------------------------------------------------------

@Composable
private fun PPersonalScreen(
    data: PData,
    settings: PSettings,
    onBack: () -> Unit,
    onOpen: (PRoute) -> Unit
) {
    PSubScreen(
        title = "Personal information",
        onBack = onBack,
        doneText = "Done",
        onDone = onBack
    ) {
        Spacer(Modifier.height(30.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PAvatar(92)
            Spacer(Modifier.height(16.dp))
            Text(
                text = data.displayName,
                color = Color.White,
                fontSize = 21.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Edit profile",
                color = PPrimary,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpen(PRoute.EditProfile) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        PCard {
            PValueRow("Gender", data.gender) { onOpen(PRoute.EditGender) }
            PDivider(startInset = 12)
            PValueRow("Date of birth", data.dob) { onOpen(PRoute.EditDob) }
            PDivider(startInset = 12)
            PValueRow("Height", pHeightText(data, settings)) { onOpen(PRoute.EditHeight) }
            PDivider(startInset = 12)
            PValueRow("Input weight", pWeightText(data.startingWeightKg, settings)) {
                onOpen(PRoute.EditStartingWeight)
            }
            PDivider(startInset = 12)
            PValueRow("Current weight", pWeightText(data.weightKg, settings)) {
                onOpen(PRoute.EditWeight)
            }
        }
        PHintText()
    }
}

@Composable
private fun PFitnessGoalsScreen(
    data: PData,
    settings: PSettings,
    onBack: () -> Unit,
    onOpen: (PRoute) -> Unit
) {
    PSubScreen(
        title = "Fitness goals",
        onBack = onBack,
        doneText = "Done",
        onDone = onBack
    ) {
        PHeading(
            heading = "Your training focus",
            subtitle = "Adjust your goal as your fitness changes."
        )
        PCard {
            PValueRow("Fitness goal", data.goal) { onOpen(PRoute.EditGoal) }
            PDivider(startInset = 12)
            PValueRow("Target weight", pWeightText(data.targetKg, settings)) {
                onOpen(PRoute.EditTarget)
            }
            PDivider(startInset = 12)
            PValueRow("Fitness level", data.level) { onOpen(PRoute.EditLevel) }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PSelectedBg)
                .border(1.dp, PPrimarySoft, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Daily calorie goal",
                    color = PTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${pCalorieGoal(data)}",
                        color = Color.White,
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "kcal / day",
                        color = PPrimary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.Whatshot,
                contentDescription = null,
                tint = PPrimary,
                modifier = Modifier.size(28.dp)
            )
        }
        PHintText()
    }
}

@Composable
private fun PWorkoutPrefsScreen(
    data: PData,
    onBack: () -> Unit,
    onOpen: (PRoute) -> Unit
) {
    PSubScreen(
        title = "Workout preferences",
        onBack = onBack,
        doneText = "Done",
        onDone = onBack
    ) {
        PHeading(
            heading = "Your weekly routine",
            subtitle = "Choose where and how often you train."
        )
        PCard {
            PValueRow("Workout location", data.location) { onOpen(PRoute.EditLocation) }
            PDivider(startInset = 12)
            PValueRow("Frequency", "${data.frequency} days / week") {
                onOpen(PRoute.EditFrequency)
            }
            PDivider(startInset = 12)
            PValueRow("Duration", "${data.durationMin} min") { onOpen(PRoute.EditDuration) }
        }
        PHintText()
    }
}

@Composable
private fun PMealPrefsScreen(
    data: PData,
    onBack: () -> Unit,
    onOpen: (PRoute) -> Unit
) {
    PSubScreen(
        title = "Meal preferences",
        onBack = onBack,
        doneText = "Done",
        onDone = onBack
    ) {
        PHeading(
            heading = "Your meal plan",
            subtitle = "Update your plan and food exclusions."
        )
        PCard {
            PValueRow("Meal plan", data.mealPlan) { onOpen(PRoute.EditMealPlan) }
            PDivider(startInset = 12)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(PRoute.EditAllergies) }
                    .padding(start = 12.dp, end = 12.dp, top = 18.dp, bottom = 18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Food allergies",
                        color = PTextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = PTextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                PAllergyChips(selected = pAllergySet(data.allergies))
            }
        }
        PHintText()
    }
}

// ---------------------------------------------------------------------------
// My progress (52:604)
// ---------------------------------------------------------------------------

@Composable
private fun PProgressScreen(data: PData, onBack: () -> Unit) {
    val context = LocalContext.current
    val weightLog = remember { loadWeightLog(context) }
    val completions = remember { loadWorkoutCompletions(context) }
    val weekDays = currentWeekDays()
    val weekWorkouts = weekDays.count { it in completions }
    val weekMinutes = weekDays.sumOf { completions[it] ?: 0 }
    val weekNutritionDays = weekDays.count { it in loadMealLogDates(context) }
    val streak = workoutStreak(completions)
    val weightDelta = (weightLog.lastOrNull()?.kg ?: data.weightKg) -
        (weightLog.firstOrNull()?.kg ?: data.weightKg)
    PSubScreen(title = "My progress", onBack = onBack) {
        Spacer(Modifier.height(26.dp))
        PCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Weight progress",
                            color = Color.White,
                            fontSize = 16.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = weightLog.firstOrNull()?.let {
                                "Since " + it.date.format(
                                    DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
                                )
                            } ?: "Last 4 weeks",
                            color = PTextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${formatKg(data.weightKg)} kg",
                            color = Color.White,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                weightDelta > 0f -> "+${formatKg(weightDelta)} kg"
                                weightDelta < 0f -> "-${formatKg(-weightDelta)} kg"
                                else -> "0 kg"
                            },
                            color = PPrimary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                PWeightChart(entries = weightLog)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    pChartLabels(weightLog).forEachIndexed { i, label ->
                        Text(
                            text = label,
                            color = PTextSecondary,
                            fontSize = 12.sp,
                            textAlign = when (i) {
                                0 -> TextAlign.Start
                                pChartLabels(weightLog).lastIndex -> TextAlign.End
                                else -> TextAlign.Center
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "This week",
            color = Color.White,
            fontSize = 17.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(14.dp))
        PCard {
            PProgressRow(
                title = "Workouts",
                value = "$weekWorkouts of ${data.frequency}",
                detail = "$weekMinutes minutes",
                fraction = if (data.frequency > 0) {
                    weekWorkouts.toFloat() / data.frequency
                } else {
                    0f
                }
            )
            PDivider(startInset = 16)
            PProgressRow(
                title = "Nutrition",
                value = "$weekNutritionDays of 7",
                detail = "days logged",
                fraction = weekNutritionDays / 7f
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "Achievements",
            color = Color.White,
            fontSize = 17.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(14.dp))
        PCard {
            PAchievementRow(
                icon = Icons.Filled.Whatshot,
                title = if (streak > 0) "$streak-day streak" else "Start a streak",
                subtitle = if (streak > 0) {
                    "Worked out $streak day${if (streak == 1) "" else "s"} in a row"
                } else {
                    "Finish a workout to start your streak"
                }
            )
            PDivider()
            PAchievementRow(
                icon = Icons.Filled.EmojiEvents,
                title = "First 10 workouts",
                subtitle = if (completions.size >= 10) {
                    "Completed 10 training sessions"
                } else {
                    "${completions.size} of 10 sessions completed"
                }
            )
        }
    }
}

private fun pChartLabels(entries: List<WeightEntry>): List<String> {
    if (entries.isEmpty()) return listOf("", "", "", "")
    val formatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    val picked = if (entries.size <= 4) {
        entries
    } else {
        listOf(
            entries.first(),
            entries[entries.size / 3],
            entries[entries.size * 2 / 3],
            entries.last()
        )
    }
    return picked.map { it.date.format(formatter) }
}

@Composable
private fun PWeightChart(entries: List<WeightEntry>) {
    // Real logged weights; a single entry draws as a flat line.
    val values = if (entries.size >= 2) {
        entries.map { it.kg }
    } else {
        val kg = entries.firstOrNull()?.kg ?: 0f
        listOf(kg, kg)
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
    ) {
        val minV = values.min() - 0.4f
        val maxV = values.max() + 0.4f
        val stepX = size.width / (values.size - 1)
        fun point(i: Int): Offset {
            val x = i * stepX
            val y = size.height - (values[i] - minV) / (maxV - minV) * size.height
            return Offset(x, y)
        }
        // Grid lines
        for (row in 0..3) {
            val y = size.height * row / 3f
            drawLine(
                color = PDivider,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        for (i in 0 until values.size - 1) {
            drawLine(
                color = PPrimary,
                start = point(i),
                end = point(i + 1),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        values.indices.forEach { i ->
            drawCircle(color = PBg, radius = 6.dp.toPx(), center = point(i))
            drawCircle(
                color = PPrimary,
                radius = 6.dp.toPx(),
                center = point(i),
                style = Stroke(width = 2.5.dp.toPx())
            )
        }
    }
}

@Composable
private fun PProgressRow(title: String, value: String, detail: String, fraction: Float) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                color = PPrimary,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = detail,
                color = PTextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(PProgressTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(PPrimary)
            )
        }
    }
}

@Composable
private fun PAchievementRow(icon: ImageVector, title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(PPrimarySoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = PTextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = PPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// Settings (52:700) / Notifications (52:732) / Units & language (52:764)
// Privacy & security (52:796) / Help & support (52:828)
// ---------------------------------------------------------------------------

@Composable
private fun PSettingsScreen(
    onBack: () -> Unit,
    onOpen: (PRoute) -> Unit,
    onLogoutClick: () -> Unit
) {
    PSubScreen(title = "Settings", onBack = onBack) {
        Spacer(Modifier.height(26.dp))
        PCard {
            PNavRow(
                Icons.Filled.Notifications,
                "Notifications",
                "Workout and meal reminders"
            ) { onOpen(PRoute.Notifications) }
            PDivider()
            PNavRow(
                Icons.Filled.Settings,
                "Units & language",
                "Measurements and display language"
            ) { onOpen(PRoute.Units) }
            PDivider()
            PNavRow(
                Icons.Filled.Lock,
                "Privacy & security",
                "Privacy and app access"
            ) { onOpen(PRoute.Privacy) }
            PDivider()
            PNavRow(
                Icons.Filled.Help,
                "Help & support",
                "Common questions and support"
            ) { onOpen(PRoute.Help) }
        }
        Spacer(Modifier.height(14.dp))
        PCard {
            PNavRow(
                icon = Icons.Filled.Logout,
                title = "Log out",
                titleColor = PDanger,
                iconTint = PDanger,
                onClick = onLogoutClick
            )
        }
    }
}

@Composable
private fun PNotificationsScreen(
    settings: PSettings,
    onBack: () -> Unit,
    onSave: ((SharedPreferences.Editor) -> Unit) -> Unit
) {
    PSubScreen(
        title = "Notifications",
        onBack = onBack,
        doneText = "Done",
        onDone = onBack
    ) {
        PHeading(
            heading = "Reminders",
            subtitle = "Choose which reminders you want to receive."
        )
        PCard {
            PToggleRow(
                title = "Workout reminders",
                subtitle = "Before a planned session",
                checked = settings.notifWorkout
            ) {
                settings.notifWorkout = it
                onSave { e -> e.putBoolean("notif_workout", it) }
            }
            PDivider(startInset = 16)
            PToggleRow(
                title = "Meal reminders",
                subtitle = "At scheduled mealtimes",
                checked = settings.notifMeal
            ) {
                settings.notifMeal = it
                onSave { e -> e.putBoolean("notif_meal", it) }
            }
            PDivider(startInset = 16)
            PToggleRow(
                title = "Streaks & achievements",
                subtitle = "When you reach a milestone",
                checked = settings.notifStreaks
            ) {
                settings.notifStreaks = it
                onSave { e -> e.putBoolean("notif_streaks", it) }
            }
            PDivider(startInset = 16)
            PToggleRow(
                title = "Weekly summary",
                subtitle = "Your progress every Sunday",
                checked = settings.notifWeekly
            ) {
                settings.notifWeekly = it
                onSave { e -> e.putBoolean("notif_weekly", it) }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "You can also manage notifications in your phone settings.",
            color = PTextSecondary,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
    }
}

@Composable
private fun PUnitsScreen(
    settings: PSettings,
    onBack: () -> Unit,
    onSave: ((SharedPreferences.Editor) -> Unit) -> Unit
) {
    PSubScreen(
        title = "Units & language",
        onBack = onBack,
        doneText = "Done",
        onDone = onBack
    ) {
        PHeading(
            heading = "Measurements",
            subtitle = "Choose how height and weight are shown."
        )
        PCard {
            PUnitRow(
                label = "Height",
                units = listOf("cm", "ft"),
                selected = settings.heightUnit
            ) {
                settings.heightUnit = it
                onSave { e -> e.putString("height_unit", it) }
            }
            PDivider(startInset = 16)
            PUnitRow(
                label = "Weight",
                units = listOf("kg", "lbs"),
                selected = settings.weightUnit
            ) {
                settings.weightUnit = it
                onSave { e -> e.putString("weight_unit", it) }
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "Language",
            color = Color.White,
            fontSize = 17.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(14.dp))
        PCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = PPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    text = "Language",
                    color = Color.White,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "English",
                    color = PTextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "English is the current app language.",
            color = PTextSecondary,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
    }
}

@Composable
private fun PUnitRow(
    label: String,
    units: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        PUnitToggle(units = units, selected = selected, onSelect = onSelect)
    }
}

@Composable
private fun PUnitToggle(
    units: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .width(150.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(PSurface02)
            .padding(4.dp)
    ) {
        units.forEach { unit ->
            val isSelected = unit == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isSelected) PPrimary else Color.Transparent)
                    .clickable { onSelect(unit) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = unit,
                    color = if (isSelected) PTextInverse else PTextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun PPrivacyScreen(
    settings: PSettings,
    onBack: () -> Unit,
    onSave: ((SharedPreferences.Editor) -> Unit) -> Unit
) {
    PSubScreen(
        title = "Privacy & security",
        onBack = onBack,
        doneText = "Done",
        onDone = onBack
    ) {
        PHeading(
            heading = "Privacy controls",
            subtitle = "Control how your activity is shared."
        )
        PCard {
            PToggleRow(
                title = "App lock",
                subtitle = "Require device unlock to open the app.",
                checked = settings.appLock
            ) {
                settings.appLock = it
                onSave { e -> e.putBoolean("app_lock", it) }
            }
            PDivider(startInset = 16)
            PToggleRow(
                title = "Hide notification previews",
                subtitle = "Keep details off your lock screen.",
                checked = settings.hidePreviews
            ) {
                settings.hidePreviews = it
                onSave { e -> e.putBoolean("hide_notification_previews", it) }
            }
            PDivider(startInset = 16)
            PToggleRow(
                title = "Share activity",
                subtitle = "Let friends see completed workouts.",
                checked = settings.shareActivity
            ) {
                settings.shareActivity = it
                onSave { e -> e.putBoolean("share_activity", it) }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "You can change these settings at any time.",
            color = PTextSecondary,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
    }
}

@Composable
private fun PHelpScreen(onBack: () -> Unit, onOpen: (PRoute) -> Unit) {
    PSubScreen(title = "Help & support", onBack = onBack) {
        PHeading(
            heading = "Frequently asked questions",
            subtitle = "Common questions and support."
        )
        val faqs = listOf(
            Triple(
                "How do I change my goal?",
                "Open Fitness goals and tap the goal you want to update.",
                PRoute.FitnessGoals
            ),
            Triple(
                "How do I change my meals?",
                "Choose a meal plan or update your food allergies in Dietary preferences.",
                PRoute.MealPrefs
            ),
            Triple(
                "Can I adjust my schedule?",
                "In Workout preferences, change your weekly frequency or session length.",
                PRoute.WorkoutPrefs
            ),
            Triple(
                "How do I turn off reminders?",
                "Open Notifications and switch off any reminders you no longer need.",
                PRoute.Notifications
            )
        )
        faqs.forEach { (question, answer, route) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PSurface01)
                    .padding(16.dp)
            ) {
                Text(
                    text = question,
                    color = Color.White,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = answer,
                    color = PTextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Open settings",
                    color = PPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpen(route) }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Edit screens (62:1150 Edit profile + 62:2 … 62:1037)
// Each: header title, question, picker, Done saves + persists + returns.
// ---------------------------------------------------------------------------

@Composable
private fun PEditHeader(question: String, subtitle: String) {
    Spacer(Modifier.height(30.dp))
    Text(
        text = question,
        color = Color.White,
        fontSize = 29.sp,
        lineHeight = 37.sp,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = subtitle,
        color = PTextSecondary,
        fontSize = 15.sp,
        lineHeight = 22.sp
    )
    Spacer(Modifier.height(32.dp))
}

@Composable
private fun PEditProfileScreen(
    initialName: String,
    onBack: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    PSubScreen(
        title = "Edit profile",
        onBack = onBack,
        doneText = "Save changes",
        onDone = { onSave(name.trim().ifEmpty { initialName }) }
    ) {
        Spacer(Modifier.height(30.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                PAvatar(92)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(PPrimary)
                        .border(2.dp, PBg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        tint = PTextInverse,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Choose your avatar",
                color = PPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(34.dp))
        Text(
            text = "Display name",
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = PSurface01,
                unfocusedContainerColor = PSurface01,
                focusedBorderColor = PPrimary,
                unfocusedBorderColor = PSurface03,
                cursorColor = PPrimary
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "This name appears on your profile.",
            color = PTextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}

@Composable
private fun PEditOptionsScreen(
    title: String,
    question: String,
    subtitle: String,
    options: List<Triple<String, String, String?>>,
    initial: String,
    onBack: () -> Unit,
    onDone: (String) -> Unit
) {
    var selected by remember { mutableStateOf(initial) }
    PSubScreen(
        title = title,
        onBack = onBack,
        doneText = "Done",
        onDone = { onDone(selected) }
    ) {
        PEditHeader(question, subtitle)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            options.forEach { (emoji, label, description) ->
                val isSelected = label == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (description == null) 76.dp else 92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) PSelectedBg else PSurface01)
                        .border(
                            1.dp,
                            if (isSelected) PPrimary else Color.Transparent,
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { selected = label }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(PSurface02),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 20.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 16.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (description != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = description,
                                color = PTextSecondary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) PPrimary else Color.Transparent)
                            .border(
                                1.dp,
                                if (isSelected) PPrimary else Color(0xFF53676F),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = PTextInverse,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PStepperColumn(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, color = PTextSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(PSurface02)
                .clickable { onPlus() },
            contentAlignment = Alignment.Center
        ) {
            Text(text = "+", color = PPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(PSelectedBg)
                .border(1.dp, PPrimary, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(PSurface02)
                .clickable { onMinus() },
            contentAlignment = Alignment.Center
        ) {
            Text(text = "−", color = PPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PEditDobScreen(
    initialDob: String,
    onBack: () -> Unit,
    onDone: (String) -> Unit
) {
    val parts = initialDob.split(" ")
    var day by remember { mutableIntStateOf(parts.getOrNull(0)?.toIntOrNull() ?: 22) }
    var month by remember {
        mutableIntStateOf(
            (PMonthNames.indexOf(parts.getOrNull(1) ?: "Jun") + 1).coerceIn(1, 12)
        )
    }
    var year by remember { mutableIntStateOf(parts.getOrNull(2)?.toIntOrNull() ?: 1998) }

    fun daysInMonth(m: Int, y: Int): Int = when (m) {
        2 -> if ((y % 4 == 0 && y % 100 != 0) || y % 400 == 0) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    PSubScreen(
        title = "Date of birth",
        onBack = onBack,
        doneText = "Done",
        onDone = {
            val safeDay = day.coerceIn(1, daysInMonth(month, year))
            onDone("$safeDay ${PMonthNames[month - 1]} $year")
        }
    ) {
        PEditHeader(
            question = "When were you born?",
            subtitle = "Use your date of birth to personalize your plan."
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PStepperColumn(
                label = "Day",
                value = "$day",
                onMinus = { day = if (day > 1) day - 1 else 31 },
                onPlus = { day = if (day < 31) day + 1 else 1 },
                modifier = Modifier.weight(1f)
            )
            PStepperColumn(
                label = "Month",
                value = PMonthNames[month - 1],
                onMinus = { month = if (month > 1) month - 1 else 12 },
                onPlus = { month = if (month < 12) month + 1 else 1 },
                modifier = Modifier.weight(1f)
            )
            PStepperColumn(
                label = "Year",
                value = "$year",
                onMinus = { if (year > 1940) year-- },
                onPlus = { if (year < 2015) year++ },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Day  /  Month  /  Year",
            color = PTextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PMeasurePicker(
    valueText: String,
    unit: String,
    units: List<String>,
    onUnitChange: (String) -> Unit,
    sliderValue: Float,
    sliderRange: ClosedFloatingPointRange<Float>,
    stepLabel: String,
    onStep: (Int) -> Unit,
    onSliderChange: (Float) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier
                .width(222.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(PSurface01)
                .padding(4.dp)
        ) {
            units.forEach { u ->
                val selected = u == unit
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (selected) PPrimary else Color.Transparent)
                        .clickable { onUnitChange(u) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = u,
                        color = if (selected) PTextInverse else PTextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(Modifier.height(40.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = valueText,
                color = Color.White,
                fontSize = 64.sp,
                lineHeight = 64.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = unit,
                color = PPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        Spacer(Modifier.height(28.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(PSurface01)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0..30) {
                val isCenter = i == 15
                val isMajor = i % 5 == 0
                Box(
                    modifier = Modifier
                        .width(if (isCenter) 3.dp else 2.dp)
                        .height(if (isCenter) 52.dp else if (isMajor) 32.dp else 16.dp)
                        .background(
                            when {
                                isCenter -> PPrimary
                                isMajor -> PTextSecondary
                                else -> Color(0xFF3E5059)
                            }
                        )
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(PSurface02)
                    .clickable { onStep(-1) },
                contentAlignment = Alignment.Center
            ) {
                Text(text = "−", color = PPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = sliderValue,
                onValueChange = onSliderChange,
                valueRange = sliderRange,
                colors = SliderDefaults.colors(
                    thumbColor = PPrimary,
                    activeTrackColor = PPrimary,
                    inactiveTrackColor = PProgressTrack
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(PSurface02)
                    .clickable { onStep(1) },
                contentAlignment = Alignment.Center
            ) {
                Text(text = "+", color = PPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = stepLabel,
            color = PTextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PEditHeightScreen(
    initialCm: Int,
    initialUnit: String,
    onBack: () -> Unit,
    onDone: (Int) -> Unit
) {
    var cm by remember { mutableStateOf(initialCm.toDouble()) }
    var unit by remember { mutableStateOf(initialUnit) }
    PSubScreen(
        title = "Height",
        onBack = onBack,
        doneText = "Done",
        onDone = { onDone(cm.roundToInt().coerceIn(120, 220)) }
    ) {
        PEditHeader(
            question = "How tall are you?",
            subtitle = "Choose a unit, then adjust your height."
        )
        PMeasurePicker(
            valueText = if (unit == "cm") {
                "${cm.roundToInt()}"
            } else {
                pFtText(cm.roundToInt())
            },
            unit = if (unit == "cm") "cm" else "",
            units = listOf("cm", "ft"),
            onUnitChange = { unit = it },
            sliderValue = cm.toFloat(),
            sliderRange = 120f..220f,
            stepLabel = if (unit == "cm") "±1" else "±1\"",
            onStep = { dir ->
                val step = if (unit == "cm") 1.0 else 2.54
                cm = (cm + dir * step).coerceIn(120.0, 220.0)
            },
            onSliderChange = { cm = it.toDouble() }
        )
    }
}

@Composable
private fun PEditWeightScreen(
    title: String,
    question: String,
    subtitle: String,
    initialKg: Float,
    initialUnit: String,
    onBack: () -> Unit,
    onDone: (Float) -> Unit
) {
    var kg by remember { mutableStateOf(initialKg.toDouble()) }
    var unit by remember { mutableStateOf(initialUnit) }
    PSubScreen(
        title = title,
        onBack = onBack,
        doneText = "Done",
        onDone = { onDone(roundKg(kg.toFloat()).coerceIn(35f, 200f)) }
    ) {
        PEditHeader(question = question, subtitle = subtitle)
        PMeasurePicker(
            valueText = if (unit == "kg") {
                formatKg(kg.toFloat())
            } else {
                formatKg((kg * 2.20462).toFloat())
            },
            unit = unit,
            units = listOf("kg", "lbs"),
            onUnitChange = { unit = it },
            sliderValue = kg.toFloat(),
            sliderRange = 35f..200f,
            stepLabel = "±0.1",
            onStep = { dir ->
                val step = if (unit == "kg") 0.1 else 0.0453592
                kg = (kg + dir * step).coerceIn(35.0, 200.0)
            },
            onSliderChange = { kg = roundKg(it).toDouble() }
        )
    }
}

@Composable
private fun PEditFrequencyScreen(
    initial: Int,
    onBack: () -> Unit,
    onDone: (Int) -> Unit
) {
    var frequency by remember { mutableIntStateOf(initial.coerceIn(1, 7)) }
    PSubScreen(
        title = "Frequency",
        onBack = onBack,
        doneText = "Done",
        onDone = { onDone(frequency) }
    ) {
        PEditHeader(
            question = "How often can you train?",
            subtitle = "Choose how many days you can work out each week."
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$frequency",
                color = Color.White,
                fontSize = 64.sp,
                lineHeight = 64.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "days per week",
                color = PPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(36.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (day in 1..7) {
                    val selected = day == frequency
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (selected) PPrimary else PSurface01)
                            .border(
                                1.dp,
                                if (selected) PPrimary else PSurface03,
                                CircleShape
                            )
                            .clickable { frequency = day },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$day",
                            color = if (selected) PTextInverse else Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
            Text(
                text = "Choose a schedule you can repeat, even on busy weeks.",
                color = PTextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PEditDurationScreen(
    initial: Int,
    onBack: () -> Unit,
    onDone: (Int) -> Unit
) {
    var duration by remember { mutableIntStateOf(initial) }
    PSubScreen(
        title = "Duration",
        onBack = onBack,
        doneText = "Done",
        onDone = { onDone(duration) }
    ) {
        PEditHeader(
            question = "How long can you train?",
            subtitle = "Pick a duration for a typical workout."
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "$duration",
                    color = Color.White,
                    fontSize = 64.sp,
                    lineHeight = 64.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "minutes",
                    color = PPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Spacer(Modifier.height(32.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(10, 20, 30, 40, 50, 60, 70, 80, 90).forEach { minutes ->
                    val selected = minutes == duration
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) PPrimary else PSurface01)
                            .border(
                                1.dp,
                                if (selected) PPrimary else PSurface03,
                                RoundedCornerShape(999.dp)
                            )
                            .clickable { duration = minutes }
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "$minutes min",
                            color = if (selected) PTextInverse else Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PEditAllergiesScreen(
    initial: String,
    onBack: () -> Unit,
    onDone: (String) -> Unit
) {
    var selected by remember { mutableStateOf(pAllergySet(initial)) }
    PSubScreen(
        title = "Food allergies",
        onBack = onBack,
        doneText = "Done",
        onDone = {
            val ordered = PAllergyOptions.filter { it in selected }
            onDone(if (ordered.isEmpty()) "None" else ordered.joinToString(", "))
        }
    ) {
        PEditHeader(
            question = "Any food allergies?",
            subtitle = "Select all that apply, or choose None."
        )
        PAllergyChips(
            selected = selected,
            onToggle = { option ->
                selected = when {
                    option == "None" -> setOf("None")
                    option in selected -> (selected - option).ifEmpty { setOf("None") }
                    else -> (selected - "None") + option
                }
            }
        )
    }
}
