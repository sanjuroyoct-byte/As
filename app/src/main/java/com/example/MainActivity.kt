package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.model.UserRole
import com.example.ui.components.CloudSyncModal
import com.example.ui.screens.AdminCreateTestScreen
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.AdminTestPreviewScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ResultBreakdownScreen
import com.example.ui.screens.StudentExamScreen
import com.example.ui.screens.StudentPortalScreen
import com.example.ui.theme.MedPrepTheme
import com.example.viewmodel.MedPrepViewModel

object Routes {
    const val LOGIN = "login"
    const val ADMIN_PORTAL = "admin_portal"
    const val ADMIN_CREATE_TEST = "admin_create_test"
    const val ADMIN_EDIT_TEST = "admin_edit_test/{testId}"
    const val ADMIN_PREVIEW_TEST = "admin_preview_test/{testId}"
    const val STUDENT_PORTAL = "student_portal"
    const val STUDENT_EXAM = "student_exam"
    const val RESULT_BREAKDOWN = "result_breakdown/{attemptId}?focusWrong={focusWrong}"

    fun editTest(testId: String) = "admin_edit_test/$testId"
    fun previewTest(testId: String) = "admin_preview_test/$testId"
    fun resultBreakdown(attemptId: String, focusWrong: Boolean = false) =
        "result_breakdown/$attemptId?focusWrong=$focusWrong"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MedPrepTheme {
                MedPrepApp()
            }
        }
    }
}

@Composable
fun MedPrepApp(viewModel: MedPrepViewModel = viewModel()) {
    val navController = rememberNavController()

    val tests by viewModel.tests.collectAsStateWithLifecycle()
    val attempts by viewModel.attempts.collectAsStateWithLifecycle()
    val syncConfig by viewModel.syncConfig.collectAsStateWithLifecycle()
    val syncUiState by viewModel.syncUiState.collectAsStateWithLifecycle()
    val pinInput by viewModel.pinInput.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val activeExam by viewModel.activeExam.collectAsStateWithLifecycle()
    val adminFeedback by viewModel.adminFeedback.collectAsStateWithLifecycle()
    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()
    val studentProfile by viewModel.studentProfile.collectAsStateWithLifecycle()
    val studySchedule by viewModel.studySchedule.collectAsStateWithLifecycle()
    val completedChecklistKeys by viewModel.completedChecklistKeys.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(
                pinInput = pinInput,
                pinError = pinError,
                syncConfig = syncConfig,
                onDigitClick = { digit ->
                    viewModel.appendPinDigit(digit) { role ->
                        val dest = if (role == UserRole.ADMIN) Routes.ADMIN_PORTAL else Routes.STUDENT_PORTAL
                        navController.navigate(dest) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    }
                },
                onBackspaceClick = { viewModel.backspacePin() },
                onClearClick = { viewModel.clearPin() },
                onOpenSyncModal = { viewModel.openSyncModal() }
            )
        }

        composable(Routes.ADMIN_PORTAL) {
            AdminPortalScreen(
                tests = tests,
                attempts = attempts,
                syncConfig = syncConfig,
                feedbackMessage = adminFeedback,
                onClearFeedback = { viewModel.clearAdminFeedback() },
                onCreateTest = { navController.navigate(Routes.ADMIN_CREATE_TEST) },
                onEditTest = { testId -> navController.navigate(Routes.editTest(testId)) },
                onPreviewTest = { testId -> navController.navigate(Routes.previewTest(testId)) },
                onToggleAssign = { testId, assigned -> viewModel.toggleTestAssigned(testId, assigned) },
                onDeleteTest = { testId -> viewModel.deleteTest(testId) },
                onRestorePreloaded = { viewModel.restorePreloadedTest() },
                onOpenAttemptBreakdown = { attemptId ->
                    navController.navigate(Routes.resultBreakdown(attemptId))
                },
                onUpdateAttemptVisibility = { attemptId, visibility ->
                    viewModel.updateAttemptVisibility(attemptId, visibility)
                },
                onOpenSyncModal = { viewModel.openSyncModal() },
                onChangeAdminPin = { curr, next, cb -> viewModel.changeAdminPin(curr, next, cb) },
                onLogout = {
                    viewModel.logout()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.ADMIN_CREATE_TEST) {
            AdminCreateTestScreen(
                existingTest = null,
                studySchedule = studySchedule,
                onParseBulk = { raw, subj -> viewModel.parseBulkQuestions(raw, subj) },
                onSaveTest = { existingId, title, subjectTag, duration, assigned, visibility, category, schedDate, syllNotes, qs ->
                    viewModel.saveTest(
                        existingId = existingId,
                        title = title,
                        subjectTag = subjectTag,
                        durationMinutes = duration,
                        isAssigned = assigned,
                        resultVisibility = visibility,
                        testCategory = category,
                        scheduledDate = schedDate,
                        syllabusNotes = syllNotes,
                        questions = qs
                    ) {
                        navController.popBackStack()
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.ADMIN_EDIT_TEST,
            arguments = listOf(navArgument("testId") { type = NavType.StringType })
        ) { backStackEntry ->
            val testId = backStackEntry.arguments?.getString("testId")
            val targetTest = tests.firstOrNull { it.id == testId }
            AdminCreateTestScreen(
                existingTest = targetTest,
                studySchedule = studySchedule,
                onParseBulk = { raw, subj -> viewModel.parseBulkQuestions(raw, subj) },
                onSaveTest = { existingId, title, subjectTag, duration, assigned, visibility, category, schedDate, syllNotes, qs ->
                    viewModel.saveTest(
                        existingId = existingId,
                        title = title,
                        subjectTag = subjectTag,
                        durationMinutes = duration,
                        isAssigned = assigned,
                        resultVisibility = visibility,
                        testCategory = category,
                        scheduledDate = schedDate,
                        syllabusNotes = syllNotes,
                        questions = qs
                    ) {
                        navController.popBackStack()
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.ADMIN_PREVIEW_TEST,
            arguments = listOf(navArgument("testId") { type = NavType.StringType })
        ) { backStackEntry ->
            val testId = backStackEntry.arguments?.getString("testId")
            val targetTest = tests.firstOrNull { it.id == testId }
            AdminTestPreviewScreen(
                test = targetTest,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.STUDENT_PORTAL) {
            StudentPortalScreen(
                assignedTests = tests.filter { it.isAssigned },
                attempts = attempts,
                syncConfig = syncConfig,
                studentProfile = studentProfile,
                studySchedule = studySchedule,
                completedChecklistKeys = completedChecklistKeys,
                onSaveStudentProfile = { viewModel.saveStudentProfile(it) },
                onToggleChecklistItem = { viewModel.toggleChecklistItem(it) },
                onStartExam = { test ->
                    viewModel.startExam(test)
                    navController.navigate(Routes.STUDENT_EXAM)
                },
                onOpenAttemptBreakdown = { attemptId, focusWrong ->
                    navController.navigate(Routes.resultBreakdown(attemptId, focusWrong))
                },
                onOpenSyncModal = { viewModel.openSyncModal() },
                onLogout = {
                    viewModel.logout()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.STUDENT_EXAM) {
            StudentExamScreen(
                examState = activeExam,
                onSelectOption = { qId, optIdx -> viewModel.selectOption(qId, optIdx) },
                onClearResponse = { qId -> viewModel.clearResponse(qId) },
                onToggleMarkForReview = { qId -> viewModel.toggleMarkForReview(qId) },
                onJumpToQuestion = { index -> viewModel.jumpToQuestion(index) },
                onPrevious = { viewModel.previousQuestion() },
                onNext = { viewModel.nextQuestion() },
                onSubmitExam = {
                    viewModel.submitActiveExam { attemptId ->
                        navController.navigate(Routes.resultBreakdown(attemptId)) {
                            popUpTo(Routes.STUDENT_EXAM) { inclusive = true }
                        }
                    }
                },
                onAbandonExam = {
                    viewModel.abandonExam()
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Routes.RESULT_BREAKDOWN,
            arguments = listOf(
                navArgument("attemptId") { type = NavType.StringType },
                navArgument("focusWrong") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val attemptId = backStackEntry.arguments?.getString("attemptId")
            val focusWrong = backStackEntry.arguments?.getBoolean("focusWrong") ?: false
            val attempt = attempts.firstOrNull { it.id == attemptId }
            ResultBreakdownScreen(
                attempt = attempt,
                allAttempts = attempts,
                isAdminView = currentRole == UserRole.ADMIN,
                initialFilterIncorrect = focusWrong,
                onBack = { navController.popBackStack() }
            )
        }
    }

    if (syncUiState.isModalOpen) {
        CloudSyncModal(
            syncConfig = syncConfig,
            syncUiState = syncUiState,
            onDismiss = { viewModel.closeSyncModal() },
            onTestAndSave = { url, auto -> viewModel.testAndSaveSyncUrl(url, auto) },
            onPullNow = { url -> viewModel.pullFromCloudNow(url) },
            onPushNow = { url -> viewModel.pushToCloudNow(url) },
            onToggleAutoSync = { enabled -> viewModel.setAutoSync(enabled) },
            onDisconnect = { viewModel.disconnectCloudSync() }
        )
    }
}
