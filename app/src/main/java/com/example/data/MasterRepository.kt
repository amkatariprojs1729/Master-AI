package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.MasteryEngine
import com.example.model.AssessmentAttempt
import com.example.model.AssessmentType
import com.example.model.GeneratedRoadmap
import com.example.model.JourneyMode
import com.example.model.LearnerProfile
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.PrimaryFocus
import com.example.model.RoadmapTopic
import com.example.model.TeachingMode
import com.example.model.TutorMessage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MasterRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun safeId(): String = UUID.randomUUID().toString().replace("-", "").take(20)

    fun observeProfile(userId: String): Flow<LearnerProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            LearnerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    rethrowIfPureCancellationOrLog(error, OperationType.GET, path, userId)
                }
        )
    }

    fun observeJourneys(userId: String): Flow<List<LearningJourney>> = flow {
        val path = "users/$userId/journeys"
        emitAll(
            db.collection("users").document(userId).collection("journeys")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LearningJourney::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowIfPureCancellationOrLog(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeJourney(userId: String, journeyId: String): Flow<LearningJourney?> = flow {
        val path = "users/$userId/journeys/$journeyId"
        emitAll(
            db.collection("users").document(userId).collection("journeys").document(journeyId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            LearningJourney::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    rethrowIfPureCancellationOrLog(error, OperationType.GET, path, userId)
                }
        )
    }

    fun observeTopics(userId: String, journeyId: String): Flow<List<RoadmapTopic>> = flow {
        val path = "users/$userId/journeys/$journeyId/topics"
        emitAll(
            db.collection("users").document(userId)
                .collection("journeys").document(journeyId)
                .collection("topics")
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoadmapTopic::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowIfPureCancellationOrLog(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeMessages(userId: String, journeyId: String): Flow<List<TutorMessage>> = flow {
        val path = "users/$userId/journeys/$journeyId/messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("journeys").document(journeyId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TutorMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowIfPureCancellationOrLog(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeAttempts(userId: String): Flow<List<AssessmentAttempt>> = flow {
        val path = "users/$userId/attempts"
        emitAll(
            db.collection("users").document(userId).collection("attempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AssessmentAttempt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowIfPureCancellationOrLog(error, OperationType.LIST, path, userId)
                }
        )
    }

    suspend fun ensureProfileExists(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Learner" }.take(80)
                val safeEmail = email.trim().take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "primaryFocus" to PrimaryFocus.BOTH.name,
                    "dailyGoalMinutes" to 45L,
                    "preferredTeachingMode" to TeachingMode.DEEP_LEARNING.name,
                    "streakDays" to 0L,
                    "lastStudyDate" to "",
                    "totalStudyMinutes" to 0L,
                    "onboardingDone" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        primaryFocus: PrimaryFocus,
        dailyGoalMinutes: Int,
        preferredTeachingMode: TeachingMode,
        onboardingDone: Boolean = true
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val safeName = displayName.trim().ifBlank { "Learner" }.take(80)
            val safeGoal = dailyGoalMinutes.coerceIn(5, 480).toLong()
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "primaryFocus" to primaryFocus.name,
                    "dailyGoalMinutes" to safeGoal,
                    "preferredTeachingMode" to preferredTeachingMode.name,
                    "onboardingDone" to onboardingDone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStudyMinutes(userId: String, minutesDelta: Long): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val safeDelta = minutesDelta.coerceIn(1L, 300L)
            db.collection("users").document(uid).update(
                mapOf(
                    "totalStudyMinutes" to FieldValue.increment(safeDelta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordStudyStreakActivity(
        userId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Result<MasteryEngine.StreakUpdateResult> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            val outcome = db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                if (!snapshot.exists()) {
                    MasteryEngine.StreakUpdateResult(
                        newStreakDays = 0L,
                        newLastStudyDate = "",
                        didAdvanceDay = false,
                        wasReset = false
                    )
                } else {
                    val currentStreak = snapshot.getLong("streakDays") ?: 0L
                    val lastStudyDate = snapshot.getString("lastStudyDate").orEmpty()
                    val result = MasteryEngine.evaluateStreakUpdate(
                        currentStreak = currentStreak,
                        lastStudyDate = lastStudyDate,
                        nowMs = nowMs
                    )
                    if (result.newStreakDays != currentStreak ||
                        result.newLastStudyDate != lastStudyDate
                    ) {
                        transaction.update(
                            docRef,
                            mapOf(
                                "streakDays" to result.newStreakDays.coerceIn(0L, 10_000L),
                                "lastStudyDate" to result.newLastStudyDate.take(16),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    result
                }
            }.await()
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setStartingStreakDay(
        userId: String,
        streakDay: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val safeDays = streakDay.coerceIn(0L, 10_000L)
            val dateStr = if (safeDays > 0L) MasteryEngine.localDateString(nowMs) else ""
            db.collection("users").document(uid).update(
                mapOf(
                    "streakDays" to safeDays,
                    "lastStudyDate" to dateStr.take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createJourneyWithTopics(
        userId: String,
        mode: JourneyMode,
        subjectOrExam: String,
        currentLevel: String,
        examDateLabel: String,
        targetScoreLabel: String,
        dailyHours: Double,
        negativeMarkingRatio: Double,
        roadmap: GeneratedRoadmap
    ): Result<String> {
        val journeyId = "j_${safeId()}"
        val path = "users/$userId/journeys/$journeyId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(subjectOrExam.isNotBlank()) { "Subject or exam name is required." }

            val journeyRef = db.collection("users").document(uid)
                .collection("journeys").document(journeyId)

            val topicSpecs = roadmap.topics.take(40)
            val topicIds = topicSpecs.mapIndexed { idx, _ -> "t_${idx}_${safeId().take(8)}" }
            val nowMs = System.currentTimeMillis()

            val initialTopics = topicSpecs.mapIndexed { idx, spec ->
                val state = spec.initialMasteryState
                val retention = when (state) {
                    MasteryState.MASTERED -> 0.95
                    MasteryState.PROVISIONAL_MASTERY -> 0.8
                    MasteryState.LEARNING -> 0.4
                    else -> 0.0
                }
                val reviewMs = if (state == MasteryState.NOT_STARTED) 0L else nowMs + 86_400_000L
                RoadmapTopic(
                    id = topicIds[idx],
                    userId = uid,
                    journeyId = journeyId,
                    chapterIndex = spec.chapterIndex.toLong(),
                    chapterTitle = spec.chapterTitle.trim().ifBlank { "Core" }.take(120),
                    orderIndex = idx.toLong(),
                    title = spec.title.trim().ifBlank { "Topic ${idx + 1}" }.take(120),
                    summary = spec.summary.trim().take(500),
                    objectives = spec.objectives.take(10).map { it.take(160) },
                    prerequisiteTitles = spec.prerequisiteTitles.take(10).map { it.take(120) },
                    estimatedMinutes = spec.estimatedMinutes.coerceIn(5, 600).toLong(),
                    masteryState = state.name,
                    retentionScore = retention,
                    nextReviewAtMs = reviewMs
                )
            }

            val masteredCount = initialTopics.count {
                it.masteryEnum == MasteryState.MASTERED || it.masteryEnum == MasteryState.PROVISIONAL_MASTERY
            }
            val masteryPct = MasteryEngine.computeJourneyMasteryPercent(initialTopics)
            val readiness = MasteryEngine.computeJourneyReadiness(initialTopics)
            val firstActiveTopicId = initialTopics.firstOrNull {
                it.masteryEnum != MasteryState.MASTERED
            }?.id ?: topicIds.firstOrNull().orEmpty()

            val batch = db.batch()
            val journeyPayload = mapOf(
                "userId" to uid,
                "mode" to mode.name,
                "title" to roadmap.journeyTitle.trim().ifBlank { subjectOrExam }.take(120),
                "subjectOrExam" to subjectOrExam.trim().take(120),
                "currentLevel" to currentLevel.trim().ifBlank { "Beginner" }.take(60),
                "goalSummary" to roadmap.goalSummary.trim().take(300),
                "examDateLabel" to examDateLabel.trim().take(40),
                "targetScoreLabel" to targetScoreLabel.trim().take(60),
                "dailyHours" to dailyHours.coerceIn(0.25, 16.0),
                "negativeMarkingRatio" to negativeMarkingRatio.coerceIn(0.0, 1.0),
                "readinessScore" to readiness.toLong(),
                "masteryPercent" to masteryPct.toLong(),
                "totalTopics" to initialTopics.size.toLong(),
                "masteredTopics" to masteredCount.toLong(),
                "activeTopicId" to firstActiveTopicId.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(journeyRef, journeyPayload)

            initialTopics.forEach { topic ->
                val topicRef = journeyRef.collection("topics").document(topic.id)
                val topicPayload = mapOf(
                    "userId" to uid,
                    "journeyId" to journeyId,
                    "chapterIndex" to topic.chapterIndex,
                    "chapterTitle" to topic.chapterTitle,
                    "orderIndex" to topic.orderIndex,
                    "title" to topic.title,
                    "summary" to topic.summary,
                    "objectives" to topic.objectives,
                    "prerequisiteTitles" to topic.prerequisiteTitles,
                    "estimatedMinutes" to topic.estimatedMinutes,
                    "masteryState" to topic.masteryState,
                    "retentionScore" to topic.retentionScore,
                    "accuracyPercent" to 0L,
                    "attemptsCount" to 0L,
                    "hintsUsedTotal" to 0L,
                    "consecutivePasses" to 0L,
                    "lastMisconception" to "",
                    "nextReviewAtMs" to topic.nextReviewAtMs,
                    "cachedLessonJson" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(topicRef, topicPayload)
            }

            batch.commit().await()
            Result.success(journeyId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setActiveTopic(userId: String, journeyId: String, topicId: String): Result<Unit> {
        val path = "users/$userId/journeys/$journeyId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("journeys").document(journeyId)
                .update(
                    mapOf(
                        "activeTopicId" to topicId.take(128),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateJourneyReadiness(
        userId: String,
        journeyId: String,
        readinessScore: Int
    ): Result<Unit> {
        val path = "users/$userId/journeys/$journeyId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("journeys").document(journeyId)
                .update(
                    mapOf(
                        "readinessScore" to readinessScore.coerceIn(0, 100).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cacheTopicLesson(
        userId: String,
        journeyId: String,
        topicId: String,
        lessonJson: String,
        markLearningIfNotStarted: Boolean
    ): Result<Unit> {
        val path = "users/$userId/journeys/$journeyId/topics/$topicId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val updates = mutableMapOf<String, Any>(
                "cachedLessonJson" to lessonJson.take(24500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (markLearningIfNotStarted) {
                updates["masteryState"] = MasteryState.LEARNING.name
                updates["retentionScore"] = 0.35
                updates["nextReviewAtMs"] = System.currentTimeMillis() + 86_400_000L
            }
            db.collection("users").document(uid)
                .collection("journeys").document(journeyId)
                .collection("topics").document(topicId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTopicMasteryAndJourney(
        userId: String,
        journeyId: String,
        topicId: String,
        masteryState: MasteryState,
        retentionScore: Double,
        accuracyPercent: Int,
        attemptsCount: Int,
        hintsUsedTotal: Int,
        consecutivePasses: Int,
        lastMisconception: String,
        nextReviewAtMs: Long,
        allTopicsUpdated: List<RoadmapTopic>,
        latestMockAccuracy: Int? = null
    ): Result<Unit> {
        val path = "users/$userId/journeys/$journeyId/topics/$topicId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val journeyRef = db.collection("users").document(uid)
                .collection("journeys").document(journeyId)
            val topicRef = journeyRef.collection("topics").document(topicId)

            val masteredCount = allTopicsUpdated.count { it.masteryEnum == MasteryState.MASTERED }
            val masteryPct = MasteryEngine.computeJourneyMasteryPercent(allTopicsUpdated)
            val readiness = MasteryEngine.computeJourneyReadiness(allTopicsUpdated, latestMockAccuracy)

            val batch = db.batch()
            batch.update(
                topicRef,
                mapOf(
                    "masteryState" to masteryState.name,
                    "retentionScore" to retentionScore.coerceIn(0.0, 1.0),
                    "accuracyPercent" to accuracyPercent.coerceIn(0, 100).toLong(),
                    "attemptsCount" to attemptsCount.coerceIn(0, 1000).toLong(),
                    "hintsUsedTotal" to hintsUsedTotal.coerceIn(0, 1000).toLong(),
                    "consecutivePasses" to consecutivePasses.coerceIn(0, 100).toLong(),
                    "lastMisconception" to lastMisconception.trim().take(400),
                    "nextReviewAtMs" to nextReviewAtMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                journeyRef,
                mapOf(
                    "masteryPercent" to masteryPct.toLong(),
                    "readinessScore" to readiness.toLong(),
                    "masteredTopics" to masteredCount.toLong(),
                    "totalTopics" to allTopicsUpdated.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTopicCompletionStatus(
        userId: String,
        journeyId: String,
        topic: RoadmapTopic,
        newMasteryState: MasteryState,
        allTopicsUpdated: List<RoadmapTopic>
    ): Result<Unit> {
        val path = "users/$userId/journeys/$journeyId/topics/${topic.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val journeyRef = db.collection("users").document(uid)
                .collection("journeys").document(journeyId)
            val topicRef = journeyRef.collection("topics").document(topic.id)

            val nowMs = System.currentTimeMillis()
            val dayMs = 86_400_000L
            val hourMs = 3_600_000L

            val nextRetention = when (newMasteryState) {
                MasteryState.MASTERED -> maxOf(topic.retentionScore, 0.92)
                MasteryState.PROVISIONAL_MASTERY -> maxOf(topic.retentionScore, 0.80)
                MasteryState.PRACTISING -> topic.retentionScore.coerceIn(0.55, 0.75)
                MasteryState.LEARNING -> topic.retentionScore.coerceIn(0.35, 0.55)
                MasteryState.NEEDS_REVISION -> topic.retentionScore.coerceIn(0.20, 0.35)
                MasteryState.NOT_STARTED -> 0.0
            }.coerceIn(0.0, 1.0)

            val nextReviewAtMs = when (newMasteryState) {
                MasteryState.NOT_STARTED -> 0L
                MasteryState.NEEDS_REVISION -> nowMs + 12 * hourMs
                MasteryState.LEARNING, MasteryState.PRACTISING -> nowMs + 1 * dayMs
                MasteryState.PROVISIONAL_MASTERY -> nowMs + 3 * dayMs
                MasteryState.MASTERED -> nowMs + 14 * dayMs
            }

            val updatedTopic = topic.copy(
                masteryState = newMasteryState.name,
                retentionScore = nextRetention,
                nextReviewAtMs = nextReviewAtMs
            )
            val reconciledTopics = allTopicsUpdated.map {
                if (it.id == topic.id) updatedTopic else it
            }

            val masteredCount = reconciledTopics.count { it.masteryEnum == MasteryState.MASTERED }
            val masteryPct = MasteryEngine.computeJourneyMasteryPercent(reconciledTopics)
            val readiness = MasteryEngine.computeJourneyReadiness(reconciledTopics)
            val nextActiveId = reconciledTopics.firstOrNull {
                it.masteryEnum != MasteryState.MASTERED
            }?.id ?: reconciledTopics.firstOrNull()?.id.orEmpty()

            val batch = db.batch()
            batch.update(
                topicRef,
                mapOf(
                    "masteryState" to newMasteryState.name,
                    "retentionScore" to nextRetention,
                    "nextReviewAtMs" to nextReviewAtMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                journeyRef,
                mapOf(
                    "masteryPercent" to masteryPct.toLong(),
                    "readinessScore" to readiness.toLong(),
                    "masteredTopics" to masteredCount.toLong(),
                    "totalTopics" to reconciledTopics.size.toLong(),
                    "activeTopicId" to nextActiveId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rescheduleTopicReview(
        userId: String,
        journeyId: String,
        topicId: String,
        nextReviewAtMs: Long
    ): Result<Unit> {
        val path = "users/$userId/journeys/$journeyId/topics/$topicId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("users").document(uid)
                .collection("journeys").document(journeyId)
                .collection("topics").document(topicId)
                .update(
                    mapOf(
                        "nextReviewAtMs" to nextReviewAtMs.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendTutorMessage(
        userId: String,
        journeyId: String,
        topicId: String,
        topicTitle: String,
        role: String,
        teachingMode: TeachingMode,
        content: String
    ): Result<Unit> {
        val messageId = "m_${System.currentTimeMillis()}_${safeId().take(6)}"
        val path = "users/$userId/journeys/$journeyId/messages/$messageId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanContent = content.trim().take(14500)
            require(cleanContent.isNotEmpty()) { "Message content cannot be blank." }
            val safeRole = if (role == "MODEL") "MODEL" else "USER"
            db.collection("users").document(uid)
                .collection("journeys").document(journeyId)
                .collection("messages").document(messageId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "journeyId" to journeyId,
                        "topicId" to topicId.take(128),
                        "topicTitle" to topicTitle.take(120),
                        "role" to safeRole,
                        "teachingMode" to teachingMode.name,
                        "content" to cleanContent,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordAttempt(
        userId: String,
        journeyId: String,
        journeyTitle: String,
        topicId: String,
        topicTitle: String,
        assessmentType: AssessmentType,
        score: Double,
        maxScore: Double,
        accuracyPercent: Int,
        hintsUsed: Int,
        timeSpentSeconds: Int,
        misconceptions: List<String>,
        feedbackSummary: String,
        aiGeneratedLabel: String = "AI-generated practice"
    ): Result<Unit> {
        val attemptId = "a_${System.currentTimeMillis()}_${safeId().take(6)}"
        val path = "users/$userId/attempts/$attemptId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeMax = maxScore.coerceIn(1.0, 1000.0)
            val safeScore = score.coerceIn(0.0, safeMax)
            val safeLabel = aiGeneratedLabel.trim().ifBlank { "AI-generated practice" }.take(80)
            db.collection("users").document(uid)
                .collection("attempts").document(attemptId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "journeyId" to journeyId,
                        "journeyTitle" to journeyTitle.trim().ifBlank { "Learning Journey" }.take(120),
                        "topicId" to topicId.take(128),
                        "topicTitle" to topicTitle.trim().ifBlank { "Assessment" }.take(120),
                        "assessmentType" to assessmentType.name,
                        "score" to safeScore,
                        "maxScore" to safeMax,
                        "accuracyPercent" to accuracyPercent.coerceIn(0, 100).toLong(),
                        "hintsUsed" to hintsUsed.coerceIn(0, 100).toLong(),
                        "timeSpentSeconds" to timeSpentSeconds.coerceIn(0, 36000).toLong(),
                        "misconceptions" to misconceptions.take(10).map { it.take(240) },
                        "feedbackSummary" to feedbackSummary.trim().take(1950),
                        "aiGeneratedLabel" to safeLabel,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteJourney(userId: String, journeyId: String): Result<Unit> {
        val path = "users/$userId/journeys/$journeyId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val journeyRef = db.collection("users").document(uid)
                .collection("journeys").document(journeyId)
            val topics = journeyRef.collection("topics").get().await()
            val messages = journeyRef.collection("messages").get().await()
            val batch = db.batch()
            topics.documents.forEach { batch.delete(it.reference) }
            messages.documents.forEach { batch.delete(it.reference) }
            batch.delete(journeyRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun rethrowIfPureCancellationOrLog(
        error: Throwable,
        opType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, opType, path)
        }
        throw error
    }
}
