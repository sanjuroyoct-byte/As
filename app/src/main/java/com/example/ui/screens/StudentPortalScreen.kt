package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.McqTest
import com.example.model.ResultVisibility
import com.example.model.StudentProfile
import com.example.model.StudySchedule
import com.example.model.SyncConfig
import com.example.model.TestAttempt
import com.example.ui.components.MonoMetricText
import com.example.ui.components.StudentAvatar
import com.example.ui.components.StudentIdentityCard
import com.example.ui.components.StudentProfileDialog
import com.example.ui.components.SubjectChip
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.formatDurationReadable
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OnMintContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPortalScreen(
    assignedTests: List<McqTest>,
    attempts: List<TestAttempt>,
    syncConfig: SyncConfig,
    studentProfile: StudentProfile,
    studySchedule: StudySchedule,
    completedChecklistKeys: Set<String>,
    onSaveStudentProfile: (StudentProfile) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onStartExam: (McqTest) -> Unit,
    onOpenAttemptBreakdown: (attemptId: String, focusWrong: Boolean) -> Unit,
    onOpenSyncModal: () -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showProfileDialog by remember { mutableStateOf(false) }

    val personalAttempts = remember(attempts, studentProfile.studentId) {
        if (studentProfile.studentId.isBlank()) {
            attempts
        } else {
            attempts.filter { it.studentId.isBlank() || it.studentId == studentProfile.studentId }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = { showProfileDialog = true },
                                modifier = Modifier.size(44.dp)
                            ) {
                                StudentAvatar(
                                    name = studentProfile.name,
                                    photoBase64 = studentProfile.photoBase64,
                                    size = 36.dp
                                )
                            }
                            Column {
                                Text(
                                    text = studentProfile.name.ifBlank { "Student Portal" },
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (studentProfile.section.isNotBlank() || studentProfile.state.isNotBlank()) {
                                        listOfNotNull(
                                            studentProfile.section.takeIf { it.isNotBlank() },
                                            studentProfile.state.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                    } else {
                                        "NEET-PG CBT Practice"
                                    },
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
                    ),
                    actions = {
                        SyncStatusPill(
                            isConnected = syncConfig.url.isNotBlank(),
                            onClick = onOpenSyncModal
                        )
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.testTag("student_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Logout from Student Portal"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 0) Icons.Filled.Assignment else Icons.Outlined.Assignment,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Tests", maxLines = 1) },
                            modifier = Modifier.testTag("student_tab_tests")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 1) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Schedule", maxLines = 1) },
                            modifier = Modifier.testTag("student_tab_schedule")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Progress", maxLines = 1) },
                            modifier = Modifier.testTag("student_tab_progress")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 3) Icons.Filled.History else Icons.Outlined.History,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Results", maxLines = 1) },
                            modifier = Modifier.testTag("student_tab_results")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Filled.Assignment, contentDescription = null) },
                            label = { Text("Tests") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                            label = { Text("Schedule") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null) },
                            label = { Text("Progress") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Filled.History, contentDescription = null) },
                            label = { Text("Results") }
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (selectedTab) {
                        0 -> StudentAssignedTestsTab(
                            assignedTests = assignedTests,
                            attempts = personalAttempts,
                            studentProfile = studentProfile,
                            onEditProfile = { showProfileDialog = true },
                            onStartExam = onStartExam
                        )
                        1 -> StudentScheduleScreen(
                            schedule = studySchedule,
                            assignedTests = assignedTests,
                            completedChecklistKeys = completedChecklistKeys,
                            onToggleChecklistItem = onToggleChecklistItem,
                            onStartExam = onStartExam
                        )
                        2 -> StudentProgressScreen(
                            attempts = attempts,
                            studentProfile = studentProfile,
                            onOpenAttemptBreakdown = onOpenAttemptBreakdown,
                            onOpenProfileEditor = { showProfileDialog = true }
                        )
                        else -> StudentResultsTab(
                            attempts = personalAttempts,
                            onOpenAttemptBreakdown = { id -> onOpenAttemptBreakdown(id, false) }
                        )
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        StudentProfileDialog(
            profile = studentProfile,
            onDismiss = { showProfileDialog = false },
            onSave = onSaveStudentProfile
        )
    }
}

@Composable
private fun StudentAssignedTestsTab(
    assignedTests: List<McqTest>,
    attempts: List<TestAttempt>,
    studentProfile: StudentProfile,
    onEditProfile: () -> Unit,
    onStartExam: (McqTest) -> Unit
) {
    val bestAttempt = attempts
        .filter { it.resultVisibility != ResultVisibility.HIDDEN }
        .maxByOrNull { it.score }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudentIdentityCard(
                profile = studentProfile,
                onEditClick = onEditProfile
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_medprep_hero),
                    contentDescription = "NEET-PG Preparation Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xD9073439), Color(0x990D5C63), Color(0x4D1E6091))
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "NEET-PG Exam Mode",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Marking scheme: +4 correct • -1 incorrect • 0 skipped",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                        if (bestAttempt != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Best: ${bestAttempt.score}/${bestAttempt.maxScore} (${bestAttempt.accuracyPercent}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (assignedTests.isEmpty()) {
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
                            imageVector = Icons.Outlined.Assignment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "No Assigned Tests",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Ask Admin to assign a test or tap Cloud Sync to pull newly assigned exams.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(assignedTests, key = { it.id }) { test ->
                val latestAttempt = attempts.firstOrNull { it.testId == test.id }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_test_card_${test.id}")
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
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SubjectChip(text = test.subjectTag)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = test.testCategory.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (latestAttempt != null) {
                                val badgeText = if (latestAttempt.resultVisibility == ResultVisibility.HIDDEN) {
                                    "Submitted • Pending"
                                } else {
                                    "Last: ${latestAttempt.score}/${latestAttempt.maxScore}"
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (latestAttempt.resultVisibility == ResultVisibility.HIDDEN) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    } else {
                                        MintContainer
                                    }
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (latestAttempt.resultVisibility == ResultVisibility.HIDDEN) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            OnMintContainer
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = test.title,
                            style = MaterialTheme.typography.titleMedium
                        )

                        if (test.scheduledDate.isNotBlank() || test.syllabusNotes.isNotBlank()) {
                            val metaLine = buildList {
                                if (test.scheduledDate.isNotBlank()) add("Date: ${test.scheduledDate}")
                                if (test.syllabusNotes.isNotBlank()) add("Syllabus: ${test.syllabusNotes}")
                            }.joinToString(" • ")
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Quiz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${test.questions.size} Questions",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${test.durationMinutes} Minutes",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Button(
                            onClick = { onStartExam(test) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("start_test_button_${test.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (latestAttempt == null) "Start CBT Exam" else "Retake CBT Exam")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentResultsTab(
    attempts: List<TestAttempt>,
    onOpenAttemptBreakdown: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (attempts.isEmpty()) {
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
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "No Completed Tests Yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Take an assigned test to view your +4/-1 score, answer key, and clinical explanations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(attempts, key = { it.id }) { attempt ->
                Surface(
                    onClick = { onOpenAttemptBreakdown(attempt.id) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SubjectChip(text = attempt.subjectTag)
                                Text(
                                    text = attempt.testTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${formatTimestamp(attempt.submittedAt)} • ${formatDurationReadable(attempt.timeSpentSeconds)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (attempt.resultVisibility == ResultVisibility.HIDDEN) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            text = "Pending",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Admin Hold",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        MonoMetricText(
                                            text = "${attempt.score}/${attempt.maxScore}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "${attempt.accuracyPercent}% acc",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (attempt.resultVisibility == ResultVisibility.HIDDEN) {
                            Text(
                                text = "${attempt.totalQuestions} Questions • Marks & answer key held by Admin",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Correct: ${attempt.correctCount}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MintAccent
                                    )
                                    Text(
                                        text = "Wrong: ${attempt.incorrectCount}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CrimsonError
                                    )
                                    Text(
                                        text = "Skipped: ${attempt.unattemptedCount}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (attempt.resultVisibility == ResultVisibility.MARKS_ONLY) "Key Held" else "Key Released",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
