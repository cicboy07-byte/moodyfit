package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CompanionPet
import com.example.data.model.CycleSummary
import com.example.data.model.FitnessGoal
import com.example.data.model.MealPlan
import com.example.data.model.MoodSong
import com.example.data.model.SharedPost
import com.example.data.model.SharedPostType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.currentEpochDay
import com.example.data.model.formatEpochDay
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPetCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidMacroBar
import com.example.ui.components.LiquidProgressRing
import com.example.ui.theme.LocalGlassTokens

@Composable
fun DashboardScreen(
    profile: UserProfile,
    pet: CompanionPet,
    goalsState: UiState<List<FitnessGoal>>,
    mealsState: UiState<List<MealPlan>>,
    songsState: UiState<List<MoodSong>>,
    activeSong: MoodSong?,
    isAudioPlaying: Boolean,
    cycleSummary: CycleSummary,
    publicPostsState: UiState<List<SharedPost>>,
    cheeredPostIds: Set<String>,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateTab: (Int) -> Unit,
    onQuickIncrementGoal: (FitnessGoal, Long) -> Unit,
    onOpenAddGoal: () -> Unit,
    onOpenAddMeal: () -> Unit,
    onOpenAddPeriod: () -> Unit,
    onOpenShareMilestone: (SharedPostType, String, String) -> Unit,
    onToggleCheer: (SharedPost) -> Unit,
    onPetBuddy: () -> Unit,
    onFeedBuddy: () -> Unit,
    onPlayWithBuddy: () -> Unit,
    onCustomizePet: () -> Unit,
    onPlayOrToggleSong: (MoodSong) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 112.dp)
) {
    val glass = LocalGlassTokens.current
    val goals = (goalsState as? UiState.Success)?.data.orEmpty()
    val meals = (mealsState as? UiState.Success)?.data.orEmpty()
    val todayMeals = meals.filter { it.dayLabel.equals("Today", ignoreCase = true) }
    val consumedMeals = todayMeals.filter { it.completed }
    val consumedCalories = consumedMeals.sumOf { it.calories }
    val consumedProtein = consumedMeals.sumOf { it.proteinGrams }

    val avgGoalProgress = if (goals.isEmpty()) 0f else goals.map { it.progressFraction }.average().toFloat()
    val completedGoalsCount = goals.count { it.completed }
    val primaryActiveGoal = goals.firstOrNull { !it.completed } ?: goals.firstOrNull()
    val latestPost = (publicPostsState as? UiState.Success)?.data?.firstOrNull()
    val songs = (songsState as? UiState.Success)?.data.orEmpty()
    val spotlightSong = activeSong ?: songs.firstOrNull()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Minimalist Header with Avatar & Glass Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        UserAvatar(
                            name = profile.displayName,
                            photoUrl = profile.photoUrl,
                            modifier = Modifier.size(46.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = formatEpochDay(currentEpochDay(), "EEEE, MMM d"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Hi, ${profile.displayName.substringBefore(" ")}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassPill(
                            onClick = onToggleTheme,
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier.testTag("theme_toggle_pill")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Toggle glass theme",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        LiquidGlassPill(
                            onClick = onOpenSettings,
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier.testTag("settings_pill")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Profile & wellness targets",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 2. Hero Translucent Fitness Balance Card
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_fitness_card"),
                    accentTint = glass.accentAqua,
                    onClick = { onNavigateTab(1) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.FitnessCenter,
                                    contentDescription = null,
                                    tint = glass.accentAqua,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "DAILY MOVEMENT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.accentAqua
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (goals.isEmpty()) "Set your first goal" else "$completedGoalsCount of ${goals.size} goals done",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            if (primaryActiveGoal != null) {
                                Text(
                                    text = "Up next: ${primaryActiveGoal.title} (${primaryActiveGoal.currentValue}/${primaryActiveGoal.targetValue} ${primaryActiveGoal.unit})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                val step = smartGoalStep(primaryActiveGoal)
                                LiquidGlassPill(
                                    selected = true,
                                    accentColor = glass.accentAqua,
                                    onClick = { onQuickIncrementGoal(primaryActiveGoal, step) },
                                    modifier = Modifier.testTag("quick_increment_goal_pill")
                                ) {
                                    Text(
                                        text = "+$step ${primaryActiveGoal.unit}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else {
                                Text(
                                    text = "Tap to create cardio, strength, steps, or hydration goals.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        LiquidProgressRing(
                            progress = avgGoalProgress,
                            modifier = Modifier.size(104.dp),
                            strokeWidth = 10.dp,
                            startColor = glass.accentAqua,
                            endColor = glass.accentMint
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(avgGoalProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Clarity",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 2b. Interactive Liquid Glass Companion Pet Card
            item {
                LiquidGlassPetCard(
                    pet = pet,
                    onPetBuddy = onPetBuddy,
                    onFeedBuddy = onFeedBuddy,
                    onPlayWithBuddy = onPlayWithBuddy,
                    onCustomizePet = onCustomizePet
                )
            }

            // 3. Asymmetric 2-Column Bento Row: Meals & Cycle Phase
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Nutrition Bento Card
                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_meals_card"),
                        accentTint = glass.accentMint,
                        onClick = { onNavigateTab(2) }
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Restaurant,
                                    contentDescription = null,
                                    tint = glass.accentMint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "MEAL PLAN",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.accentMint
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "$consumedCalories",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "of ${profile.dailyCalorieTarget} kcal",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LiquidMacroBar(
                                progress = if (profile.dailyCalorieTarget > 0) {
                                    consumedCalories.toFloat() / profile.dailyCalorieTarget.toFloat()
                                } else 0f,
                                color = glass.accentMint
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${consumedProtein}g / ${profile.dailyProteinTarget}g protein • ${consumedMeals.size}/${todayMeals.size} meals",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Cycle Phase Bento Card
                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_cycle_card"),
                        accentTint = glass.accentRose,
                        onClick = { onNavigateTab(3) }
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        tint = glass.accentRose,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "CYCLE",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accentRose
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Private",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (cycleSummary.hasLogs) "Day ${cycleSummary.currentCycleDay}" else "Track",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = cycleSummary.phaseName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = glass.accentRose,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (cycleSummary.hasLogs) {
                                    "Next period in ${cycleSummary.daysUntilNextPeriod}d (${cycleSummary.nextPeriodDateLabel})"
                                } else {
                                    "Tap to log your cycle privately"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. Quick Actions Glass Strip
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        QuickActionGlassPill(
                            icon = Icons.Rounded.Add,
                            label = "Add Goal",
                            tint = glass.accentAqua,
                            onClick = onOpenAddGoal,
                            testTag = "quick_add_goal"
                        )
                    }
                    item {
                        QuickActionGlassPill(
                            icon = Icons.Rounded.Add,
                            label = "Plan Meal",
                            tint = glass.accentMint,
                            onClick = onOpenAddMeal,
                            testTag = "quick_add_meal"
                        )
                    }
                    item {
                        QuickActionGlassPill(
                            icon = Icons.Rounded.WaterDrop,
                            label = "Log Period",
                            tint = glass.accentRose,
                            onClick = onOpenAddPeriod,
                            testTag = "quick_add_period"
                        )
                    }
                    item {
                        val defaultTitle = if (goals.isNotEmpty()) {
                            "Daily Movement Check-In"
                        } else {
                            "Starting My MoodyFit Routine"
                        }
                        val defaultMetric = "${(avgGoalProgress * 100).toInt()}% goals • $consumedCalories kcal"
                        QuickActionGlassPill(
                            icon = Icons.Rounded.Share,
                            label = "Share Win",
                            tint = glass.accentViolet,
                            onClick = {
                                onOpenShareMilestone(
                                    SharedPostType.WELLNESS,
                                    defaultTitle,
                                    defaultMetric
                                )
                            },
                            testTag = "quick_share_win"
                        )
                    }
                    item {
                        QuickActionGlassPill(
                            icon = Icons.Rounded.MusicNote,
                            label = "Mood Songs",
                            tint = glass.accentAmber,
                            onClick = { onNavigateTab(4) },
                            testTag = "quick_open_songs"
                        )
                    }
                }
            }

            // 4b. Mood Soundtrack Glass Card
            if (spotlightSong != null) {
                item {
                    val isSpotlightPlaying = isAudioPlaying && activeSong?.id == spotlightSong.id
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_songs_card"),
                        accentTint = glass.accentAmber,
                        contentPadding = PaddingValues(16.dp),
                        onClick = { onNavigateTab(4) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                LiquidGlassPill(
                                    selected = isSpotlightPlaying,
                                    accentColor = glass.accentAmber,
                                    onClick = { onPlayOrToggleSong(spotlightSong) },
                                    contentPadding = PaddingValues(10.dp),
                                    modifier = Modifier.testTag("dashboard_song_play_pill")
                                ) {
                                    Icon(
                                        imageVector = if (isSpotlightPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isSpotlightPlaying) "Pause song" else "Play song",
                                        tint = glass.accentAmber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (isSpotlightPlaying) "NOW PLAYING • MOOD SONGS" else "MOOD SOUNDTRACK",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accentAmber
                                    )
                                    Text(
                                        text = spotlightSong.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${spotlightSong.artist} • ${spotlightSong.moodEnum.label}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = "Library",
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.accentAmber
                            )
                        }
                    }
                }
            }

            // 5. Phase-Aware Wellness Note
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentTint = glass.accentViolet,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = glass.accentViolet,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Rhythm Insight",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = cycleSummary.phaseGuidance,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 6. Community Pulse Card
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_social_card"),
                    onClick = { onNavigateTab(5) }
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Community Pulse",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "View feed",
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.accentAqua
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (latestPost != null) {
                            val isCheered = cheeredPostIds.contains(latestPost.id)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${latestPost.authorName} • ${latestPost.postTypeEnum.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accentAqua
                                    )
                                    Text(
                                        text = latestPost.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = latestPost.summaryMetric,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleCheer(latestPost) },
                                    modifier = Modifier.testTag("dashboard_cheer_button")
                                ) {
                                    Icon(
                                        imageVector = if (isCheered) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Cheer milestone",
                                        tint = if (isCheered) glass.accentRose else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Share your first fitness goal or balanced meal milestone to inspire the community.",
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

@Composable
private fun QuickActionGlassPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    LiquidGlassPill(
        selected = true,
        accentColor = tint,
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun UserAvatar(
    name: String,
    photoUrl: String?,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    if (!photoUrl.isNullOrBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = "$name avatar",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(CircleShape)
                .background(glass.accentAqua.copy(alpha = 0.2f), CircleShape)
        )
    } else {
        val initials = name.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "M" }
        Box(
            modifier = modifier
                .clip(CircleShape)
                .background(glass.accentAqua.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = glass.accentAqua
            )
        }
    }
}

fun smartGoalStep(goal: FitnessGoal): Long {
    return when {
        goal.targetValue >= 2000L -> 500L
        goal.targetValue >= 200L -> 50L
        goal.targetValue >= 30L -> 5L
        else -> 1L
    }
}
