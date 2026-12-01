package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.McqTest
import com.example.model.TestAttempt

@Entity(tableName = "tests")
data class TestEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subjectTag: String,
    val durationMinutes: Int,
    val isAssigned: Boolean,
    val createdAt: Long,
    val questionsJson: String
) {
    fun toDomain(): McqTest {
        val parsedQuestions = runCatching {
            MoshiProvider.questionListAdapter.fromJson(questionsJson)
        }.getOrNull().orEmpty()
        return McqTest(
            id = id,
            title = title,
            subjectTag = subjectTag,
            durationMinutes = durationMinutes,
            isAssigned = isAssigned,
            createdAt = createdAt,
            questions = parsedQuestions
        )
    }

    companion object {
        fun fromDomain(test: McqTest): TestEntity = TestEntity(
            id = test.id,
            title = test.title,
            subjectTag = test.subjectTag,
            durationMinutes = test.durationMinutes,
            isAssigned = test.isAssigned,
            createdAt = test.createdAt,
            questionsJson = MoshiProvider.questionListAdapter.toJson(test.questions)
        )
    }
}

@Entity(tableName = "attempts")
data class AttemptEntity(
    @PrimaryKey val id: String,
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
    val answersJson: String,
    val markedJson: String,
    val questionsSnapshotJson: String
) {
    fun toDomain(): TestAttempt {
        val answers = runCatching {
            MoshiProvider.answersMapAdapter.fromJson(answersJson)
        }.getOrNull().orEmpty()
        val marked = runCatching {
            MoshiProvider.stringListAdapter.fromJson(markedJson)
        }.getOrNull().orEmpty()
        val snapshot = runCatching {
            MoshiProvider.questionListAdapter.fromJson(questionsSnapshotJson)
        }.getOrNull().orEmpty()

        return TestAttempt(
            id = id,
            testId = testId,
            testTitle = testTitle,
            subjectTag = subjectTag,
            submittedAt = submittedAt,
            timeSpentSeconds = timeSpentSeconds,
            totalQuestions = totalQuestions,
            correctCount = correctCount,
            incorrectCount = incorrectCount,
            unattemptedCount = unattemptedCount,
            score = score,
            maxScore = maxScore,
            answers = answers,
            markedForReview = marked,
            questionsSnapshot = snapshot
        )
    }

    companion object {
        fun fromDomain(attempt: TestAttempt): AttemptEntity = AttemptEntity(
            id = attempt.id,
            testId = attempt.testId,
            testTitle = attempt.testTitle,
            subjectTag = attempt.subjectTag,
            submittedAt = attempt.submittedAt,
            timeSpentSeconds = attempt.timeSpentSeconds,
            totalQuestions = attempt.totalQuestions,
            correctCount = attempt.correctCount,
            incorrectCount = attempt.incorrectCount,
            unattemptedCount = attempt.unattemptedCount,
            score = attempt.score,
            maxScore = attempt.maxScore,
            answersJson = MoshiProvider.answersMapAdapter.toJson(attempt.answers),
            markedJson = MoshiProvider.stringListAdapter.toJson(attempt.markedForReview),
            questionsSnapshotJson = MoshiProvider.questionListAdapter.toJson(attempt.questionsSnapshot)
        )
    }
}
