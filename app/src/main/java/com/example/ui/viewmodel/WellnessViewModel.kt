package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MoodyAudioPlayer
import com.example.data.model.CompanionPet
import com.example.data.model.CycleMood
import com.example.data.model.CycleSummary
import com.example.data.model.FitnessGoal
import com.example.data.model.FlowIntensity
import com.example.data.model.GoalCategory
import com.example.data.model.MealPlan
import com.example.data.model.MealSlot
import com.example.data.model.MoodSong
import com.example.data.model.PeriodLog
import com.example.data.model.PetSpecies
import com.example.data.model.PostVisibility
import com.example.data.model.SharedPost
import com.example.data.model.SharedPostType
import com.example.data.model.SongMood
import com.example.data.model.SoundKey
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.computeCycleSummary
import com.example.data.repository.WellnessRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WellnessViewModel(
    private val repository: WellnessRepository,
    private val audioPlayer: MoodyAudioPlayer,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialPhotoUrl: String?
) : ViewModel() {

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val activeSong: StateFlow<MoodSong?> = audioPlayer.activeSong
    val isAudioPlaying: StateFlow<Boolean> = audioPlayer.isPlaying
    val audioProgress: StateFlow<Float> = audioPlayer.progress

    val userProfile: StateFlow<UserProfile> = repository.observeUserProfile(currentUserId)
        .map {
            it ?: UserProfile(
                userId = currentUserId,
                displayName = initialDisplayName.ifBlank { "MoodyFit Member" },
                photoUrl = initialPhotoUrl
            )
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", firestoreError ?: error)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserProfile(
                userId = currentUserId,
                displayName = initialDisplayName.ifBlank { "MoodyFit Member" },
                photoUrl = initialPhotoUrl
            )
        )

    val companionPet: StateFlow<CompanionPet> = repository.observeCompanionPet(currentUserId)
        .map { it ?: CompanionPet(userId = currentUserId) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing companion pet", firestoreError ?: error)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CompanionPet(userId = currentUserId)
        )

    val moodSongs: StateFlow<UiState<List<MoodSong>>> =
        repository.observeMoodSongs(currentUserId)
            .map { list -> list.sortedByDescending { it.favorite } }
            .toUiState("Failed to load mood songs")

    val fitnessGoals: StateFlow<UiState<List<FitnessGoal>>> =
        repository.observeFitnessGoals(currentUserId)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toUiState("Failed to load fitness goals")

    val mealPlans: StateFlow<UiState<List<MealPlan>>> =
        repository.observeMealPlans(currentUserId)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toUiState("Failed to load meal plans")

    val periodLogs: StateFlow<UiState<List<PeriodLog>>> =
        repository.observePeriodLogs(currentUserId)
            .map { list -> list.sortedByDescending { it.startDateEpochDay } }
            .toUiState("Failed to load cycle logs")

    val publicPosts: StateFlow<UiState<List<SharedPost>>> =
        repository.observePublicPosts(currentUserId)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toUiState("Failed to load community feed")

    val myPosts: StateFlow<UiState<List<SharedPost>>> =
        repository.observeMyPosts(currentUserId)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toUiState("Failed to load your shared posts")

    val cheeredPostIds: StateFlow<Set<String>> =
        repository.observeCheeredPostIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing cheered posts", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptySet()
            )

    val cycleSummary: StateFlow<CycleSummary> = combine(periodLogs, userProfile) { logsState, profile ->
        val logs = (logsState as? UiState.Success)?.data.orEmpty()
        computeCycleSummary(logs, profile)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = computeCycleSummary(emptyList(), UserProfile())
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName, initialPhotoUrl)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Profile sync failed" }
            repository.ensureCompanionPet(currentUserId)
            repository.ensureDefaultSongs(currentUserId)
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun updateUserTargets(
        displayName: String,
        calories: Long,
        protein: Long,
        cycleLength: Long,
        periodLength: Long
    ) {
        viewModelScope.launch {
            repository.updateUserTargets(
                userId = currentUserId,
                displayName = displayName,
                dailyCalorieTarget = calories,
                dailyProteinTarget = protein,
                averageCycleLength = cycleLength,
                averagePeriodLength = periodLength
            ).onSuccess {
                _snackbarMessage.value = "Wellness targets updated"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not update targets"
            }
        }
    }

    // --- Companion Pet Actions ---
    fun petBuddy() {
        val pet = companionPet.value
        viewModelScope.launch {
            repository.updateCompanionPet(
                userId = currentUserId,
                petName = pet.petName,
                species = pet.speciesEnum,
                hunger = pet.hunger,
                energy = pet.energy,
                happiness = (pet.happiness + 8L).coerceAtMost(100L),
                xp = pet.xp + 5L
            )
        }
    }

    fun feedBuddy() {
        val pet = companionPet.value
        viewModelScope.launch {
            repository.updateCompanionPet(
                userId = currentUserId,
                petName = pet.petName,
                species = pet.speciesEnum,
                hunger = (pet.hunger + 18L).coerceAtMost(100L),
                energy = (pet.energy + 6L).coerceAtMost(100L),
                happiness = (pet.happiness + 6L).coerceAtMost(100L),
                xp = pet.xp + 10L
            ).onSuccess {
                _snackbarMessage.value = "${pet.petName} enjoyed a healthy snack! +10 XP"
            }
        }
    }

    fun playWithBuddy() {
        val pet = companionPet.value
        viewModelScope.launch {
            repository.updateCompanionPet(
                userId = currentUserId,
                petName = pet.petName,
                species = pet.speciesEnum,
                hunger = (pet.hunger - 5L).coerceAtLeast(10L),
                energy = (pet.energy + 12L).coerceAtMost(100L),
                happiness = (pet.happiness + 14L).coerceAtMost(100L),
                xp = pet.xp + 15L
            ).onSuccess {
                _snackbarMessage.value = "${pet.petName} feels energized! +15 XP"
            }
        }
    }

    fun customizePet(petName: String, species: PetSpecies) {
        val pet = companionPet.value
        viewModelScope.launch {
            repository.updateCompanionPet(
                userId = currentUserId,
                petName = petName,
                species = species,
                hunger = pet.hunger,
                energy = pet.energy,
                happiness = pet.happiness,
                xp = pet.xp
            ).onSuccess {
                _snackbarMessage.value = "$petName is ready to cheer you on!"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not update companion"
            }
        }
    }

    private fun rewardPetForWellness(hungerDelta: Long, energyDelta: Long, happinessDelta: Long, xpDelta: Long) {
        val pet = companionPet.value
        viewModelScope.launch {
            repository.updateCompanionPet(
                userId = currentUserId,
                petName = pet.petName,
                species = pet.speciesEnum,
                hunger = (pet.hunger + hungerDelta).coerceIn(0L, 100L),
                energy = (pet.energy + energyDelta).coerceIn(0L, 100L),
                happiness = (pet.happiness + happinessDelta).coerceIn(0L, 100L),
                xp = pet.xp + xpDelta
            )
        }
    }

    // --- Songs & Audio Actions ---
    fun playOrToggleSong(song: MoodSong) {
        audioPlayer.playOrToggle(song)
    }

    fun playNextSong() {
        val songs = (moodSongs.value as? UiState.Success)?.data.orEmpty()
        if (songs.isEmpty()) return
        val currentId = audioPlayer.activeSong.value?.id
        val idx = songs.indexOfFirst { it.id == currentId }
        val next = songs[(idx + 1) % songs.size]
        audioPlayer.playOrToggle(next)
    }

    fun playPreviousSong() {
        val songs = (moodSongs.value as? UiState.Success)?.data.orEmpty()
        if (songs.isEmpty()) return
        val currentId = audioPlayer.activeSong.value?.id
        val idx = songs.indexOfFirst { it.id == currentId }
        val prevIdx = if (idx <= 0) songs.lastIndex else idx - 1
        audioPlayer.playOrToggle(songs[prevIdx])
    }

    fun seekAudio(fraction: Float) {
        audioPlayer.seekToFraction(fraction)
    }

    fun stopAudio() {
        audioPlayer.stop()
    }

    fun addMoodSong(title: String, artist: String, moodTag: SongMood, soundKey: SoundKey, bpm: Long) {
        viewModelScope.launch {
            repository.addMoodSong(currentUserId, title, artist, moodTag, soundKey, bpm)
                .onSuccess { _snackbarMessage.value = "Added \"$title\" to your songs" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not add song" }
        }
    }

    fun toggleSongFavorite(song: MoodSong) {
        viewModelScope.launch {
            repository.toggleSongFavorite(currentUserId, song)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun deleteMoodSong(songId: String) {
        if (audioPlayer.activeSong.value?.id == songId) {
            audioPlayer.stop()
        }
        viewModelScope.launch {
            repository.deleteMoodSong(currentUserId, songId)
                .onSuccess { _snackbarMessage.value = "Song removed" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    // --- Fitness Actions ---
    fun saveFitnessGoal(
        editingId: String?,
        title: String,
        category: GoalCategory,
        targetValue: Long,
        currentValue: Long,
        unit: String
    ) {
        viewModelScope.launch {
            val result = if (editingId == null) {
                repository.addFitnessGoal(currentUserId, title, category, targetValue, currentValue, unit)
            } else {
                repository.updateFitnessGoal(currentUserId, editingId, title, category, targetValue, currentValue, unit)
            }
            result.onSuccess {
                _snackbarMessage.value = if (editingId == null) "Fitness goal added" else "Goal updated"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not save goal"
            }
        }
    }

    fun incrementFitnessGoal(goal: FitnessGoal, delta: Long) {
        viewModelScope.launch {
            repository.incrementFitnessGoal(currentUserId, goal, delta)
                .onSuccess { rewardPetForWellness(hungerDelta = 0L, energyDelta = 6L, happinessDelta = 8L, xpDelta = 12L) }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun deleteFitnessGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteFitnessGoal(currentUserId, goalId)
                .onSuccess { _snackbarMessage.value = "Goal removed" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    // --- Meal Plan Actions ---
    fun saveMealPlan(
        editingId: String?,
        title: String,
        mealSlot: MealSlot,
        dayLabel: String,
        calories: Long,
        proteinGrams: Long,
        carbsGrams: Long,
        fatsGrams: Long,
        notes: String?,
        completed: Boolean
    ) {
        viewModelScope.launch {
            val result = if (editingId == null) {
                repository.addMealPlan(
                    userId = currentUserId,
                    title = title,
                    mealSlot = mealSlot,
                    dayLabel = dayLabel,
                    calories = calories,
                    proteinGrams = proteinGrams,
                    carbsGrams = carbsGrams,
                    fatsGrams = fatsGrams,
                    notes = notes
                )
            } else {
                repository.updateMealPlan(
                    userId = currentUserId,
                    mealId = editingId,
                    title = title,
                    mealSlot = mealSlot,
                    dayLabel = dayLabel,
                    calories = calories,
                    proteinGrams = proteinGrams,
                    carbsGrams = carbsGrams,
                    fatsGrams = fatsGrams,
                    notes = notes,
                    completed = completed
                )
            }
            result.onSuccess {
                _snackbarMessage.value = if (editingId == null) "Meal added to plan" else "Meal updated"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not save meal"
            }
        }
    }

    fun toggleMealCompleted(meal: MealPlan) {
        viewModelScope.launch {
            repository.toggleMealCompleted(currentUserId, meal)
                .onSuccess {
                    if (!meal.completed) {
                        rewardPetForWellness(hungerDelta = 15L, energyDelta = 5L, happinessDelta = 8L, xpDelta = 10L)
                    }
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun deleteMealPlan(mealId: String) {
        viewModelScope.launch {
            repository.deleteMealPlan(currentUserId, mealId)
                .onSuccess { _snackbarMessage.value = "Meal removed" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    // --- Period Tracking Actions ---
    fun savePeriodLog(
        editingId: String?,
        startDateEpochDay: Long,
        endDateEpochDay: Long?,
        flowIntensity: FlowIntensity,
        mood: CycleMood,
        symptoms: List<String>,
        notes: String?
    ) {
        viewModelScope.launch {
            val result = if (editingId == null) {
                repository.addPeriodLog(
                    userId = currentUserId,
                    startDateEpochDay = startDateEpochDay,
                    endDateEpochDay = endDateEpochDay,
                    flowIntensity = flowIntensity,
                    mood = mood,
                    symptoms = symptoms,
                    notes = notes
                )
            } else {
                repository.updatePeriodLog(
                    userId = currentUserId,
                    logId = editingId,
                    startDateEpochDay = startDateEpochDay,
                    endDateEpochDay = endDateEpochDay,
                    flowIntensity = flowIntensity,
                    mood = mood,
                    symptoms = symptoms,
                    notes = notes
                )
            }
            result.onSuccess {
                _snackbarMessage.value = if (editingId == null) "Cycle entry logged privately" else "Cycle log updated"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not save cycle log"
            }
        }
    }

    fun deletePeriodLog(logId: String) {
        viewModelScope.launch {
            repository.deletePeriodLog(currentUserId, logId)
                .onSuccess { _snackbarMessage.value = "Cycle entry deleted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    // --- Social Sharing Actions ---
    fun shareMilestone(
        postType: SharedPostType,
        title: String,
        summaryMetric: String,
        caption: String,
        visibility: PostVisibility
    ) {
        val profile = userProfile.value
        viewModelScope.launch {
            repository.createSharedPost(
                userId = currentUserId,
                authorName = profile.displayName,
                authorPhotoUrl = profile.photoUrl,
                postType = postType,
                title = title,
                summaryMetric = summaryMetric,
                caption = caption,
                visibility = visibility
            ).onSuccess {
                rewardPetForWellness(hungerDelta = 0L, energyDelta = 4L, happinessDelta = 10L, xpDelta = 15L)
                _snackbarMessage.value = if (visibility == PostVisibility.PUBLIC) {
                    "Shared with the MoodyFit community"
                } else {
                    "Saved to your private milestones"
                }
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not share milestone"
            }
        }
    }

    fun toggleCheer(post: SharedPost) {
        val alreadyCheered = cheeredPostIds.value.contains(post.id)
        viewModelScope.launch {
            repository.toggleCheerPost(currentUserId, post.id, alreadyCheered)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update cheer" }
        }
    }

    fun deleteSharedPost(postId: String) {
        viewModelScope.launch {
            repository.deleteSharedPost(currentUserId, postId)
                .onSuccess { _snackbarMessage.value = "Shared post deleted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    private fun <T> Flow<T>.toUiState(errorLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, errorLabel, rootError)
                emit(UiState.Error(rootError.message ?: errorLabel))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "WellnessVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
