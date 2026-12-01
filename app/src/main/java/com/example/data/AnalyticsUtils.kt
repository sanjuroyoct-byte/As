package com.example.data

import com.example.model.ResultVisibility
import com.example.model.TestAttempt

data class TestRankSummary(
    val cohortRank: Int,
    val cohortTotal: Int,
    val stateRank: Int?,
    val stateTotal: Int,
    val stateName: String,
    val sectionRank: Int?,
    val sectionTotal: Int,
    val sectionName: String,
    val bandLabel: String,
    val bandDescription: String
)

data class ProgressPoint(
    val attemptId: String,
    val label: String,
    val testTitle: String,
    val scorePercent: Int,
    val accuracyPercent: Int,
    val score: Int,
    val maxScore: Int,
    val submittedAt: Long
)

data class SubjectMastery(
    val subject: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val unattemptedCount: Int,
    val accuracyPercent: Int
)

data class StudentProgressSummary(
    val totalSubmittedCount: Int,
    val releasedCount: Int,
    val averageScorePercent: Int,
    val averageAccuracyPercent: Int,
    val latestDeltaPercent: Int?,
    val points: List<ProgressPoint>,
    val subjectStats: List<SubjectMastery>,
    val releasedWrongCount: Int,
    val latestWrongAttemptId: String?
)

object AnalyticsUtils {

    fun computeRankSummary(
        attempt: TestAttempt,
        allAttempts: List<TestAttempt>
    ): TestRankSummary {
        val sameTest = allAttempts.filter { it.testId == attempt.testId }
        val currentKey = attempt.studentId.trim().ifBlank { attempt.id }

        // Deduplicate OTHER participants using their best attempt on this paper
        val otherBests = sameTest
            .filter { (it.studentId.trim().ifBlank { it.id }) != currentKey }
            .groupBy { it.studentId.trim().ifBlank { it.id } }
            .mapNotNull { (_, list) ->
                list.maxWithOrNull(
                    compareBy<TestAttempt> { it.score }
                        .thenBy { -it.timeSpentSeconds }
                        .thenBy { -it.submittedAt }
                )
            }

        val leaderboard = otherBests + attempt
        val cohortRank = 1 + leaderboard.count { other ->
            other.id != attempt.id && isStrictlyAhead(other, attempt)
        }

        val stateName = attempt.studentState.trim()
        val statePeers = if (stateName.isNotBlank()) {
            leaderboard.filter { it.studentState.trim().equals(stateName, ignoreCase = true) }
        } else {
            emptyList()
        }
        val stateRank = if (stateName.isNotBlank() && statePeers.isNotEmpty()) {
            1 + statePeers.count { other ->
                other.id != attempt.id && isStrictlyAhead(other, attempt)
            }
        } else {
            null
        }

        val sectionName = attempt.studentSection.trim()
        val sectionPeers = if (sectionName.isNotBlank()) {
            leaderboard.filter { it.studentSection.trim().equals(sectionName, ignoreCase = true) }
        } else {
            emptyList()
        }
        val sectionRank = if (sectionName.isNotBlank() && sectionPeers.isNotEmpty()) {
            1 + sectionPeers.count { other ->
                other.id != attempt.id && isStrictlyAhead(other, attempt)
            }
        } else {
            null
        }

        val (bandLabel, bandDesc) = scoreBand(attempt.scorePercent)

        return TestRankSummary(
            cohortRank = cohortRank,
            cohortTotal = leaderboard.size.coerceAtLeast(1),
            stateRank = stateRank,
            stateTotal = statePeers.size,
            stateName = stateName,
            sectionRank = sectionRank,
            sectionTotal = sectionPeers.size,
            sectionName = sectionName,
            bandLabel = bandLabel,
            bandDescription = bandDesc
        )
    }

    private fun isStrictlyAhead(candidate: TestAttempt, target: TestAttempt): Boolean {
        return candidate.score > target.score ||
            (candidate.score == target.score && candidate.timeSpentSeconds < target.timeSpentSeconds)
    }

    fun scoreBand(scorePercent: Int): Pair<String, String> = when {
        scorePercent >= 85 -> "Top 1% Target Band" to "Clinical mastery benchmark (85%+ score)"
        scorePercent >= 75 -> "Top 5% Target Band" to "Strong MD/MS selection pace (75–84%)"
        scorePercent >= 65 -> "Top 15% Target Band" to "Solid competitive rank zone (65–74%)"
        scorePercent >= 50 -> "Qualifying Pace Band" to "Above cut-off pace — refine negative marking (50–64%)"
        else -> "Foundation Building Band" to "Focus on high-yield errors & daily recall (<50%)"
    }

    fun computeStudentProgress(
        allAttempts: List<TestAttempt>,
        currentStudentId: String
    ): StudentProgressSummary {
        val personal = if (currentStudentId.isNotBlank()) {
            allAttempts.filter { it.studentId.isBlank() || it.studentId == currentStudentId }
        } else {
            allAttempts
        }

        val releasedAsc = personal
            .filter { it.resultVisibility != ResultVisibility.HIDDEN }
            .sortedBy { it.submittedAt }

        val points = releasedAsc.mapIndexed { idx, a ->
            ProgressPoint(
                attemptId = a.id,
                label = "T${idx + 1}",
                testTitle = a.testTitle,
                scorePercent = a.scorePercent,
                accuracyPercent = a.accuracyPercent,
                score = a.score,
                maxScore = a.maxScore,
                submittedAt = a.submittedAt
            )
        }

        val avgScore = if (points.isEmpty()) 0 else points.map { it.scorePercent }.average().toInt()
        val avgAcc = if (points.isEmpty()) 0 else points.map { it.accuracyPercent }.average().toInt()
        val delta = if (points.size >= 2) {
            points.last().scorePercent - points[points.size - 2].scorePercent
        } else {
            null
        }

        data class Tally(var total: Int = 0, var correct: Int = 0, var wrong: Int = 0, var skip: Int = 0)
        val subjectMap = linkedMapOf<String, Tally>()

        releasedAsc.forEach { attempt ->
            attempt.questionsSnapshot.forEach { q ->
                val subj = q.subject.trim().ifBlank {
                    if (attempt.subjectTag.contains("•")) "Mixed" else attempt.subjectTag.trim().ifBlank { "General" }
                }
                val tally = subjectMap.getOrPut(subj) { Tally() }
                tally.total++
                val chosen = attempt.answers[q.id]
                when {
                    chosen == null -> tally.skip++
                    chosen == q.correctIndex -> tally.correct++
                    else -> tally.wrong++
                }
            }
        }

        val subjectStats = subjectMap.entries.map { (subj, t) ->
            val attempted = t.correct + t.wrong
            SubjectMastery(
                subject = subj,
                totalQuestions = t.total,
                correctCount = t.correct,
                incorrectCount = t.wrong,
                unattemptedCount = t.skip,
                accuracyPercent = if (attempted == 0) 0 else (t.correct * 100) / attempted
            )
        }.sortedByDescending { it.totalQuestions }

        val fullKeyAttempts = releasedAsc.filter { it.resultVisibility == ResultVisibility.FULL_KEY }
        val wrongTotal = fullKeyAttempts.sumOf { it.incorrectCount }
        val latestWrongAttempt = fullKeyAttempts.lastOrNull { it.incorrectCount > 0 }?.id

        return StudentProgressSummary(
            totalSubmittedCount = personal.size,
            releasedCount = releasedAsc.size,
            averageScorePercent = avgScore,
            averageAccuracyPercent = avgAcc,
            latestDeltaPercent = delta,
            points = points,
            subjectStats = subjectStats,
            releasedWrongCount = wrongTotal,
            latestWrongAttemptId = latestWrongAttempt
        )
    }
}
