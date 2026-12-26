package com.minhaj.fitnessapp

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// Onboarding-local tokens (same values as MainActivity design tokens).
private val OBg = Color(0xFF050C10)
private val OSurface01 = Color(0xFF101A20)
private val OSurface02 = Color(0xFF16242B)
private val OSurface03 = Color(0xFF1D3038)
private val OPrimary = Color(0xFF00F5EE)
private val OPrimaryPressed = Color(0xFF00BDB8)
private val OPrimarySoft = Color(0xFF003D40)
private val OSelectedBg = Color(0xFF0B2D31)
private val OTextSecondary = Color(0xFFB4BEC7)
private val OProgressTrack = Color(0xFF35464F)
private val OTextInverse = Color(0xFF041012)

private const val PREFS = "onboarding"

fun isOnboardingCompleted(context: Context): Boolean =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getBoolean("completed", false)

fun savedHomeGoalName(context: Context): String? =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString("home_goal", null)

private class Answers {
    var gender by mutableStateOf("Male")
    var birthDay by mutableIntStateOf(22)
    var birthMonth by mutableIntStateOf(6) // June
    var birthYear by mutableIntStateOf(1998)
    var heightCm by mutableIntStateOf(178)
    var heightUnit by mutableStateOf("cm")
    var weightKg by mutableIntStateOf(72)
    var weightUnit by mutableStateOf("kg")
    var goal by mutableStateOf("Build muscle")
    var targetKg by mutableIntStateOf(76)
    var targetUnit by mutableStateOf("kg")
    var level by mutableStateOf("Intermediate")
    var location by mutableStateOf("Both")
    var frequency by mutableIntStateOf(4)
    var durationMin by mutableIntStateOf(40)
    var mealPlan by mutableStateOf("Everyday Balance")
    var allergies by mutableStateOf(setOf("None"))
}

private val MonthNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

@Composable
fun OnboardingFlow(onFinished: () -> Unit, startStep: Int = 1) {
    val context = LocalContext.current
    val answers = remember { Answers() }
    var step by remember { mutableIntStateOf(startStep) }
    var showSkipDialog by remember { mutableStateOf(false) }
    var editingFromSummary by remember { mutableStateOf(false) }

    fun finish(save: Boolean = true) {
        if (!save) {
            // Discard entered data; onboarding shows again next launch.
            onFinished()
            return
        }
        val homeGoal = when (answers.goal) {
            "Lose weight" -> "Weight Loss"
            "Gain weight" -> "Weight Gain"
            "Maintain weight" -> "Maintain Weight"
            "Build muscle" -> "Muscle Gain"
            else -> "Weight Loss"
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("completed", true)
            .putString("gender", answers.gender)
            .putString(
                "dob",
                "${answers.birthDay} ${MonthNames[answers.birthMonth - 1]} ${answers.birthYear}"
            )
            .putInt("height_cm", answers.heightCm)
            .putInt("weight_kg", answers.weightKg)
            .putString("goal", answers.goal)
            .putString("home_goal", homeGoal)
            .putInt("target_kg", answers.targetKg)
            .putString("level", answers.level)
            .putString("location", answers.location)
            .putInt("frequency", answers.frequency)
            .putInt("duration_min", answers.durationMin)
            .putString("meal_plan", answers.mealPlan)
            .putString("allergies", answers.allergies.joinToString(", "))
            .apply()
        if (!context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .contains("starting_weight_kg")
        ) {
            setStartingWeight(context, answers.weightKg)
        }
        appendWeightEntry(context, answers.weightKg)
        SupabaseSync.pushAll(context)
        onFinished()
    }

    fun next() {
        when {
            // Editing from the summary: Save returns straight to the summary.
            editingFromSummary -> {
                editingFromSummary = false
                step = 14
            }
            step < 14 -> step++
            else -> finish()
        }
    }

    fun back() {
        if (editingFromSummary) {
            editingFromSummary = false
            step = 14
        } else if (step > startStep) {
            step--
        }
    }

    fun skip() {
        // Skip on any screen asks whether to save entered data first.
        showSkipDialog = true
    }

    BackHandler(enabled = step > startStep) { back() }

    if (showSkipDialog) {
        AlertDialog(
            onDismissRequest = { showSkipDialog = false },
            containerColor = OSurface02,
            title = {
                Text(
                    text = "Save your data?",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "Do you want to save the data you entered so far before going to Home?",
                    color = OTextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showSkipDialog = false
                    finish(save = true)
                }) {
                    Text(text = "Save", color = OPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSkipDialog = false
                    finish(save = false)
                }) {
                    Text(text = "Cancel", color = OTextSecondary)
                }
            }
        )
    }

    if (step == 1) {
        WelcomeScreen(onGetStarted = { step = 2 }, onSkip = { skip() })
        return
    }

    val (section, title, subtitle) = when (step) {
        2 -> Triple("About you", "What’s your gender?", "Choose the option that fits you best.")
        3 -> Triple("About you", "When were you born?", "We’ll use this to personalize your plan.")
        4 -> Triple("About you", "How tall are you?", "Choose a unit, then adjust your height.")
        5 -> Triple("About you", "What’s your current weight?", "Choose a unit, then adjust your weight.")
        6 -> Triple("Your goal", "What’s your main goal?", "Pick one focus for your workouts and meals.")
        7 -> Triple("Your goal", "What’s your target weight?", "Set the weight you want to reach.")
        8 -> Triple("Workout plan", "What’s your fitness level?", "Be honest — your plan adapts as you progress.")
        9 -> Triple("Workout plan", "Where will you work out?", "Choose where you prefer to train.")
        10 -> Triple("Workout plan", "How often will you work out?", "Pick how many days per week you can train.")
        11 -> Triple("Workout plan", "How long is each workout?", "Choose a duration that fits your schedule.")
        12 -> Triple("Nutrition", "Choose your meal plan", "Pick the plan that matches your goal.")
        13 -> Triple("Nutrition", "Any food allergies?", "Select all that apply, or None.")
        else -> Triple("Plan summary", "Review your plan", "Tap any answer to edit it before continuing.")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OBg)
            .statusBarsPadding()
    ) {
        // Header: back, section, progress, skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 20.dp, top = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(OSurface02)
                    .clickable { back() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = section,
                color = Color.White,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "%02d / 14".format(step),
                color = OTextSecondary,
                fontSize = 14.sp
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = "Skip",
                color = OPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { skip() }
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        // Progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(OSurface02)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(step / 14f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(OPrimary)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(34.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 29.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = subtitle,
                color = OTextSecondary,
                fontSize = 15.sp,
                lineHeight = 22.sp
            )
            Spacer(Modifier.height(32.dp))
            when (step) {
                2 -> OptionList(
                    options = listOf(
                        Triple("👨", "Male", null),
                        Triple("👩", "Female", null),
                        Triple("🧑", "Other", null),
                        Triple("🤐", "Prefer not to say", null)
                    ),
                    selected = answers.gender,
                    onSelect = { answers.gender = it }
                )
                3 -> DobPicker(answers)
                4 -> MeasurePicker(
                    valueText = if (answers.heightUnit == "cm") {
                        "${answers.heightCm}"
                    } else {
                        val totalInches = answers.heightCm / 2.54
                        val feet = (totalInches / 12).toInt()
                        val inches = (totalInches - feet * 12).roundToInt()
                        "$feet′ $inches″"
                    },
                    unit = if (answers.heightUnit == "cm") "cm" else "",
                    units = listOf("cm", "ft"),
                    onUnitChange = { answers.heightUnit = it },
                    sliderValue = answers.heightCm.toFloat(),
                    sliderRange = 120f..220f,
                    onValueChange = { answers.heightCm = it.roundToInt() }
                )
                5 -> MeasurePicker(
                    valueText = if (answers.weightUnit == "kg") {
                        "${answers.weightKg}"
                    } else {
                        "${(answers.weightKg * 2.20462).roundToInt()}"
                    },
                    unit = answers.weightUnit,
                    units = listOf("kg", "lbs"),
                    onUnitChange = { answers.weightUnit = it },
                    sliderValue = answers.weightKg.toFloat(),
                    sliderRange = 35f..200f,
                    onValueChange = { answers.weightKg = it.roundToInt() }
                )
                6 -> OptionList(
                    options = listOf(
                        Triple("🎯", "Lose weight", "Focus on reducing body weight."),
                        Triple("⚖️", "Gain weight", "Work toward a higher weight."),
                        Triple("🧘", "Maintain weight", "Keep your weight steady."),
                        Triple("💪", "Build muscle", "Prioritize strength and muscle growth.")
                    ),
                    selected = answers.goal,
                    onSelect = { answers.goal = it }
                )
                7 -> MeasurePicker(
                    valueText = if (answers.targetUnit == "kg") {
                        "${answers.targetKg}"
                    } else {
                        "${(answers.targetKg * 2.20462).roundToInt()}"
                    },
                    unit = answers.targetUnit,
                    units = listOf("kg", "lbs"),
                    onUnitChange = { answers.targetUnit = it },
                    sliderValue = answers.targetKg.toFloat(),
                    sliderRange = 35f..200f,
                    onValueChange = { answers.targetKg = it.roundToInt() }
                )
                8 -> OptionList(
                    options = listOf(
                        Triple("🌱", "Beginner", "New to working out or returning after a break."),
                        Triple("🔥", "Intermediate", "You train regularly and know the basics."),
                        Triple("🏆", "Advanced", "Experienced and ready for intense training.")
                    ),
                    selected = answers.level,
                    onSelect = { answers.level = it }
                )
                9 -> OptionList(
                    options = listOf(
                        Triple("🏠", "Home", "Bodyweight and minimal equipment."),
                        Triple("🏋️", "Gym", "Full access to machines and weights."),
                        Triple("🔀", "Both", "Mix of home and gym workouts.")
                    ),
                    selected = answers.location,
                    onSelect = { answers.location = it }
                )
                10 -> FrequencyPicker(answers)
                11 -> DurationPicker(answers)
                12 -> OptionList(
                    options = listOf(
                        Triple("🥗", "Light & Lean", "Lower-calorie meals to support fat loss."),
                        Triple("🍽️", "Everyday Balance", "Balanced meals for steady energy."),
                        Triple("🍗", "Extra Fuel", "Higher-calorie, protein-rich meals.")
                    ),
                    selected = answers.mealPlan,
                    onSelect = { answers.mealPlan = it }
                )
                13 -> AllergyPicker(answers)
                14 -> SummaryList(answers, onEditStep = { editingFromSummary = true; step = it })
            }
            Spacer(Modifier.height(24.dp))
        }

        PrimaryButton(
            text = when { step == 14 -> "Confirm & Continue"; editingFromSummary -> "Save"; else -> "Continue" },
            onClick = { next() }
        )
    }
}

/** Onboarding 01 · Welcome, shown first for new/logged-out users. */
@Composable
fun OnboardingWelcomeScreen(onGetStarted: () -> Unit, onSkip: () -> Unit) {
    WelcomeScreen(onGetStarted = onGetStarted, onSkip = onSkip)
}

@Composable
private fun WelcomeScreen(onGetStarted: () -> Unit, onSkip: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            ) {
                Image(
                    bitmap = rememberEmbeddedImage(EmbeddedImages.welcome),
                    contentDescription = "Welcome",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, OBg)
                            )
                        )
                )
                Text(
                    text = "Skip",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 14.dp, end = 20.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSkip() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(OPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = OTextInverse,
                        modifier = Modifier.size(27.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Your fitness,",
                    color = Color.White,
                    fontSize = 38.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "your routine.",
                    color = OPrimary,
                    fontSize = 38.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Build a workout and meal plan around your goals, schedule and food preferences.",
                    color = OTextSecondary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            }
            Spacer(Modifier.height(24.dp))
            PrimaryButton(text = "Get Started", onClick = onGetStarted)
        }
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(56.dp))
            .background(
                Brush.horizontalGradient(listOf(OPrimary, Color(0xFF00CCFF)))
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = OTextInverse,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = OTextInverse,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 20.dp)
                .size(22.dp)
        )
    }
}

@Composable
private fun OptionList(
    options: List<Triple<String, String, String?>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        options.forEach { (emoji, label, description) ->
            val isSelected = label == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) OSelectedBg else OSurface01)
                    .border(
                        1.dp,
                        if (isSelected) OPrimary else Color.Transparent,
                        RoundedCornerShape(16.dp)
                    )
                    .clickable { onSelect(label) }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(OSurface02),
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
                            color = OTextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) OPrimary else Color.Transparent)
                        .border(
                            1.dp,
                            if (isSelected) OPrimary else Color(0xFF53676F),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = OTextInverse,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperColumn(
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
        Text(text = label, color = OTextSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(OSurface02)
                .clickable { onPlus() },
            contentAlignment = Alignment.Center
        ) {
            Text(text = "+", color = OPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(OSelectedBg)
                .border(1.dp, OPrimary, RoundedCornerShape(16.dp)),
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
                .background(OSurface02)
                .clickable { onMinus() },
            contentAlignment = Alignment.Center
        ) {
            Text(text = "−", color = OPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DobPicker(answers: Answers) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StepperColumn(
            label = "Day",
            value = "${answers.birthDay}",
            onMinus = { answers.birthDay = if (answers.birthDay > 1) answers.birthDay - 1 else 31 },
            onPlus = { answers.birthDay = if (answers.birthDay < 31) answers.birthDay + 1 else 1 },
            modifier = Modifier.weight(1f)
        )
        StepperColumn(
            label = "Month",
            value = MonthNames[answers.birthMonth - 1],
            onMinus = { answers.birthMonth = if (answers.birthMonth > 1) answers.birthMonth - 1 else 12 },
            onPlus = { answers.birthMonth = if (answers.birthMonth < 12) answers.birthMonth + 1 else 1 },
            modifier = Modifier.weight(1f)
        )
        StepperColumn(
            label = "Year",
            value = "${answers.birthYear}",
            onMinus = { if (answers.birthYear > 1940) answers.birthYear-- },
            onPlus = { if (answers.birthYear < 2015) answers.birthYear++ },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MeasurePicker(
    valueText: String,
    unit: String,
    units: List<String>,
    onUnitChange: (String) -> Unit,
    sliderValue: Float,
    sliderRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Unit toggle
        Row(
            modifier = Modifier
                .width(222.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(OSurface01)
                .padding(4.dp)
        ) {
            units.forEach { u ->
                val selected = u == unit
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (selected) OPrimary else Color.Transparent)
                        .clickable { onUnitChange(u) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = u,
                        color = if (selected) OTextInverse else OTextSecondary,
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
                color = OPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        Spacer(Modifier.height(28.dp))
        // Ruler ticks
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(OSurface01)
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
                                isCenter -> OPrimary
                                isMajor -> OTextSecondary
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
                    .background(OSurface02)
                    .clickable {
                        onValueChange((sliderValue - 1).coerceIn(sliderRange.start, sliderRange.endInclusive))
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(text = "−", color = OPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = sliderValue,
                onValueChange = onValueChange,
                valueRange = sliderRange,
                colors = SliderDefaults.colors(
                    thumbColor = OPrimary,
                    activeTrackColor = OPrimary,
                    inactiveTrackColor = OProgressTrack
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(OSurface02)
                    .clickable {
                        onValueChange((sliderValue + 1).coerceIn(sliderRange.start, sliderRange.endInclusive))
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(text = "+", color = OPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = "±1",
            color = OTextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FrequencyPicker(answers: Answers) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "${answers.frequency}",
            color = Color.White,
            fontSize = 64.sp,
            lineHeight = 64.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "days per week",
            color = OPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(36.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (day in 1..7) {
                val selected = day == answers.frequency
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (selected) OPrimary else OSurface01)
                        .border(
                            1.dp,
                            if (selected) OPrimary else OSurface03,
                            CircleShape
                        )
                        .clickable { answers.frequency = day },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$day",
                        color = if (selected) OTextInverse else Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationPicker(answers: Answers) {
    val options = listOf(10, 20, 30, 40, 50, 60, 120, 180)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "${answers.durationMin}",
                color = Color.White,
                fontSize = 64.sp,
                lineHeight = 64.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "minutes",
                color = OPrimary,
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
            options.forEach { minutes ->
                val selected = minutes == answers.durationMin
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) OPrimary else OSurface01)
                        .border(
                            1.dp,
                            if (selected) OPrimary else OSurface03,
                            RoundedCornerShape(999.dp)
                        )
                        .clickable { answers.durationMin = minutes }
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "$minutes min",
                        color = if (selected) OTextInverse else Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Custom", color = OTextSecondary, fontSize = 14.sp)
            Spacer(Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(OSurface02)
                    .clickable { if (answers.durationMin > 5) answers.durationMin -= 5 },
                contentAlignment = Alignment.Center
            ) {
                Text(text = "−", color = OPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "${answers.durationMin} min",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(OSurface02)
                    .clickable { if (answers.durationMin < 300) answers.durationMin += 5 },
                contentAlignment = Alignment.Center
            ) {
                Text(text = "+", color = OPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllergyPicker(answers: Answers) {
    val options = listOf(
        "Milk", "Eggs", "Peanuts", "Tree nuts", "Wheat",
        "Soy", "Fish", "Shellfish", "Other", "None"
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { option ->
            val selected = option in answers.allergies
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (selected) OPrimary else OSurface01)
                    .border(
                        1.dp,
                        if (selected) OPrimary else OSurface03,
                        RoundedCornerShape(999.dp)
                    )
                    .clickable {
                        answers.allergies = when {
                            option == "None" -> setOf("None")
                            selected -> (answers.allergies - option)
                                .ifEmpty { setOf("None") }
                            else -> (answers.allergies - "None") + option
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Text(
                    text = option,
                    color = if (selected) OTextInverse else Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SummaryList(answers: Answers, onEditStep: (Int) -> Unit) {
    val groups: List<Pair<String, List<Triple<String, String, Int>>>> = listOf(
        "About you" to listOf(
            Triple("Gender", answers.gender, 2),
            Triple(
                "Date of birth",
                "${answers.birthDay} ${MonthNames[answers.birthMonth - 1]} ${answers.birthYear}",
                3
            ),
            Triple("Height", "${answers.heightCm} cm", 4),
            Triple("Current weight", "${answers.weightKg} kg", 5)
        ),
        "Workout plan" to listOf(
            Triple("Fitness goal", answers.goal, 6),
            Triple("Target weight", "${answers.targetKg} kg", 7),
            Triple("Fitness level", answers.level, 8),
            Triple("Workout location", answers.location, 9),
            Triple("Frequency", "${answers.frequency} days / week", 10),
            Triple("Duration", "${answers.durationMin} min", 11)
        ),
        "Nutrition" to listOf(
            Triple("Meal plan", answers.mealPlan, 12),
            Triple(
                "Food allergies",
                if (answers.allergies.isEmpty()) "None"
                else answers.allergies.joinToString(", "),
                13
            )
        )
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        groups.forEach { (groupTitle, rows) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(OSurface01)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(Color(0xFF12282E))
                        .padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = groupTitle,
                        color = OPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                rows.forEach { (label, value, editStep) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditStep(editStep) }
                            .padding(start = 12.dp, end = 10.dp, top = 7.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            color = OTextSecondary,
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
                        Text(text = "›", color = OTextSecondary, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}
