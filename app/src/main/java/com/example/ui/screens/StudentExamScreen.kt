package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.MonoMetricText
import com.example.ui.components.SubjectChip
import com.example.ui.components.formatSeconds
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OnCrimsonContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.OnReviewVioletContainer
import com.example.ui.theme.OnWarningAmberContainer
import com.example.ui.theme.ReviewViolet
import com.example.ui.theme.ReviewVioletContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.viewmodel.ActiveExamState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudentExamScreen(
    examState: ActiveExamState?,
    onSelectOption: (questionId: String, optionIndex: Int) -> Unit,
    onClearResponse: (questionId: String) -> Unit,
    onToggleMarkForReview: (questionId: String) -> Unit,
    onJumpToQuestion: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmitExam: () -> Unit,
    onAbandonExam: () -> Unit
) {
    if (examState == null || examState.currentQuestion == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Preparing exam...")
        }
        return
    }

    val currentQ = examState.currentQuestion!!
    val totalCount = examState.test.questions.size
    val selectedOption = examState.selectedAnswers[currentQ.id]
    val isMarked = currentQ.id in examState.markedForReview
    val answeredCount = examState.selectedAnswers.size
    val markedCount = examState.markedForReview.size

    var showPaletteSheet by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var autoSubmitTriggered by remember { mutableStateOf(false) }

    // Auto-submit when timer hits 00:00
    LaunchedEffect(examState.remainingSeconds) {
        if (examState.remainingSeconds == 0 && !autoSubmitTriggered) {
            autoSubmitTriggered = true
            onSubmitExam()
        }
    }

    BackHandler {
        showExitDialog = true
    }

    val timerContainer = when {
        examState.remainingSeconds <= 60 -> CrimsonContainer
        examState.remainingSeconds <= 300 -> WarningAmberContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val timerTextColor = when {
        examState.remainingSeconds <= 60 -> OnCrimsonContainer
        examState.remainingSeconds <= 300 -> OnWarningAmberContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = examState.test.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )

                        // Countdown timer pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = timerContainer,
                            modifier = Modifier.testTag("exam_timer")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = "Time remaining",
                                    tint = timerTextColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                MonoMetricText(
                                    text = formatSeconds(examState.remainingSeconds),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = timerTextColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = { showSubmitDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("exam_submit_top_button")
                        ) {
                            Text("Submit", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Question number + status strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MonoMetricText(
                                text = "Q ${examState.currentIndex + 1}/$totalCount",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            SubjectChip(
                                text = currentQ.subject.ifBlank { examState.test.subjectTag }
                            )
                        }
                        Text(
                            text = "+4 / -1",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                tonalElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPrevious,
                        enabled = examState.currentIndex > 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exam_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Prev")
                    }

                    OutlinedButton(
                        onClick = { showPaletteSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exam_palette_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GridView,
                            contentDescription = "Question palette",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("$answeredCount/$totalCount")
                    }

                    val isLast = examState.currentIndex >= totalCount - 1
                    Button(
                        onClick = {
                            if (isLast) showSubmitDialog = true else onNext()
                        },
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("exam_next_button")
                    ) {
                        Text(if (isLast) "Finish" else "Save & Next")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isLast) Icons.Filled.DoneAll else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Stem Card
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
                        if (isMarked) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ReviewVioletContainer
                            ) {
                                Text(
                                    text = "Marked for Review",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnReviewVioletContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = currentQ.stem,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // 4 Options (A-D)
                currentQ.options.forEachIndexed { idx, optionText ->
                    val isSelected = selectedOption == idx
                    Surface(
                        onClick = { onSelectOption(currentQ.id, idx) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exam_option_${'A' + idx}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ('A' + idx).toString(),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Mark for Review & Clear Response Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleMarkForReview(currentQ.id) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isMarked) ReviewVioletContainer else Color.Transparent,
                            contentColor = if (isMarked) OnReviewVioletContainer else ReviewViolet
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isMarked) ReviewViolet else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mark_review_button")
                    ) {
                        Icon(
                            imageVector = if (isMarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isMarked) "Marked" else "Mark for Review")
                    }

                    OutlinedButton(
                        onClick = { onClearResponse(currentQ.id) },
                        enabled = selectedOption != null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clear_response_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Backspace,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear Response")
                    }
                }
            }
        }
    }

    // Question Palette Modal Bottom Sheet
    if (showPaletteSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPaletteSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Question Palette ($totalCount MCQs)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Answered: $answeredCount • Marked: $markedCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaletteLegendItem(color = MintContainer, borderColor = MintAccent, label = "Answered")
                    PaletteLegendItem(color = ReviewVioletContainer, borderColor = ReviewViolet, label = "Marked")
                    PaletteLegendItem(color = WarningAmberContainer, borderColor = WarningAmber, label = "Skipped")
                    PaletteLegendItem(
                        color = MaterialTheme.colorScheme.surface,
                        borderColor = MaterialTheme.colorScheme.outline,
                        label = "Not Visited"
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 52.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                ) {
                    itemsIndexed(examState.test.questions, key = { _, q -> q.id }) { idx, q ->
                        val qAnswered = q.id in examState.selectedAnswers
                        val qMarked = q.id in examState.markedForReview
                        val qVisited = idx in examState.visitedIndices
                        val isCurrent = idx == examState.currentIndex

                        val bgColor = when {
                            qMarked -> ReviewVioletContainer
                            qAnswered -> MintContainer
                            qVisited -> WarningAmberContainer
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val fgColor = when {
                            qMarked -> OnReviewVioletContainer
                            qAnswered -> OnMintContainer
                            qVisited -> OnWarningAmberContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val borderColor = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            qMarked -> ReviewViolet
                            qAnswered -> MintAccent
                            qVisited -> WarningAmber
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }

                        Surface(
                            onClick = {
                                onJumpToQuestion(idx)
                                showPaletteSheet = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            border = BorderStroke(if (isCurrent) 2.5.dp else 1.dp, borderColor),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                    color = fgColor
                                )
                                if (qAnswered && qMarked) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MintAccent)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubmitDialog) {
        val unattemptedCount = (totalCount - answeredCount).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text("Submit Exam?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Time remaining: ${formatSeconds(examState.remainingSeconds)}")
                    Text("Answered: $answeredCount / $totalCount")
                    Text("Unattempted: $unattemptedCount")
                    Text("Marked for Review: $markedCount")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitDialog = false
                        onSubmitExam()
                    },
                    modifier = Modifier.testTag("confirm_submit_exam_button")
                ) {
                    Text("Submit Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) {
                    Text("Continue Exam")
                }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Exit Exam?") },
            text = { Text("If you exit now without submitting, your current answers will not be saved.") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onAbandonExam()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) {
                    Text("Exit Exam")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Resume")
                }
            }
        )
    }
}

@Composable
private fun PaletteLegendItem(
    color: Color,
    borderColor: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            modifier = Modifier.size(14.dp),
            shape = RoundedCornerShape(4.dp),
            color = color,
            border = BorderStroke(1.dp, borderColor)
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
