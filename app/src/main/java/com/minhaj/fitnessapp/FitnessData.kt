package com.minhaj.fitnessapp

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Local functional layer (Phase 1, no backend): real nutrition math and
// on-device persistence for meals, workout completions and weight entries.
// Everything is stored in SharedPreferences so it can later sync to Supabase.
// ---------------------------------------------------------------------------

/** Onboarding answers, as saved in the "onboarding" SharedPreferences. */
data class UserProfile(
    val gender: String,
    val dob: String,
    val heightCm: Int,
    val weightKg: Float,
    val goal: String,
    val targetKg: Float,
    val level: String,
    val frequency: Int,
    val durationMin: Int,
    val mealPlan: String,
    val startingWeightKg: Float = weightKg
) {
    val age: Int get() = ageFromDob(dob)
}

fun loadUserProfile(context: Context): UserProfile {
    val prefs = context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)
    return UserProfile(
        gender = prefs.getString("gender", "Male") ?: "Male",
        dob = prefs.getString("dob", "22 Jun 1998") ?: "22 Jun 1998",
        heightCm = prefs.getInt("height_cm", 178),
        weightKg = prefs.getWeightKg("weight_kg", 72f),
        goal = prefs.getString("goal", "Build muscle") ?: "Build muscle",
        targetKg = prefs.getWeightKg("target_kg", 76f),
        level = prefs.getString("level", "Intermediate") ?: "Intermediate",
        frequency = prefs.getInt("frequency", 4),
        durationMin = prefs.getInt("duration_min", 40),
        mealPlan = prefs.getString("meal_plan", "Everyday Balance") ?: "Everyday Balance",
        startingWeightKg = prefs.getWeightKg(
            "starting_weight_kg", prefs.getWeightKg("weight_kg", 72f)
        )
    )
}

/**
 * Weight prefs are Float (decimal kg, e.g. 95.6). Older installs stored Int
 * under the same keys, so fall back to Int on type mismatch.
 */
fun SharedPreferences.getWeightKg(key: String, default: Float): Float =
    try {
        getFloat(key, default)
    } catch (e: ClassCastException) {
        getInt(key, default.roundToInt()).toFloat()
    }

/** Round to 1 decimal place (95.64 -> 95.6). */
fun roundKg(kg: Float): Float = (kg * 10f).roundToInt() / 10f

/** Display weight trimming trailing .0: 95f -> "95", 95.6f -> "95.6". */
fun formatKg(kg: Float): String {
    val r = roundKg(kg)
    return if (r % 1f == 0f) r.roundToInt().toString()
    else String.format(Locale.US, "%.1f", r)
}

private val DobFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

fun ageFromDob(dob: String, today: LocalDate = LocalDate.now()): Int {
    val birth = runCatching { LocalDate.parse(dob.trim(), DobFormatter) }.getOrNull()
        ?: return 30
    return Period.between(birth, today).years.coerceIn(10, 100)
}

// ---- Nutrition engine ----

/**
 * Admin-configurable calorie adjustments (Supabase app_config, cached in
 * the "app_config" SharedPreferences). Defaults apply offline / logged out.
 */
data class NutritionConfig(
    val weightLossDeficit: Int = 750,
    val muscleGainSurplus: Int = 300,
    val weightGainSurplus: Int = 300,
    val minCalories: Int = 1200
) {
    companion object {
        @Volatile var current: NutritionConfig = NutritionConfig()
    }
}

/** Load cached admin config into [NutritionConfig.current]; returns it. */
fun loadNutritionConfig(context: Context): NutritionConfig {
    val prefs = context.getSharedPreferences("app_config", Context.MODE_PRIVATE)
    val cfg = NutritionConfig(
        weightLossDeficit = prefs.getInt("weight_loss_deficit", 750).coerceIn(0, 2000),
        muscleGainSurplus = prefs.getInt("muscle_gain_surplus", 300).coerceIn(0, 2000),
        weightGainSurplus = prefs.getInt("weight_gain_surplus", 300).coerceIn(0, 2000),
        minCalories = prefs.getInt("min_calories", 1200).coerceIn(800, 4000)
    )
    NutritionConfig.current = cfg
    return cfg
}

data class NutritionPlan(
    val bmr: Int,
    val tdee: Int,
    val calorieGoal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int
)

/**
 * BMR via Mifflin-St Jeor, TDEE from weekly workout frequency, then a goal
 * adjustment from admin config (default lose -750, gain/muscle +300,
 * maintain 0, floor 1200 kcal).
 * Protein is set per kg of body weight by goal, fat is 25% of calories and
 * carbs take the remainder.
 */
fun computeNutrition(
    profile: UserProfile,
    config: NutritionConfig = NutritionConfig.current
): NutritionPlan {
    val sexConstant = when (profile.gender) {
        "Male" -> 5.0
        "Female" -> -161.0
        else -> -78.0 // midpoint for Other / Prefer not to say
    }
    val bmr = 10.0 * profile.weightKg + 6.25 * profile.heightCm -
        5.0 * profile.age + sexConstant

    val activityFactor = when (profile.frequency) {
        in 0..1 -> 1.2
        2 -> 1.375
        3, 4 -> 1.55
        5, 6 -> 1.725
        else -> 1.9
    }
    val tdee = bmr * activityFactor

    val adjustment = when (profile.goal) {
        "Lose weight" -> -config.weightLossDeficit
        "Gain weight" -> config.weightGainSurplus
        "Build muscle" -> config.muscleGainSurplus
        else -> 0 // Maintain weight
    }
    val calorieGoal = max(config.minCalories, (tdee + adjustment).roundToInt())

    val proteinPerKg = when (profile.goal) {
        "Lose weight" -> 2.0
        "Build muscle" -> 2.2
        "Gain weight" -> 1.8
        else -> 1.6 // Maintain weight
    }
    val proteinG = (proteinPerKg * profile.weightKg).roundToInt()
    val fatG = (calorieGoal * 0.25 / 9.0).roundToInt()
    val carbsG = max(0, (calorieGoal - proteinG * 4 - fatG * 9) / 4)

    return NutritionPlan(
        bmr = bmr.roundToInt(),
        tdee = tdee.roundToInt(),
        calorieGoal = calorieGoal,
        proteinG = proteinG,
        carbsG = carbsG,
        fatG = fatG
    )
}

/** Meal calorie split of the daily goal: Breakfast/Lunch/Snacks/Dinner. */
val MealFractions: List<Pair<String, Double>> = listOf(
    "Breakfast" to 0.25,
    "Lunch" to 0.35,
    "Pre Workout Snacks" to 0.10,
    "Dinner" to 0.30
)

fun mealCalories(calorieGoal: Int): Map<String, Int> {
    val result = LinkedHashMap<String, Int>()
    var assigned = 0
    MealFractions.forEachIndexed { index, (meal, fraction) ->
        val kcal = if (index == MealFractions.lastIndex) {
            calorieGoal - assigned // dinner absorbs rounding so the sum is exact
        } else {
            (calorieGoal * fraction).roundToInt()
        }
        result[meal] = kcal
        assigned += kcal
    }
    return result
}

// ---- Today's completed meals ("daily" prefs, resets each day) ----

private const val DAILY_PREFS = "daily"

fun loadCompletedMeals(context: Context, today: LocalDate = LocalDate.now()): Set<String> {
    val prefs = context.getSharedPreferences(DAILY_PREFS, Context.MODE_PRIVATE)
    if (prefs.getString("meals_date", null) != today.toString()) return emptySet()
    return prefs.getString("completed_meals", "")
        ?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
}

fun saveCompletedMeals(
    context: Context,
    meals: Set<String>,
    today: LocalDate = LocalDate.now()
) {
    val prefs = context.getSharedPreferences(DAILY_PREFS, Context.MODE_PRIVATE)
    val editor = prefs.edit()
        .putString("meals_date", today.toString())
        .putString("completed_meals", meals.joinToString(","))
    if (meals.isNotEmpty()) {
        // Remember every day with at least one logged meal (weekly nutrition).
        val logged = prefs.getString("meal_log_dates", "")
            ?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
        logged.add(today.toString())
        editor.putString("meal_log_dates", logged.sorted().joinToString(","))
    }
    editor.apply()
    // Keep the per-date meal map in step for Supabase sync.
    val map = SupabaseSync.loadMealLogMap(context).toMutableMap()
    map[today.toString()] = meals.joinToString(",")
    SupabaseSync.saveMealLogMap(context, map)
    SupabaseSync.pushAll(context)
}

fun loadMealLogDates(context: Context): Set<LocalDate> {
    val prefs = context.getSharedPreferences(DAILY_PREFS, Context.MODE_PRIVATE)
    return prefs.getString("meal_log_dates", "")
        ?.split(",")?.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?.toSet() ?: emptySet()
}

// ---- Workout completions ("activity" prefs: "yyyy-MM-dd:minutes,...") ----

private const val ACTIVITY_PREFS = "activity"

fun loadWorkoutCompletions(context: Context): Map<LocalDate, Int> {
    val prefs = context.getSharedPreferences(ACTIVITY_PREFS, Context.MODE_PRIVATE)
    val raw = prefs.getString("workout_completions", "") ?: ""
    return raw.split(",").mapNotNull { entry ->
        val parts = entry.split(":")
        if (parts.size != 2) return@mapNotNull null
        val date = runCatching { LocalDate.parse(parts[0]) }.getOrNull()
            ?: return@mapNotNull null
        date to (parts[1].toIntOrNull() ?: 0)
    }.toMap()
}

fun recordWorkoutCompletion(
    context: Context,
    minutes: Int,
    today: LocalDate = LocalDate.now()
) {
    val updated = loadWorkoutCompletions(context).toMutableMap()
    updated[today] = minutes // one entry per day; re-finishing replaces it
    context.getSharedPreferences(ACTIVITY_PREFS, Context.MODE_PRIVATE).edit()
        .putString(
            "workout_completions",
            updated.entries.sortedBy { it.key }
                .joinToString(",") { "${it.key}:${it.value}" }
        )
        .apply()
    SupabaseSync.pushAll(context)
}

/**
 * Consecutive completed days ending today, or yesterday if today's workout
 * is still pending (so the streak doesn't break before the day is over).
 */
fun workoutStreak(
    completions: Map<LocalDate, Int>,
    today: LocalDate = LocalDate.now()
): Int {
    var day = if (today in completions) today else today.minusDays(1)
    var streak = 0
    while (day in completions) {
        streak++
        day = day.minusDays(1)
    }
    return streak
}

/** Monday..Sunday of the week containing [today]. */
fun currentWeekDays(today: LocalDate = LocalDate.now()): List<LocalDate> {
    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    return (0..6).map { monday.plusDays(it.toLong()) }
}

// ---- Weight log ("weight_log" prefs: "yyyy-MM-dd:kg,...") ----

private const val WEIGHT_PREFS = "weight_log"

data class WeightEntry(val date: LocalDate, val kg: Float)

fun loadWeightLog(context: Context): List<WeightEntry> {
    val prefs = context.getSharedPreferences(WEIGHT_PREFS, Context.MODE_PRIVATE)
    val raw = prefs.getString("entries", "") ?: ""
    val entries = raw.split(",").mapNotNull { entry ->
        val parts = entry.split(":")
        if (parts.size != 2) return@mapNotNull null
        val date = runCatching { LocalDate.parse(parts[0]) }.getOrNull()
            ?: return@mapNotNull null
        val kg = parts[1].toFloatOrNull() ?: return@mapNotNull null
        WeightEntry(date, kg)
    }.sortedBy { it.date }
    if (entries.isNotEmpty()) return entries
    // Seed with the onboarding/current weight so progress has a starting point.
    val seedKg = loadUserProfile(context).weightKg
    val seed = listOf(WeightEntry(LocalDate.now(), seedKg))
    saveWeightLog(context, seed)
    return seed
}

fun saveWeightLogEntries(context: Context, entries: List<WeightEntry>) {
    saveWeightLog(context, entries)
}

private fun saveWeightLog(context: Context, entries: List<WeightEntry>) {
    context.getSharedPreferences(WEIGHT_PREFS, Context.MODE_PRIVATE).edit()
        .putString("entries", entries.joinToString(",") { "${it.date}:${formatKg(it.kg)}" })
        .apply()
}

/** Appends a dated entry; editing again on the same day replaces that day. */
fun appendWeightEntry(context: Context, kg: Float, today: LocalDate = LocalDate.now()) {
    val entries = loadWeightLog(context)
        .filter { it.date != today } + WeightEntry(today, roundKg(kg))
    saveWeightLog(context, entries.sortedBy { it.date })
    SupabaseSync.pushAll(context)
}

/**
 * Starting ("Input weight") = first-ever input/onboarding weight, kept
 * separate from current weight_kg. Local-only (no Supabase column yet).
 * For existing users it is derived once from the earliest weight-log entry.
 */
fun ensureStartingWeight(context: Context): Float {
    val prefs = context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)
    if (prefs.contains("starting_weight_kg")) {
        return prefs.getWeightKg("starting_weight_kg", prefs.getWeightKg("weight_kg", 72f))
    }
    val startKg = loadWeightLog(context).firstOrNull()?.kg
        ?: prefs.getWeightKg("weight_kg", 72f)
    prefs.edit().putFloat("starting_weight_kg", roundKg(startKg)).apply()
    return roundKg(startKg)
}

fun setStartingWeight(context: Context, kg: Float) {
    context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)
        .edit().putFloat("starting_weight_kg", roundKg(kg)).apply()
}

/**
 * Record a new current weight: starting weight is set only if never set
 * (first input), current weight + weight log + Profile all update, and
 * Supabase profiles.weight_kg syncs as the current weight.
 */
fun recordCurrentWeight(context: Context, kg: Float) {
    ensureStartingWeight(context)
    context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)
        .edit().putFloat("weight_kg", roundKg(kg)).apply()
    appendWeightEntry(context, kg)
    SupabaseSync.pushAll(context)
}

// ---- Calculate Nutrition: foods + today's consumed totals ----

/** Nutrition values are per 100 g. */
data class FoodItem(
    val name: String,
    val category: String,
    val kcalPer100: Float,
    val proteinPer100: Float,
    val carbsPer100: Float,
    val fatPer100: Float
)

data class ConsumedNutrition(
    val kcal: Float = 0f,
    val proteinG: Float = 0f,
    val carbsG: Float = 0f,
    val fatG: Float = 0f
) {
    operator fun plus(other: ConsumedNutrition) = ConsumedNutrition(
        kcal + other.kcal, proteinG + other.proteinG,
        carbsG + other.carbsG, fatG + other.fatG
    )
}

/** Built-in foods (per 100 g), used offline / before admin foods load. */
val BuiltInFoods = listOf(
    FoodItem("White Rice", "Carbs", 130f, 2.7f, 28f, 0.3f),
    FoodItem("Brown rice", "Carbs", 112f, 2.6f, 23.5f, 0.9f),
    FoodItem("Tilapia", "Protein", 128f, 26f, 0f, 2.7f),
    FoodItem("Beef (lean)", "Protein", 250f, 26f, 0f, 15f),
    FoodItem("Chicken breast", "Protein", 165f, 31f, 0f, 3.6f),
    FoodItem("Salmon", "Protein", 208f, 20f, 0f, 13f),
    FoodItem("Daal", "Protein", 116f, 9f, 20f, 0.4f),
    FoodItem("Egg (boiled)", "Protein", 155f, 13f, 1.1f, 11f),
    FoodItem("Fish (Rui)", "Protein", 110f, 17f, 0f, 4f),
    FoodItem("Ilish (Hilsa)", "Protein", 310f, 22f, 0f, 23f),
    FoodItem("Oats", "Carbs", 389f, 16.9f, 66f, 6.9f),
    FoodItem("Roti (atta)", "Carbs", 264f, 9f, 49f, 3.7f),
    FoodItem("Potato (boiled)", "Carbs", 87f, 1.9f, 20f, 0.1f),
    FoodItem("Banana", "Fruit", 89f, 1.1f, 22.8f, 0.3f),
    FoodItem("Dates", "Fruit", 282f, 2.5f, 75f, 0.4f),
    FoodItem("Greek Yogurt", "Dairy", 97f, 9f, 3.6f, 5f),
    FoodItem("Milk", "Dairy", 61f, 3.2f, 4.8f, 3.3f),
    FoodItem("Mixed Vegetables", "Vegetable", 65f, 2.5f, 13f, 0.3f),
    FoodItem("Peanut Butter", "Fat", 588f, 25f, 20f, 50f)
)

private fun foodKey(name: String): String =
    name.lowercase(Locale.US)
        .replace("100g", "").replace("100 g", "")
        .filter { it.isLetterOrDigit() }

/** Admin-panel foods override built-ins with the same name and extend the list. */
fun mergeFoods(remote: List<FoodItem>): List<FoodItem> {
    val byKey = LinkedHashMap<String, FoodItem>()
    BuiltInFoods.forEach { byKey[foodKey(it.name)] = it }
    remote.filter { it.name.isNotBlank() }.forEach { byKey[foodKey(it.name)] = it }
    return byKey.values.sortedBy { it.name.lowercase(Locale.US) }
}

fun saveCachedFoods(context: Context, foods: List<FoodItem>) {
    val raw = foods.joinToString("\n") {
        listOf(it.name, it.category, it.kcalPer100, it.proteinPer100,
            it.carbsPer100, it.fatPer100).joinToString("|")
    }
    context.getSharedPreferences("foods_cache", Context.MODE_PRIVATE)
        .edit().putString("foods", raw).apply()
}

fun loadFoods(context: Context): List<FoodItem> {
    val raw = context.getSharedPreferences("foods_cache", Context.MODE_PRIVATE)
        .getString("foods", null) ?: return mergeFoods(emptyList())
    val cached = raw.split("\n").mapNotNull { line ->
        val p = line.split("|")
        if (p.size < 6) null else FoodItem(
            p[0], p[1],
            p[2].toFloatOrNull() ?: 0f, p[3].toFloatOrNull() ?: 0f,
            p[4].toFloatOrNull() ?: 0f, p[5].toFloatOrNull() ?: 0f
        )
    }
    return mergeFoods(cached)
}

/** Totals for [grams] of [food]. */
fun nutritionFor(food: FoodItem, grams: Float): ConsumedNutrition {
    val f = grams / 100f
    return ConsumedNutrition(
        food.kcalPer100 * f, food.proteinPer100 * f,
        food.carbsPer100 * f, food.fatPer100 * f
    )
}

fun loadConsumedNutrition(
    context: Context, today: LocalDate = LocalDate.now()
): ConsumedNutrition {
    val prefs = context.getSharedPreferences(DAILY_PREFS, Context.MODE_PRIVATE)
    if (prefs.getString("consumed_date", null) != today.toString()) {
        return ConsumedNutrition()
    }
    return ConsumedNutrition(
        prefs.getFloat("consumed_kcal", 0f),
        prefs.getFloat("consumed_protein", 0f),
        prefs.getFloat("consumed_carbs", 0f),
        prefs.getFloat("consumed_fat", 0f)
    )
}

/** Add eaten totals to today, persist, mark the day logged and sync. */
fun addConsumedNutrition(
    context: Context, add: ConsumedNutrition, today: LocalDate = LocalDate.now()
): ConsumedNutrition {
    val total = loadConsumedNutrition(context, today) + add
    val prefs = context.getSharedPreferences(DAILY_PREFS, Context.MODE_PRIVATE)
    val logged = prefs.getString("meal_log_dates", "")
        ?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
    logged.add(today.toString())
    prefs.edit()
        .putString("consumed_date", today.toString())
        .putFloat("consumed_kcal", total.kcal)
        .putFloat("consumed_protein", total.proteinG)
        .putFloat("consumed_carbs", total.carbsG)
        .putFloat("consumed_fat", total.fatG)
        .putString("meal_log_dates", logged.sorted().joinToString(","))
        .apply()
    // Mark today in the synced meal log so the admin panel sees the day.
    val map = SupabaseSync.loadMealLogMap(context).toMutableMap()
    val meals = map[today.toString()].orEmpty().split(",")
        .map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
    meals.add("Calculate")
    map[today.toString()] = meals.joinToString(",")
    SupabaseSync.saveMealLogMap(context, map)
    SupabaseSync.pushAll(context)
    return total
}
