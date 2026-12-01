package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.McqTest
import com.example.model.ResultVisibility
import com.example.model.TestAttempt
import com.example.model.TestCategory

@Entity(tableName = "tests")
data class TestEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subjectTag: String,
    val durationMinutes: Int,
    val isAssigned: Boolean,
    val createdAt: Long,
    val questionsJson: String,
    val resultVisibility: String = ResultVisibility.HIDDEN.name,
    val testCategory: String = TestCategory.WEEKEND.name,
    val scheduledDate: String = "",
    val syllabusNotes: String = ""
) {
    fun toDomain(): McqTest {
        val parsedQuestions = runCatching {
            MoshiProvider.questionListAdapter.fromJson(questionsJson)
        }.getOrNull().orEmpty()
        val vis = runCatching { ResultVisibility.valueOf(resultVisibility) }
            .getOrDefault(ResultVisibility.HIDDEN)
        val cat = runCatching { TestCategory.valueOf(testCategory) }
            .getOrDefault(TestCategory.WEEKEND)
        return McqTest(
            id = id,
            title = title,
            subjectTag = subjectTag,
            durationMinutes = durationMinutes,
            isAssigned = isAssigned,
            createdAt = createdAt,
            questions = parsedQuestions,
            resultVisibility = vis,
            testCategory = cat,
            scheduledDate = scheduledDate,
            syllabusNotes = syllabusNotes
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
            questionsJson = MoshiProvider.questionListAdapter.toJson(test.questions),
            resultVisibility = test.resultVisibility.name,
            testCategory = test.testCategory.name,
            scheduledDate = test.scheduledDate,
            syllabusNotes = test.syllabusNotes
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
    val questionsSnapshotJson: String,
    val resultVisibility: String = ResultVisibility.HIDDEN.name,
    val studentId: String = "",
    val studentName: String = "",
    val studentSection: String = "",
    val studentState: String = "",
    val studentRollNumber: String = "",
    val studentPhotoBase64: String = ""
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
        val vis = runCatching { ResultVisibility.valueOf(resultVisibility) }
            .getOrDefault(ResultVisibility.HIDDEN)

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
            questionsSnapshot = snapshot,
            resultVisibility = vis,
            studentId = studentId,
            studentName = studentName,
            studentSection = studentSection,
            studentState = studentState,
            studentRollNumber = studentRollNumber,
            studentPhotoBase64 = studentPhotoBase64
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
            questionsSnapshotJson = MoshiProvider.questionListAdapter.toJson(attempt.questionsSnapshot),
            resultVisibility = attempt.resultVisibility.name,
            studentId = attempt.studentId,
            studentName = attempt.studentName,
            studentSection = attempt.studentSection,
            studentState = attempt.studentState,
            studentRollNumber = attempt.studentRollNumber,
            studentPhotoBase64 = attempt.studentPhotoBase64
        )
    }
}
