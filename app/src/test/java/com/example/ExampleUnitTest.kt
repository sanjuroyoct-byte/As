package com.example

import com.example.data.BulkMcqParser
import com.example.data.PreloadedData
import com.example.data.sync.FirebaseRtdbSyncClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun preloadedWeek4Test_hasExactly50ValidMcqs() {
        val test = PreloadedData.week4Test
        assertEquals("NEET-PG Cumulative Weekend Test – Week 4", test.title)
        assertEquals(60, test.durationMinutes)
        assertTrue(test.isAssigned)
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
}
