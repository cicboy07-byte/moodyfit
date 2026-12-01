package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CheeredPost
import com.example.data.model.CompanionPet
import com.example.data.model.CycleMood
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
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WellnessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun <T> observeCollection(
        uid: String,
        path: String,
        stream: Flow<T>
    ): Flow<T> = flow {
        requireUserId(uid)
        emitAll(
            stream.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
        )
    }

    // --- User Profile ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return observeCollection(
            uid = userId,
            path = path,
            stream = db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        photoUrl: String?
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "MoodyFit Member" }.take(60)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "dailyCalorieTarget" to 2000L,
                    "dailyProteinTarget" to 110L,
                    "averageCycleLength" to 28L,
                    "averagePeriodLength" to 5L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoUrl.isNullOrBlank()) {
                    payload["photoUrl"] = photoUrl.take(500)
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserTargets(
        userId: String,
        displayName: String,
        dailyCalorieTarget: Long,
        dailyProteinTarget: Long,
        averageCycleLength: Long,
        averagePeriodLength: Long
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = displayName.trim()
            require(safeName.length in 1..60) { "Display name must be 1 to 60 characters." }
            require(dailyCalorieTarget in 800L..6000L) { "Calorie target must be 800-6000 kcal." }
            require(dailyProteinTarget in 20L..400L) { "Protein target must be 20-400 g." }
            require(averageCycleLength in 18L..45L) { "Cycle length must be 18-45 days." }
            require(averagePeriodLength in 2L..12L) { "Period length must be 2-12 days." }

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "dailyCalorieTarget" to dailyCalorieTarget,
                    "dailyProteinTarget" to dailyProteinTarget,
                    "averageCycleLength" to averageCycleLength,
                    "averagePeriodLength" to averagePeriodLength,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Companion Pet ---
    fun observeCompanionPet(userId: String): Flow<CompanionPet?> {
        val path = "users/$userId/companion_pet/main"
        return observeCollection(
            uid = userId,
            path = path,
            stream = db.collection("users").document(userId)
                .collection("companion_pet").document("main")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        CompanionPet::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    suspend fun ensureCompanionPet(userId: String): Result<Unit> {
        val docPath = "users/$userId/companion_pet/main"
        return try {
            val uid = requireUserId(userId)
            val petRef = db.collection("users").document(uid)
                .collection("companion_pet").document("main")
            val existing = petRef.get().await()
            if (!existing.exists()) {
                petRef.set(
                    mapOf(
                        "userId" to uid,
                        "petName" to "Mochi",
                        "species" to PetSpecies.MOCHI_CAT.name,
                        "hunger" to 75L,
                        "energy" to 80L,
                        "happiness" to 85L,
                        "xp" to 0L,
                        "level" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCompanionPet(
        userId: String,
        petName: String,
        species: PetSpecies,
        hunger: Long,
        energy: Long,
        happiness: Long,
        xp: Long
    ): Result<Unit> {
        val docPath = "users/$userId/companion_pet/main"
        return try {
            val uid = requireUserId(userId)
            val cleanName = petName.trim()
            require(cleanName.length in 1..40) { "Pet name must be 1 to 40 characters." }
            val safeHunger = hunger.coerceIn(0L, 100L)
            val safeEnergy = energy.coerceIn(0L, 100L)
            val safeHappiness = happiness.coerceIn(0L, 100L)
            val safeXp = xp.coerceIn(0L, 1_000_000L)
            val safeLevel = ((safeXp / 100L) + 1L).coerceIn(1L, 500L)

            val petRef = db.collection("users").document(uid)
                .collection("companion_pet").document("main")
            val snapshot = petRef.get().await()
            if (!snapshot.exists()) {
                petRef.set(
                    mapOf(
                        "userId" to uid,
                        "petName" to cleanName,
                        "species" to species.name,
                        "hunger" to safeHunger,
                        "energy" to safeEnergy,
                        "happiness" to safeHappiness,
                        "xp" to safeXp,
                        "level" to safeLevel,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                petRef.update(
                    mapOf(
                        "petName" to cleanName,
                        "species" to species.name,
                        "hunger" to safeHunger,
                        "energy" to safeEnergy,
                        "happiness" to safeHappiness,
                        "xp" to safeXp,
                        "level" to safeLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Mood Songs ---
    fun observeMoodSongs(userId: String): Flow<List<MoodSong>> {
        val path = "users/$userId/songs"
        return observeCollection(
            uid = userId,
            path = path,
            stream = db.collection("users").document(userId)
                .collection("songs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MoodSong::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    suspend fun ensureDefaultSongs(userId: String): Result<Unit> {
        val colPath = "users/$userId/songs"
        return try {
            val uid = requireUserId(userId)
            val songsRef = db.collection("users").document(uid).collection("songs")
            val existing = songsRef.limit(1).get().await()
            if (existing.isEmpty) {
                val defaults = listOf(
                    Triple("Glacier Lo-Fi", SongMood.CALM, SoundKey.GLACIER_LOFI) to 82L,
                    Triple("Rose Quartz Calm", SongMood.COZY, SoundKey.ROSE_CALM) to 72L,
                    Triple("Pulse Cardio Beat", SongMood.ENERGETIC, SoundKey.CARDIO_PULSE) to 120L,
                    Triple("Morning Dew Chimes", SongMood.FOCUS, SoundKey.MORNING_DEW) to 96L
                )
                val batch = db.batch()
                defaults.forEachIndexed { idx, (meta, bpm) ->
                    val doc = songsRef.document("preset_$idx")
                    batch.set(
                        doc,
                        mapOf(
                            "userId" to uid,
                            "title" to meta.first,
                            "artist" to "MoodyFit Studio",
                            "moodTag" to meta.second.name,
                            "soundKey" to meta.third.name,
                            "bpm" to bpm,
                            "favorite" to (idx == 0),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun addMoodSong(
        userId: String,
        title: String,
        artist: String,
        moodTag: SongMood,
        soundKey: SoundKey,
        bpm: Long
    ): Result<Unit> {
        val colPath = "users/$userId/songs"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanArtist = artist.trim()
            require(cleanTitle.length in 1..80) { "Song title must be 1 to 80 characters." }
            require(cleanArtist.length in 1..60) { "Artist must be 1 to 60 characters." }
            require(bpm in 40L..220L) { "BPM must be between 40 and 220." }

            val docRef = db.collection("users").document(uid).collection("songs").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "artist" to cleanArtist,
                    "moodTag" to moodTag.name,
                    "soundKey" to soundKey.name,
                    "bpm" to bpm,
                    "favorite" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSongFavorite(userId: String, song: MoodSong): Result<Unit> {
        val docPath = "users/$userId/songs/${song.id}"
        return try {
            val uid = requireUserId(userId)
            require(song.id.isNotBlank()) { "Song ID missing." }
            db.collection("users").document(uid)
                .collection("songs").document(song.id)
                .update(
                    mapOf(
                        "favorite" to !song.favorite,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMoodSong(userId: String, songId: String): Result<Unit> {
        val docPath = "users/$userId/songs/$songId"
        return try {
            val uid = requireUserId(userId)
            require(songId.isNotBlank()) { "Song ID missing." }
            db.collection("users").document(uid)
                .collection("songs").document(songId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Fitness Goals ---
    fun observeFitnessGoals(userId: String): Flow<List<FitnessGoal>> {
        val path = "users/$userId/fitness_goals"
        return observeCollection(
            uid = userId,
            path = path,
            stream = db.collection("users").document(userId)
                .collection("fitness_goals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FitnessGoal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    suspend fun addFitnessGoal(
        userId: String,
        title: String,
        category: GoalCategory,
        targetValue: Long,
        currentValue: Long,
        unit: String
    ): Result<Unit> {
        val colPath = "users/$userId/fitness_goals"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanUnit = unit.trim()
            require(cleanTitle.length in 1..80) { "Goal title must be 1 to 80 characters." }
            require(targetValue in 1L..1_000_000L) { "Target must be greater than 0." }
            require(currentValue in 0L..1_000_000L) { "Current progress must be 0 or higher." }
            require(cleanUnit.length in 1..20) { "Unit must be 1 to 20 characters." }

            val docRef = db.collection("users").document(uid)
                .collection("fitness_goals").document()
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to category.name,
                "targetValue" to targetValue,
                "currentValue" to currentValue,
                "unit" to cleanUnit,
                "completed" to (currentValue >= targetValue),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun updateFitnessGoal(
        userId: String,
        goalId: String,
        title: String,
        category: GoalCategory,
        targetValue: Long,
        currentValue: Long,
        unit: String
    ): Result<Unit> {
        val docPath = "users/$userId/fitness_goals/$goalId"
        return try {
            val uid = requireUserId(userId)
            require(goalId.isNotBlank()) { "Goal ID missing." }
            val cleanTitle = title.trim()
            val cleanUnit = unit.trim()
            require(cleanTitle.length in 1..80) { "Goal title must be 1 to 80 characters." }
            require(targetValue in 1L..1_000_000L) { "Target must be greater than 0." }
            require(currentValue in 0L..1_000_000L) { "Current progress must be 0 or higher." }
            require(cleanUnit.length in 1..20) { "Unit must be 1 to 20 characters." }

            db.collection("users").document(uid)
                .collection("fitness_goals").document(goalId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to category.name,
                        "targetValue" to targetValue,
                        "currentValue" to currentValue,
                        "unit" to cleanUnit,
                        "completed" to (currentValue >= targetValue),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementFitnessGoal(userId: String, goal: FitnessGoal, delta: Long): Result<Unit> {
        val nextValue = (goal.currentValue + delta).coerceIn(0L, 1_000_000L)
        return updateFitnessGoal(
            userId = userId,
            goalId = goal.id,
            title = goal.title,
            category = goal.categoryEnum,
            targetValue = goal.targetValue,
            currentValue = nextValue,
            unit = goal.unit
        )
    }

    suspend fun deleteFitnessGoal(userId: String, goalId: String): Result<Unit> {
        val docPath = "users/$userId/fitness_goals/$goalId"
        return try {
            val uid = requireUserId(userId)
            require(goalId.isNotBlank()) { "Goal ID missing." }
            db.collection("users").document(uid)
                .collection("fitness_goals").document(goalId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Meal Plans ---
    fun observeMealPlans(userId: String): Flow<List<MealPlan>> {
        val path = "users/$userId/meal_plans"
        return observeCollection(
            uid = userId,
            path = path,
            stream = db.collection("users").document(userId)
                .collection("meal_plans")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MealPlan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    suspend fun addMealPlan(
        userId: String,
        title: String,
        mealSlot: MealSlot,
        dayLabel: String,
        calories: Long,
        proteinGrams: Long,
        carbsGrams: Long,
        fatsGrams: Long,
        notes: String?
    ): Result<Unit> {
        val colPath = "users/$userId/meal_plans"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanDay = dayLabel.trim()
            require(cleanTitle.length in 1..100) { "Meal title must be 1 to 100 characters." }
            require(cleanDay.length in 1..30) { "Day label is required." }
            require(calories in 0L..10_000L) { "Calories must be 0-10000." }
            require(proteinGrams in 0L..500L) { "Protein must be 0-500g." }
            require(carbsGrams in 0L..500L) { "Carbs must be 0-500g." }
            require(fatsGrams in 0L..500L) { "Fats must be 0-500g." }

            val docRef = db.collection("users").document(uid)
                .collection("meal_plans").document()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "title" to cleanTitle,
                "mealSlot" to mealSlot.name,
                "dayLabel" to cleanDay,
                "calories" to calories,
                "proteinGrams" to proteinGrams,
                "carbsGrams" to carbsGrams,
                "fatsGrams" to fatsGrams,
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanNotes = notes?.trim()
            if (!cleanNotes.isNullOrBlank()) {
                require(cleanNotes.length <= 300) { "Notes max 300 characters." }
                payload["notes"] = cleanNotes
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun updateMealPlan(
        userId: String,
        mealId: String,
        title: String,
        mealSlot: MealSlot,
        dayLabel: String,
        calories: Long,
        proteinGrams: Long,
        carbsGrams: Long,
        fatsGrams: Long,
        notes: String?,
        completed: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/meal_plans/$mealId"
        return try {
            val uid = requireUserId(userId)
            require(mealId.isNotBlank()) { "Meal ID missing." }
            val cleanTitle = title.trim()
            val cleanDay = dayLabel.trim()
            require(cleanTitle.length in 1..100) { "Meal title must be 1 to 100 characters." }
            require(cleanDay.length in 1..30) { "Day label is required." }
            require(calories in 0L..10_000L) { "Calories must be 0-10000." }
            require(proteinGrams in 0L..500L) { "Protein must be 0-500g." }
            require(carbsGrams in 0L..500L) { "Carbs must be 0-500g." }
            require(fatsGrams in 0L..500L) { "Fats must be 0-500g." }

            val cleanNotes = notes?.trim()
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "mealSlot" to mealSlot.name,
                "dayLabel" to cleanDay,
                "calories" to calories,
                "proteinGrams" to proteinGrams,
                "carbsGrams" to carbsGrams,
                "fatsGrams" to fatsGrams,
                "completed" to completed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!cleanNotes.isNullOrBlank()) {
                require(cleanNotes.length <= 300) { "Notes max 300 characters." }
                updates["notes"] = cleanNotes
            } else {
                updates["notes"] = FieldValue.delete()
            }
            db.collection("users").document(uid)
                .collection("meal_plans").document(mealId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleMealCompleted(userId: String, meal: MealPlan): Result<Unit> {
        val docPath = "users/$userId/meal_plans/${meal.id}"
        return try {
            val uid = requireUserId(userId)
            require(meal.id.isNotBlank()) { "Meal ID missing." }
            db.collection("users").document(uid)
                .collection("meal_plans").document(meal.id)
                .update(
                    mapOf(
                        "completed" to !meal.completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMealPlan(userId: String, mealId: String): Result<Unit> {
        val docPath = "users/$userId/meal_plans/$mealId"
        return try {
            val uid = requireUserId(userId)
            require(mealId.isNotBlank()) { "Meal ID missing." }
            db.collection("users").document(uid)
                .collection("meal_plans").document(mealId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Period Logs ---
    fun observePeriodLogs(userId: String): Flow<List<PeriodLog>> {
        val path = "users/$userId/period_logs"
        return observeCollection(
            uid = userId,
            path = path,
            stream = db.collection("users").document(userId)
                .collection("period_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PeriodLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    suspend fun addPeriodLog(
        userId: String,
        startDateEpochDay: Long,
        endDateEpochDay: Long?,
        flowIntensity: FlowIntensity,
        mood: CycleMood,
        symptoms: List<String>,
        notes: String?
    ): Result<Unit> {
        val colPath = "users/$userId/period_logs"
        return try {
            val uid = requireUserId(userId)
            require(startDateEpochDay in 0L..100_000L) { "Invalid start date." }
            if (endDateEpochDay != null) {
                require(endDateEpochDay in startDateEpochDay..100_000L) {
                    "End date must be on or after start date."
                }
            }
            val cleanSymptoms = symptoms.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(8)
            val docRef = db.collection("users").document(uid)
                .collection("period_logs").document()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "startDateEpochDay" to startDateEpochDay,
                "flowIntensity" to flowIntensity.name,
                "mood" to mood.name,
                "symptoms" to cleanSymptoms,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (endDateEpochDay != null) {
                payload["endDateEpochDay"] = endDateEpochDay
            }
            val cleanNotes = notes?.trim()
            if (!cleanNotes.isNullOrBlank()) {
                require(cleanNotes.length <= 300) { "Notes max 300 characters." }
                payload["notes"] = cleanNotes
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun updatePeriodLog(
        userId: String,
        logId: String,
        startDateEpochDay: Long,
        endDateEpochDay: Long?,
        flowIntensity: FlowIntensity,
        mood: CycleMood,
        symptoms: List<String>,
        notes: String?
    ): Result<Unit> {
        val docPath = "users/$userId/period_logs/$logId"
        return try {
            val uid = requireUserId(userId)
            require(logId.isNotBlank()) { "Log ID missing." }
            require(startDateEpochDay in 0L..100_000L) { "Invalid start date." }
            if (endDateEpochDay != null) {
                require(endDateEpochDay in startDateEpochDay..100_000L) {
                    "End date must be on or after start date."
                }
            }
            val cleanSymptoms = symptoms.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(8)
            val updates = mutableMapOf<String, Any>(
                "startDateEpochDay" to startDateEpochDay,
                "flowIntensity" to flowIntensity.name,
                "mood" to mood.name,
                "symptoms" to cleanSymptoms,
                "updatedAt" to FieldValue.serverTimestamp(),
                "endDateEpochDay" to (endDateEpochDay ?: FieldValue.delete())
            )
            val cleanNotes = notes?.trim()
            if (!cleanNotes.isNullOrBlank()) {
                require(cleanNotes.length <= 300) { "Notes max 300 characters." }
                updates["notes"] = cleanNotes
            } else {
                updates["notes"] = FieldValue.delete()
            }
            db.collection("users").document(uid)
                .collection("period_logs").document(logId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePeriodLog(userId: String, logId: String): Result<Unit> {
        val docPath = "users/$userId/period_logs/$logId"
        return try {
            val uid = requireUserId(userId)
            require(logId.isNotBlank()) { "Log ID missing." }
            db.collection("users").document(uid)
                .collection("period_logs").document(logId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Social Sharing ---
    fun observePublicPosts(userId: String): Flow<List<SharedPost>> {
        val path = "shared_posts"
        return observeCollection(
            uid = userId,
            path = path,
            stream = db.collection("shared_posts")
                .whereEqualTo("visibility", PostVisibility.PUBLIC.name)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SharedPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    fun observeMyPosts(userId: String): Flow<List<SharedPost>> {
        val path = "shared_posts"
        return observeCollection(
            uid = userId,
            path = path,
            stream = db.collection("shared_posts")
                .whereEqualTo("authorId", userId)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SharedPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    fun observeCheeredPostIds(userId: String): Flow<Set<String>> {
        val path = "users/$userId/cheered_posts"
        return observeCollection(
            uid = userId,
            path = path,
            stream = db.collection("users").document(userId)
                .collection("cheered_posts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CheeredPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.postId.ifBlank { it.id } }.toSet()
                }
        )
    }

    suspend fun createSharedPost(
        userId: String,
        authorName: String,
        authorPhotoUrl: String?,
        postType: SharedPostType,
        title: String,
        summaryMetric: String,
        caption: String,
        visibility: PostVisibility
    ): Result<Unit> {
        val colPath = "shared_posts"
        return try {
            val uid = requireUserId(userId)
            val cleanName = authorName.trim().ifBlank { "MoodyFit Member" }.take(60)
            val cleanTitle = title.trim()
            val cleanMetric = summaryMetric.trim()
            val cleanCaption = caption.trim()
            require(cleanTitle.length in 1..100) { "Title must be 1 to 100 characters." }
            require(cleanMetric.length in 1..80) { "Summary metric must be 1 to 80 characters." }
            require(cleanCaption.length in 1..400) { "Caption must be 1 to 400 characters." }

            val docRef = db.collection("shared_posts").document()
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to cleanName,
                "postType" to postType.name,
                "title" to cleanTitle,
                "summaryMetric" to cleanMetric,
                "caption" to cleanCaption,
                "visibility" to visibility.name,
                "cheersCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!authorPhotoUrl.isNullOrBlank()) {
                payload["authorPhotoUrl"] = authorPhotoUrl.take(500)
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCheerPost(
        userId: String,
        postId: String,
        currentlyCheered: Boolean
    ): Result<Unit> {
        val docPath = "shared_posts/$postId"
        return try {
            val uid = requireUserId(userId)
            require(postId.isNotBlank()) { "Post ID missing." }

            val cheerRef = db.collection("users").document(uid)
                .collection("cheered_posts").document(postId)
            val postRef = db.collection("shared_posts").document(postId)

            val batch = db.batch()
            if (currentlyCheered) {
                batch.delete(cheerRef)
                batch.update(
                    postRef,
                    mapOf(
                        "cheersCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    cheerRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "cheersCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedPost(userId: String, postId: String): Result<Unit> {
        val docPath = "shared_posts/$postId"
        return try {
            requireUserId(userId)
            require(postId.isNotBlank()) { "Post ID missing." }
            db.collection("shared_posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
