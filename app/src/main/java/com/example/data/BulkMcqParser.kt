package com.example.data

import com.example.model.McqQuestion
import com.example.model.ParsedBulkResult
import java.util.UUID

object BulkMcqParser {

    private val questionStartRegex = Regex(
        pattern = """^(?:Q(?:uestion)?\s*\.?\s*)?(\d{1,3})\s*[.):\-]\s+(.+)$""",
        option = RegexOption.IGNORE_CASE
    )
    private val optionRegex = Regex(
        pattern = """^\(?([A-Da-d])\s*[.):\-]\s+(.+)$"""
    )
    private val answerRegex = Regex(
        pattern = """^(?:Ans(?:wer)?|Correct(?:\s*Option|\s*Ans(?:wer)?)?|Key)\s*[:=\-]\s*\(?([A-Da-d1-4])\)?.*$""",
        option = RegexOption.IGNORE_CASE
    )
    private val explanationRegex = Regex(
        pattern = """^(?:Exp(?:lanation)?|Solution|Rationale|Note)\s*[:=\-]\s*(.*)$""",
        option = RegexOption.IGNORE_CASE
    )

    val SAMPLE_BULK_TEXT = """
        1. A 28-year-old female presents with progressive bilateral conductive hearing loss worsening during pregnancy. Otoscopy reveals a reddish blush over the promontory. What is the characteristic audiometric finding?
        A) Dip at 4000 Hz (Boiler's notch)
        B) Dip in bone conduction at 2000 Hz (Carhart's notch)
        C) Low-frequency sensorineural loss
        D) High-frequency sloping curve
        Ans: B
        Exp: Otosclerosis presents with Schwartze sign (flamingo-pink promontory) and a 2000 Hz bone-conduction dip called Carhart's notch.

        2. Which stain is classically used to confirm amyloid deposits in tissue biopsy under polarized light microscopy?
        A) Periodic acid-Schiff (PAS)
        B) Masson trichrome
        C) Congo red
        D) Prussian blue
        Ans: C
        Exp: Congo red staining produces apple-green birefringence under polarized light, diagnostic for amyloidosis.
    """.trimIndent()

    private class DraftQuestion(
        var stemLines: MutableList<String> = mutableListOf(),
        val options: MutableMap<Char, String> = mutableMapOf(),
        var correctIndex: Int? = null,
        val explanationLines: MutableList<String> = mutableListOf(),
        var inExplanation: Boolean = false
    )

    fun parse(rawInput: String, defaultSubject: String = ""): ParsedBulkResult {
        val lines = rawInput.replace("\r\n", "\n").split("\n")
        val drafts = mutableListOf<DraftQuestion>()
        var current: DraftQuestion? = null

        fun commitCurrent() {
            current?.let { draft ->
                if (draft.stemLines.isNotEmpty() || draft.options.isNotEmpty()) {
                    drafts.add(draft)
                }
            }
            current = null
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                // Blank line ends explanation block if all 4 options were already parsed
                val active = current
                if (active != null && active.options.size == 4 && active.inExplanation && active.explanationLines.isNotEmpty()) {
                    commitCurrent()
                }
                continue
            }

            val qMatch = questionStartRegex.matchEntire(line)
            if (qMatch != null) {
                val active = current
                // Start a new question if there's no active one, or active already has options/answer
                if (active == null || active.options.isNotEmpty() || active.correctIndex != null || active.inExplanation) {
                    commitCurrent()
                    current = DraftQuestion(stemLines = mutableListOf(qMatch.groupValues[2].trim()))
                    continue
                }
            }

            val optMatch = optionRegex.matchEntire(line)
            if (optMatch != null) {
                val active = current ?: DraftQuestion().also { current = it }
                val letter = optMatch.groupValues[1].first().uppercaseChar()
                val text = optMatch.groupValues[2].trim()
                // If we already saw option A..D and a new 'A)' arrives, start a new question
                if (letter == 'A' && active.options.containsKey('A') && active.options.size >= 2) {
                    commitCurrent()
                    val next = DraftQuestion()
                    next.options[letter] = text
                    current = next
                } else {
                    active.inExplanation = false
                    active.options[letter] = text
                }
                continue
            }

            val ansMatch = answerRegex.matchEntire(line)
            if (ansMatch != null) {
                val active = current ?: DraftQuestion().also { current = it }
                active.inExplanation = false
                val token = ansMatch.groupValues[1].first().uppercaseChar()
                active.correctIndex = when (token) {
                    'A', '1' -> 0
                    'B', '2' -> 1
                    'C', '3' -> 2
                    'D', '4' -> 3
                    else -> null
                }
                continue
            }

            val expMatch = explanationRegex.matchEntire(line)
            if (expMatch != null) {
                val active = current ?: DraftQuestion().also { current = it }
                active.inExplanation = true
                val firstPart = expMatch.groupValues[1].trim()
                if (firstPart.isNotEmpty()) {
                    active.explanationLines.add(firstPart)
                }
                continue
            }

            val active = current
            if (active == null) {
                current = DraftQuestion(stemLines = mutableListOf(line))
            } else if (active.inExplanation) {
                active.explanationLines.add(line)
            } else if (active.options.isEmpty()) {
                active.stemLines.add(line)
            } else if (active.options.size == 4 && active.correctIndex != null) {
                // Likely next unnumbered question stem after Ans:
                commitCurrent()
                current = DraftQuestion(stemLines = mutableListOf(line))
            } else {
                // Continuation of the last parsed option
                val lastKey = active.options.keys.lastOrNull()
                if (lastKey != null) {
                    active.options[lastKey] = "${active.options[lastKey]} $line"
                } else {
                    active.stemLines.add(line)
                }
            }
        }
        commitCurrent()

        val questions = mutableListOf<McqQuestion>()
        val warnings = mutableListOf<String>()

        drafts.forEachIndexed { idx, draft ->
            val qNum = idx + 1
            val stem = draft.stemLines.joinToString(" ").trim()
            val optA = draft.options['A']?.trim().orEmpty()
            val optB = draft.options['B']?.trim().orEmpty()
            val optC = draft.options['C']?.trim().orEmpty()
            val optD = draft.options['D']?.trim().orEmpty()

            if (stem.isEmpty()) {
                warnings.add("Item $qNum skipped: missing question stem.")
                return@forEachIndexed
            }
            if (optA.isEmpty() || optB.isEmpty() || optC.isEmpty() || optD.isEmpty()) {
                warnings.add("Q$qNum skipped: requires all 4 options A–D.")
                return@forEachIndexed
            }

            val resolvedCorrect = draft.correctIndex ?: 0
            if (draft.correctIndex == null) {
                warnings.add("Q$qNum: 'Ans:' not specified — defaulted to A.")
            }

            questions.add(
                McqQuestion(
                    id = UUID.randomUUID().toString(),
                    stem = stem,
                    options = listOf(optA, optB, optC, optD),
                    correctIndex = resolvedCorrect,
                    explanation = draft.explanationLines.joinToString(" ").trim(),
                    subject = defaultSubject.trim()
                )
            )
        }

        return ParsedBulkResult(questions = questions, warnings = warnings)
    }
}
