package com.example.data

import com.example.model.McqQuestion
import com.example.model.ParsedBulkResult
import java.util.UUID

object BulkMcqParser {

    private val pageNoiseRegex = Regex(
        pattern = """^(?:page\s*\d+(?:\s*of\s*\d+)?|\d{1,3}|[-_=]{3,})$""",
        option = RegexOption.IGNORE_CASE
    )
    private val answerKeyHeaderRegex = Regex(
        pattern = """^(?:answer\s*key|answers?|key|solutions?)\s*[:\-]?$""",
        option = RegexOption.IGNORE_CASE
    )
    private val keyPairRegex = Regex(
        pattern = """(?:Q(?:uestion)?\s*\.?\s*)?(\d{1,3})\s*[.):\-]\s*\(?([A-Da-d1-4])\)?""",
        option = RegexOption.IGNORE_CASE
    )
    private val questionStartRegex = Regex(
        pattern = """^(?:Q(?:uestion)?\s*\.?\s*)?(\d{1,3})\s*[.):\-]\s+(.+)$""",
        option = RegexOption.IGNORE_CASE
    )
    private val optionRegex = Regex(
        pattern = """^\(?([A-Da-d])\s*[.):\-]\s+(.+)$"""
    )
    private val inlineOptionSplitRegex = Regex(
        pattern = """(?=(?:^|\s)\(?[A-Da-d]\s*[.):\-]\s+)"""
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
        A) Dip at 4000 Hz (Boiler's notch)  B) Dip in bone conduction at 2000 Hz (Carhart's notch)
        C) Low-frequency sensorineural loss  D) High-frequency sloping curve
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
        var number: Int? = null,
        var stemLines: MutableList<String> = mutableListOf(),
        val options: MutableMap<Char, String> = mutableMapOf(),
        var correctIndex: Int? = null,
        val explanationLines: MutableList<String> = mutableListOf(),
        var inExplanation: Boolean = false
    )

    private fun tokenToIndex(ch: Char): Int? = when (ch.uppercaseChar()) {
        'A', '1' -> 0
        'B', '2' -> 1
        'C', '3' -> 2
        'D', '4' -> 3
        else -> null
    }

    private fun expandInlineOptions(lines: List<String>): List<String> {
        val result = mutableListOf<String>()
        for (raw in lines) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                result.add("")
                continue
            }
            // Split line if it contains >= 2 option markers like "A) ... B) ..."
            val parts = trimmed.split(inlineOptionSplitRegex).map { it.trim() }.filter { it.isNotEmpty() }
            val optionHits = parts.count { optionRegex.matches(it) }
            if (optionHits >= 2) {
                result.addAll(parts)
            } else {
                result.add(trimmed)
            }
        }
        return result
    }

    fun parse(rawInput: String, defaultSubject: String = ""): ParsedBulkResult {
        val rawLines = rawInput.replace("\r\n", "\n").split("\n")
        val lines = expandInlineOptions(rawLines)
        val drafts = mutableListOf<DraftQuestion>()
        val endKeyMap = mutableMapOf<Int, Int>()
        var current: DraftQuestion? = null
        var inAnswerKeySection = false

        fun commitCurrent() {
            current?.let { draft ->
                if (draft.stemLines.isNotEmpty() || draft.options.isNotEmpty()) {
                    drafts.add(draft)
                }
            }
            current = null
        }

        for (line in lines) {
            if (line.isEmpty()) {
                val active = current
                if (active != null && active.options.size == 4 && active.inExplanation && active.explanationLines.isNotEmpty()) {
                    commitCurrent()
                }
                continue
            }

            if (pageNoiseRegex.matches(line)) {
                continue
            }

            if (answerKeyHeaderRegex.matches(line)) {
                commitCurrent()
                inAnswerKeySection = true
                continue
            }

            if (inAnswerKeySection) {
                val matches = keyPairRegex.findAll(line).toList()
                if (matches.isNotEmpty()) {
                    matches.forEach { m ->
                        val qNum = m.groupValues[1].toIntOrNull()
                        val idx = tokenToIndex(m.groupValues[2].first())
                        if (qNum != null && idx != null) {
                            endKeyMap[qNum] = idx
                        }
                    }
                    continue
                }
            }

            val qMatch = questionStartRegex.matchEntire(line)
            if (qMatch != null) {
                val active = current
                if (active == null || active.options.isNotEmpty() || active.correctIndex != null || active.inExplanation) {
                    commitCurrent()
                    inAnswerKeySection = false
                    current = DraftQuestion(
                        number = qMatch.groupValues[1].toIntOrNull(),
                        stemLines = mutableListOf(qMatch.groupValues[2].trim())
                    )
                    continue
                }
            }

            val optMatch = optionRegex.matchEntire(line)
            if (optMatch != null) {
                val active = current ?: DraftQuestion().also { current = it }
                val letter = optMatch.groupValues[1].first().uppercaseChar()
                val text = optMatch.groupValues[2].trim()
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
                active.correctIndex = tokenToIndex(ansMatch.groupValues[1].first())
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
                commitCurrent()
                current = DraftQuestion(stemLines = mutableListOf(line))
            } else {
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
            val qNum = draft.number ?: (idx + 1)
            val stem = draft.stemLines.joinToString(" ").trim()
            val optA = draft.options['A']?.trim().orEmpty()
            val optB = draft.options['B']?.trim().orEmpty()
            val optC = draft.options['C']?.trim().orEmpty()
            val optD = draft.options['D']?.trim().orEmpty()

            if (stem.isEmpty()) {
                warnings.add("Item ${idx + 1} skipped: missing question stem.")
                return@forEachIndexed
            }
            if (optA.isEmpty() || optB.isEmpty() || optC.isEmpty() || optD.isEmpty()) {
                warnings.add("Q$qNum skipped: requires all 4 options A–D.")
                return@forEachIndexed
            }

            val keyFromEnd = endKeyMap[qNum] ?: endKeyMap[idx + 1]
            val resolvedCorrect = draft.correctIndex ?: keyFromEnd ?: 0
            if (draft.correctIndex == null && keyFromEnd == null) {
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
