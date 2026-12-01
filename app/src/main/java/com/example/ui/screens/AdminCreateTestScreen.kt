package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BulkMcqParser
import com.example.model.McqQuestion
import com.example.model.McqTest
import com.example.model.ParsedBulkResult
import com.example.model.ResultVisibility
import com.example.model.StudyDay
import com.example.model.StudySchedule
import com.example.model.TestCategory
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.WarningAmberContainer
import java.util.UUID

private val QUICK_SUBJECT_TAGS = listOf(
    "ENT",
    "Ophthalmology",
    "PSM",
    "Forensic Medicine",
    "Medicine",
    "Surgery",
    "OBG",
    "Pediatrics",
    "Mixed"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminCreateTestScreen(
    existingTest: McqTest?,
    studySchedule: StudySchedule,
    onParseBulk: (String, String) -> ParsedBulkResult,
    onSaveTest: (
        existingId: String?,
        title: String,
        subjectTag: String,
        durationMinutes: Int,
        isAssigned: Boolean,
        resultVisibility: ResultVisibility,
        testCategory: TestCategory,
        scheduledDate: String,
        syllabusNotes: String,
        questions: List<McqQuestion>
    ) -> Unit,
    onBack: () -> Unit
) {
    var title by remember(existingTest) { mutableStateOf(existingTest?.title ?: "") }
    var subjectTag by remember(existingTest) { mutableStateOf(existingTest?.subjectTag ?: "Mixed") }
    var durationInput by remember(existingTest) { mutableStateOf((existingTest?.durationMinutes ?: 60).toString()) }
    var isAssigned by remember(existingTest) { mutableStateOf(existingTest?.isAssigned ?: true) }
    var resultVisibility by remember(existingTest) {
        mutableStateOf(existingTest?.resultVisibility ?: ResultVisibility.HIDDEN)
    }
    var testCategory by remember(existingTest) {
        mutableStateOf(existingTest?.testCategory ?: TestCategory.WEEKEND)
    }
    var scheduledDate by remember(existingTest) { mutableStateOf(existingTest?.scheduledDate ?: "") }
    var syllabusNotes by remember(existingTest) { mutableStateOf(existingTest?.syllabusNotes ?: "") }
    var showSchedulePicker by remember { mutableStateOf(false) }

    var bulkInput by remember { mutableStateOf("") }
    var parserWarnings by remember { mutableStateOf<List<String>>(emptyList()) }
    var parserBanner by remember { mutableStateOf<String?>(null) }

    val questions = remember(existingTest) {
        mutableStateListOf<McqQuestion>().apply {
            if (existingTest != null) addAll(existingTest.questions)
        }
    }

    var editingQuestionIndex by remember { mutableStateOf<Int?>(null) }
    var showAddQuestionDialog by remember { mutableStateOf(false) }

    val parsedDuration = durationInput.toIntOrNull()?.coerceIn(5, 300) ?: 60
    val canSave = title.isNotBlank() && questions.isNotEmpty()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Text(
                        text = if (existingTest == null) "Create MCQ Test" else "Edit MCQ Test",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${questions.size} MCQs ready",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "${parsedDuration}m • ${if (isAssigned) "Assigned to Student" else "Saved as Draft"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            onSaveTest(
                                existingTest?.id,
                                title,
                                subjectTag,
                                parsedDuration,
                                isAssigned,
                                resultVisibility,
                                testCategory,
                                scheduledDate,
                                syllabusNotes,
                                questions.toList()
                            )
                        },
                        enabled = canSave,
                        modifier = Modifier.testTag("save_test_button")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Test")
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Metadata card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Test Details",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (studySchedule.weeks.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { showSchedulePicker = true },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("pick_from_schedule_button")
                                    ) {
                                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Fill from 6-Mo Plan", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("Test Title *") },
                                placeholder = { Text("e.g., ENT & Ophthal Grand Revision") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("test_title_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = subjectTag,
                                    onValueChange = { subjectTag = it },
                                    label = { Text("Subject Tag") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.6f)
                                        .testTag("subject_tag_input")
                                )
                                OutlinedTextField(
                                    value = durationInput,
                                    onValueChange = { input ->
                                        durationInput = input.filter { it.isDigit() }.take(3)
                                    },
                                    label = { Text("Timer (min)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("duration_input")
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                QUICK_SUBJECT_TAGS.forEach { tag ->
                                    FilterChip(
                                        selected = subjectTag.equals(tag, ignoreCase = true),
                                        onClick = { subjectTag = tag },
                                        label = { Text(tag) }
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Test Schedule Type",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TestCategory.entries.forEach { cat ->
                                        FilterChip(
                                            selected = testCategory == cat,
                                            onClick = { testCategory = cat },
                                            label = { Text(cat.label) }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = scheduledDate,
                                    onValueChange = { scheduledDate = it },
                                    label = { Text("Scheduled Date") },
                                    placeholder = { Text("YYYY-MM-DD") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = syllabusNotes,
                                    onValueChange = { syllabusNotes = it },
                                    label = { Text("Syllabus Focus") },
                                    placeholder = { Text("e.g., Weeks 1–4") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Assign to Student Immediately",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Visible in Student Portal when enabled",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = isAssigned,
                                    onCheckedChange = { isAssigned = it }
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Student Result Release",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Control whether students see marks only, full answer key, or wait for Admin release",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ResultVisibility.entries.forEach { mode ->
                                        FilterChip(
                                            selected = resultVisibility == mode,
                                            onClick = { resultVisibility = mode },
                                            label = { Text(mode.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bulk Question Paste Parser Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Bulk Paste / PDF Paper Parser",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Copy-paste your whole PDF paper (supports inline A)..B).. options & end-of-paper Answer Key)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = { bulkInput = BulkMcqParser.SAMPLE_BULK_TEXT }
                                ) {
                                    Text("Load Sample")
                                }
                            }

                            OutlinedTextField(
                                value = bulkInput,
                                onValueChange = { bulkInput = it },
                                label = { Text("Paste whole test paper or MCQs here") },
                                placeholder = {
                                    Text("1. Question stem...\nA) Option 1  B) Option 2\nC) Option 3  D) Option 4\nAns: B\nExp: Explanation...\n\nOr put an 'Answer Key' section at the bottom: 1. B  2. C")
                                },
                                minLines = 6,
                                maxLines = 12,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_paste_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val result = onParseBulk(bulkInput, subjectTag)
                                        if (result.questions.isNotEmpty()) {
                                            questions.addAll(result.questions)
                                            bulkInput = ""
                                            parserBanner = "Added ${result.questions.size} parsed MCQs."
                                        } else {
                                            parserBanner = "No complete MCQs found. Check format (stem + A-D)."
                                        }
                                        parserWarnings = result.warnings
                                    },
                                    enabled = bulkInput.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("parse_questions_button")
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Parse & Append")
                                }
                                OutlinedButton(
                                    onClick = { showAddQuestionDialog = true }
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Type 1 MCQ")
                                }
                            }

                            parserBanner?.let { msg ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MintContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnMintContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (parserWarnings.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = WarningAmberContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        parserWarnings.forEach { warning ->
                                            Text(
                                                text = "• $warning",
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

                // Parsed Questions List Header
                item {
                    Text(
                        text = "Questions (${questions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                itemsIndexed(questions, key = { _, q -> q.id }) { index, q ->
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
                                Text(
                                    text = "Q${index + 1} • Ans: ${'A' + q.correctIndex}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row {
                                    IconButton(onClick = { editingQuestionIndex = index }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit question")
                                    }
                                    IconButton(onClick = { questions.removeAt(index) }) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove question",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                            Text(
                                text = q.stem,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            q.options.forEachIndexed { optIdx, optText ->
                                val isCorrect = optIdx == q.correctIndex
                                Text(
                                    text = "${'A' + optIdx}) $optText",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCorrect) MintAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (q.explanation.isNotBlank()) {
                                Text(
                                    text = "Exp: ${q.explanation}",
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

    if (showAddQuestionDialog) {
        QuestionEditorDialog(
            initial = null,
            defaultSubject = subjectTag,
            onDismiss = { showAddQuestionDialog = false },
            onSave = { newQ ->
                questions.add(newQ)
                showAddQuestionDialog = false
            }
        )
    }

    editingQuestionIndex?.let { idx ->
        val existingQ = questions.getOrNull(idx)
        if (existingQ != null) {
            QuestionEditorDialog(
                initial = existingQ,
                defaultSubject = subjectTag,
                onDismiss = { editingQuestionIndex = null },
                onSave = { updated ->
                    questions[idx] = updated
                    editingQuestionIndex = null
                }
            )
        }
    }

    if (showSchedulePicker) {
        ScheduleDayPickerDialog(
            studySchedule = studySchedule,
            onDismiss = { showSchedulePicker = false },
            onSelectDay = { weekLabel, day ->
                testCategory = when (day.testKind.uppercase()) {
                    "WEEKEND", "WEEKEND_TEST", "BASELINE" -> TestCategory.WEEKEND
                    "MONTHLY", "MONTHLY_CHECKPOINT" -> TestCategory.MONTHLY
                    "FINAL", "FINAL_EXAM", "GRAND_TEST" -> TestCategory.GRAND
                    else -> TestCategory.DAILY
                }
                if (title.isBlank() || existingTest == null) {
                    title = if (day.isTestDay) {
                        "${day.mainTopic} (${day.dateLabel})"
                    } else {
                        "Daily MCQ Drill: ${day.subject} (${day.dateLabel})"
                    }
                }
                subjectTag = day.subject.ifBlank { "Mixed" }
                scheduledDate = day.dateIso
                syllabusNotes = buildString {
                    append("$weekLabel • ${day.mainTopic}")
                    if (day.subtopics.isNotEmpty()) {
                        append(" — ${day.subtopics.take(3).joinToString(", ")}")
                    }
                }
                if (day.plannedMcqs > 0) {
                    durationInput = day.plannedMcqs.coerceIn(15, 210).toString()
                }
                showSchedulePicker = false
            }
        )
    }
}

@Composable
private fun ScheduleDayPickerDialog(
    studySchedule: StudySchedule,
    onDismiss: () -> Unit,
    onSelectDay: (weekLabel: String, day: StudyDay) -> Unit
) {
    var onlyTestDays by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pick from 6-Month Plan",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = studySchedule.dateRange.ifBlank { "26-Week Study & Test Calendar" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close picker")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = onlyTestDays,
                        onClick = { onlyTestDays = true },
                        label = { Text("Weekend / Grand Tests") }
                    )
                    FilterChip(
                        selected = !onlyTestDays,
                        onClick = { onlyTestDays = false },
                        label = { Text("All 181 Days") }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val flatEntries = remember(studySchedule, onlyTestDays) {
                    studySchedule.weeks.flatMap { week ->
                        week.days
                            .filter { !onlyTestDays || it.isTestDay }
                            .map { day -> week.label to day }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(flatEntries, key = { _, item -> item.second.dateIso }) { _, (weekLabel, day) ->
                        Surface(
                            onClick = { onSelectDay(weekLabel, day) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (day.isTestDay) MintContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${day.dateLabel} (${day.dayOfWeek}) • $weekLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (day.plannedMcqs > 0) {
                                        Text(
                                            text = "${day.plannedMcqs} MCQs",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnMintContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = "${day.subject}: ${day.mainTopic}",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (day.subtopics.isNotEmpty()) {
                                    Text(
                                        text = day.subtopics.take(3).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
private fun QuestionEditorDialog(
    initial: McqQuestion?,
    defaultSubject: String,
    onDismiss: () -> Unit,
    onSave: (McqQuestion) -> Unit
) {
    var stem by remember { mutableStateOf(initial?.stem ?: "") }
    var optA by remember { mutableStateOf(initial?.options?.getOrNull(0) ?: "") }
    var optB by remember { mutableStateOf(initial?.options?.getOrNull(1) ?: "") }
    var optC by remember { mutableStateOf(initial?.options?.getOrNull(2) ?: "") }
    var optD by remember { mutableStateOf(initial?.options?.getOrNull(3) ?: "") }
    var correctIdx by remember { mutableIntStateOf(initial?.correctIndex ?: 0) }
    var explanation by remember { mutableStateOf(initial?.explanation ?: "") }

    val isValid = stem.isNotBlank() && optA.isNotBlank() && optB.isNotBlank() && optC.isNotBlank() && optD.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add MCQ" else "Edit MCQ") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(
                        value = stem,
                        onValueChange = { stem = it },
                        label = { Text("Question Stem *") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A *") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B *") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C *") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D *") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Text("Correct Answer", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("A", "B", "C", "D").forEachIndexed { i, label ->
                            FilterChip(
                                selected = correctIdx == i,
                                onClick = { correctIdx = i },
                                label = { Text(label) }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = explanation,
                        onValueChange = { explanation = it },
                        label = { Text("Clinical Explanation (Optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        McqQuestion(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            stem = stem.trim(),
                            options = listOf(optA.trim(), optB.trim(), optC.trim(), optD.trim()),
                            correctIndex = correctIdx,
                            explanation = explanation.trim(),
                            subject = initial?.subject?.ifBlank { defaultSubject } ?: defaultSubject
                        )
                    )
                },
                enabled = isValid
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
