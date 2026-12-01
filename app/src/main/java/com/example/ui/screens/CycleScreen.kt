package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CycleSummary
import com.example.data.model.PeriodLog
import com.example.data.model.UiState
import com.example.data.model.formatEpochDay
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidProgressRing
import com.example.ui.theme.LocalGlassTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CycleScreen(
    cycleSummary: CycleSummary,
    logsState: UiState<List<PeriodLog>>,
    onOpenAddLog: () -> Unit,
    onEditLog: (PeriodLog) -> Unit,
    onDeleteLog: (String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 112.dp)
) {
    val glass = LocalGlassTokens.current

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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Cycle Tracker", style = MaterialTheme.typography.headlineMedium)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Private cycle data",
                                tint = glass.accentRose,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            "Private period predictions & symptom log",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiquidGlassPill(
                        selected = true,
                        accentColor = glass.accentRose,
                        onClick = onOpenAddLog,
                        modifier = Modifier.testTag("add_period_log_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = "Log period", tint = glass.accentRose, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Log Period", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Rose-Quartz Liquid Cycle Ring Card
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentTint = glass.accentRose
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cycleSummary.phaseName.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.accentRose
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (cycleSummary.hasLogs) {
                                        "Cycle Day ${cycleSummary.currentCycleDay} of ${cycleSummary.averageCycleLength}"
                                    } else {
                                        "Start tracking your cycle"
                                    },
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (cycleSummary.hasLogs) {
                                        "Next period expected ${cycleSummary.nextPeriodDateLabel} (in ${cycleSummary.daysUntilNextPeriod} days)"
                                    } else {
                                        "Average cycle: ${cycleSummary.averageCycleLength}d • Period: ${cycleSummary.averagePeriodLength}d"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            val cycleProgress = if (cycleSummary.hasLogs && cycleSummary.averageCycleLength > 0) {
                                cycleSummary.currentCycleDay.toFloat() / cycleSummary.averageCycleLength.toFloat()
                            } else 0.1f

                            LiquidProgressRing(
                                progress = cycleProgress,
                                modifier = Modifier.size(96.dp),
                                strokeWidth = 10.dp,
                                startColor = glass.accentRose,
                                endColor = glass.accentViolet
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (cycleSummary.hasLogs) "D${cycleSummary.currentCycleDay}" else "—",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (cycleSummary.hasLogs) "${cycleSummary.daysUntilNextPeriod}d left" else "Ready",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accentRose
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        // Phase Horizon Strip (7-day phase dots)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val periodEnd = cycleSummary.averagePeriodLength
                            val ovulDay = cycleSummary.averageCycleLength / 2
                            listOf(
                                Triple("Menstrual", 1..periodEnd, glass.accentRose),
                                Triple("Follicular", (periodEnd + 1)..(ovulDay - 2), glass.accentAqua),
                                Triple("Ovulatory", (ovulDay - 1)..(ovulDay + 2), glass.accentMint),
                                Triple("Luteal", (ovulDay + 3)..cycleSummary.averageCycleLength, glass.accentViolet)
                            ).forEach { (name, range, color) ->
                                val isCurrent = cycleSummary.hasLogs && cycleSummary.currentCycleDay in range
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isCurrent) color else color.copy(alpha = 0.25f))
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isCurrent) color else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = cycleSummary.phaseGuidance,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (logsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        LiquidGlassCard(accentTint = MaterialTheme.colorScheme.error) {
                            Text(logsState.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                is UiState.Success -> {
                    val logs = logsState.data
                    if (logs.isEmpty()) {
                        item {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        tint = glass.accentRose,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("No cycle entries logged", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Log your period start date, flow intensity, mood, and symptoms. Only you can access this data.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(logs, key = { it.id }) { log ->
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("period_log_card_${log.id}"),
                                accentTint = glass.accentRose
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            val dateSpan = if (log.endDateEpochDay != null) {
                                                "${formatEpochDay(log.startDateEpochDay, "MMM d")} – ${formatEpochDay(log.endDateEpochDay, "MMM d, yyyy")}"
                                            } else {
                                                "Started ${formatEpochDay(log.startDateEpochDay)}"
                                            }
                                            Text(
                                                text = dateSpan,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${log.flowEnum.label} flow • Mood: ${log.moodEnum.label}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = glass.accentRose
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { onEditLog(log) }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit cycle log", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { onDeleteLog(log.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete cycle log", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }

                                    if (log.symptoms.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            log.symptoms.forEach { symptom ->
                                                LiquidGlassPill(
                                                    selected = true,
                                                    accentColor = glass.accentRose,
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Text(symptom, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }

                                    if (!log.notes.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = log.notes,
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
