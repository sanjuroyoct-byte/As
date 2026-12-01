package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import com.example.data.StudyScheduleRepository
import com.example.model.McqTest
import com.example.model.StudyDay
import com.example.model.StudySchedule
import com.example.model.StudyWeek
import com.example.ui.components.SubjectChip
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.ReviewVioletContainer
import com.example.ui.theme.OnReviewVioletContainer
import com.example.ui.theme.WarningAmberContainer

private enum class ScheduleFilter(val label: String) {
    NEXT_AND_TODAY("Today & Next"),
    WEEKEND_TESTS("Weekend & Monthly"),
    DAILY_STUDY("Daily Topics"),
    ALL_WEEKS("All 26 Weeks")
}

@Composable
fun StudentScheduleScreen(
    schedule: StudySchedule,
    assignedTests: List<McqTest>,
    completedChecklistKeys: Set<String>,
    onToggleChecklistItem: (String) -> Unit,
    onStartExam: (McqTest) -> Unit
) {
    val todayIso = remember { StudyScheduleRepository.todayIso() }
    var activeFilter by remember { mutableStateOf(ScheduleFilter.NEXT_AND_TODAY) }
    val expandedWeeks = remember { mutableStateMapOf<Int, Boolean>() }

    val nextScheduleTest = remember(schedule, todayIso) {
        StudyScheduleRepository.findNextTestDay(schedule, todayIso)
    }
    val todayOrNextStudy = remember(schedule, todayIso) {
        StudyScheduleRepository.findTodayOrNextStudyDay(schedule, todayIso)
    }

    // Check if an assigned test has an upcoming scheduledDate
    val nextAssignedDatedTest = remember(assignedTests, todayIso) {
        assignedTests
            .filter { it.scheduledDate.isNotBlank() && it.scheduledDate >= todayIso }
            .minByOrNull { it.scheduledDate }
    }

    val totalSubtopics = remember(schedule) {
        schedule.weeks.sumOf { w -> w.days.sumOf { d -> d.subtopics.size } }
    }
    val completedTotal = completedChecklistKeys.size

    val visibleWeeks: List<StudyWeek> = remember(schedule, activeFilter, todayIso) {
        when (activeFilter) {
            ScheduleFilter.ALL_WEEKS -> schedule.weeks
            ScheduleFilter.WEEKEND_TESTS -> schedule.weeks.mapNotNull { w ->
                val testDays = w.days.filter { it.isTestDay }
                if (testDays.isEmpty()) null else w.copy(days = testDays)
            }
            ScheduleFilter.DAILY_STUDY -> schedule.weeks.mapNotNull { w ->
                val studyDays = w.days.filter { !it.isTestDay }
                if (studyDays.isEmpty()) null else w.copy(days = studyDays)
            }
            ScheduleFilter.NEXT_AND_TODAY -> {
                val targetDate = todayOrNextStudy?.dateIso ?: todayIso
                val upcomingWeeks = schedule.weeks.filter { it.endDate >= targetDate }
                upcomingWeeks.take(3).ifEmpty { schedule.weeks.take(3) }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("student_schedule_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Next Test Timing Sense + Syllabus Banner
        item {
            NextTestTimingCard(
                todayIso = todayIso,
                nextAssignedTest = nextAssignedDatedTest,
                nextScheduleTest = nextScheduleTest,
                todayStudyDay = todayOrNextStudy,
                assignedTests = assignedTests,
                completedCount = completedTotal,
                totalSubtopics = totalSubtopics,
                onStartExam = onStartExam
            )
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScheduleFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        if (schedule.weeks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Loading 6-month NEET-PG syllabus schedule...",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(visibleWeeks, key = { it.weekNumber }) { week ->
                val defaultExpanded = activeFilter == ScheduleFilter.NEXT_AND_TODAY &&
                    week == visibleWeeks.firstOrNull()
                val isExpanded = expandedWeeks[week.weekNumber] ?: defaultExpanded

                val weekTotal = week.days.sumOf { it.subtopics.size }
                val weekDone = week.days.sumOf { d ->
                    d.subtopics.indices.count { idx ->
                        StudyScheduleRepository.checklistItemKey(d.dateIso, idx) in completedChecklistKeys
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedWeeks[week.weekNumber] = !isExpanded }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = week.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$weekDone / $weekTotal subtopics completed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (weekTotal > 0 && weekDone == weekTotal) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Week complete",
                                        tint = MintAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse week" else "Expand week"
                                )
                            }
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                week.days.forEachIndexed { dayIdx, day ->
                                    if (dayIdx > 0) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                    val matchingAssigned = assignedTests.firstOrNull {
                                        it.scheduledDate.isNotBlank() && it.scheduledDate == day.dateIso
                                    }
                                    ScheduleDayBlock(
                                        day = day,
                                        isToday = day.dateIso == todayIso,
                                        matchingAssignedTest = matchingAssigned,
                                        completedChecklistKeys = completedChecklistKeys,
                                        onToggleChecklistItem = onToggleChecklistItem,
                                        onStartExam = onStartExam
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

@Composable
private fun NextTestTimingCard(
    todayIso: String,
    nextAssignedTest: McqTest?,
    nextScheduleTest: StudyDay?,
    todayStudyDay: StudyDay?,
    assignedTests: List<McqTest>,
    completedCount: Int,
    totalSubtopics: Int,
    onStartExam: (McqTest) -> Unit
) {
    // Prefer an Admin-assigned dated test if earlier/equal to schedule test, else schedule test
    val targetDateIso = when {
        nextAssignedTest != null && nextScheduleTest != null ->
            minOf(nextAssignedTest.scheduledDate, nextScheduleTest.dateIso)
        nextAssignedTest != null -> nextAssignedTest.scheduledDate
        nextScheduleTest != null -> nextScheduleTest.dateIso
        else -> ""
    }

    val daysLeft = StudyScheduleRepository.daysBetweenIso(todayIso, targetDateIso)
    val countdownLabel = when {
        daysLeft == null -> "6-Month Plan"
        daysLeft < 0 -> "Completed Plan"
        daysLeft == 0L -> "TEST TODAY"
        daysLeft == 1L -> "TOMORROW (1 Day Left)"
        else -> "IN $daysLeft DAYS"
    }

    val nextTitle = when {
        nextAssignedTest != null && (nextScheduleTest == null || nextAssignedTest.scheduledDate <= nextScheduleTest.dateIso) ->
            nextAssignedTest.title
        nextScheduleTest != null ->
            "${formatTestKindLabel(nextScheduleTest.testKind)}: ${nextScheduleTest.dateLabel}"
        else -> "6-Month NEET-PG Study Plan"
    }

    val nextSyllabus = when {
        nextAssignedTest != null && (nextScheduleTest == null || nextAssignedTest.scheduledDate <= nextScheduleTest.dateIso) ->
            nextAssignedTest.syllabusNotes.ifBlank { nextAssignedTest.subjectTag }
        nextScheduleTest != null -> nextScheduleTest.mainTopic
        else -> ""
    }

    val readyTestToLaunch = nextAssignedTest ?: assignedTests.firstOrNull {
        nextScheduleTest != null && it.scheduledDate == nextScheduleTest.dateIso
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("next_test_countdown_card")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0D5C63), Color(0xFF1E6091))
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = countdownLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                if (totalSubtopics > 0) {
                    Text(
                        text = "$completedCount / $totalSubtopics checklist",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            Text(
                text = nextTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            if (nextSyllabus.isNotBlank()) {
                Text(
                    text = "Next Test Syllabus: $nextSyllabus",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }

            if (todayStudyDay != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Today / Next Daily Session (${todayStudyDay.dateLabel} • ${todayStudyDay.subject})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDE68A)
                        )
                        Text(
                            text = todayStudyDay.mainTopic,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    }
                }
            }

            if (readyTestToLaunch != null) {
                Button(
                    onClick = { onStartExam(readyTestToLaunch) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start Assigned Test (${readyTestToLaunch.questions.size} MCQs)")
                }
            }
        }
    }
}

@Composable
private fun ScheduleDayBlock(
    day: StudyDay,
    isToday: Boolean,
    matchingAssignedTest: McqTest?,
    completedChecklistKeys: Set<String>,
    onToggleChecklistItem: (String) -> Unit,
    onStartExam: (McqTest) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${day.dateLabel} (${day.dayOfWeek.take(3)})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                if (isToday) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MintContainer
                    ) {
                        Text(
                            text = "TODAY",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnMintContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SubjectChip(text = day.subject)
                if (day.isTestDay || day.plannedMcqs > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (day.isTestDay) ReviewVioletContainer else WarningAmberContainer
                    ) {
                        Text(
                            text = if (day.plannedMcqs > 0) "${day.plannedMcqs} MCQs" else formatTestKindLabel(day.testKind),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (day.isTestDay) OnReviewVioletContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = day.mainTopic,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )

        day.subtopics.forEachIndexed { idx, subtopic ->
            val key = StudyScheduleRepository.checklistItemKey(day.dateIso, idx)
            val checked = key in completedChecklistKeys
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleChecklistItem(key) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggleChecklistItem(key) }
                )
                Text(
                    text = subtopic,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (matchingAssignedTest != null) {
            Button(
                onClick = { onStartExam(matchingAssignedTest) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Start Assigned: ${matchingAssignedTest.title}")
            }
        }
    }
}

private fun formatTestKindLabel(kind: String): String = when (kind.uppercase()) {
    "BASELINE" -> "Baseline Test"
    "WEEKEND" -> "Weekend Test"
    "MONTHLY" -> "Monthly Checkpoint"
    "FINAL" -> "Final Grand Test"
    else -> "Daily Study"
}
