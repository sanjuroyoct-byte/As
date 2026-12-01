package com.example.model

import com.squareup.moshi.JsonClass

enum class UserRole {
    ADMIN,
    STUDENT
}

@JsonClass(generateAdapter = true)
data class McqQuestion(
    val id: String,
    val stem: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String = "",
    val subject: String = ""
)

@JsonClass(generateAdapter = true)
data class McqTest(
    val id: String,
    val title: String,
    val subjectTag: String,
    val durationMinutes: Int,
    val isAssigned: Boolean,
    val createdAt: Long,
    val questions: List<McqQuestion>
)

@JsonClass(generateAdapter = true)
data class TestAttempt(
    val id: String,
    val testId: String,
    val testTitle: String,
    val subjectTag: String,
    val submittedAt: Long,
    val timeSpentSeconds: Int,
    val totalQuestions: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val unattemptedCount: Int,
    val score: Int,
    val maxScore: Int,
    val answers: Map<String, Int>,
    val markedForReview: List<String>,
    val questionsSnapshot: List<McqQuestion>
) {
    val attemptedCount: Int get() = correctCount + incorrectCount
    val accuracyPercent: Int
        get() = if (attemptedCount == 0) 0 else ((correctCount * 100f) / attemptedCount).toInt()
    val scorePercent: Int
        get() = if (maxScore <= 0) 0 else (((score.coerceAtLeast(0)) * 100f) / maxScore).toInt()
}

@JsonClass(generateAdapter = true)
data class SyncPayload(
    val tests: List<McqTest> = emptyList(),
    val attempts: List<TestAttempt> = emptyList(),
    val deletedTestIds: List<String> = emptyList(),
    val adminPin: String? = null,
    val updatedAt: Long = 0L
)

data class ParsedBulkResult(
    val questions: List<McqQuestion>,
    val warnings: List<String>
)

data class SyncConfig(
    val url: String = "",
    val autoSync: Boolean = true,
    val lastSyncedAt: Long = 0L
)
