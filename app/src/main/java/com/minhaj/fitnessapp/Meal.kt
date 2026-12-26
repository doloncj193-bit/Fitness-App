package com.minhaj.fitnessapp

import android.content.Context
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject

// Meal tab flow (Figma section 145:4036): Meal Planner Food Chart |
// Daily Nutrition, My Plan 7-day schedule, Add food, Edit Meal Time.
// Reuses Calculate flow foods (loadFoods / SupabaseSync.fetchFoods /
// nutritionFor) and today's consumed totals. Meal plan persists locally
// per weekday in "meal_plan" prefs as JSON (not synced yet).

private val MBg = Color(0xFF050C10)
private val MSurface01 = Color(0xFF101A20)
private val MSurface02 = Color(0xFF16242B)
private val MPrimary = Color(0xFF00F5EE)
private val MPrimaryPressed = Color(0xFF00BDB8)
private val MTextSecondary = Color(0xFFB4BEC7)
private val MTrack = Color(0xFF35464F)
private val MTextInverse = Color(0xFF041012)
private val MFieldBg = Color(0xFF091419)
private val MFieldBorder = Color(0xFF29404A)

// ---- Meal plan model + persistence ----

data class PlannedFood(val name: String, val grams: Float)
data class PlannedMeal(
    val name: String,
    val time: String,
    val foods: List<PlannedFood> = emptyList()
)

private val MealNames = listOf("Breakfast", "Lunch", "Pre-workout", "Dinner")
private val MealDefaultTimes = listOf("7:30 AM", "1:00 PM", "4:30 PM", "8:30 PM")
private val DayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

private fun defaultDayPlan(): List<PlannedMeal> =
    MealNames.mapIndexed { i, name -> PlannedMeal(name, MealDefaultTimes[i]) }

/** Week plan: 7 days (Mon..Sun), each 4 meals. Empty slots by default. */
fun loadMealPlan(context: Context): List<List<PlannedMeal>> {
    val raw = context.getSharedPreferences("meal_plan", Context.MODE_PRIVATE)
        .getString("week_json", null) ?: return List(7) { defaultDayPlan() }
    return try {
        val days = JSONArray(raw)
        List(7) { d ->
            val meals = if (d < days.length()) days.optJSONArray(d) else null
            List(4) { m ->
                val obj = meals?.optJSONObject(m)
                if (obj == null) {
                    PlannedMeal(MealNames[m], MealDefaultTimes[m])
                } else {
                    val foodsArr = obj.optJSONArray("foods") ?: JSONArray()
                    val foods = List(foodsArr.length()) { f ->
                        val fo = foodsArr.optJSONObject(f)
                        PlannedFood(
                            fo?.optString("name").orEmpty(),
                            (fo?.optDouble("grams", 100.0) ?: 100.0).toFloat()
                        )
                    }.filter { it.name.isNotBlank() && it.grams > 0f }
                    PlannedMeal(
                        MealNames[m],
                        obj.optString("time", MealDefaultTimes[m]),
                        foods
                    )
                }
            }
        }
    } catch (e: Exception) {
        List(7) { defaultDayPlan() }
    }
}

fun saveMealPlan(context: Context, week: List<List<PlannedMeal>>) {
    val days = JSONArray()
    week.forEach { day ->
        val meals = JSONArray()
        day.forEach { meal ->
            val foods = JSONArray()
            meal.foods.forEach { food ->
                foods.put(
                    JSONObject()
                        .put("name", food.name)
                        .put("grams", food.grams.toDouble())
                )
            }
            meals.put(JSONObject().put("time", meal.time).put("foods", foods))
        }
        days.put(meals)
    }
    context.getSharedPreferences("meal_plan", Context.MODE_PRIVATE)
        .edit().putString("week_json", days.toString()).apply()
}

private fun mealKcal(meal: PlannedMeal, foods: List<FoodItem>): Float {
    val byName = foods.associateBy { it.name.lowercase(Locale.US) }
    return meal.foods.sumOf { planned ->
        val food = byName[planned.name.lowercase(Locale.US)]
        if (food == null) 0.0
        else nutritionFor(food, planned.grams).kcal.toDouble()
    }.toFloat()
}

private fun fmtGrams(grams: Float): String =
    if (grams % 1f == 0f) grams.roundToInt().toString()
    else String.format(Locale.US, "%.0f", grams)

// ---- Root ----

private sealed class MealScreen {
    data object Planner : MealScreen()
    data object MyPlan : MealScreen()
    data class AddFood(val day: Int, val mealIndex: Int) : MealScreen()
}

@Composable
fun MealFlow(onBackToHome: () -> Unit = {}) {
    val context = LocalContext.current
    var screen by remember { mutableStateOf<MealScreen>(MealScreen.Planner) }
    var plannerTab by remember { mutableIntStateOf(0) } // 0 Food Chart, 1 Daily
    var week by remember { mutableStateOf(loadMealPlan(context)) }
    var foods by remember { mutableStateOf(loadFoods(context)) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        SupabaseSync.fetchFoods(context) { foods = it }
    }

    fun updateWeek(newWeek: List<List<PlannedMeal>>) {
        week = newWeek
        saveMealPlan(context, newWeek)
        refresh++
    }

    Box(modifier = Modifier.fillMaxSize().background(MBg)) {
        when (val current = screen) {
            is MealScreen.Planner -> PlannerScreen(
                tab = plannerTab,
                onTabChange = { plannerTab = it },
                foods = foods,
                week = week,
                refresh = refresh,
                onBack = onBackToHome,
                onMyPlan = { screen = MealScreen.MyPlan }
            )
            is MealScreen.MyPlan -> MyPlanScreen(
                week = week,
                foods = foods,
                onBack = { screen = MealScreen.Planner },
                onAddFood = { day, mealIndex ->
                    screen = MealScreen.AddFood(day, mealIndex)
                },
                onWeekChange = { updateWeek(it) }
            )
            is MealScreen.AddFood -> AddFoodScreen(
                meal = week[current.day][current.mealIndex],
                foods = foods,
                onBack = { screen = MealScreen.MyPlan },
                onMealChange = { updated ->
                    updateWeek(
                        week.mapIndexed { d, day ->
                            if (d != current.day) day
                            else day.mapIndexed { m, meal ->
                                if (m == current.mealIndex) updated else meal
                            }
                        }
                    )
                }
            )
        }
    }
}

// ---- Shared pieces ----

@Composable
private fun MealHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actionText: String? = null,
    onAction: () -> Unit = {}
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MSurface01)
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 20.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Bold
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = MTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
        if (actionText != null) {
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, MPrimaryPressed, RoundedCornerShape(999.dp))
                    .clickable { onAction() }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionText,
                    color = MPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun FoodSearchField(query: String, onQueryChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MFieldBg)
            .border(1.dp, MFieldBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = MTextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Search rice, fish, chicken, beef...",
                    color = MTextSecondary,
                    fontSize = 15.sp
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                cursorBrush = SolidColor(MPrimary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun FilterPills(filter: String, onFilterChange: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("All foods", "High protein", "Low carb").forEach { pill ->
            val active = filter == pill
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) MPrimary else MSurface02)
                    .clickable { onFilterChange(pill) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pill,
                    color = if (active) MTextInverse else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun filterFoods(
    foods: List<FoodItem>,
    query: String,
    filter: String
): List<FoodItem> = foods.filter { food ->
    val matchesQuery = query.isBlank() ||
        food.name.contains(query.trim(), ignoreCase = true)
    val matchesFilter = when (filter) {
        "High protein" -> food.proteinPer100 >= 15f
        "Low carb" -> food.carbsPer100 <= 10f
        else -> true
    }
    matchesQuery && matchesFilter
}

private fun foodPhoto(food: FoodItem): String = when {
    food.category.contains("Protein", true) ||
        food.name.contains("chicken", true) -> EmbeddedImages.mealDinner
    food.category.contains("Carbs", true) ||
        food.name.contains("rice", true) -> EmbeddedImages.mealLunch
    food.category.contains("Fruit", true) ||
        food.name.contains("banana", true) -> EmbeddedImages.mealBreakfast
    else -> EmbeddedImages.mealSnacks
}

@Composable
private fun FoodRow(food: FoodItem, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MSurface01)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            bitmap = rememberEmbeddedImage(foodPhoto(food)),
            contentDescription = food.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = food.name,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "100 g · ${food.kcalPer100.roundToInt()} kcal",
                color = MTextSecondary,
                fontSize = 13.sp
            )
        }
        Text(
            text = "P ${food.proteinPer100.roundToInt()}g",
            color = MPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ---- Meal Planner (Food Chart | Daily Nutrition) ----

@Composable
private fun PlannerScreen(
    tab: Int,
    onTabChange: (Int) -> Unit,
    foods: List<FoodItem>,
    week: List<List<PlannedMeal>>,
    refresh: Int,
    onBack: () -> Unit,
    onMyPlan: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp)
    ) {
        MealHeader(
            title = "Meal Planner",
            onBack = onBack,
            actionText = "My Plan",
            onAction = onMyPlan
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(MSurface01)
                .padding(4.dp)
        ) {
            listOf("Food Chart", "Daily Nutrition").forEachIndexed { index, label ->
                val active = tab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) MPrimary else Color.Transparent)
                        .clickable { onTabChange(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) MTextInverse else MTextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (tab == 0) {
            FoodChartContent(foods)
        } else {
            DailyNutritionContent(foods, week, refresh)
        }
    }
}

@Composable
private fun FoodChartContent(foods: List<FoodItem>) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All foods") }
    val shown = filterFoods(foods, query, filter)

    FoodSearchField(query) { query = it }
    Spacer(Modifier.height(14.dp))
    FilterPills(filter) { filter = it }
    Spacer(Modifier.height(18.dp))
    Text(
        text = "Calories shown per 100 g · cooked weights",
        color = Color.White,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(12.dp))
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (shown.isEmpty()) {
            Text(
                text = "No food found",
                color = MTextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }
        shown.forEach { food -> FoodRow(food) }
    }
}

@Composable
private fun DailyNutritionContent(
    foods: List<FoodItem>,
    week: List<List<PlannedMeal>>,
    refresh: Int
) {
    val context = LocalContext.current
    val today = LocalDate.now()
    // Real consumed: Calculate entries + completed meals' share of goal,
    // same math as the Home Daily Nutrition card.
    val plan = remember(refresh) {
        computeNutrition(loadUserProfile(context), loadNutritionConfig(context))
    }
    val consumed = remember(refresh) { loadConsumedNutrition(context) }
    val completedMeals = remember(refresh) { loadCompletedMeals(context) }
    val mealKcalSplit = mealCalories(plan.calorieGoal)
    val mealConsumedKcal = completedMeals.sumOf { mealKcalSplit[it] ?: 0 }
    val consumedKcal = mealConsumedKcal + consumed.kcal.roundToInt()
    val kcalLeft = (plan.calorieGoal - consumedKcal).coerceAtLeast(0)
    val mealFraction = if (plan.calorieGoal > 0) {
        mealConsumedKcal.toFloat() / plan.calorieGoal
    } else {
        0f
    }
    val proteinConsumed = plan.proteinG * mealFraction + consumed.proteinG
    val carbsConsumed = plan.carbsG * mealFraction + consumed.carbsG
    val fatConsumed = plan.fatG * mealFraction + consumed.fatG

    val todayIndex = today.dayOfWeek.value - 1 // Mon=0 .. Sun=6
    val todaysMeals = week[todayIndex]
    val hasPlan = todaysMeals.any { it.foods.isNotEmpty() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp)
    ) {
        Text(
            text = "Today",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = today.format(
                DateTimeFormatter.ofPattern("EEE, d MMMM", Locale.ENGLISH)
            ),
            color = MTextSecondary,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MSurface01)
                .padding(18.dp)
        ) {
            Text(
                text = "${String.format(Locale.US, "%,d", kcalLeft)} kcal left",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Daily goal: " +
                    "${String.format(Locale.US, "%,d", plan.calorieGoal)} kcal",
                color = MTextSecondary,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MTrack)
            ) {
                val fraction = if (plan.calorieGoal > 0) {
                    consumedKcal.toFloat() / plan.calorieGoal
                } else {
                    0f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MPrimary)
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Nutritions",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            MealMacroRow(
                "Protein", proteinConsumed, plan.proteinG, Color(0xFF00E5FF)
            )
            MealMacroRow(
                "Carbs", carbsConsumed, plan.carbsG, Color(0xFFC084FC)
            )
            MealMacroRow("Fat", fatConsumed, plan.fatG, Color(0xFFFFB547))
        }
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Today's meals",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Planned",
                color = MPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            todaysMeals.forEachIndexed { index, meal ->
                val kcal = if (hasPlan) {
                    mealKcal(meal, foods).roundToInt()
                } else {
                    // No plan yet: default split of the daily goal.
                    val key = if (meal.name == "Pre-workout") {
                        "Pre Workout Snacks"
                    } else {
                        meal.name
                    }
                    mealKcalSplit[key] ?: 0
                }
                val detail = if (meal.foods.isEmpty()) {
                    if (hasPlan) "No food planned" else defaultMealDetail(index)
                } else {
                    meal.foods.joinToString(", ") {
                        "${it.name} ${fmtGrams(it.grams)} gm"
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MSurface01)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        bitmap = rememberEmbeddedImage(
                            listOf(
                                EmbeddedImages.mealBreakfast,
                                EmbeddedImages.mealLunch,
                                EmbeddedImages.mealSnacks,
                                EmbeddedImages.mealDinner
                            )[index]
                        ),
                        contentDescription = meal.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${meal.name} · ${meal.time}",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = detail,
                            color = MTextSecondary,
                            fontSize = 13.sp,
                            maxLines = 2
                        )
                    }
                    Text(
                        text = "$kcal kcal",
                        color = MPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun defaultMealDetail(index: Int): String = when (index) {
    0 -> "Eggs - Oats - Banana"
    1 -> "Rice - Fish - Vegetable"
    2 -> "Chicken bowl"
    else -> "Chicken - Salad - Yogurt"
}

@Composable
private fun MealMacroRow(
    label: String,
    consumed: Float,
    target: Int,
    color: Color
) {
    Column {
        Row {
            Text(
                text = label,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${consumed.roundToInt()}/$target g",
                color = MTextSecondary,
                fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MTrack)
        ) {
            val fraction = if (target > 0) consumed / target else 0f
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color)
            )
        }
    }
}

// ---- My Plan ----

@Composable
private fun MyPlanScreen(
    week: List<List<PlannedMeal>>,
    foods: List<FoodItem>,
    onBack: () -> Unit,
    onAddFood: (day: Int, mealIndex: Int) -> Unit,
    onWeekChange: (List<List<PlannedMeal>>) -> Unit
) {
    val todayIndex = LocalDate.now().dayOfWeek.value - 1
    var day by remember { mutableIntStateOf(todayIndex) }
    var editing by remember { mutableStateOf(false) }
    var editTimeMeal by remember { mutableStateOf<Int?>(null) }
    val dayMeals = week[day]
    val dayKcal = dayMeals.sumOf { mealKcal(it, foods).toDouble() }
        .roundToInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp)
    ) {
        MealHeader(
            title = "My Plan",
            subtitle = "Your own 7-day meal schedule",
            onBack = onBack,
            actionText = if (editing) "Save" else "Edit",
            onAction = { editing = !editing }
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DayNames.forEachIndexed { index, name ->
                val active = day == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) MPrimary else MSurface01)
                        .clickable { day = index },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name,
                        color = if (active) MTextInverse else MTextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "$dayKcal kcal planned",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            dayMeals.forEachIndexed { index, meal ->
                val kcal = mealKcal(meal, foods).roundToInt()
                val totalGrams = meal.foods.sumOf { it.grams.toDouble() }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MSurface01)
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = meal.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = meal.time,
                                color = MPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { editTimeMeal = index }
                                    .padding(vertical = 2.dp, horizontal = 2.dp)
                            )
                        }
                        Text(
                            text = "$kcal kcal",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    if (meal.foods.isEmpty()) {
                        Text(
                            text = "-:-",
                            color = MTextSecondary,
                            fontSize = 14.sp
                        )
                    } else {
                        meal.foods.forEach { food ->
                            Row {
                                Text(
                                    text = food.name,
                                    color = MTextSecondary,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${fmtGrams(food.grams)} gm",
                                    color = MTextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = "${fmtGrams(totalGrams.toFloat())} gm total",
                            color = MTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    if (editing) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    1.dp, MPrimaryPressed, RoundedCornerShape(10.dp)
                                )
                                .clickable { onAddFood(day, index) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = MPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Add food",
                                    color = MPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editTimeMeal?.let { mealIndex ->
        EditMealTimeDialog(
            currentTime = week[day][mealIndex].time,
            onDismiss = { editTimeMeal = null },
            onSave = { newTime ->
                onWeekChange(
                    week.mapIndexed { d, dayMealsList ->
                        if (d != day) dayMealsList
                        else dayMealsList.mapIndexed { m, meal ->
                            if (m == mealIndex) meal.copy(time = newTime)
                            else meal
                        }
                    }
                )
                editTimeMeal = null
            }
        )
    }
}

// ---- Add food ----

@Composable
private fun AddFoodScreen(
    meal: PlannedMeal,
    foods: List<FoodItem>,
    onBack: () -> Unit,
    onMealChange: (PlannedMeal) -> Unit
) {
    var picking by remember { mutableStateOf(false) }
    var pendingFood by remember { mutableStateOf<FoodItem?>(null) }
    var gramsText by remember { mutableStateOf("100") }
    var editTime by remember { mutableStateOf(false) }
    val grams = gramsText.toFloatOrNull() ?: 0f
    val canAdd = pendingFood != null && grams > 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp)
    ) {
        MealHeader(title = meal.name, onBack = onBack)
        Spacer(Modifier.height(8.dp))
        Text(
            text = meal.time,
            color = MPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { editTime = true }
                .padding(vertical = 4.dp, horizontal = 2.dp)
        )
        Spacer(Modifier.height(14.dp))

        if (picking) {
            MealFoodSearch(
                foods = foods,
                onClose = { picking = false },
                onPick = { food ->
                    pendingFood = food
                    picking = false
                }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 112.dp)
            ) {
                meal.foods.forEachIndexed { index, planned ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MSurface01)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}. ${planned.name}",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${fmtGrams(planned.grams)} gm",
                            color = MTextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onMealChange(
                                        meal.copy(
                                            foods = meal.foods
                                                .filterIndexed { i, _ -> i != index }
                                        )
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove ${planned.name}",
                                tint = MTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MSurface01)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "FOOD",
                        color = MTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MFieldBg)
                            .border(1.dp, MFieldBorder, RoundedCornerShape(10.dp))
                            .clickable { picking = true }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pendingFood?.name ?: "Select food",
                            color = if (pendingFood == null) {
                                MTextSecondary
                            } else {
                                Color.White
                            },
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "QUANTITY",
                        color = MTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MFieldBg)
                                .border(
                                    1.dp, MFieldBorder, RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            BasicTextField(
                                value = gramsText,
                                onValueChange = { input ->
                                    gramsText = input
                                        .filter { it.isDigit() || it == '.' }
                                        .take(6)
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color.White, fontSize = 16.sp
                                ),
                                cursorBrush = SolidColor(MPrimary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("gm", color = MTextSecondary, fontSize = 15.sp)
                        if (canAdd) {
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "${nutritionFor(pendingFood!!, grams).kcal.roundToInt()} kcal",
                                color = MPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (canAdd) MPrimary else MTrack)
                        .clickable(enabled = canAdd) {
                            onMealChange(
                                meal.copy(
                                    foods = meal.foods +
                                        PlannedFood(pendingFood!!.name, grams)
                                )
                            )
                            pendingFood = null
                            gramsText = "100"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = if (canAdd) MTextInverse else MTextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Add Food",
                            color = if (canAdd) MTextInverse else MTextSecondary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (editTime) {
        EditMealTimeDialog(
            currentTime = meal.time,
            onDismiss = { editTime = false },
            onSave = { newTime ->
                onMealChange(meal.copy(time = newTime))
                editTime = false
            }
        )
    }
}

@Composable
private fun MealFoodSearch(
    foods: List<FoodItem>,
    onClose: () -> Unit,
    onPick: (FoodItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All foods") }
    val shown = filterFoods(foods, query, filter)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Select a food",
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MSurface02)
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
    Spacer(Modifier.height(14.dp))
    FoodSearchField(query) { query = it }
    Spacer(Modifier.height(14.dp))
    FilterPills(filter) { filter = it }
    Spacer(Modifier.height(14.dp))
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (shown.isEmpty()) {
            Text(
                text = "No food found",
                color = MTextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }
        shown.forEach { food -> FoodRow(food) { onPick(food) } }
    }
}

// ---- Edit Meal Time ----

@Composable
private fun EditMealTimeDialog(
    currentTime: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val parsed = remember(currentTime) { parseMealTime(currentTime) }
    var hour by remember { mutableIntStateOf(parsed.first) } // 1..12
    var minute by remember { mutableIntStateOf(parsed.second) } // 0..59
    var amPm by remember { mutableStateOf(parsed.third) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAD000000))
            .clickable { onDismiss() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MSurface01)
                .clickable { }
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Edit Meal Time",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "SET YOUR MEAL TIME",
                color = MTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TimeStepper(
                    value = String.format(Locale.US, "%02d", hour),
                    onMinus = { hour = if (hour <= 1) 12 else hour - 1 },
                    onPlus = { hour = if (hour >= 12) 1 else hour + 1 }
                )
                Text(
                    text = " : ",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
                TimeStepper(
                    value = String.format(Locale.US, "%02d", minute),
                    onMinus = { minute = (minute + 55) % 60 },
                    onPlus = { minute = (minute + 5) % 60 }
                )
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("AM", "PM").forEach { label ->
                        val active = amPm == label
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MPrimary else MSurface02
                                )
                                .clickable { amPm = label },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) {
                                    MTextInverse
                                } else {
                                    MTextSecondary
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(26.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MPrimary)
                    .clickable { onSave("$hour:${String.format(Locale.US, "%02d", minute)} $amPm") },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MTextInverse,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Save Time",
                        color = MTextInverse,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeStepper(value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MSurface02)
                .clickable { onPlus() },
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = MPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .width(72.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MFieldBg)
                .border(1.dp, MFieldBorder, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value,
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MSurface02)
                .clickable { onMinus() },
            contentAlignment = Alignment.Center
        ) {
            Text("−", color = MPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun parseMealTime(time: String): Triple<Int, Int, String> {
    val parts = time.trim().split(" ")
    val hm = parts.firstOrNull()?.split(":") ?: return Triple(7, 30, "AM")
    val hour = hm.getOrNull(0)?.toIntOrNull()?.coerceIn(1, 12) ?: 7
    val minute = hm.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 30
    val amPm = if (parts.getOrNull(1)?.uppercase(Locale.US) == "PM") "PM" else "AM"
    return Triple(hour, minute, amPm)
}
