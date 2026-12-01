package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MealPlan
import com.example.data.model.MealSlot
import com.example.data.model.SharedPostType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidMacroBar
import com.example.ui.theme.LocalGlassTokens

@Composable
fun MealsScreen(
    profile: UserProfile,
    mealsState: UiState<List<MealPlan>>,
    onOpenAddMeal: (String) -> Unit,
    onEditMeal: (MealPlan) -> Unit,
    onToggleCompleted: (MealPlan) -> Unit,
    onDeleteMeal: (String) -> Unit,
    onShareMeal: (SharedPostType, String, String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 112.dp)
) {
    val glass = LocalGlassTokens.current
    val dayChoices = listOf("Today", "Tomorrow", "Wed", "Thu", "Fri", "Sat", "Sun")
    var selectedDay by remember { mutableStateOf("Today") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Meal Plans", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Balanced nutrition & macro rhythm",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiquidGlassPill(
                        selected = true,
                        accentColor = glass.accentMint,
                        onClick = { onOpenAddMeal(selectedDay) },
                        modifier = Modifier.testTag("add_meal_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add meal", tint = glass.accentMint, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Plan Meal", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dayChoices) { day ->
                        LiquidGlassPill(
                            selected = selectedDay == day,
                            accentColor = glass.accentMint,
                            onClick = { selectedDay = day }
                        ) {
                            Text(day, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            when (mealsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        LiquidGlassCard(accentTint = MaterialTheme.colorScheme.error) {
                            Text(mealsState.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                is UiState.Success -> {
                    val dayMeals = mealsState.data.filter { it.dayLabel.equals(selectedDay, ignoreCase = true) }
                    val eatenMeals = dayMeals.filter { it.completed }
                    val totalCalories = eatenMeals.sumOf { it.calories }
                    val plannedCalories = dayMeals.sumOf { it.calories }
                    val totalProtein = eatenMeals.sumOf { it.proteinGrams }
                    val totalCarbs = eatenMeals.sumOf { it.carbsGrams }
                    val totalFats = eatenMeals.sumOf { it.fatsGrams }

                    item {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentTint = glass.accentMint
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("$selectedDay Nutrition", style = MaterialTheme.typography.labelLarge, color = glass.accentMint)
                                        Text(
                                            text = "$totalCalories / ${profile.dailyCalorieTarget} kcal",
                                            style = MaterialTheme.typography.headlineSmall
                                        )
                                        Text(
                                            text = "Planned total: $plannedCalories kcal",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (dayMeals.isNotEmpty()) {
                                        LiquidGlassPill(
                                            selected = false,
                                            onClick = {
                                                onShareMeal(
                                                    SharedPostType.MEAL,
                                                    "$selectedDay Meal Plan",
                                                    "$plannedCalories kcal • ${dayMeals.sumOf { it.proteinGrams }}g protein"
                                                )
                                            }
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Share, contentDescription = "Share meal plan", tint = glass.accentViolet, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Share Plan", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    MacroColumn(
                                        label = "Protein",
                                        value = "${totalProtein}g / ${profile.dailyProteinTarget}g",
                                        progress = if (profile.dailyProteinTarget > 0) totalProtein.toFloat() / profile.dailyProteinTarget.toFloat() else 0f,
                                        color = glass.accentMint,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MacroColumn(
                                        label = "Carbs",
                                        value = "${totalCarbs}g",
                                        progress = (totalCarbs.toFloat() / 220f),
                                        color = glass.accentAqua,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MacroColumn(
                                        label = "Fats",
                                        value = "${totalFats}g",
                                        progress = (totalFats.toFloat() / 70f),
                                        color = glass.accentAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    if (dayMeals.isEmpty()) {
                        item {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Restaurant,
                                        contentDescription = null,
                                        tint = glass.accentMint,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("No meals planned for $selectedDay", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Tap Plan Meal to map out breakfast, lunch, dinner, or snacks.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        val sortedMeals = dayMeals.sortedBy { MealSlot.entries.indexOf(it.slotEnum) }
                        items(sortedMeals, key = { it.id }) { meal ->
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("meal_card_${meal.id}"),
                                accentTint = if (meal.completed) glass.accentMint else null,
                                onClick = { onToggleCompleted(meal) }
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            IconButton(onClick = { onToggleCompleted(meal) }) {
                                                Icon(
                                                    imageVector = if (meal.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = if (meal.completed) "Marked eaten" else "Mark meal eaten",
                                                    tint = if (meal.completed) glass.accentMint else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = meal.slotEnum.label.uppercase(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = glass.accentMint
                                                )
                                                Text(
                                                    text = meal.title,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${meal.calories} kcal",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = glass.accentMint
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "P ${meal.proteinGrams}g  •  C ${meal.carbsGrams}g  •  F ${meal.fatsGrams}g",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row {
                                            IconButton(onClick = {
                                                onShareMeal(
                                                    SharedPostType.MEAL,
                                                    meal.title,
                                                    "${meal.calories} kcal • ${meal.proteinGrams}g protein"
                                                )
                                            }) {
                                                Icon(Icons.Rounded.Share, contentDescription = "Share meal", tint = glass.accentViolet)
                                            }
                                            IconButton(onClick = { onEditMeal(meal) }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit meal", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { onDeleteMeal(meal.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete meal", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }

                                    if (!meal.notes.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = meal.notes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroColumn(
    label: String,
    value: String,
    progress: Float,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(6.dp))
        LiquidMacroBar(progress = progress, color = color, height = 7.dp)
    }
}
