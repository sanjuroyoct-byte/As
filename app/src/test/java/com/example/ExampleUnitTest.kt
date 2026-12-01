package com.example

import com.example.data.AnalyticsUtils
import com.example.data.BulkMcqParser
import com.example.data.PreloadedData
import com.example.data.StudyScheduleRepository
import com.example.data.sync.FirebaseRtdbSyncClient
import com.example.model.McqQuestion
import com.example.model.ResultVisibility
import com.example.model.TestAttempt
import com.example.model.TestCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExampleUnitTest {

    @Test
    fun preloadedWeek4Test_hasExactly50ValidMcqs() {
        val test = PreloadedData.week4Test
        assertEquals("NEET-PG Cumulative Weekend Test – Week 4", test.title)
        assertEquals(60, test.durationMinutes)
        assertTrue(test.isAssigned)
        assertEquals(TestCategory.WEEKEND, test.testCategory)
        assertEquals("2026-11-22", test.scheduledDate)
        assertEquals(50, test.questions.size)

        val subjects = test.questions.map { it.subject }.toSet()
        assertEquals(setOf("ENT", "Ophthalmology", "PSM", "Forensic Medicine"), subjects)

        test.questions.forEachIndexed { idx, q ->
            assertTrue("Q${idx + 1} stem should not be blank", q.stem.isNotBlank())
            assertEquals("Q${idx + 1} must have 4 options", 4, q.options.size)
            assertTrue("Q${idx + 1} correctIndex must be 0..3", q.correctIndex in 0..3)
            assertTrue("Q${idx + 1} explanation should not be blank", q.explanation.isNotBlank())
        }
    }

    @Test
    fun bulkParser_parsesSampleAndOptionalFields() {
        val sampleResult = BulkMcqParser.parse(BulkMcqParser.SAMPLE_BULK_TEXT, "Pathology")
        assertEquals(2, sampleResult.questions.size)
        assertEquals(1, sampleResult.questions[0].correctIndex)
        assertEquals(2, sampleResult.questions[1].correctIndex)
        assertTrue(sampleResult.questions[0].explanation.contains("Carhart"))

        val withoutAnsOrExp = """
            Q1. Which cranial nerve exits via the stylomastoid foramen?
            (A) CN V
            (B) CN VII
            (C) CN IX
            (D) CN XII
        """.trimIndent()
        val res = BulkMcqParser.parse(withoutAnsOrExp, "Anatomy")
        assertEquals(1, res.questions.size)
        assertEquals(0, res.questions[0].correctIndex)
        assertEquals(1, res.warnings.size)
    }

    @Test
    fun bulkParser_handlesPdfInlineOptionsAndEndAnswerKey() {
        val pdfText = """
            Page 1 of 4
            1. Which vitamin deficiency causes Wernicke encephalopathy?
            A) Vitamin B1 (Thiamine)   B) Vitamin B6 (Pyridoxine)
            C) Vitamin B12             D) Vitamin C

            2. Which artery is most commonly injured in an extradural hematoma?
            (A) Anterior cerebral artery  (B) Middle cerebral artery
            (C) Middle meningeal artery   (D) Bridging veins

            Page 2
            Answer Key:
            1-A   2. C
        """.trimIndent()

        val parsed = BulkMcqParser.parse(pdfText, "Mixed")
        assertEquals(2, parsed.questions.size)
        assertEquals(0, parsed.questions[0].correctIndex)
        assertEquals(2, parsed.questions[1].correctIndex)
        assertTrue(parsed.warnings.isEmpty())
    }

    @Test
    fun preloadedWeek4Test_defaultsToHiddenVisibilityUntilAdminReleases() {
        assertEquals(
            ResultVisibility.HIDDEN,
            PreloadedData.week4Test.resultVisibility
        )
    }

    @Test
    fun firebaseRtdbUrl_normalizesCorrectly() {
        val client = FirebaseRtdbSyncClient()
        assertEquals(
            "https://medprep-demo-default-rtdb.firebaseio.com/medprep_neetpg.json",
            client.buildEndpointUrl("https://medprep-demo-default-rtdb.firebaseio.com/")
        )
        assertEquals(
            "https://medprep-demo-default-rtdb.asia-southeast1.firebasedatabase.app/medprep_neetpg.json",
            client.buildEndpointUrl("medprep-demo-default-rtdb.asia-southeast1.firebasedatabase.app")
        )
    }

    @Test
    fun studyScheduleJson_parses26WeeksAnd181Days() {
        val file = listOf(
            File("src/main/assets/study_schedule.json"),
            File("app/src/main/assets/study_schedule.json")
        ).firstOrNull { it.exists() }
        assertNotNull("study_schedule.json asset must exist", file)

        val schedule = StudyScheduleRepository.parseJson(file!!.readText())
        assertEquals(26, schedule.weeks.size)

        val allDays = schedule.weeks.flatMap { it.days }
        assertEquals(181, allDays.size)
        assertEquals("2026-11-01", allDays.first().dateIso)
        assertEquals("2027-04-30", allDays.last().dateIso)
        assertTrue(allDays.count { it.isTestDay } >= 26)

        assertEquals(7L, StudyScheduleRepository.daysBetweenIso("2026-11-01", "2026-11-08"))
        val nextTest = StudyScheduleRepository.findNextTestDay(schedule, "2026-11-16")
        assertNotNull(nextTest)
        assertEquals("2026-11-22", nextTest!!.dateIso)
    }

    @Test
    fun analyticsUtils_computesCohortStateRanksAndProgress() {
        val q1 = McqQuestion("q1", "Stem 1", listOf("A", "B", "C", "D"), 0, "Exp 1", "ENT")
        val q2 = McqQuestion("q2", "Stem 2", listOf("A", "B", "C", "D"), 1, "Exp 2", "PSM")

        val myAttempt1 = TestAttempt(
            id = "a1",
            testId = "t1",
            testTitle = "Test 1",
            subjectTag = "ENT",
            submittedAt = 1000L,
            timeSpentSeconds = 600,
            totalQuestions = 2,
            correctCount = 1,
            incorrectCount = 1,
            unattemptedCount = 0,
            score = 3,
            maxScore = 8,
            answers = mapOf("q1" to 0, "q2" to 0),
            markedForReview = emptyList(),
            questionsSnapshot = listOf(q1, q2),
            resultVisibility = ResultVisibility.FULL_KEY,
            studentId = "stu_me",
            studentName = "Dr. Me",
            studentSection = "Batch A",
            studentState = "Maharashtra"
        )
        val myAttempt2 = myAttempt1.copy(
            id = "a2",
            testId = "t2",
            testTitle = "Test 2",
            submittedAt = 2000L,
            correctCount = 2,
            incorrectCount = 0,
            score = 8,
            answers = mapOf("q1" to 0, "q2" to 1)
        )
        val peerAheadSameState = myAttempt1.copy(
            id = "p1",
            studentId = "stu_peer1",
            studentName = "Peer 1",
            studentState = "Maharashtra",
            studentSection = "Batch B",
            score = 8,
            timeSpentSeconds = 500
        )
        // Multiple attempts by same peer should deduplicate by best score
        val peerLowerDuplicate = peerAheadSameState.copy(
            id = "p1_dup",
            score = 4
        )
        val peerAheadOtherState = myAttempt1.copy(
            id = "p2",
            studentId = "stu_peer2",
            studentName = "Peer 2",
            studentState = "Karnataka",
            studentSection = "Batch A",
            score = 3,
            timeSpentSeconds = 400 // same score, faster time -> ahead
        )

        val all = listOf(myAttempt1, myAttempt2, peerAheadSameState, peerLowerDuplicate, peerAheadOtherState)
        val rank = AnalyticsUtils.computeRankSummary(myAttempt1, all)
        assertEquals(3, rank.cohortRank)
        assertEquals(3, rank.cohortTotal)
        assertEquals(2, rank.stateRank)
        assertEquals(2, rank.stateTotal)
        assertEquals(2, rank.sectionRank)
        assertEquals(2, rank.sectionTotal)

        val progress = AnalyticsUtils.computeStudentProgress(all, "stu_me")
        assertEquals(2, progress.releasedCount)
        assertEquals(1, progress.releasedWrongCount)
        assertEquals("a1", progress.latestWrongAttemptId)
        assertEquals(100 - ((3 * 100f) / 8).toInt(), progress.latestDeltaPercent)
        assertEquals(2, progress.subjectStats.size)
    }
}
