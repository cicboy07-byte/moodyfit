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
import androidx.compose.material.icons.rounded.FitnessCenter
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
import com.example.data.model.FitnessGoal
import com.example.data.model.GoalCategory
import com.example.data.model.SharedPostType
import com.example.data.model.UiState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidMacroBar
import com.example.ui.components.LiquidProgressRing
import com.example.ui.theme.LocalGlassTokens

@Composable
fun FitnessScreen(
    goalsState: UiState<List<FitnessGoal>>,
    onOpenAddGoal: () -> Unit,
    onEditGoal: (FitnessGoal) -> Unit,
    onIncrementGoal: (FitnessGoal, Long) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onShareGoal: (SharedPostType, String, String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 112.dp)
) {
    val glass = LocalGlassTokens.current
    var selectedCategory by remember { mutableStateOf<GoalCategory?>(null) }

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
                        Text("Fitness Goals", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Personal targets & movement progress",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiquidGlassPill(
                        selected = true,
                        accentColor = glass.accentAqua,
                        onClick = onOpenAddGoal,
                        modifier = Modifier.testTag("add_fitness_goal_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add goal", tint = glass.accentAqua, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Goal", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            when (goalsState) {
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
                            Text(goalsState.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                is UiState.Success -> {
                    val allGoals = goalsState.data
                    val filtered = if (selectedCategory == null) allGoals else allGoals.filter { it.categoryEnum == selectedCategory }
                    val completedCount = allGoals.count { it.completed }
                    val avgProgress = if (allGoals.isEmpty()) 0f else allGoals.map { it.progressFraction }.average().toFloat()

                    item {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentTint = glass.accentAqua
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Overall Completion", style = MaterialTheme.typography.labelLarge, color = glass.accentAqua)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "$completedCount / ${allGoals.size} Goals Reached",
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Tap + to log progress anytime",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LiquidProgressRing(
                                    progress = avgProgress,
                                    modifier = Modifier.size(84.dp),
                                    strokeWidth = 9.dp
                                ) {
                                    Text(
                                        text = "${(avgProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                LiquidGlassPill(
                                    selected = selectedCategory == null,
                                    accentColor = glass.accentAqua,
                                    onClick = { selectedCategory = null }
                                ) {
                                    Text("All", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            items(GoalCategory.entries) { cat ->
                                LiquidGlassPill(
                                    selected = selectedCategory == cat,
                                    accentColor = glass.accentAqua,
                                    onClick = { selectedCategory = cat }
                                ) {
                                    Text(cat.label, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FitnessCenter,
                                        contentDescription = null,
                                        tint = glass.accentAqua,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("No goals yet", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Create a cardio, strength, steps, or hydration goal to start tracking.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { goal ->
                            val accent = when (goal.categoryEnum) {
                                GoalCategory.CARDIO -> glass.accentAqua
                                GoalCategory.STRENGTH -> glass.accentViolet
                                GoalCategory.MOBILITY -> glass.accentRose
                                GoalCategory.STEPS -> glass.accentMint
                                GoalCategory.HYDRATION -> glass.accentAqua
                            }
                            val step = smartGoalStep(goal)

                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("goal_card_${goal.id}"),
                                accentTint = accent
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (goal.completed) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Completed",
                                                    tint = glass.accentMint,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Column {
                                                Text(
                                                    text = goal.categoryEnum.label.uppercase(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = accent
                                                )
                                                Text(
                                                    text = goal.title,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${goal.currentValue} / ${goal.targetValue} ${goal.unit}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    LiquidMacroBar(
                                        progress = goal.progressFraction,
                                        color = if (goal.completed) glass.accentMint else accent,
                                        height = 10.dp
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            LiquidGlassPill(
                                                selected = true,
                                                accentColor = accent,
                                                onClick = { onIncrementGoal(goal, step) }
                                            ) {
                                                Text("+$step ${goal.unit}", style = MaterialTheme.typography.labelLarge)
                                            }
                                            if (!goal.completed) {
                                                LiquidGlassPill(
                                                    selected = false,
                                                    onClick = {
                                                        val remaining = (goal.targetValue - goal.currentValue).coerceAtLeast(0L)
                                                        if (remaining > 0L) onIncrementGoal(goal, remaining)
                                                    }
                                                ) {
                                                    Text("Complete", style = MaterialTheme.typography.labelLarge)
                                                }
                                            }
                                        }

                                        Row {
                                            IconButton(
                                                onClick = {
                                                    onShareGoal(
                                                        SharedPostType.FITNESS,
                                                        goal.title,
                                                        "${goal.currentValue} / ${goal.targetValue} ${goal.unit}"
                                                    )
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Share,
                                                    contentDescription = "Share goal milestone",
                                                    tint = glass.accentViolet
                                                )
                                            }
                                            IconButton(onClick = { onEditGoal(goal) }) {
                                                Icon(
                                                    Icons.Rounded.Edit,
                                                    contentDescription = "Edit goal",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete goal",
                                                    tint = MaterialTheme.colorScheme.error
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
    }
}
