package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CompanionPet
import com.example.data.model.CycleMood
import com.example.data.model.FitnessGoal
import com.example.data.model.FlowIntensity
import com.example.data.model.GoalCategory
import com.example.data.model.MealPlan
import com.example.data.model.MealSlot
import com.example.data.model.PeriodLog
import com.example.data.model.PetSpecies
import com.example.data.model.PostVisibility
import com.example.data.model.SharedPostType
import com.example.data.model.SongMood
import com.example.data.model.SoundKey
import com.example.data.model.UserProfile
import com.example.data.model.currentEpochDay
import com.example.data.model.formatEpochDay
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalGlassTokens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalEditorSheet(
    editingGoal: FitnessGoal?,
    onDismiss: () -> Unit,
    onSave: (title: String, category: GoalCategory, target: Long, current: Long, unit: String) -> Unit
) {
    val glass = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(editingGoal) { mutableStateOf(editingGoal?.title ?: "") }
    var category by remember(editingGoal) { mutableStateOf(editingGoal?.categoryEnum ?: GoalCategory.CARDIO) }
    var targetText by remember(editingGoal) { mutableStateOf((editingGoal?.targetValue ?: 30L).toString()) }
    var currentText by remember(editingGoal) { mutableStateOf((editingGoal?.currentValue ?: 0L).toString()) }
    var unit by remember(editingGoal) { mutableStateOf(editingGoal?.unit ?: GoalCategory.CARDIO.defaultUnit) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = if (editingGoal == null) "New Fitness Goal" else "Edit Fitness Goal",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text("Goal title (e.g. Morning Run)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal_title_input")
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoalCategory.entries.forEach { cat ->
                    LiquidGlassPill(
                        selected = category == cat,
                        accentColor = glass.accentAqua,
                        onClick = {
                            category = cat
                            if (editingGoal == null) unit = cat.defaultUnit
                        }
                    ) {
                        Text(cat.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { currentText = it.filter(Char::isDigit).take(7) },
                    label = { Text("Current") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter(Char::isDigit).take(7) },
                    label = { Text("Target") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it.take(20) },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanUnit = unit.trim()
                    val target = targetText.toLongOrNull() ?: 0L
                    val current = currentText.toLongOrNull() ?: 0L
                    when {
                        cleanTitle.isEmpty() -> errorText = "Please enter a goal title."
                        target <= 0L || target > 1_000_000L -> errorText = "Target must be between 1 and 1,000,000."
                        current < 0L || current > 1_000_000L -> errorText = "Current value must be 0 or more."
                        cleanUnit.isEmpty() -> errorText = "Please enter a unit."
                        else -> onSave(cleanTitle, category, target, current, cleanUnit)
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_goal_button")
            ) {
                Text(if (editingGoal == null) "Save Goal" else "Update Goal")
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealEditorSheet(
    editingMeal: MealPlan?,
    defaultDayLabel: String,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        slot: MealSlot,
        dayLabel: String,
        calories: Long,
        protein: Long,
        carbs: Long,
        fats: Long,
        notes: String?
    ) -> Unit
) {
    val glass = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(editingMeal) { mutableStateOf(editingMeal?.title ?: "") }
    var slot by remember(editingMeal) { mutableStateOf(editingMeal?.slotEnum ?: MealSlot.BREAKFAST) }
    var dayLabel by remember(editingMeal) { mutableStateOf(editingMeal?.dayLabel ?: defaultDayLabel) }
    var caloriesText by remember(editingMeal) { mutableStateOf((editingMeal?.calories ?: 420L).toString()) }
    var proteinText by remember(editingMeal) { mutableStateOf((editingMeal?.proteinGrams ?: 28L).toString()) }
    var carbsText by remember(editingMeal) { mutableStateOf((editingMeal?.carbsGrams ?: 45L).toString()) }
    var fatsText by remember(editingMeal) { mutableStateOf((editingMeal?.fatsGrams ?: 14L).toString()) }
    var notes by remember(editingMeal) { mutableStateOf(editingMeal?.notes ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val dayChoices = listOf("Today", "Tomorrow", "Wed", "Thu", "Fri", "Sat", "Sun")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = if (editingMeal == null) "Plan a Meal" else "Edit Meal Plan",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100) },
                label = { Text("Meal name (e.g. Matcha Oats & Berries)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_title_input")
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text("Meal Slot", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealSlot.entries.forEach { item ->
                    LiquidGlassPill(
                        selected = slot == item,
                        accentColor = glass.accentMint,
                        onClick = { slot = item }
                    ) {
                        Text(item.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            Text("Day", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dayChoices.forEach { day ->
                    LiquidGlassPill(
                        selected = dayLabel == day,
                        accentColor = glass.accentAqua,
                        onClick = { dayLabel = day }
                    ) {
                        Text(day, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it.filter(Char::isDigit).take(5) },
                    label = { Text("kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { proteinText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Prot (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = { carbsText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Carbs (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fatsText,
                    onValueChange = { fatsText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Fats (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Prep notes (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cal = caloriesText.toLongOrNull() ?: -1L
                    val prot = proteinText.toLongOrNull() ?: -1L
                    val carbs = carbsText.toLongOrNull() ?: -1L
                    val fats = fatsText.toLongOrNull() ?: -1L
                    when {
                        cleanTitle.isEmpty() -> errorText = "Please enter a meal name."
                        cal !in 0L..10_000L -> errorText = "Calories must be 0-10000."
                        prot !in 0L..500L || carbs !in 0L..500L || fats !in 0L..500L ->
                            errorText = "Macros must be between 0 and 500g."
                        else -> onSave(cleanTitle, slot, dayLabel, cal, prot, carbs, fats, notes.trim().ifBlank { null })
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_meal_button")
            ) {
                Text(if (editingMeal == null) "Save Meal Plan" else "Update Meal")
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PeriodLogEditorSheet(
    editingLog: PeriodLog?,
    onDismiss: () -> Unit,
    onSave: (
        startEpochDay: Long,
        endEpochDay: Long?,
        flow: FlowIntensity,
        mood: CycleMood,
        symptoms: List<String>,
        notes: String?
    ) -> Unit
) {
    val glass = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var startEpochDay by remember(editingLog) {
        mutableLongStateOf(editingLog?.startDateEpochDay ?: currentEpochDay())
    }
    var hasEndDate by remember(editingLog) { mutableStateOf(editingLog?.endDateEpochDay != null) }
    var endEpochDay by remember(editingLog) {
        mutableLongStateOf(editingLog?.endDateEpochDay ?: (startEpochDay + 4L))
    }
    var flow by remember(editingLog) { mutableStateOf(editingLog?.flowEnum ?: FlowIntensity.MEDIUM) }
    var mood by remember(editingLog) { mutableStateOf(editingLog?.moodEnum ?: CycleMood.CALM) }
    val selectedSymptoms = remember(editingLog) {
        mutableStateListOf<String>().apply { addAll(editingLog?.symptoms.orEmpty()) }
    }
    var notes by remember(editingLog) { mutableStateOf(editingLog?.notes ?: "") }

    val availableSymptoms = listOf(
        "Cramps", "Fatigue", "Bloating", "Headache",
        "Clear Skin", "High Energy", "Backache", "Cravings"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = if (editingLog == null) "Log Cycle Entry" else "Edit Cycle Entry",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Stored strictly privately under your account.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            Text("Start Date", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (startEpochDay > 1L) {
                            startEpochDay -= 1L
                            if (endEpochDay < startEpochDay) endEpochDay = startEpochDay
                        }
                    },
                    shape = CircleShape
                ) { Text("-1 Day") }

                Text(
                    text = formatEpochDay(startEpochDay),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )

                OutlinedButton(
                    onClick = {
                        val today = currentEpochDay()
                        if (startEpochDay < today + 7L) {
                            startEpochDay += 1L
                            if (endEpochDay < startEpochDay) endEpochDay = startEpochDay
                        }
                    },
                    shape = CircleShape
                ) { Text("+1 Day") }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPill(
                    selected = !hasEndDate,
                    accentColor = glass.accentRose,
                    onClick = { hasEndDate = false }
                ) { Text("Ongoing", style = MaterialTheme.typography.labelLarge) }

                LiquidGlassPill(
                    selected = hasEndDate,
                    accentColor = glass.accentRose,
                    onClick = {
                        hasEndDate = true
                        if (endEpochDay < startEpochDay) endEpochDay = startEpochDay + 4L
                    }
                ) { Text("Set End Date", style = MaterialTheme.typography.labelLarge) }
            }

            if (hasEndDate) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (endEpochDay > startEpochDay) endEpochDay -= 1L },
                        shape = CircleShape
                    ) { Text("-1 Day") }

                    Text(
                        text = "Ends ${formatEpochDay(endEpochDay)}",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedButton(
                        onClick = { if (endEpochDay < startEpochDay + 20L) endEpochDay += 1L },
                        shape = CircleShape
                    ) { Text("+1 Day") }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("Flow Intensity", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowIntensity.entries.forEach { item ->
                    LiquidGlassPill(
                        selected = flow == item,
                        accentColor = glass.accentRose,
                        onClick = { flow = item }
                    ) {
                        Text(item.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("Mood", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CycleMood.entries.forEach { item ->
                    LiquidGlassPill(
                        selected = mood == item,
                        accentColor = glass.accentViolet,
                        onClick = { mood = item }
                    ) {
                        Text(item.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("Symptoms (up to 8)", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableSymptoms.forEach { symptom ->
                    val isSelected = selectedSymptoms.contains(symptom)
                    LiquidGlassPill(
                        selected = isSelected,
                        accentColor = glass.accentRose,
                        onClick = {
                            if (isSelected) selectedSymptoms.remove(symptom)
                            else if (selectedSymptoms.size < 8) selectedSymptoms.add(symptom)
                        }
                    ) {
                        Text(symptom, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Private cycle notes (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    onSave(
                        startEpochDay,
                        if (hasEndDate) endEpochDay else null,
                        flow,
                        mood,
                        selectedSymptoms.toList(),
                        notes.trim().ifBlank { null }
                    )
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_period_button")
            ) {
                Text(if (editingLog == null) "Save Cycle Log" else "Update Log")
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShareMilestoneSheet(
    initialType: SharedPostType = SharedPostType.FITNESS,
    initialTitle: String = "",
    initialMetric: String = "",
    onDismiss: () -> Unit,
    onShare: (
        postType: SharedPostType,
        title: String,
        summaryMetric: String,
        caption: String,
        visibility: PostVisibility
    ) -> Unit
) {
    val glass = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var postType by remember(initialType) { mutableStateOf(initialType) }
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var summaryMetric by remember(initialMetric) { mutableStateOf(initialMetric) }
    var caption by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf(PostVisibility.PUBLIC) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text("Share Wellness Milestone", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(12.dp))

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SharedPostType.entries.forEach { item ->
                    LiquidGlassPill(
                        selected = postType == item,
                        accentColor = glass.accentAqua,
                        onClick = { postType = item }
                    ) {
                        Text(item.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100) },
                label = { Text("Headline (e.g. Hit My Daily Protein & Run)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_title_input")
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = summaryMetric,
                onValueChange = { summaryMetric = it.take(80) },
                label = { Text("Highlight badge (e.g. 5.2 km • 115g protein)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(400) },
                label = { Text("Share how you feel or inspire others") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_caption_input")
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text("Visibility", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PostVisibility.entries.forEach { vis ->
                    LiquidGlassPill(
                        selected = visibility == vis,
                        accentColor = if (vis == PostVisibility.PUBLIC) glass.accentMint else glass.accentViolet,
                        onClick = { visibility = vis }
                    ) {
                        Text(vis.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanMetric = summaryMetric.trim()
                    val cleanCaption = caption.trim()
                    when {
                        cleanTitle.isEmpty() -> errorText = "Please add a headline."
                        cleanMetric.isEmpty() -> errorText = "Please add a metric highlight."
                        cleanCaption.isEmpty() -> errorText = "Please add a short caption."
                        else -> onShare(postType, cleanTitle, cleanMetric, cleanCaption, visibility)
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("publish_share_button")
            ) {
                Text("Publish Milestone")
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TargetsSettingsSheet(
    profile: UserProfile,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onDismiss: () -> Unit,
    onSaveTargets: (displayName: String, calories: Long, protein: Long, cycleLen: Long, periodLen: Long) -> Unit,
    onSignOut: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var displayName by remember(profile) { mutableStateOf(profile.displayName) }
    var caloriesText by remember(profile) { mutableStateOf(profile.dailyCalorieTarget.toString()) }
    var proteinText by remember(profile) { mutableStateOf(profile.dailyProteinTarget.toString()) }
    var cycleText by remember(profile) { mutableStateOf(profile.averageCycleLength.toString()) }
    var periodText by remember(profile) { mutableStateOf(profile.averagePeriodLength.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text("Profile & Wellness Targets", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(60) },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Daily kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { proteinText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = cycleText,
                    onValueChange = { cycleText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Cycle days") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = periodText,
                    onValueChange = { periodText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Period days") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Glass Appearance", style = MaterialTheme.typography.titleMedium)
                LiquidGlassPill(
                    selected = isDarkTheme,
                    onClick = onToggleTheme
                ) {
                    Text(if (isDarkTheme) "Obsidian Glass" else "Pearl Glass", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    val cleanName = displayName.trim()
                    val cal = caloriesText.toLongOrNull() ?: 0L
                    val prot = proteinText.toLongOrNull() ?: 0L
                    val cyc = cycleText.toLongOrNull() ?: 0L
                    val per = periodText.toLongOrNull() ?: 0L
                    when {
                        cleanName.isEmpty() -> errorText = "Display name cannot be empty."
                        cal !in 800L..6000L -> errorText = "Calories target must be 800-6000."
                        prot !in 20L..400L -> errorText = "Protein target must be 20-400g."
                        cyc !in 18L..45L -> errorText = "Cycle length must be 18-45 days."
                        per !in 2L..12L -> errorText = "Period length must be 2-12 days."
                        else -> onSaveTargets(cleanName, cal, prot, cyc, per)
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Preferences")
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSignOut,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Text("Sign Out", color = MaterialTheme.colorScheme.error)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddSongSheet(
    onDismiss: () -> Unit,
    onSave: (title: String, artist: String, moodTag: SongMood, soundKey: SoundKey, bpm: Long) -> Unit
) {
    val glass = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("MoodyFit Studio") }
    var moodTag by remember { mutableStateOf(SongMood.CALM) }
    var soundKey by remember { mutableStateOf(SoundKey.GLACIER_LOFI) }
    var bpmText by remember { mutableStateOf("88") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text("Add Mood Song", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text("Track title (e.g. Rainy Glass Stretch)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("song_title_input")
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it.take(60) },
                    label = { Text("Artist / Vibe") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.7f)
                        .testTag("song_artist_input")
                )
                OutlinedTextField(
                    value = bpmText,
                    onValueChange = { bpmText = it.filter(Char::isDigit).take(3) },
                    label = { Text("BPM") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            Text("Mood Tag", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SongMood.entries.forEach { mood ->
                    LiquidGlassPill(
                        selected = moodTag == mood,
                        accentColor = glass.accentViolet,
                        onClick = { moodTag = mood }
                    ) {
                        Text(mood.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            Text("Audio Soundscape", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoundKey.entries.forEach { key ->
                    LiquidGlassPill(
                        selected = soundKey == key,
                        accentColor = glass.accentAqua,
                        onClick = { soundKey = key }
                    ) {
                        Text(key.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanArtist = artist.trim()
                    val bpm = bpmText.toLongOrNull() ?: 0L
                    when {
                        cleanTitle.isEmpty() -> errorText = "Please enter a track title."
                        cleanArtist.isEmpty() -> errorText = "Please enter an artist or studio name."
                        bpm !in 40L..220L -> errorText = "BPM must be between 40 and 220."
                        else -> onSave(cleanTitle, cleanArtist, moodTag, soundKey, bpm)
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_song_button")
            ) {
                Text("Add to Mood Songs")
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PetCustomizeSheet(
    pet: CompanionPet,
    onDismiss: () -> Unit,
    onSave: (petName: String, species: PetSpecies) -> Unit
) {
    val glass = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var petName by remember(pet) { mutableStateOf(pet.petName) }
    var species by remember(pet) { mutableStateOf(pet.speciesEnum) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text("Customize Wellness Companion", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Your buddy grows happier & earns XP as you crush goals, log meals, and share wins.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = petName,
                onValueChange = { petName = it.take(40) },
                label = { Text("Companion Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pet_name_input")
            )
            Spacer(modifier = Modifier.height(14.dp))

            Text("Choose Species", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PetSpecies.entries.forEach { option ->
                    val tint = when (option) {
                        PetSpecies.MOCHI_CAT -> glass.accentRose
                        PetSpecies.LUMI_FOX -> glass.accentAmber
                        PetSpecies.DEW_BUNNY -> glass.accentViolet
                        PetSpecies.AQUA_SEAL -> glass.accentAqua
                    }
                    LiquidGlassPill(
                        selected = species == option,
                        accentColor = tint,
                        onClick = { species = option }
                    ) {
                        Column {
                            Text(option.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = species.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    val cleanName = petName.trim()
                    if (cleanName.isEmpty()) {
                        errorText = "Please enter a name for your companion."
                    } else {
                        onSave(cleanName, species)
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_pet_button")
            ) {
                Text("Save Companion")
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

