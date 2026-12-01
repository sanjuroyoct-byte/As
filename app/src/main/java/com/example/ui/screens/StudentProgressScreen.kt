package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsUtils
import com.example.data.ProgressPoint
import com.example.data.TestRankSummary
import com.example.model.ResultVisibility
import com.example.model.StudentProfile
import com.example.model.TestAttempt
import com.example.ui.components.MonoMetricText
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OnCrimsonContainer
import com.example.ui.theme.OnMintContainer

@Composable
fun StudentProgressScreen(
    attempts: List<TestAttempt>,
    studentProfile: StudentProfile,
    onOpenAttemptBreakdown: (attemptId: String, focusWrong: Boolean) -> Unit,
    onOpenProfileEditor: () -> Unit
) {
    val progress = remember(attempts, studentProfile.studentId) {
        AnalyticsUtils.computeStudentProgress(attempts, studentProfile.studentId)
    }

    val latestReleasedAttempt = remember(attempts, studentProfile.studentId) {
        attempts
            .filter {
                (studentProfile.studentId.isBlank() || it.studentId.isBlank() || it.studentId == studentProfile.studentId) &&
                    it.resultVisibility != ResultVisibility.HIDDEN
            }
            .maxByOrNull { it.submittedAt }
    }

    val latestRank = remember(latestReleasedAttempt, attempts) {
        latestReleasedAttempt?.let { AnalyticsUtils.computeRankSummary(it, attempts) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("student_progress_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (progress.releasedCount == 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (progress.totalSubmittedCount > 0) {
                                "Results Held by Admin"
                            } else {
                                "No Released Progress Data Yet"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (progress.totalSubmittedCount > 0) {
                                "You have ${progress.totalSubmittedCount} submitted test(s). Your score progression, subject mastery, and ranks will appear once Admin releases marks."
                            } else {
                                "Complete an assigned test and once Admin releases marks, your score progression, subject accuracy, and State/Cohort ranks will appear here."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            // Summary Metrics Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProgressMetricCard(
                        label = "Avg Score",
                        value = "${progress.averageScorePercent}%",
                        sub = "${progress.releasedCount} released",
                        modifier = Modifier.weight(1f)
                    )
                    ProgressMetricCard(
                        label = "Avg Accuracy",
                        value = "${progress.averageAccuracyPercent}%",
                        sub = "Attempted Qs",
                        modifier = Modifier.weight(1f)
                    )
                    val delta = progress.latestDeltaPercent
                    ProgressMetricCard(
                        label = "Score Trend",
                        value = when {
                            delta == null -> "Baseline"
                            delta > 0 -> "+$delta%"
                            else -> "$delta%"
                        },
                        sub = if (delta == null) "Need 2+ tests" else "vs previous",
                        valueColor = when {
                            delta == null -> MaterialTheme.colorScheme.primary
                            delta >= 0 -> MintAccent
                            else -> CrimsonError
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Score Progression Canvas Chart
            item {
                ScoreProgressionChartCard(points = progress.points)
            }

            // Wrong Answers Learning Shortcut
            if (progress.latestWrongAttemptId != null && progress.releasedWrongCount > 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CrimsonContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = OnCrimsonContainer
                                )
                                Text(
                                    text = "Learn from Wrong Answers",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = OnCrimsonContainer
                                )
                            }
                            Text(
                                text = "You have ${progress.releasedWrongCount} wrong answer(s) across released papers with full clinical explanations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnCrimsonContainer
                            )
                            Button(
                                onClick = {
                                    onOpenAttemptBreakdown(progress.latestWrongAttemptId, true)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonError,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("review_wrong_answers_button")
                            ) {
                                Text("Review Wrong Answers & Explanations")
                            }
                        }
                    }
                }
            }

            // State vs National / Cohort Rank Card
            if (latestRank != null && latestReleasedAttempt != null) {
                item {
                    StateAndCohortRankCard(
                        attempt = latestReleasedAttempt,
                        rank = latestRank,
                        profileState = studentProfile.state,
                        onOpenProfileEditor = onOpenProfileEditor
                    )
                }
            }

            // Subject-Wise Mastery Breakdown
            if (progress.subjectStats.isNotEmpty()) {
                item {
                    Text(
                        text = "Subject-Wise Accuracy",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(progress.subjectStats, key = { it.subject }) { stat ->
                    val needsFocus = stat.accuracyPercent < 60 && (stat.correctCount + stat.incorrectCount) > 0
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stat.subject,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (needsFocus) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = CrimsonContainer
                                        ) {
                                            Text(
                                                text = "Needs Revision",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OnCrimsonContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                MonoMetricText(
                                    text = "${stat.accuracyPercent}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (stat.accuracyPercent >= 70) MintAccent else MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (stat.accuracyPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp),
                                color = if (stat.accuracyPercent >= 70) MintAccent else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(
                                text = "Correct: ${stat.correctCount} • Wrong: ${stat.incorrectCount} • Skipped: ${stat.unattemptedCount} (${stat.totalQuestions} MCQs)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressMetricCard(
    label: String,
    value: String,
    sub: String,
    valueColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MonoMetricText(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = valueColor
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ScoreProgressionChartCard(points: List<ProgressPoint>) {
    val lineColor = MaterialTheme.colorScheme.primary
    val accentColor = MintAccent
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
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
                Column {
                    Text(
                        text = "Score Progression (%)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Chronological trend across ${points.size} released test(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                points.lastOrNull()?.let { latest ->
                    Surface(shape = RoundedCornerShape(8.dp), color = MintContainer) {
                        Text(
                            text = "Latest ${latest.scorePercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = OnMintContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val padX = 20.dp.toPx()
                val padY = 16.dp.toPx()
                val w = (size.width - padX * 2).coerceAtLeast(1f)
                val h = (size.height - padY * 2).coerceAtLeast(1f)

                // Horizontal reference lines (25%, 50%, 75%, 100%)
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val y = padY + h * (1f - frac)
                    drawLine(
                        color = gridColor,
                        start = Offset(padX, y),
                        end = Offset(padX + w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (points.isNotEmpty()) {
                    val stepX = if (points.size == 1) 0f else w / (points.size - 1).toFloat()
                    val coords = points.mapIndexed { idx, p ->
                        val x = if (points.size == 1) padX + w / 2f else padX + idx * stepX
                        val y = padY + h * (1f - (p.scorePercent.coerceIn(0, 100) / 100f))
                        Offset(x, y)
                    }

                    if (coords.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            coords.drop(1).forEach { pt -> lineTo(pt.x, pt.y) }
                        }
                        val fillPath = Path().apply {
                            moveTo(coords.first().x, padY + h)
                            coords.forEach { pt -> lineTo(pt.x, pt.y) }
                            lineTo(coords.last().x, padY + h)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    coords.forEach { pt ->
                        drawCircle(color = Color.White, radius = 6.dp.toPx(), center = pt)
                        drawCircle(color = accentColor, radius = 4.dp.toPx(), center = pt)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                points.takeLast(6).forEach { p ->
                    Text(
                        text = "${p.label}: ${p.scorePercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun StateAndCohortRankCard(
    attempt: TestAttempt,
    rank: TestRankSummary,
    profileState: String,
    onOpenProfileEditor: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("state_cohort_rank_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "State vs National / Cohort Rank",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Paper: ${attempt.testTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "All-Cohort Rank",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        MonoMetricText(
                            text = "#${rank.cohortRank} / ${rank.cohortTotal}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (rank.cohortTotal == 1) "Only you synced so far" else "Synced candidates",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MintContainer.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (rank.stateName.isNotBlank()) "${rank.stateName} Rank" else "State Rank",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnMintContainer
                        )
                        MonoMetricText(
                            text = if (rank.stateRank != null) "#${rank.stateRank} / ${rank.stateTotal}" else "Set State",
                            style = MaterialTheme.typography.titleLarge,
                            color = OnMintContainer
                        )
                        Text(
                            text = if (rank.stateName.isNotBlank()) "Within-state peers" else "Edit Profile to track",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NEET-PG Score Band Benchmark: ${rank.bandLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = rank.bandDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (rank.cohortTotal == 1) {
                Text(
                    text = "Tip: Connect Firebase Cloud Sync across batchmates to compare real State vs All-Cohort ranks on the same paper.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (profileState.isBlank() && onOpenProfileEditor != null) {
                Button(
                    onClick = onOpenProfileEditor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Set Your State in Official Profile")
                }
            }
        }
    }
}
