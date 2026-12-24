package com.minhaj.fitnessapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Bg = Color(0xFF04090D)
private val Card = Color(0xFF101A21)
private val Cyan = Color(0xFF00E5EE)
private val CyanDeep = Color(0xFF00CFFF)
private val Secondary = Color(0xFF9FB0BA)
private val Track = Color(0xFF2E424E)
private val DarkText = Color(0xFF03262B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Cyan,
                    background = Bg,
                    surface = Card,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
                    HomeScreen()
                }
            }
        }
    }
}

@Composable
fun HomeScreen() {
    var selectedTab by remember { mutableStateOf(0) }

    Box(modifier = Modifier.fillMaxSize().background(Bg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 124.dp)
        ) {
            Header()
            Spacer(Modifier.height(22.dp))
            WeekSelector()
            Spacer(Modifier.height(20.dp))
            WorkoutCard()
            Spacer(Modifier.height(20.dp))
            NutritionCard()
            Spacer(Modifier.height(26.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Next meal",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                OutlineActionButton(text = "View plan  ›")
            }
            Spacer(Modifier.height(16.dp))
            MealCard(
                mealType = "Lunch",
                time = "1:00 PM",
                name = "Rice – Fish – Vegetable",
                kcal = "480 kcal",
                initiallyDone = true
            )
            Spacer(Modifier.height(14.dp))
            MealCard(
                mealType = "Snacks",
                time = "4:30 PM",
                name = "Chicken Salad Bowl",
                kcal = "320 kcal",
                initiallyDone = false
            )
            Spacer(Modifier.height(14.dp))
            MealCard(
                mealType = "Dinner",
                time = "8:30 PM",
                name = "Grilled Chicken – Rice",
                kcal = "560 kcal",
                initiallyDone = false
            )
        }

        BottomNav(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun Header() {
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        in 17..20 -> "Good Evening"
        else -> "Good Night"
    }
    val todayText = LocalDate.now()
        .format(DateTimeFormatter.ofPattern("EEE, d MMMM", Locale.ENGLISH))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            bitmap = rememberEmbeddedImage(EmbeddedImages.avatar),
            contentDescription = "Profile photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .border(2.dp, Cyan, CircleShape)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$greeting, Rahim",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(text = todayText, color = Secondary, fontSize = 15.sp)
        }
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Card)
                .clickable { },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Notifications,
                contentDescription = "Notifications",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun WeekSelector() {
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    // Week starts on Saturday, matching the design (Sat -> Fri).
    val weekStart = remember(today) {
        today.minusDays(((today.dayOfWeek.value + 1) % 7).toLong())
    }
    val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (offset in 0..6) {
            val date = weekStart.plusDays(offset.toLong())
            val selected = date == selectedDate
            val shape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(76.dp)
                    .clip(shape)
                    .background(
                        if (selected) {
                            Brush.verticalGradient(listOf(Cyan, CyanDeep))
                        } else {
                            Brush.verticalGradient(listOf(Card, Card))
                        }
                    )
                    .clickable { selectedDate = date },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = date.format(dayFormatter),
                        color = if (selected) DarkText else Secondary,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = date.dayOfMonth.toString(),
                        color = if (selected) DarkText else Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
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
            .height(236.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Card)
    ) {
        Image(
            bitmap = rememberEmbeddedImage(EmbeddedImages.workout),
            contentDescription = "Today's workout",
            contentScale = ContentScale.Crop,
            alignment = Alignment.CenterEnd,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xF20A161D),
                            Color(0xCC0A161D),
                            Color(0x260A161D)
                        )
                    )
                )
        )
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = "TODAY'S WORKOUT",
                color = Cyan,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Chest, Shoulder,\nTriceps",
                color = Color.White,
                fontSize = 29.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "35 min  •  12 exercises  •  48 Set",
                color = Color(0xFFD5E2E8),
                fontSize = 14.sp
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Cyan,
                    contentColor = DarkText
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = "Start workout",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp)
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
            .clip(RoundedCornerShape(28.dp))
            .background(Card)
            .padding(22.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Nutrition",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            OutlineActionButton(text = "Calculate  ›")
        }
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            KcalRing()
            Spacer(Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                MacroRow("Protein", "25 / 140 g", 25f / 140f, Cyan)
                Spacer(Modifier.height(18.dp))
                MacroRow("Carbs", "53 / 225 g", 53f / 225f, Color(0xFFB388FF))
                Spacer(Modifier.height(18.dp))
                MacroRow("Fat", "12 / 60 g", 12f / 60f, Color(0xFFFFB74D))
            }
        }
    }
}

@Composable
private fun KcalRing() {
    Box(modifier = Modifier.size(132.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = Cyan,
                startAngle = -90f,
                sweepAngle = 360f * 0.18f,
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
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            Text(text = "kcal left", color = Secondary, fontSize = 14.sp)
        }
    }
}

@Composable
private fun MacroRow(label: String, value: String, fraction: Float, color: Color) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(text = value, color = Secondary, fontSize = 14.sp)
    }
    Spacer(Modifier.height(8.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(50))
            .background(Track)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
private fun OutlineActionButton(text: String) {
    OutlinedButton(
        onClick = { },
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, Cyan),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Cyan),
        modifier = Modifier.height(40.dp)
    ) {
        Text(text = text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MealCard(
    mealType: String,
    time: String,
    name: String,
    kcal: String,
    initiallyDone: Boolean
) {
    var done by remember { mutableStateOf(initiallyDone) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Card)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            bitmap = rememberEmbeddedImage(EmbeddedImages.meal),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(18.dp))
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = "$mealType  •  $time", color = Secondary, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = name,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(text = kcal, color = Secondary, fontSize = 14.sp)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(if (done) Color(0xFF063F42) else Color.Transparent)
                .border(
                    width = if (done) 0.dp else 1.5.dp,
                    color = if (done) Color.Transparent else Track,
                    shape = CircleShape
                )
                .clickable { done = !done },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = if (done) "Meal completed" else "Mark meal complete",
                tint = if (done) Color.White else Secondary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

private data class NavItem(val label: String, val icon: ImageVector)

@Composable
private fun BottomNav(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NavItem("Home", Icons.Filled.Home),
        NavItem("Workout", Icons.Filled.FitnessCenter),
        NavItem("Meal", Icons.Filled.Restaurant),
        NavItem("Profile", Icons.Filled.Person)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 18.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0xF2142029))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50))
            .padding(vertical = 12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onTabSelected(index) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (selected) Cyan else Secondary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        color = if (selected) Cyan else Secondary,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
