package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BulkMcqParser
import com.example.data.MedPrepRepository
import com.example.data.StudyScheduleRepository
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.model.McqQuestion
import com.example.model.McqTest
import com.example.model.ParsedBulkResult
import com.example.model.ResultVisibility
import com.example.model.StudentProfile
import com.example.model.StudySchedule
import com.example.model.SyncConfig
import com.example.model.TestAttempt
import com.example.model.TestCategory
import com.example.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class ActiveExamState(
    val test: McqTest,
    val currentIndex: Int = 0,
    val selectedAnswers: Map<String, Int> = emptyMap(),
    val markedForReview: Set<String> = emptySet(),
    val visitedIndices: Set<Int> = setOf(0),
    val remainingSeconds: Int = test.durationMinutes * 60,
    val totalDurationSeconds: Int = test.durationMinutes * 60
) {
    val currentQuestion: McqQuestion?
        get() = test.questions.getOrNull(currentIndex)
}

data class SyncUiState(
    val isModalOpen: Boolean = false,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class MedPrepViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val DEFAULT_ADMIN_PIN = "1234"
        const val STUDENT_PIN = "0000"
    }

    private val repository: MedPrepRepository by lazy {
        val db = AppDatabase.getInstance(application)
        val prefs = PreferencesManager(application)
        MedPrepRepository(
            testDao = db.testDao(),
            attemptDao = db.attemptDao(),
            prefs = prefs
        )
    }

    val tests: StateFlow<List<McqTest>> = repository.testsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attempts: StateFlow<List<TestAttempt>> = repository.attemptsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncConfig: StateFlow<SyncConfig> = repository.syncConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyncConfig())

    val adminPin: StateFlow<String> = repository.adminPinFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_ADMIN_PIN)

    val studentProfile: StateFlow<StudentProfile> = repository.studentProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudentProfile())

    val completedChecklistKeys: StateFlow<Set<String>> = repository.completedChecklistKeysFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _studySchedule = MutableStateFlow(StudySchedule())
    val studySchedule: StateFlow<StudySchedule> = _studySchedule.asStateFlow()

    private val _currentRole = MutableStateFlow<UserRole?>(null)
    val currentRole: StateFlow<UserRole?> = _currentRole.asStateFlow()

    private val _pinInput = MutableStateFlow("")
    val pinInput: StateFlow<String> = _pinInput.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _syncUiState = MutableStateFlow(SyncUiState())
    val syncUiState: StateFlow<SyncUiState> = _syncUiState.asStateFlow()

    private val _activeExam = MutableStateFlow<ActiveExamState?>(null)
    val activeExam: StateFlow<ActiveExamState?> = _activeExam.asStateFlow()

    private val _adminFeedback = MutableStateFlow<String?>(null)
    val adminFeedback: StateFlow<String?> = _adminFeedback.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensurePreloadedTestSeeded()
            repository.ensureStudentId()
            val loadedSchedule = withContext(Dispatchers.IO) {
                StudyScheduleRepository.loadFromAssets(getApplication())
            }
            _studySchedule.value = loadedSchedule
            val config = syncConfig.value
            if (config.url.isNotBlank() && config.autoSync) {
                repository.pullFromCloud()
            }
        }
    }

    fun appendPinDigit(digit: Char, onAuthenticated: (UserRole) -> Unit) {
        if (_pinInput.value.length >= 4) return
        _pinError.value = null
        val updated = _pinInput.value + digit
        _pinInput.value = updated
        if (updated.length == 4) {
            verifyPin(updated, onAuthenticated)
        }
    }

    fun backspacePin() {
        _pinError.value = null
        if (_pinInput.value.isNotEmpty()) {
            _pinInput.value = _pinInput.value.dropLast(1)
        }
    }

    fun clearPin() {
        _pinError.value = null
        _pinInput.value = ""
    }

    fun quickSelectHintRole(role: UserRole) {
        _pinError.value = null
        _pinInput.value = ""
    }

    private fun verifyPin(pin: String, onAuthenticated: (UserRole) -> Unit) {
        when (pin) {
            adminPin.value -> {
                _currentRole.value = UserRole.ADMIN
                _pinInput.value = ""
                _pinError.value = null
                refreshFromCloudIfConfigured()
                onAuthenticated(UserRole.ADMIN)
            }
            STUDENT_PIN -> {
                _currentRole.value = UserRole.STUDENT
                _pinInput.value = ""
                _pinError.value = null
                refreshFromCloudIfConfigured()
                onAuthenticated(UserRole.STUDENT)
            }
            else -> {
                _pinError.value = "Invalid PIN. Please enter your 4-digit Admin or Student PIN."
                _pinInput.value = ""
            }
        }
    }

    fun changeAdminPin(currentPin: String, newPin: String, onResult: (Result<Unit>) -> Unit) {
        if (currentPin != adminPin.value) {
            onResult(Result.failure(IllegalArgumentException("Current Admin PIN is incorrect.")))
            return
        }
        viewModelScope.launch {
            val result = repository.updateAdminPin(newPin)
            if (result.isSuccess) {
                _adminFeedback.value = "Admin PIN updated."
            }
            onResult(result)
        }
    }

    fun logout() {
        abandonExam()
        _currentRole.value = null
        _pinInput.value = ""
        _pinError.value = null
    }

    private fun refreshFromCloudIfConfigured() {
        viewModelScope.launch {
            val cfg = syncConfig.value
            if (cfg.url.isNotBlank() && cfg.autoSync) {
                repository.pullFromCloud(cfg.url)
            }
        }
    }

    // ==================== STUDENT PROFILE & SCHEDULE ====================

    fun saveStudentProfile(profile: StudentProfile) {
        viewModelScope.launch {
            repository.saveStudentProfile(profile)
        }
    }

    fun toggleChecklistItem(key: String) {
        viewModelScope.launch {
            repository.toggleChecklistKey(key)
        }
    }

    // ==================== CLOUD SYNC MODAL ====================

    fun openSyncModal() {
        _syncUiState.update {
            it.copy(isModalOpen = true, statusMessage = null, isError = false)
        }
    }

    fun closeSyncModal() {
        _syncUiState.update { it.copy(isModalOpen = false) }
    }

    fun testAndSaveSyncUrl(url: String, autoSync: Boolean) {
        val cleaned = url.trim()
        if (cleaned.isEmpty()) {
            _syncUiState.update {
                it.copy(isError = true, statusMessage = "Enter a valid Firebase Realtime Database URL.")
            }
            return
        }
        viewModelScope.launch {
            _syncUiState.update { it.copy(isBusy = true, statusMessage = null, isError = false) }
            val result = repository.testCloudConnection(cleaned)
            if (result.isSuccess) {
                repository.saveCloudSyncConfig(cleaned, autoSync)
                val syncResult = repository.bidirectionalSync(cleaned)
                if (syncResult.isSuccess) {
                    _syncUiState.update {
                        it.copy(
                            isBusy = false,
                            isError = false,
                            statusMessage = "Connected and synced with Firebase Realtime Database."
                        )
                    }
                } else {
                    _syncUiState.update {
                        it.copy(
                            isBusy = false,
                            isError = true,
                            statusMessage = syncResult.exceptionOrNull()?.message ?: "Connected, but sync failed."
                        )
                    }
                }
            } else {
                _syncUiState.update {
                    it.copy(
                        isBusy = false,
                        isError = true,
                        statusMessage = result.exceptionOrNull()?.message ?: "Connection failed."
                    )
                }
            }
        }
    }

    fun pullFromCloudNow(overrideUrl: String? = null) {
        viewModelScope.launch {
            _syncUiState.update { it.copy(isBusy = true, statusMessage = null, isError = false) }
            val result = repository.pullFromCloud(overrideUrl)
            _syncUiState.update {
                if (result.isSuccess) {
                    it.copy(isBusy = false, isError = false, statusMessage = "Pulled latest tests & results from cloud.")
                } else {
                    it.copy(isBusy = false, isError = true, statusMessage = result.exceptionOrNull()?.message ?: "Pull failed.")
                }
            }
        }
    }

    fun pushToCloudNow(overrideUrl: String? = null) {
        viewModelScope.launch {
            _syncUiState.update { it.copy(isBusy = true, statusMessage = null, isError = false) }
            val result = repository.pushToCloud(overrideUrl)
            _syncUiState.update {
                if (result.isSuccess) {
                    it.copy(isBusy = false, isError = false, statusMessage = "Pushed local tests & scorecards to cloud.")
                } else {
                    it.copy(isBusy = false, isError = true, statusMessage = result.exceptionOrNull()?.message ?: "Push failed.")
                }
            }
        }
    }

    fun setAutoSync(enabled: Boolean) {
        viewModelScope.launch {
            repository.saveCloudSyncConfig(syncConfig.value.url, enabled)
        }
    }

    fun disconnectCloudSync() {
        viewModelScope.launch {
            repository.clearCloudSync()
            _syncUiState.update {
                it.copy(isBusy = false, isError = false, statusMessage = "Disconnected. Switched to Local Storage only.")
            }
        }
    }

    // ==================== ADMIN ACTIONS ====================

    fun parseBulkQuestions(rawText: String, defaultSubject: String): ParsedBulkResult {
        return BulkMcqParser.parse(rawText, defaultSubject)
    }

    fun saveTest(
        existingId: String?,
        title: String,
        subjectTag: String,
        durationMinutes: Int,
        isAssigned: Boolean,
        resultVisibility: ResultVisibility,
        testCategory: TestCategory,
        scheduledDate: String,
        syllabusNotes: String,
        questions: List<McqQuestion>,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val test = McqTest(
                id = existingId ?: UUID.randomUUID().toString(),
                title = title.trim(),
                subjectTag = subjectTag.trim().ifEmpty { "Mixed" },
                durationMinutes = durationMinutes.coerceIn(5, 300),
                isAssigned = isAssigned,
                createdAt = System.currentTimeMillis(),
                questions = questions,
                resultVisibility = resultVisibility,
                testCategory = testCategory,
                scheduledDate = scheduledDate.trim(),
                syllabusNotes = syllabusNotes.trim()
            )
            repository.saveTest(test)
            _adminFeedback.value = "Saved \"${test.title}\" (${questions.size} MCQs)"
            onSaved()
        }
    }

    fun updateAttemptVisibility(attemptId: String, visibility: ResultVisibility) {
        viewModelScope.launch {
            repository.updateAttemptVisibility(attemptId, visibility)
            _adminFeedback.value = "Student access set to: ${visibility.label}"
        }
    }

    fun updateTestVisibility(testId: String, visibility: ResultVisibility) {
        viewModelScope.launch {
            repository.updateTestVisibility(testId, visibility)
        }
    }

    fun toggleTestAssigned(testId: String, assigned: Boolean) {
        viewModelScope.launch {
            repository.toggleAssign(testId, assigned)
        }
    }

    fun deleteTest(testId: String) {
        viewModelScope.launch {
            repository.deleteTest(testId)
            _adminFeedback.value = "Test deleted."
        }
    }

    fun restorePreloadedTest() {
        viewModelScope.launch {
            repository.restorePreloadedWeek4()
            _adminFeedback.value = "Week 4 Cumulative Test restored."
        }
    }

    fun clearAdminFeedback() {
        _adminFeedback.value = null
    }

    // ==================== STUDENT CBT EXAM ENGINE ====================

    fun startExam(test: McqTest) {
        timerJob?.cancel()
        val totalSeconds = (test.durationMinutes.coerceAtLeast(1)) * 60
        _activeExam.value = ActiveExamState(
            test = test,
            currentIndex = 0,
            selectedAnswers = emptyMap(),
            markedForReview = emptySet(),
            visitedIndices = setOf(0),
            remainingSeconds = totalSeconds,
            totalDurationSeconds = totalSeconds
        )
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeExam.value ?: break
                if (current.remainingSeconds <= 1) {
                    _activeExam.update { it?.copy(remainingSeconds = 0) }
                    break
                } else {
                    _activeExam.update { it?.copy(remainingSeconds = it.remainingSeconds - 1) }
                }
            }
        }
    }

    fun selectOption(questionId: String, optionIndex: Int) {
        _activeExam.update { state ->
            state?.copy(selectedAnswers = state.selectedAnswers + (questionId to optionIndex))
        }
    }

    fun clearResponse(questionId: String) {
        _activeExam.update { state ->
            state?.copy(selectedAnswers = state.selectedAnswers - questionId)
        }
    }

    fun toggleMarkForReview(questionId: String) {
        _activeExam.update { state ->
            state?.let {
                val updated = if (questionId in it.markedForReview) {
                    it.markedForReview - questionId
                } else {
                    it.markedForReview + questionId
                }
                it.copy(markedForReview = updated)
            }
        }
    }

    fun jumpToQuestion(index: Int) {
        _activeExam.update { state ->
            state?.let {
                val clamped = index.coerceIn(0, (it.test.questions.size - 1).coerceAtLeast(0))
                it.copy(
                    currentIndex = clamped,
                    visitedIndices = it.visitedIndices + clamped
                )
            }
        }
    }

    fun nextQuestion() {
        val current = _activeExam.value ?: return
        if (current.currentIndex < current.test.questions.lastIndex) {
            jumpToQuestion(current.currentIndex + 1)
        }
    }

    fun previousQuestion() {
        val current = _activeExam.value ?: return
        if (current.currentIndex > 0) {
            jumpToQuestion(current.currentIndex - 1)
        }
    }

    fun submitActiveExam(onSubmitted: (attemptId: String) -> Unit) {
        val exam = _activeExam.value ?: return
        timerJob?.cancel()
        timerJob = null

        var correct = 0
        var incorrect = 0
        var unattempted = 0

        exam.test.questions.forEach { q ->
            val chosen = exam.selectedAnswers[q.id]
            when {
                chosen == null -> unattempted++
                chosen == q.correctIndex -> correct++
                else -> incorrect++
            }
        }

        val score = (correct * 4) - incorrect
        val maxScore = exam.test.questions.size * 4
        val timeSpent = (exam.totalDurationSeconds - exam.remainingSeconds).coerceAtLeast(0)
        val attemptId = UUID.randomUUID().toString()

        _activeExam.value = null
        viewModelScope.launch {
            val profile = repository.ensureStudentId()
            val attempt = TestAttempt(
                id = attemptId,
                testId = exam.test.id,
                testTitle = exam.test.title,
                subjectTag = exam.test.subjectTag,
                submittedAt = System.currentTimeMillis(),
                timeSpentSeconds = timeSpent,
                totalQuestions = exam.test.questions.size,
                correctCount = correct,
                incorrectCount = incorrect,
                unattemptedCount = unattempted,
                score = score,
                maxScore = maxScore,
                answers = exam.selectedAnswers,
                markedForReview = exam.markedForReview.toList(),
                questionsSnapshot = exam.test.questions,
                resultVisibility = exam.test.resultVisibility,
                studentId = profile.studentId,
                studentName = profile.name,
                studentSection = profile.section,
                studentState = profile.state,
                studentRollNumber = profile.rollNumber,
                studentPhotoBase64 = profile.photoBase64
            )
            repository.submitAttempt(attempt)
            onSubmitted(attemptId)
        }
    }

    fun abandonExam() {
        timerJob?.cancel()
        timerJob = null
        _activeExam.value = null
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
