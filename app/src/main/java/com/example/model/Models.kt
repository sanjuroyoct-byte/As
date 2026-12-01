package com.example.model

import com.squareup.moshi.JsonClass

enum class UserRole {
    ADMIN,
    STUDENT
}

enum class ResultVisibility(val label: String) {
    HIDDEN("Hold (Admin Releases)"),
    MARKS_ONLY("Marks Only"),
    FULL_KEY("Marks + Answer Key")
}

enum class TestCategory(val label: String) {
    DAILY("Daily Test"),
    WEEKEND("Weekend Test"),
    MONTHLY("Monthly Checkpoint"),
    GRAND("Grand / Final")
}

@JsonClass(generateAdapter = true)
data class StudentProfile(
    val studentId: String = "",
    val name: String = "",
    val section: String = "",
    val state: String = "",
    val rollNumber: String = "",
    val photoBase64: String = ""
) {
    val isComplete: Boolean
        get() = name.isNotBlank() && section.isNotBlank() && state.isNotBlank()
}

@JsonClass(generateAdapter = true)
data class StudyDay(
    val dateIso: String,
    val dateLabel: String,
    val dayOfWeek: String,
    val subject: String,
    val mainTopic: String,
    val isTestDay: Boolean = false,
    val testKind: String = "DAILY_STUDY",
    val plannedMcqs: Int = 0,
    val subtopics: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class StudyWeek(
    val weekNumber: Int,
    val label: String,
    val startDate: String,
    val endDate: String,
    val days: List<StudyDay> = emptyList()
)

@JsonClass(generateAdapter = true)
data class StudySchedule(
    val title: String = "",
    val dateRange: String = "",
    val weeks: List<StudyWeek> = emptyList()
)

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
    val questions: List<McqQuestion>,
    val resultVisibility: ResultVisibility = ResultVisibility.HIDDEN,
    val testCategory: TestCategory = TestCategory.WEEKEND,
    val scheduledDate: String = "",
    val syllabusNotes: String = ""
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
    val questionsSnapshot: List<McqQuestion>,
    val resultVisibility: ResultVisibility = ResultVisibility.HIDDEN,
    val studentId: String = "",
    val studentName: String = "",
    val studentSection: String = "",
    val studentState: String = "",
    val studentRollNumber: String = "",
    val studentPhotoBase64: String = ""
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
