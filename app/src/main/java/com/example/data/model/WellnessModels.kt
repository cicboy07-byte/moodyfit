package com.example.data.model

import androidx.annotation.Keep
import androidx.annotation.RawRes
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class GoalCategory(val label: String, val defaultUnit: String) {
    CARDIO("Cardio", "min"),
    STRENGTH("Strength", "sets"),
    MOBILITY("Mobility", "min"),
    STEPS("Steps", "steps"),
    HYDRATION("Hydration", "ml");

    companion object {
        fun fromRaw(raw: String): GoalCategory =
            entries.firstOrNull { it.name == raw } ?: CARDIO
    }
}

enum class MealSlot(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack");

    companion object {
        fun fromRaw(raw: String): MealSlot =
            entries.firstOrNull { it.name == raw } ?: BREAKFAST
    }
}

enum class FlowIntensity(val label: String, val level: Int) {
    SPOTTING("Spotting", 1),
    LIGHT("Light", 2),
    MEDIUM("Medium", 3),
    HEAVY("Heavy", 4);

    companion object {
        fun fromRaw(raw: String): FlowIntensity =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class CycleMood(val label: String) {
    CALM("Calm"),
    ENERGETIC("Energetic"),
    TIRED("Tired"),
    SENSITIVE("Sensitive"),
    FOCUSED("Focused");

    companion object {
        fun fromRaw(raw: String): CycleMood =
            entries.firstOrNull { it.name == raw } ?: CALM
    }
}

enum class PetSpecies(val label: String, val tagline: String) {
    MOCHI_CAT("Mochi Cat", "Cozy & agile rhythm buddy"),
    LUMI_FOX("Lumi Fox", "Bright & spirited trail partner"),
    DEW_BUNNY("Dew Bunny", "Gentle & mindful wellness spirit"),
    AQUA_SEAL("Aqua Seal", "Playful hydration & swim pal");

    companion object {
        fun fromRaw(raw: String): PetSpecies =
            entries.firstOrNull { it.name == raw } ?: MOCHI_CAT
    }
}

enum class SongMood(val label: String) {
    CALM("Calm"),
    ENERGETIC("Energetic"),
    COZY("Cozy"),
    FOCUS("Focus");

    companion object {
        fun fromRaw(raw: String): SongMood =
            entries.firstOrNull { it.name == raw } ?: CALM
    }
}

enum class SoundKey(val label: String, @RawRes val rawResId: Int) {
    GLACIER_LOFI("Glacier Lo-Fi", R.raw.song_glacier_lofi),
    ROSE_CALM("Rose Quartz Calm", R.raw.song_rose_calm),
    CARDIO_PULSE("Pulse Cardio Beat", R.raw.song_cardio_pulse),
    MORNING_DEW("Morning Dew Chimes", R.raw.song_morning_dew);

    companion object {
        fun fromRaw(raw: String): SoundKey =
            entries.firstOrNull { it.name == raw } ?: GLACIER_LOFI
    }
}

enum class SharedPostType(val label: String) {
    FITNESS("Fitness"),
    MEAL("Meal Plan"),
    WELLNESS("Wellness");

    companion object {
        fun fromRaw(raw: String): SharedPostType =
            entries.firstOrNull { it.name == raw } ?: FITNESS
    }
}

enum class PostVisibility(val label: String) {
    PUBLIC("Public"),
    PRIVATE("Only Me");

    companion object {
        fun fromRaw(raw: String): PostVisibility =
            entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "MoodyFit Member",
    val photoUrl: String? = null,
    val dailyCalorieTarget: Long = 2000L,
    val dailyProteinTarget: Long = 110L,
    val averageCycleLength: Long = 28L,
    val averagePeriodLength: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FitnessGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = GoalCategory.CARDIO.name,
    val targetValue: Long = 30L,
    val currentValue: Long = 0L,
    val unit: String = "min",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: GoalCategory get() = GoalCategory.fromRaw(category)
    val progressFraction: Float
        get() = if (targetValue <= 0L) 0f else (currentValue.toFloat() / targetValue.toFloat()).coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class MealPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mealSlot: String = MealSlot.BREAKFAST.name,
    val dayLabel: String = "Today",
    val calories: Long = 0L,
    val proteinGrams: Long = 0L,
    val carbsGrams: Long = 0L,
    val fatsGrams: Long = 0L,
    val notes: String? = null,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val slotEnum: MealSlot get() = MealSlot.fromRaw(mealSlot)
}

@Keep
@IgnoreExtraProperties
data class PeriodLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val startDateEpochDay: Long = currentEpochDay(),
    val endDateEpochDay: Long? = null,
    val flowIntensity: String = FlowIntensity.MEDIUM.name,
    val mood: String = CycleMood.CALM.name,
    val symptoms: List<String> = emptyList(),
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val flowEnum: FlowIntensity get() = FlowIntensity.fromRaw(flowIntensity)
    val moodEnum: CycleMood get() = CycleMood.fromRaw(mood)
}

@Keep
@IgnoreExtraProperties
data class CompanionPet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val petName: String = "Mochi",
    val species: String = PetSpecies.MOCHI_CAT.name,
    val hunger: Long = 75L,
    val energy: Long = 80L,
    val happiness: Long = 85L,
    val xp: Long = 0L,
    val level: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val speciesEnum: PetSpecies get() = PetSpecies.fromRaw(species)
    val moodStatus: String
        get() = when {
            happiness >= 80L && energy >= 60L -> "Radiant"
            hunger < 35L -> "Hungry"
            energy < 35L -> "Sleepy"
            happiness >= 55L -> "Cozy"
            else -> "Needs Care"
        }
    val xpInCurrentLevel: Float
        get() = ((xp % 100L).toFloat() / 100f).coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class MoodSong(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val artist: String = "MoodyFit Studio",
    val moodTag: String = SongMood.CALM.name,
    val soundKey: String = SoundKey.GLACIER_LOFI.name,
    val bpm: Long = 84L,
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val moodEnum: SongMood get() = SongMood.fromRaw(moodTag)
    val soundKeyEnum: SoundKey get() = SoundKey.fromRaw(soundKey)
}

@Keep
@IgnoreExtraProperties
data class SharedPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String? = null,
    val postType: String = SharedPostType.FITNESS.name,
    val title: String = "",
    val summaryMetric: String = "",
    val caption: String = "",
    val visibility: String = PostVisibility.PUBLIC.name,
    val cheersCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val postTypeEnum: SharedPostType get() = SharedPostType.fromRaw(postType)
    val visibilityEnum: PostVisibility get() = PostVisibility.fromRaw(visibility)
}

@Keep
@IgnoreExtraProperties
data class CheeredPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CycleSummary(
    val hasLogs: Boolean,
    val currentCycleDay: Int,
    val averageCycleLength: Int,
    val averagePeriodLength: Int,
    val phaseName: String,
    val phaseGuidance: String,
    val daysUntilNextPeriod: Int,
    val nextPeriodDateLabel: String,
    val lastPeriodStartLabel: String
)

fun currentEpochDay(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 12)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utcCal.set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    utcCal.set(Calendar.MILLISECOND, 0)
    return TimeUnit.MILLISECONDS.toDays(utcCal.timeInMillis)
}

fun formatEpochDay(epochDay: Long, pattern: String = "MMM d, yyyy"): String {
    val millis = TimeUnit.DAYS.toMillis(epochDay)
    val sdf = SimpleDateFormat(pattern, Locale.getDefault())
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(millis))
}

fun computeCycleSummary(logs: List<PeriodLog>, profile: UserProfile): CycleSummary {
    val avgCycle = profile.averageCycleLength.toInt().coerceIn(18, 45)
    val avgPeriod = profile.averagePeriodLength.toInt().coerceIn(2, 12)
    val sorted = logs.sortedByDescending { it.startDateEpochDay }
    val latest = sorted.firstOrNull()
        ?: return CycleSummary(
            hasLogs = false,
            currentCycleDay = 1,
            averageCycleLength = avgCycle,
            averagePeriodLength = avgPeriod,
            phaseName = "Ready to track",
            phaseGuidance = "Log your latest period start date to unlock cycle phase insights & wellness syncing.",
            daysUntilNextPeriod = avgCycle,
            nextPeriodDateLabel = "Not predicted yet",
            lastPeriodStartLabel = "No logs yet"
        )

    val today = currentEpochDay()
    val rawDaysSinceStart = (today - latest.startDateEpochDay).toInt().coerceAtLeast(0)
    val cycleDay = (rawDaysSinceStart % avgCycle) + 1
    val daysUntilNext = (avgCycle - (rawDaysSinceStart % avgCycle)).let { if (it == 0) avgCycle else it }
    val nextEpochDay = today + daysUntilNext

    val (phaseName, guidance) = when {
        cycleDay <= avgPeriod -> "Menstrual Phase" to "Prioritize gentle restorative mobility, hydration, and iron-rich warm meals."
        cycleDay <= (avgCycle / 2) - 2 -> "Follicular Phase" to "Rising energy window — ideal for progressive strength and fresh cardio sessions."
        cycleDay <= (avgCycle / 2) + 2 -> "Ovulatory Phase" to "Peak stamina & focus — great time for personal records and protein-balanced meals."
        else -> "Luteal Phase" to "Steady endurance & recovery — lean into Pilates, walks, and complex carbohydrates."
    }

    return CycleSummary(
        hasLogs = true,
        currentCycleDay = cycleDay,
        averageCycleLength = avgCycle,
        averagePeriodLength = avgPeriod,
        phaseName = phaseName,
        phaseGuidance = guidance,
        daysUntilNextPeriod = daysUntilNext,
        nextPeriodDateLabel = formatEpochDay(nextEpochDay, "MMM d"),
        lastPeriodStartLabel = formatEpochDay(latest.startDateEpochDay, "MMM d")
    )
}
