package com.minhaj.fitnessapp

import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.time.LocalDate
import kotlin.math.roundToInt

// Private design tokens (dark theme, matching Home / Onboarding).
private val WBg = Color(0xFF050C10)
private val WSurface01 = Color(0xFF101A20)
private val WSurface02 = Color(0xFF16242B)
private val WSurface03 = Color(0xFF1D3038)
private val WPrimary = Color(0xFF00F5EE)
private val WPrimaryPressed = Color(0xFF00BDB8)
private val WPrimarySoft = Color(0xFF003D40)
private val WTextSecondary = Color(0xFFB4BEC7)
private val WProgressTrack = Color(0xFF35464F)
private val WTextInverse = Color(0xFF041012)
private val WSelectedBg = Color(0xFF0B2D31)
private val WGradientEnd = Color(0xFF00D4FF)
private val WRoutineBg = Color(0xFF10272E)
private val WDanger = Color(0xFFFF6B6B)

private data class WExercise(
    val group: String,
    val name: String,
    val sets: Int,
    val reps: Int
) {
    val key: String get() = "$group|$name"
}

private data class WSuggestedDay(
    val routine: String,
    val exercises: List<WExercise>
)

// Exercise catalog per muscle group (custom plan builder).
private val WCatalog: List<Pair<String, List<String>>> = listOf(
    "Chest" to listOf("Incline Chest Press", "Decline Chest Press", "Pec Dec Fly", "Push-up"),
    "Back" to listOf("Deadlift", "Lat Pulldown", "Seated Row", "Single-Arm Machine Row"),
    "Shoulder" to listOf("Machine Shoulder Press", "Dumbbell Shoulder Press", "Dumbbell Side Raises"),
    "Biceps" to listOf("Barbell Curl", "Preacher Curl", "Hammer Curl"),
    "Triceps" to listOf("Triceps Push Down", "Triceps Extension", "Triceps Dips"),
    "Forearms" to listOf("Reverse Barbell Curl", "Wrist Curl", "Reverse Wrist Curl"),
    "Legs" to listOf(
        "Goblet Squats", "Barbell Squats", "Leg Press",
        "Leg Extension", "Leg Curl", "Calf Raises"
    ),
    "Abs" to listOf("Leg Raises", "Crunches", "Bicycle Crunches")
)

// Default sets/reps alternate 3x12 / 3x10 by position inside the group, as in the design.
private fun wDefaultReps(group: String, name: String): Int {
    val names = WCatalog.firstOrNull { it.first == group }?.second ?: return 12
    val index = names.indexOf(name)
    return if (index < 0 || index % 2 == 0) 12 else 10
}

private fun wEx(group: String, name: String): WExercise =
    WExercise(group, name, 3, wDefaultReps(group, name))

private val WSuggestedPlan: List<WSuggestedDay> = listOf(
    WSuggestedDay(
        "Push & Cardio",
        listOf(
            wEx("Chest", "Incline Chest Press"),
            wEx("Chest", "Decline Chest Press"),
            wEx("Chest", "Pec Dec Fly"),
            wEx("Shoulder", "Machine Shoulder Press"),
            wEx("Shoulder", "Dumbbell Shoulder Press"),
            wEx("Shoulder", "Dumbbell Side Raises"),
            wEx("Triceps", "Triceps Push Down"),
            wEx("Triceps", "Triceps Extension"),
            wEx("Triceps", "Triceps Dips")
        )
    ),
    WSuggestedDay(
        "Pull & Cardio",
        listOf(
            wEx("Back", "Deadlift"),
            wEx("Back", "Lat Pulldown"),
            wEx("Back", "Seated Row"),
            wEx("Back", "Single-Arm Machine Row"),
            wEx("Biceps", "Barbell Curl"),
            wEx("Biceps", "Preacher Curl"),
            wEx("Biceps", "Hammer Curl"),
            wEx("Forearms", "Reverse Barbell Curl")
        )
    ),
    WSuggestedDay(
        "Legs & Cardio",
        listOf(
            // Design names this one "Goblet Squats or Barbell Squats" (3x12).
            WExercise("Legs", "Goblet Squats or Barbell Squats", 3, 12),
            WExercise("Legs", "Leg Press", 3, 10),
            WExercise("Legs", "Leg Extension", 3, 12),
            WExercise("Legs", "Leg Curl", 3, 10),
            WExercise("Legs", "Calf Raises", 3, 12),
            wEx("Abs", "Leg Raises")
        )
    )
)

/** Today's suggested workout, for the Home card. */
data class TodayWorkout(
    val dayIndex: Int,
    val title: String,
    val exerciseCount: Int,
    val totalSets: Int,
    val isRestDay: Boolean
)

// Training weekdays (Mon=1..Sun=7) for each weekly frequency.
private fun wTrainingWeekdays(frequency: Int): Set<Int> = when (frequency) {
    in 0..1 -> setOf(1)
    2 -> setOf(1, 4)
    3 -> setOf(1, 3, 5)
    4 -> setOf(1, 2, 4, 5)
    5 -> setOf(1, 2, 3, 4, 5)
    6 -> setOf(1, 2, 3, 4, 5, 6)
    else -> setOf(1, 2, 3, 4, 5, 6, 7)
}

/**
 * Rotates Push/Pull/Legs across the user's training days: the plan day is
 * the training-day ordinal (counted across weeks) modulo 3. On a rest day
 * it returns the next training day's workout with isRestDay = true.
 */
fun todaysSuggestedWorkout(frequency: Int, today: LocalDate = LocalDate.now()): TodayWorkout {
    val trainingDays = wTrainingWeekdays(frequency)
    var date = today
    var isRestDay = false
    while (date.dayOfWeek.value !in trainingDays) {
        isRestDay = true
        date = date.plusDays(1)
    }
    val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    val ordinalInWeek = trainingDays.count { it < date.dayOfWeek.value }
    val ordinal = (monday.toEpochDay() / 7) * trainingDays.size + ordinalInWeek
    val dayIndex = ((ordinal % WSuggestedPlan.size) + WSuggestedPlan.size).toInt() %
        WSuggestedPlan.size
    val plan = WSuggestedPlan[dayIndex]
    return TodayWorkout(
        dayIndex = dayIndex,
        title = plan.exercises.map { it.group }.distinct().joinToString(", "),
        exerciseCount = plan.exercises.size,
        totalSets = plan.exercises.sumOf { it.sets },
        isRestDay = isRestDay
    )
}

private val WEquipment: Map<String, String> = mapOf(
    "Incline Chest Press" to "Dumbbells  •  Incline bench",
    "Decline Chest Press" to "Dumbbells  •  Decline bench",
    "Pec Dec Fly" to "Pec deck machine",
    "Push-up" to "Bodyweight  •  Floor",
    "Deadlift" to "Barbell  •  Weight plates",
    "Lat Pulldown" to "Cable machine  •  Lat bar",
    "Seated Row" to "Cable machine  •  Row handle",
    "Single-Arm Machine Row" to "Row machine",
    "Machine Shoulder Press" to "Shoulder press machine",
    "Dumbbell Shoulder Press" to "Dumbbells  •  Bench",
    "Dumbbell Side Raises" to "Dumbbells",
    "Barbell Curl" to "Barbell",
    "Preacher Curl" to "EZ bar  •  Preacher bench",
    "Hammer Curl" to "Dumbbells",
    "Triceps Push Down" to "Cable machine  •  Rope / bar",
    "Triceps Extension" to "Dumbbell  •  Bench",
    "Triceps Dips" to "Parallel bars  •  Bodyweight",
    "Reverse Barbell Curl" to "Barbell",
    "Wrist Curl" to "Dumbbells  •  Bench",
    "Reverse Wrist Curl" to "Dumbbells  •  Bench",
    "Goblet Squats" to "Dumbbell / kettlebell",
    "Barbell Squats" to "Barbell  •  Squat rack",
    "Goblet Squats or Barbell Squats" to "Dumbbell / kettlebell  •  or barbell + rack",
    "Leg Press" to "Leg press machine",
    "Leg Extension" to "Leg extension machine",
    "Leg Curl" to "Leg curl machine",
    "Calf Raises" to "Calf raise machine / step",
    "Leg Raises" to "Pull-up bar / floor",
    "Crunches" to "Bodyweight  •  Mat",
    "Bicycle Crunches" to "Bodyweight  •  Mat"
)

private fun wGrouped(exercises: List<WExercise>): List<Pair<String, List<WExercise>>> =
    exercises.groupBy { it.group }.entries.map { it.key to it.value }

// ---- Persistence: SharedPreferences "workout" ----
// Keys: exists (Boolean), active (Boolean), day1/day2/day3 (String).
// Each day string: "Group:Exercise:sets:reps;Group:Exercise:sets:reps;..."

private fun wSerializeDay(exercises: List<WExercise>): String =
    exercises.joinToString(";") { "${it.group}:${it.name}:${it.sets}:${it.reps}" }

private fun wParseDay(raw: String?): List<WExercise> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(";").mapNotNull { part ->
        val fields = part.split(":")
        if (fields.size != 4) return@mapNotNull null
        val sets = fields[2].toIntOrNull() ?: return@mapNotNull null
        val reps = fields[3].toIntOrNull() ?: return@mapNotNull null
        WExercise(fields[0], fields[1], sets, reps)
    }
}

private fun wLoadCustomPlan(context: Context): List<List<WExercise>>? {
    val prefs = context.getSharedPreferences("workout", Context.MODE_PRIVATE)
    if (!prefs.getBoolean("exists", false)) return null
    return (1..3).map { wParseDay(prefs.getString("day$it", null)) }
}

private fun wSaveCustomPlan(context: Context, plan: List<List<WExercise>>, active: Boolean) {
    val editor = context.getSharedPreferences("workout", Context.MODE_PRIVATE).edit()
    editor.putBoolean("exists", true)
    editor.putBoolean("active", active)
    plan.forEachIndexed { index, day -> editor.putString("day${index + 1}", wSerializeDay(day)) }
    editor.apply()
    SupabaseSync.pushAll(context)
}

private fun wClearCustomPlan(context: Context) {
    context.getSharedPreferences("workout", Context.MODE_PRIVATE).edit()
        .remove("exists").remove("active")
        .remove("day1").remove("day2").remove("day3")
        .apply()
    SupabaseSync.pushAll(context)
}

private fun wLoadActive(context: Context): Boolean =
    context.getSharedPreferences("workout", Context.MODE_PRIVATE).getBoolean("active", false)

// ---- Persistence: in-progress session checks, SharedPreferences "workout_session" ----
// Keyed by date + plan ("suggested"/"custom") + day, so checked exercises and
// cardio survive leaving the session, switching tabs and restarting the app.
// Previous days' state is pruned on load and never carries over.

private data class WSessionChecks(
    val exercises: Set<String>,
    val cardio: Set<String>
)

private fun wSessionPrefs(context: Context) =
    context.getSharedPreferences("workout_session", Context.MODE_PRIVATE)

private fun wSessionKey(planKey: String, day: Int, part: String): String =
    "${LocalDate.now()}|$planKey|$day|$part"

private fun wPruneStaleSessionChecks(context: Context) {
    val prefs = wSessionPrefs(context)
    val todayPrefix = "${LocalDate.now()}|"
    val stale = prefs.all.keys.filter { !it.startsWith(todayPrefix) }
    if (stale.isEmpty()) return
    val editor = prefs.edit()
    stale.forEach { editor.remove(it) }
    editor.apply()
}

private fun wLoadSessionChecks(context: Context, planKey: String, day: Int): WSessionChecks {
    wPruneStaleSessionChecks(context)
    val prefs = wSessionPrefs(context)
    return WSessionChecks(
        exercises = prefs.getStringSet(wSessionKey(planKey, day, "exercises"), emptySet())
            ?.toSet() ?: emptySet(),
        cardio = prefs.getStringSet(wSessionKey(planKey, day, "cardio"), emptySet())
            ?.toSet() ?: emptySet()
    )
}

private fun wSaveSessionChecks(
    context: Context,
    planKey: String,
    day: Int,
    exercises: Set<String>,
    cardio: Set<String>
) {
    wSessionPrefs(context).edit()
        .putStringSet(wSessionKey(planKey, day, "exercises"), exercises)
        .putStringSet(wSessionKey(planKey, day, "cardio"), cardio)
        .apply()
}

private fun wClearSessionChecks(context: Context, planKey: String, day: Int) {
    wSessionPrefs(context).edit()
        .remove(wSessionKey(planKey, day, "exercises"))
        .remove(wSessionKey(planKey, day, "cardio"))
        .apply()
}

// ---- Shared UI pieces ----

@Composable
private fun WPrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (enabled) {
                    Brush.horizontalGradient(listOf(WPrimary, WGradientEnd))
                } else {
                    Brush.horizontalGradient(listOf(WSurface03, WSurface03))
                }
            )
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) WTextInverse else WTextSecondary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun WSecondaryButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(WSurface02)
            .border(1.dp, WProgressTrack, RoundedCornerShape(999.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun WBackButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(WSurface01)
            .border(1.dp, WSurface03, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun WCheckCircle(checked: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (checked) WPrimary else Color.Transparent)
            .border(1.5.dp, if (checked) WPrimary else WProgressTrack, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Done",
                tint = WTextInverse,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

// Pill tab bar used for Suggested Plan / My Plan (46dp track, 38dp gradient thumb).
@Composable
private fun WPillTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(WSurface01)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { index, label ->
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (isSelected) {
                            Brush.horizontalGradient(listOf(WPrimary, WGradientEnd))
                        } else {
                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) WTextInverse else WTextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// Day 1 / Day 2 / Day 3 selector pills.
@Composable
private fun WDayPills(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isSelected) WSelectedBg else WSurface01)
                    .border(
                        1.dp,
                        if (isSelected) WPrimary else WSurface03,
                        RoundedCornerShape(999.dp)
                    )
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) WPrimary else WTextSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// One muscle-group card: cyan group title, Sets/Reps column labels, numbered rows.
// When checkedKeys is non-null each row gets a check toggle (workout session);
// onExerciseTap opens the preview sheet in the session.
@Composable
private fun WGroupCard(
    group: String,
    exercises: List<WExercise>,
    numbered: Boolean = true,
    checkedKeys: Set<String>? = null,
    onToggle: ((WExercise) -> Unit)? = null,
    onExerciseTap: ((WExercise) -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(WSurface01)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = group,
                color = WPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Sets",
                color = WTextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(52.dp)
            )
            Text(
                text = "Reps",
                color = WTextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(52.dp)
            )
            if (checkedKeys != null) Spacer(modifier = Modifier.width(40.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(WSurface03)
        )
        exercises.forEachIndexed { index, exercise ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onExerciseTap != null) {
                            Modifier.clickable { onExerciseTap(exercise) }
                        } else {
                            Modifier
                        }
                    )
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (numbered) {
                    Text(
                        text = "${index + 1}.",
                        color = WTextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.width(29.dp)
                    )
                }
                Text(
                    text = exercise.name,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${exercise.sets}",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(52.dp)
                )
                Text(
                    text = "${exercise.reps}",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(52.dp)
                )
                if (checkedKeys != null && onToggle != null) {
                    Box(
                        modifier = Modifier.width(40.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        WCheckCircle(checked = exercise.key in checkedKeys) { onToggle(exercise) }
                    }
                }
            }
        }
    }
}

// Cardio card (Treadmill 20 min + Cycling 15 min), optional and checkable.
@Composable
private fun WCardioCard(
    checked: Set<String>? = null,
    onToggle: ((String) -> Unit)? = null
) {
    val items = listOf(
        Triple("Treadmill", "20 min", Icons.Filled.DirectionsRun),
        Triple("Cycling", "15 min", Icons.Filled.DirectionsBike)
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(WSurface01)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Cardio",
                color = WPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(WPrimarySoft)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Optional",
                    color = WPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(WSurface03)
        )
        items.forEach { (name, duration, icon) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(WSurface02),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = name,
                        tint = WPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = name,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = duration,
                    color = WTextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (checked != null && onToggle != null) {
                    Spacer(modifier = Modifier.width(12.dp))
                    WCheckCircle(checked = name in checked) { onToggle(name) }
                }
            }
        }
    }
}

// ---- Main flow ----

private enum class WScreen { Root, Builder, Session, Summary }

/**
 * Self-contained Workout tab: Suggested Plan / My Plan tabs, custom plan
 * builder (3 days x 3 steps), workout session with cardio checklist, and
 * session summary. Custom plan persists in SharedPreferences "workout".
 */
@Composable
fun WorkoutFlow(
    initialSessionDay: Int? = null,
    onInitialSessionConsumed: () -> Unit = {}
) {
    val context = LocalContext.current

    var screen by remember {
        mutableStateOf(if (initialSessionDay != null) WScreen.Session else WScreen.Root)
    }
    var rootTab by remember { mutableIntStateOf(0) } // 0 = Suggested, 1 = My Plan
    var suggestedDay by remember { mutableIntStateOf(0) }
    var myDay by remember { mutableIntStateOf(0) }

    var customPlan by remember { mutableStateOf(wLoadCustomPlan(context)) }
    var planActive by remember { mutableStateOf(wLoadActive(context)) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Builder state (one day at a time; drafts keep the other days while creating).
    var builderDay by remember { mutableIntStateOf(0) }
    var builderStep by remember { mutableIntStateOf(1) }
    var editingExistingDay by remember { mutableStateOf(false) }
    var draftDays by remember { mutableStateOf<Map<Int, List<WExercise>>>(emptyMap()) }
    var selectedGroups by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedExercises by remember { mutableStateOf<Set<String>>(emptySet()) }
    var setsReps by remember { mutableStateOf<Map<String, Pair<Int, Int>>>(emptyMap()) }

    // Session state; check state persists in SharedPreferences (see above).
    var sessionLabel by remember { mutableStateOf("SUGGESTED PLAN") }
    var sessionPlanKey by remember { mutableStateOf("suggested") }
    var sessionRoutine by remember {
        mutableStateOf(
            initialSessionDay?.let { WSuggestedPlan[it].routine } ?: ""
        )
    }
    var sessionDay by remember { mutableIntStateOf(initialSessionDay ?: 0) }
    var sessionExercises by remember {
        mutableStateOf(
            initialSessionDay?.let { WSuggestedPlan[it].exercises } ?: emptyList()
        )
    }
    androidx.compose.runtime.LaunchedEffect(initialSessionDay) {
        if (initialSessionDay != null) onInitialSessionConsumed()
    }
    val initialChecks = remember {
        initialSessionDay?.let { wLoadSessionChecks(context, "suggested", it) }
    }
    var checkedExercises by remember {
        mutableStateOf(initialChecks?.exercises ?: emptySet())
    }
    var checkedCardio by remember {
        mutableStateOf(initialChecks?.cardio ?: emptySet())
    }
    var previewExercise by remember { mutableStateOf<WExercise?>(null) }

    fun currentBuilderExercises(): List<WExercise> {
        val result = mutableListOf<WExercise>()
        WCatalog.forEach { (group, names) ->
            if (group in selectedGroups) {
                names.forEach { name ->
                    val key = "$group|$name"
                    if (key in selectedExercises) {
                        val sr = setsReps[key] ?: (3 to wDefaultReps(group, name))
                        result.add(WExercise(group, name, sr.first, sr.second))
                    }
                }
            }
        }
        return result
    }

    fun initBuilderDay(day: Int, source: List<WExercise>) {
        builderDay = day
        builderStep = 1
        selectedGroups = source.map { it.group }.toSet()
        selectedExercises = source.map { it.key }.toSet()
        setsReps = source.associate { it.key to (it.sets to it.reps) }
    }

    fun startCreatePlan() {
        editingExistingDay = false
        draftDays = emptyMap()
        initBuilderDay(0, emptyList())
        screen = WScreen.Builder
    }

    fun startEditDay(day: Int) {
        editingExistingDay = true
        draftDays = emptyMap()
        initBuilderDay(day, customPlan?.getOrNull(day) ?: emptyList())
        screen = WScreen.Builder
    }

    fun switchBuilderDay(day: Int) {
        if (day == builderDay) return
        // Keep whatever is picked for the current day as a draft.
        draftDays = draftDays + (builderDay to currentBuilderExercises())
        val source = draftDays[day]
            ?: if (editingExistingDay) customPlan?.getOrNull(day) ?: emptyList() else emptyList()
        initBuilderDay(day, source)
    }

    fun saveBuilderDay() {
        val exercises = currentBuilderExercises()
        if (editingExistingDay) {
            val current = customPlan ?: listOf(emptyList(), emptyList(), emptyList())
            val updated = current.mapIndexed { index, day ->
                if (index == builderDay) exercises else day
            }
            customPlan = updated
            wSaveCustomPlan(context, updated, planActive)
            myDay = builderDay
            rootTab = 1
            screen = WScreen.Root
            return
        }
        val drafts = draftDays + (builderDay to exercises)
        draftDays = drafts
        if (builderDay < 2) {
            initBuilderDay(builderDay + 1, drafts[builderDay + 1] ?: emptyList())
            return
        }
        val firstEmpty = (0..2).firstOrNull { drafts[it].isNullOrEmpty() }
        if (firstEmpty != null) {
            initBuilderDay(firstEmpty, drafts[firstEmpty] ?: emptyList())
            return
        }
        val plan = (0..2).map { drafts[it] ?: emptyList() }
        customPlan = plan
        planActive = false
        wSaveCustomPlan(context, plan, false)
        myDay = 0
        rootTab = 1
        screen = WScreen.Root
    }

    fun startSession(
        label: String,
        planKey: String,
        routine: String,
        day: Int,
        exercises: List<WExercise>
    ) {
        sessionLabel = label
        sessionPlanKey = planKey
        sessionRoutine = routine
        sessionDay = day
        sessionExercises = exercises
        // Restore today's saved checks (e.g. after leaving mid-workout);
        // drop keys that no longer belong to this day's exercise list.
        val saved = wLoadSessionChecks(context, planKey, day)
        checkedExercises = saved.exercises.intersect(exercises.map { it.key }.toSet())
        checkedCardio = saved.cardio.intersect(setOf("Treadmill", "Cycling"))
        previewExercise = null
        screen = WScreen.Session
    }

    fun builderBack() {
        if (builderStep > 1) {
            builderStep -= 1
        } else {
            rootTab = 1
            screen = WScreen.Root
        }
    }

    BackHandler(enabled = screen != WScreen.Root) {
        when (screen) {
            WScreen.Builder -> builderBack()
            WScreen.Session -> screen = WScreen.Root
            WScreen.Summary -> screen = WScreen.Root
            WScreen.Root -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WBg)
    ) {
        when (screen) {
            WScreen.Root -> WRootScreen(
                rootTab = rootTab,
                onTabChange = { rootTab = it },
                suggestedDay = suggestedDay,
                onSuggestedDayChange = { suggestedDay = it },
                myDay = myDay,
                onMyDayChange = { myDay = it },
                customPlan = customPlan,
                planActive = planActive,
                onCreatePlan = { startCreatePlan() },
                onEditDay = { startEditDay(it) },
                onSetActive = {
                    planActive = true
                    customPlan?.let { wSaveCustomPlan(context, it, true) }
                },
                onDeletePlan = { showDeleteDialog = true },
                onStartSuggested = { day ->
                    val plan = WSuggestedPlan[day]
                    startSession("SUGGESTED PLAN", "suggested", plan.routine, day, plan.exercises)
                },
                onStartCustom = { day ->
                    startSession(
                        "MY WORKOUT PLAN",
                        "custom",
                        "My Workout Plan",
                        day,
                        customPlan?.getOrNull(day) ?: emptyList()
                    )
                }
            )

            WScreen.Builder -> WBuilderScreen(
                day = builderDay,
                step = builderStep,
                editingExistingDay = editingExistingDay,
                selectedGroups = selectedGroups,
                selectedExercises = selectedExercises,
                setsReps = setsReps,
                onBack = { builderBack() },
                onDayChange = { switchBuilderDay(it) },
                onToggleGroup = { group ->
                    selectedGroups =
                        if (group in selectedGroups) selectedGroups - group else selectedGroups + group
                },
                onToggleExercise = { key ->
                    selectedExercises =
                        if (key in selectedExercises) selectedExercises - key
                        else selectedExercises + key
                },
                onSetsRepsChange = { key, sets, reps ->
                    setsReps = setsReps + (key to (sets to reps))
                },
                onNext = { if (builderStep < 3) builderStep += 1 },
                onSave = { saveBuilderDay() }
            )

            WScreen.Session -> WSessionScreen(
                label = sessionLabel,
                day = sessionDay,
                exercises = sessionExercises,
                checkedExercises = checkedExercises,
                checkedCardio = checkedCardio,
                onBack = { screen = WScreen.Root },
                onToggleExercise = { exercise ->
                    checkedExercises =
                        if (exercise.key in checkedExercises) checkedExercises - exercise.key
                        else checkedExercises + exercise.key
                    wSaveSessionChecks(
                        context, sessionPlanKey, sessionDay, checkedExercises, checkedCardio
                    )
                },
                onToggleCardio = { name ->
                    checkedCardio =
                        if (name in checkedCardio) checkedCardio - name else checkedCardio + name
                    wSaveSessionChecks(
                        context, sessionPlanKey, sessionDay, checkedExercises, checkedCardio
                    )
                },
                onExerciseTap = { previewExercise = it },
                onFinish = {
                    recordWorkoutCompletion(
                        context,
                        loadUserProfile(context).durationMin
                    )
                    screen = WScreen.Summary
                }
            )

            WScreen.Summary -> WSummaryScreen(
                day = sessionDay,
                routine = sessionRoutine,
                exercises = sessionExercises,
                checkedExercises = checkedExercises,
                checkedCardio = checkedCardio,
                onResume = { screen = WScreen.Session },
                onDone = {
                    wClearSessionChecks(context, sessionPlanKey, sessionDay)
                    checkedExercises = emptySet()
                    checkedCardio = emptySet()
                    screen = WScreen.Root
                }
            )
        }
    }

    previewExercise?.let { exercise ->
        WExercisePreviewDialog(
            exercise = exercise,
            onDismiss = { previewExercise = null }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = WSurface01,
            title = {
                Text(
                    text = "Delete this plan?",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will delete all 3 days of your plan, including exercises, " +
                        "sets and reps. Your workout history will stay saved.",
                    color = WTextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    wClearCustomPlan(context)
                    customPlan = null
                    planActive = false
                    showDeleteDialog = false
                    rootTab = 1
                }) {
                    Text(text = "Delete Plan", color = WDanger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = "Cancel", color = WTextSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

// ---- Root: Suggested Plan / My Plan ----

@Composable
private fun WRootScreen(
    rootTab: Int,
    onTabChange: (Int) -> Unit,
    suggestedDay: Int,
    onSuggestedDayChange: (Int) -> Unit,
    myDay: Int,
    onMyDayChange: (Int) -> Unit,
    customPlan: List<List<WExercise>>?,
    planActive: Boolean,
    onCreatePlan: () -> Unit,
    onEditDay: (Int) -> Unit,
    onSetActive: () -> Unit,
    onDeletePlan: () -> Unit,
    onStartSuggested: (Int) -> Unit,
    onStartCustom: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 112.dp)
    ) {
        Text(
            text = "Workout",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(14.dp))
        WPillTabs(
            labels = listOf("Suggested Plan", "My Plan"),
            selected = rootTab,
            onSelect = onTabChange
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (rootTab == 0) {
            WSuggestedTab(
                day = suggestedDay,
                onDayChange = onSuggestedDayChange,
                hasCustomPlan = customPlan != null,
                onStart = { onStartSuggested(suggestedDay) },
                onCreateCustom = onCreatePlan,
                onOpenMyPlan = { onTabChange(1) }
            )
        } else if (customPlan == null) {
            WMyPlanEmpty(onCreatePlan = onCreatePlan)
        } else {
            WMyPlanTab(
                plan = customPlan,
                day = myDay,
                onDayChange = onMyDayChange,
                planActive = planActive,
                onSetActive = onSetActive,
                onEditDay = { onEditDay(myDay) },
                onDeletePlan = onDeletePlan,
                onStart = { onStartCustom(myDay) }
            )
        }
    }
}

@Composable
private fun WSuggestedTab(
    day: Int,
    onDayChange: (Int) -> Unit,
    hasCustomPlan: Boolean,
    onStart: () -> Unit,
    onCreateCustom: () -> Unit,
    onOpenMyPlan: () -> Unit
) {
    val plan = WSuggestedPlan[day]

    // Routine overview card: Day on the left, Routine on the right.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(WRoutineBg)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = "Day", color = WTextSecondary, fontSize = 13.sp)
            Text(
                text = "Day 0${day + 1}",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(46.dp)
                .background(WProgressTrack)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 20.dp)
        ) {
            Text(text = "Routine", color = WTextSecondary, fontSize = 13.sp)
            Text(
                text = plan.routine,
                color = WPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
    Spacer(modifier = Modifier.height(12.dp))
    WDayPills(
        labels = listOf("Day 01", "Day 02", "Day 03"),
        selected = day,
        onSelect = onDayChange
    )
    Spacer(modifier = Modifier.height(16.dp))

    wGrouped(plan.exercises).forEach { (group, exercises) ->
        WGroupCard(group = group, exercises = exercises)
        Spacer(modifier = Modifier.height(12.dp))
    }
    WCardioCard()
    Spacer(modifier = Modifier.height(20.dp))
    WPrimaryButton(text = "Start Workout", onClick = onStart)
    Spacer(modifier = Modifier.height(16.dp))

    // "My workout plans" entry card shown under the suggested plan in the design.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(WSurface01)
            .padding(16.dp)
    ) {
        Text(
            text = "My Plan",
            color = WTextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "My workout plans",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "View saved plans and drafts",
            color = WTextSecondary,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(14.dp))
        WSecondaryButton(
            text = if (hasCustomPlan) "View My Plan" else "Create Custom Plan",
            onClick = if (hasCustomPlan) onOpenMyPlan else onCreateCustom
        )
    }
}

@Composable
private fun WMyPlanEmpty(onCreatePlan: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(WSelectedBg)
                .border(1.dp, WPrimarySoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.FitnessCenter,
                contentDescription = null,
                tint = WPrimary,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "No workout plan yet",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Create a plan to organize your workouts.",
            color = WTextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        WPrimaryButton(text = "Create Plan", onClick = onCreatePlan)
    }
}

@Composable
private fun WMyPlanTab(
    plan: List<List<WExercise>>,
    day: Int,
    onDayChange: (Int) -> Unit,
    planActive: Boolean,
    onSetActive: () -> Unit,
    onEditDay: () -> Unit,
    onDeletePlan: () -> Unit,
    onStart: () -> Unit
) {
    val exercises = plan.getOrNull(day) ?: emptyList()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "My Workout Plan",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (planActive) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(WPrimarySoft)
                    .border(1.dp, WPrimary, RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Active",
                    color = WPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(WSurface02)
                    .border(1.dp, WProgressTrack, RoundedCornerShape(999.dp))
                    .clickable { onSetActive() }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Set Active",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(14.dp))
    WDayPills(
        labels = listOf("Day 1", "Day 2", "Day 3"),
        selected = day,
        onSelect = onDayChange
    )
    Spacer(modifier = Modifier.height(18.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Day ${day + 1} exercises",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(WSurface02)
                .clickable { onEditDay() }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = null,
                tint = WPrimary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Edit day",
                color = WPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
    Spacer(modifier = Modifier.height(12.dp))

    if (exercises.isEmpty()) {
        Text(
            text = "No exercises for Day ${day + 1} yet. Tap Edit day to add some.",
            color = WTextSecondary,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
    } else {
        wGrouped(exercises).forEach { (group, groupExercises) ->
            WGroupCard(group = group, exercises = groupExercises, numbered = false)
            Spacer(modifier = Modifier.height(12.dp))
        }
        WCardioCard()
        Spacer(modifier = Modifier.height(20.dp))
        WPrimaryButton(text = "Start Workout", onClick = onStart)
        Spacer(modifier = Modifier.height(14.dp))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(999.dp))
            .border(1.dp, WDanger, RoundedCornerShape(999.dp))
            .clickable { onDeletePlan() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Delete plan",
            color = WDanger,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ---- Custom plan builder (Step 1 groups, Step 2 exercises, Step 3 sets & reps) ----

@Composable
private fun WBuilderScreen(
    day: Int,
    step: Int,
    editingExistingDay: Boolean,
    selectedGroups: Set<String>,
    selectedExercises: Set<String>,
    setsReps: Map<String, Pair<Int, Int>>,
    onBack: () -> Unit,
    onDayChange: (Int) -> Unit,
    onToggleGroup: (String) -> Unit,
    onToggleExercise: (String) -> Unit,
    onSetsRepsChange: (String, Int, Int) -> Unit,
    onNext: () -> Unit,
    onSave: () -> Unit
) {
    val chosenGroups = WCatalog.filter { it.first in selectedGroups }
    val everyGroupHasExercise = chosenGroups.isNotEmpty() && chosenGroups.all { (group, names) ->
        names.any { "$group|$it" in selectedExercises }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 112.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WBackButton(onClick = onBack)
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "Create Plan",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Step $step of 3",
                color = WPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        WDayPills(
            labels = listOf("Day 1", "Day 2", "Day 3"),
            selected = day,
            onSelect = onDayChange
        )
        Spacer(modifier = Modifier.height(22.dp))

        when (step) {
            1 -> {
                Text(
                    text = "Choose workout",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Select one or more muscle groups.",
                    color = WTextSecondary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(18.dp))
                WCatalog.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { (group, names) ->
                            val isSelected = group in selectedGroups
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSelected) WSelectedBg else WSurface01)
                                    .border(
                                        1.dp,
                                        if (isSelected) WPrimary else WSurface03,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onToggleGroup(group) }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group,
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${names.size} exercises",
                                        color = WTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = WPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                if (selectedGroups.isEmpty()) {
                    Text(
                        text = "Select at least one muscle group.",
                        color = WTextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
                WPrimaryButton(
                    text = "Next",
                    enabled = selectedGroups.isNotEmpty(),
                    onClick = onNext
                )
            }

            2 -> {
                Text(
                    text = "Choose exercises",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pick the exercises you want for Day ${day + 1}.",
                    color = WTextSecondary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(18.dp))
                chosenGroups.forEach { (group, names) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(WSurface01)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = group,
                            color = WPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(WSurface03)
                        )
                        names.forEach { name ->
                            val key = "$group|$name"
                            val isSelected = key in selectedExercises
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleExercise(key) }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = name,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                WCheckCircle(checked = isSelected) { onToggleExercise(key) }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Text(
                    text = "Choose at least one exercise in each group.",
                    color = WTextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                WPrimaryButton(
                    text = "Save Exercises",
                    enabled = everyGroupHasExercise,
                    onClick = onNext
                )
            }

            else -> {
                Text(
                    text = "Sets & reps",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Adjust each exercise for Day ${day + 1}.",
                    color = WTextSecondary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(18.dp))
                chosenGroups.forEach { (group, names) ->
                    val chosen = names.filter { "$group|$it" in selectedExercises }
                    if (chosen.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(WSurface01)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group,
                                    color = WPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Sets",
                                    color = WTextSecondary,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(104.dp)
                                )
                                Text(
                                    text = "Reps",
                                    color = WTextSecondary,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(104.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(WSurface03)
                            )
                            chosen.forEach { name ->
                                val key = "$group|$name"
                                val sr = setsReps[key] ?: (3 to wDefaultReps(group, name))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = name,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    WStepper(
                                        value = sr.first,
                                        onMinus = {
                                            onSetsRepsChange(
                                                key,
                                                (sr.first - 1).coerceAtLeast(1),
                                                sr.second
                                            )
                                        },
                                        onPlus = {
                                            onSetsRepsChange(
                                                key,
                                                (sr.first + 1).coerceAtMost(10),
                                                sr.second
                                            )
                                        }
                                    )
                                    WStepper(
                                        value = sr.second,
                                        onMinus = {
                                            onSetsRepsChange(
                                                key,
                                                sr.first,
                                                (sr.second - 1).coerceAtLeast(1)
                                            )
                                        },
                                        onPlus = {
                                            onSetsRepsChange(
                                                key,
                                                sr.first,
                                                (sr.second + 1).coerceAtMost(50)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                WPrimaryButton(
                    text = when {
                        editingExistingDay -> "Save Day ${day + 1}"
                        day < 2 -> "Save Day ${day + 1}"
                        else -> "Create Plan"
                    },
                    enabled = everyGroupHasExercise,
                    onClick = onSave
                )
            }
        }
    }
}

@Composable
private fun WStepper(value: Int, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        modifier = Modifier.width(104.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        WStepButton(icon = Icons.Filled.Remove, description = "Decrease", onClick = onMinus)
        Text(
            text = "$value",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(36.dp)
        )
        WStepButton(icon = Icons.Filled.Add, description = "Increase", onClick = onPlus)
    }
}

@Composable
private fun WStepButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(WSurface02)
            .border(1.dp, WSurface03, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = WPrimary,
            modifier = Modifier.size(16.dp)
        )
    }
}

// ---- Workout session ----

@Composable
private fun WSessionScreen(
    label: String,
    day: Int,
    exercises: List<WExercise>,
    checkedExercises: Set<String>,
    checkedCardio: Set<String>,
    onBack: () -> Unit,
    onToggleExercise: (WExercise) -> Unit,
    onToggleCardio: (String) -> Unit,
    onExerciseTap: (WExercise) -> Unit,
    onFinish: () -> Unit
) {
    val totalSets = exercises.sumOf { it.sets }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 112.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WBackButton(onClick = onBack)
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "Workout session",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = label,
            color = WPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Day ${day + 1}",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${exercises.size} exercises  •  $totalSets sets  •  35 min optional cardio",
            color = WTextSecondary,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(18.dp))

        WCardioCard(checked = checkedCardio, onToggle = onToggleCardio)
        Spacer(modifier = Modifier.height(12.dp))
        wGrouped(exercises).forEach { (group, groupExercises) ->
            WGroupCard(
                group = group,
                exercises = groupExercises,
                numbered = false,
                checkedKeys = checkedExercises,
                onToggle = onToggleExercise,
                onExerciseTap = onExerciseTap
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        // Cardio is optional: finishing is never blocked on it.
        WPrimaryButton(
            text = "Finish Workout",
            onClick = onFinish
        )
    }
}

@Composable
private fun WExercisePreviewDialog(exercise: WExercise, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(WSurface01)
                .border(1.dp, WSurface03, RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EXERCISE PREVIEW",
                    color = WPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(WSurface02)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(WSelectedBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    tint = WPrimary,
                    modifier = Modifier.size(56.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = exercise.name,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(WPrimarySoft)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = exercise.group,
                        color = WPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${exercise.sets} sets  •  ${exercise.reps} reps",
                    color = WTextSecondary,
                    fontSize = 13.sp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = WEquipment[exercise.name] ?: "Gym equipment",
                color = WTextSecondary,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            WPrimaryButton(text = "Back to Workout", onClick = onDismiss)
        }
    }
}

// ---- Session summary ----

/**
 * Estimated calories burned, personalised to the user and to what was
 * actually done:
 *  - BMR (Mifflin-St Jeor, same as nutrition) from age, height, current
 *    decimal weight and gender gives resting kcal/min = BMR / 1440.
 *  - Each completed exercise burns MET x resting kcal/min x minutes, where
 *    minutes come from its completed sets/reps (~3 sec per rep + 60 sec
 *    rest between sets) and MET depends on the exercise type/muscle group.
 *  - Cardio burns MET x resting kcal/min x its minutes (treadmill 20,
 *    cycling 15), only for the cardio actually checked.
 */
private fun wExerciseMet(exercise: WExercise): Double = when {
    exercise.name.contains("Deadlift") ||
        exercise.name.contains("Squat") ||
        exercise.name.contains("Leg Press") -> 5.5
    exercise.group == "Legs" || exercise.group == "Back" -> 5.0
    exercise.group == "Chest" || exercise.group == "Shoulder" -> 4.5
    exercise.group == "Biceps" || exercise.group == "Triceps" ||
        exercise.group == "Forearms" || exercise.group == "Abs" -> 3.5
    else -> 4.0
}

private fun wEstimateBurnedKcal(
    profile: UserProfile,
    exercises: List<WExercise>,
    checkedExercises: Set<String>,
    checkedCardio: Set<String>
): Int {
    val sexConstant = when (profile.gender) {
        "Male" -> 5.0
        "Female" -> -161.0
        else -> -78.0
    }
    val bmr = 10.0 * profile.weightKg + 6.25 * profile.heightCm -
        5.0 * profile.age + sexConstant
    val restingKcalPerMin = bmr / 1440.0
    fun kcal(met: Double, minutes: Double): Double = met * restingKcalPerMin * minutes

    var total = 0.0
    exercises.filter { it.key in checkedExercises }.forEach { exercise ->
        val minutes = exercise.sets * (exercise.reps * 3.0 + 60.0) / 60.0
        total += kcal(wExerciseMet(exercise), minutes)
    }
    if ("Treadmill" in checkedCardio) total += kcal(6.0, 20.0)
    if ("Cycling" in checkedCardio) total += kcal(6.8, 15.0)
    return total.roundToInt()
}

@Composable
private fun WSummaryScreen(
    day: Int,
    routine: String,
    exercises: List<WExercise>,
    checkedExercises: Set<String>,
    checkedCardio: Set<String>,
    onResume: () -> Unit,
    onDone: () -> Unit
) {
    val totalSets = exercises.sumOf { it.sets }
    val completedSets = exercises.filter { it.key in checkedExercises }.sumOf { it.sets }
    val cardioMinutes = (if ("Treadmill" in checkedCardio) 20 else 0) +
        (if ("Cycling" in checkedCardio) 15 else 0)
    val profile = loadUserProfile(LocalContext.current)
    val burnedKcal = wEstimateBurnedKcal(profile, exercises, checkedExercises, checkedCardio)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 64.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(WPrimary, WGradientEnd))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = WTextInverse,
                modifier = Modifier.size(42.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Workout summary",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Day 0${day + 1}  •  $routine",
            color = WTextSecondary,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WSummaryStat(
                label = "Completed sets",
                value = "$completedSets",
                suffix = "/ $totalSets",
                modifier = Modifier.weight(1f)
            )
            WSummaryStat(
                label = "Cardio",
                value = "$cardioMinutes",
                suffix = "/ 35 min",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(WSurface01)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(WPrimarySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = null,
                    tint = WPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = "~$burnedKcal kcal burned",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Estimated from your age, height, weight " +
                        "(${formatKg(profile.weightKg)} kg), completed sets/reps and cardio",
                    color = WTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(28.dp))
        WSecondaryButton(text = "Resume Workout", onClick = onResume)
        Spacer(modifier = Modifier.height(12.dp))
        WPrimaryButton(text = "Done", onClick = onDone)
    }
}

@Composable
private fun WSummaryStat(label: String, value: String, suffix: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(WSurface01)
            .padding(16.dp)
    ) {
        Text(text = label, color = WTextSecondary, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                color = WPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = suffix,
                color = WTextSecondary,
                fontSize = 15.sp,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }
    }
}
