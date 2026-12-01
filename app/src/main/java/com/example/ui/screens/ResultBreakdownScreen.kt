package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsUtils
import com.example.model.ResultVisibility
import com.example.model.TestAttempt
import com.example.ui.components.MonoMetricText
import com.example.ui.components.StudentAvatar
import com.example.ui.components.SubjectChip
import com.example.ui.components.formatDurationReadable
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OnCrimsonContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.OnReviewVioletContainer
import com.example.ui.theme.ReviewVioletContainer

private enum class BreakdownFilter(val label: String) {
    ALL("All"),
    INCORRECT("Incorrect"),
    CORRECT("Correct"),
    UNATTEMPTED("Skipped"),
    MARKED("Marked")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultBreakdownScreen(
    attempt: TestAttempt?,
    allAttempts: List<TestAttempt> = emptyList(),
    isAdminView: Boolean = false,
    initialFilterIncorrect: Boolean = false,
    onBack: () -> Unit
) {
    var activeFilter by remember(attempt?.id, initialFilterIncorrect) {
        mutableStateOf(
            if (initialFilterIncorrect) BreakdownFilter.INCORRECT else BreakdownFilter.ALL
        )
    }
    val showMarks = attempt != null && (isAdminView || attempt.resultVisibility != ResultVisibility.HIDDEN)
    val showKey = attempt != null && (isAdminView || attempt.resultVisibility == ResultVisibility.FULL_KEY)
    val rankSummary = remember(attempt, allAttempts) {
        attempt?.let { AnalyticsUtils.computeRankSummary(it, allAttempts) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("result_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = when {
                                attempt == null -> "Scorecard"
                                !showMarks -> "Submission Receipt"
                                !showKey -> "Score Summary"
                                else -> "Scorecard & Key"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (attempt != null) {
                            Text(
                                text = attempt.testTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        if (attempt == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Scorecard not found.")
            }
            return@Scaffold
        }

        val markedSet = remember(attempt.markedForReview) { attempt.markedForReview.toSet() }
        val indexedQuestions = remember(attempt, activeFilter) {
            attempt.questionsSnapshot.mapIndexed { index, q -> index to q }.filter { (_, q) ->
                val chosen = attempt.answers[q.id]
                when (activeFilter) {
                    BreakdownFilter.ALL -> true
                    BreakdownFilter.CORRECT -> chosen == q.correctIndex
                    BreakdownFilter.INCORRECT -> chosen != null && chosen != q.correctIndex
                    BreakdownFilter.UNATTEMPTED -> chosen == null
                    BreakdownFilter.MARKED -> q.id in markedSet
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (attempt.studentName.isNotBlank() || attempt.studentSection.isNotBlank() || attempt.studentState.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StudentAvatar(
                                    name = attempt.studentName.ifBlank { "Student" },
                                    photoBase64 = attempt.studentPhotoBase64,
                                    size = 44.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = attempt.studentName.ifBlank { "Official Candidate" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val candidateMeta = listOfNotNull(
                                        attempt.studentSection.takeIf { it.isNotBlank() }?.let { "Sec $it" },
                                        attempt.studentState.takeIf { it.isNotBlank() },
                                        attempt.studentRollNumber.takeIf { it.isNotBlank() }?.let { "Roll #$it" }
                                    ).joinToString(" • ")
                                    if (candidateMeta.isNotBlank()) {
                                        Text(
                                            text = candidateMeta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!showMarks) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("result_pending_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "Test Submitted Successfully",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                SubjectChip(text = attempt.subjectTag)
                                Text(
                                    text = "${attempt.totalQuestions} Questions • Submitted ${formatTimestamp(attempt.submittedAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Time taken: ${formatDurationReadable(attempt.timeSpentSeconds)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Your answers are saved. Marks and the answer key are currently held by the Admin and will appear here once released.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Hero Score Summary Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("result_score_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF0D5C63), Color(0xFF1E6091))
                                        )
                                    )
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "NET NEET-PG SCORE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                        MonoMetricText(
                                            text = "${attempt.score} / ${attempt.maxScore}",
                                            style = MaterialTheme.typography.displaySmall,
                                            color = Color.White
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White.copy(alpha = 0.18f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.End
                                        ) {
                                            MonoMetricText(
                                                text = "${attempt.accuracyPercent}%",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Accuracy",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "Submitted ${formatTimestamp(attempt.submittedAt)} • Time: ${formatDurationReadable(attempt.timeSpentSeconds)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BreakdownPill(
                                        title = "Correct (+4)",
                                        value = "${attempt.correctCount} (+${attempt.correctCount * 4})",
                                        bg = Color.White.copy(alpha = 0.16f),
                                        modifier = Modifier.weight(1f)
                                    )
                                    BreakdownPill(
                                        title = "Wrong (-1)",
                                        value = "${attempt.incorrectCount} (-${attempt.incorrectCount})",
                                        bg = Color.White.copy(alpha = 0.16f),
                                        modifier = Modifier.weight(1f)
                                    )
                                    BreakdownPill(
                                        title = "Skipped (0)",
                                        value = "${attempt.unattemptedCount}",
                                        bg = Color.White.copy(alpha = 0.16f),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    if (rankSummary != null) {
                        item {
                            StateAndCohortRankCard(
                                attempt = attempt,
                                rank = rankSummary,
                                profileState = attempt.studentState
                            )
                        }
                    }

                    if (!showKey) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Answer Key & Explanations Held",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Text(
                                        text = "Your Admin has released your marks only. Individual questions, right/wrong answers, and clinical explanations are hidden until Admin releases the Full Key.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        // Filter Chips
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BreakdownFilter.entries.forEach { filter ->
                                    val count = when (filter) {
                                        BreakdownFilter.ALL -> attempt.totalQuestions
                                        BreakdownFilter.CORRECT -> attempt.correctCount
                                        BreakdownFilter.INCORRECT -> attempt.incorrectCount
                                        BreakdownFilter.UNATTEMPTED -> attempt.unattemptedCount
                                        BreakdownFilter.MARKED -> attempt.markedForReview.size
                                    }
                                    FilterChip(
                                        selected = activeFilter == filter,
                                        onClick = { activeFilter = filter },
                                        label = { Text("${filter.label} ($count)") }
                                    )
                                }
                            }
                        }

                    if (indexedQuestions.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No questions match the selected filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(indexedQuestions, key = { _, pair -> pair.second.id }) { _, (origIndex, q) ->
                        val chosenIndex = attempt.answers[q.id]
                        val isCorrect = chosenIndex == q.correctIndex
                        val isWrong = chosenIndex != null && chosenIndex != q.correctIndex
                        val isMarked = q.id in markedSet

                        val statusText = when {
                            isCorrect -> "+4 Correct"
                            isWrong -> "-1 Incorrect"
                            else -> "0 Unattempted"
                        }
                        val statusBg = when {
                            isCorrect -> MintContainer
                            isWrong -> CrimsonContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val statusFg = when {
                            isCorrect -> OnMintContainer
                            isWrong -> OnCrimsonContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Q${origIndex + 1}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (q.subject.isNotBlank()) {
                                            SubjectChip(text = q.subject)
                                        }
                                        if (isMarked) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = ReviewVioletContainer
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Bookmark,
                                                        contentDescription = null,
                                                        tint = OnReviewVioletContainer,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "Marked",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = OnReviewVioletContainer
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = statusBg
                                    ) {
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            color = statusFg,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = q.stem,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    q.options.forEachIndexed { optIdx, optText ->
                                        val isRightOpt = optIdx == q.correctIndex
                                        val isChosenWrong = optIdx == chosenIndex && !isRightOpt

                                        val optBg = when {
                                            isRightOpt -> MintContainer
                                            isChosenWrong -> CrimsonContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        }
                                        val optBorder = when {
                                            isRightOpt -> BorderStroke(1.dp, MintAccent)
                                            isChosenWrong -> BorderStroke(1.dp, CrimsonError)
                                            else -> null
                                        }
                                        val optTextColor = when {
                                            isRightOpt -> OnMintContainer
                                            isChosenWrong -> OnCrimsonContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = optBg,
                                            border = optBorder,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${'A' + optIdx}) $optText",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = if (isRightOpt || isChosenWrong) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = optTextColor,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (isRightOpt) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = "Correct option",
                                                        tint = MintAccent,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                } else if (isChosenWrong) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "Your wrong choice",
                                                        tint = CrimsonError,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (q.explanation.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Lightbulb,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Clinical Explanation",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = q.explanation,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun BreakdownPill(
    title: String,
    value: String,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
            )
            MonoMetricText(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
    }
}
