package com.example.data

import com.example.data.local.AttemptDao
import com.example.data.local.AttemptEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.TestDao
import com.example.data.local.TestEntity
import com.example.data.sync.FirebaseRtdbSyncClient
import com.example.model.McqTest
import com.example.model.ResultVisibility
import com.example.model.StudentProfile
import com.example.model.SyncConfig
import com.example.model.SyncPayload
import com.example.model.TestAttempt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MedPrepRepository(
    private val testDao: TestDao,
    private val attemptDao: AttemptDao,
    private val prefs: PreferencesManager,
    private val syncClient: FirebaseRtdbSyncClient = FirebaseRtdbSyncClient()
) {
    val testsFlow: Flow<List<McqTest>> = testDao.observeAllTests().map { list ->
        list.map { it.toDomain() }
    }

    val attemptsFlow: Flow<List<TestAttempt>> = attemptDao.observeAllAttempts().map { list ->
        list.map { it.toDomain() }
    }

    val syncConfigFlow: Flow<SyncConfig> = prefs.syncConfigFlow
    val adminPinFlow: Flow<String> = prefs.adminPinFlow
    val studentProfileFlow: Flow<StudentProfile> = prefs.studentProfileFlow
    val completedChecklistKeysFlow: Flow<Set<String>> = prefs.completedChecklistKeysFlow

    suspend fun ensureStudentId(): StudentProfile = prefs.getOrCreateStudentProfile()

    suspend fun saveStudentProfile(profile: StudentProfile) = prefs.saveStudentProfile(profile)

    suspend fun toggleChecklistKey(key: String) = prefs.toggleChecklistKey(key)

    suspend fun updateAdminPin(newPin: String): Result<Unit> = runCatching {
        require(newPin.length == 4 && newPin.all { it.isDigit() } && newPin != "0000") {
            "Admin PIN must be 4 digits and cannot match Student PIN (0000)."
        }
        prefs.setAdminPin(newPin)
        syncMutation { prefs.setAdminPin(newPin) }
    }

    suspend fun ensurePreloadedTestSeeded() {
        if (!prefs.hasSeededWeek4()) {
            testDao.upsertTest(TestEntity.fromDomain(PreloadedData.week4Test))
            prefs.markWeek4Seeded()
        }
    }

    suspend fun restorePreloadedWeek4(): Result<Unit> = runCatching {
        prefs.removeDeletedTestId(PreloadedData.week4Test.id)
        testDao.upsertTest(TestEntity.fromDomain(PreloadedData.week4Test))
        syncMutation {
            prefs.removeDeletedTestId(PreloadedData.week4Test.id)
            testDao.upsertTest(TestEntity.fromDomain(PreloadedData.week4Test))
        }
    }

    suspend fun saveTest(test: McqTest): Result<Unit> = runCatching {
        prefs.removeDeletedTestId(test.id)
        testDao.upsertTest(TestEntity.fromDomain(test))
        syncMutation {
            prefs.removeDeletedTestId(test.id)
            testDao.upsertTest(TestEntity.fromDomain(test))
        }
    }

    suspend fun toggleAssign(testId: String, assigned: Boolean): Result<Unit> = runCatching {
        testDao.updateAssigned(testId, assigned)
        syncMutation { testDao.updateAssigned(testId, assigned) }
    }

    suspend fun deleteTest(testId: String): Result<Unit> = runCatching {
        prefs.addDeletedTestId(testId)
        testDao.deleteTestById(testId)
        maybeAutoPush()
    }

    suspend fun submitAttempt(attempt: TestAttempt): Result<Unit> = runCatching {
        attemptDao.upsertAttempt(AttemptEntity.fromDomain(attempt))
        syncMutation { attemptDao.upsertAttempt(AttemptEntity.fromDomain(attempt)) }
    }

    suspend fun updateAttemptVisibility(attemptId: String, visibility: ResultVisibility): Result<Unit> = runCatching {
        attemptDao.updateAttemptVisibility(attemptId, visibility.name)
        syncMutation { attemptDao.updateAttemptVisibility(attemptId, visibility.name) }
    }

    suspend fun updateTestVisibility(testId: String, visibility: ResultVisibility): Result<Unit> = runCatching {
        testDao.updateTestVisibility(testId, visibility.name)
        syncMutation { testDao.updateTestVisibility(testId, visibility.name) }
    }

    suspend fun saveCloudSyncConfig(url: String, autoSync: Boolean) {
        prefs.setCloudSyncUrl(url)
        prefs.setAutoSync(autoSync)
    }

    suspend fun clearCloudSync() {
        prefs.setCloudSyncUrl("")
        prefs.setLastSyncedAt(0L)
    }

    suspend fun testCloudConnection(url: String): Result<Unit> {
        return syncClient.testConnection(url)
    }

    suspend fun pushToCloud(overrideUrl: String? = null): Result<Unit> {
        val config = prefs.getSyncConfig()
        val url = overrideUrl?.trim()?.takeIf { it.isNotEmpty() } ?: config.url
        if (url.isBlank()) return Result.failure(IllegalStateException("Cloud Sync URL is empty."))

        val localTests = testDao.getAllTestsOnce().map { it.toDomain() }
        val localAttempts = attemptDao.getAllAttemptsOnce().map { it.toDomain() }
        val deletedIds = prefs.getDeletedTestIds().toList()

        val payload = SyncPayload(
            tests = localTests,
            attempts = localAttempts,
            deletedTestIds = deletedIds,
            adminPin = prefs.getAdminPin(),
            updatedAt = System.currentTimeMillis()
        )
        return syncClient.pushPayload(url, payload).onSuccess {
            prefs.setLastSyncedAt(System.currentTimeMillis())
        }
    }

    suspend fun pullFromCloud(overrideUrl: String? = null): Result<Unit> {
        val config = prefs.getSyncConfig()
        val url = overrideUrl?.trim()?.takeIf { it.isNotEmpty() } ?: config.url
        if (url.isBlank()) return Result.failure(IllegalStateException("Cloud Sync URL is empty."))

        return syncClient.pullPayload(url).map { remote ->
            val localTests = testDao.getAllTestsOnce().map { it.toDomain() }.associateBy { it.id }
            val localAttempts = attemptDao.getAllAttemptsOnce().map { it.toDomain() }.associateBy { it.id }
            val localDeleted = prefs.getDeletedTestIds()
            val mergedDeleted = localDeleted + remote.deletedTestIds.toSet()

            prefs.mergeDeletedTestIds(mergedDeleted)

            // Merge tests (remote wins on shared IDs, deleted IDs removed)
            val mergedTests = (localTests + remote.tests.associateBy { it.id })
                .filterKeys { it !in mergedDeleted }
                .values
                .toList()

            mergedDeleted.forEach { deletedId ->
                testDao.deleteTestById(deletedId)
            }
            if (mergedTests.isNotEmpty()) {
                testDao.upsertTests(mergedTests.map { TestEntity.fromDomain(it) })
            }

            // Merge attempts (union by ID)
            val mergedAttempts = (localAttempts + remote.attempts.associateBy { it.id }).values.toList()
            if (mergedAttempts.isNotEmpty()) {
                attemptDao.upsertAttempts(mergedAttempts.map { AttemptEntity.fromDomain(it) })
            }

            val remotePin = remote.adminPin
            if (!remotePin.isNullOrBlank() && remotePin.length == 4 && remotePin.all { it.isDigit() } && remotePin != "0000") {
                prefs.setAdminPin(remotePin)
            }

            prefs.setLastSyncedAt(System.currentTimeMillis())
        }
    }

    suspend fun bidirectionalSync(overrideUrl: String? = null): Result<Unit> {
        val pullResult = pullFromCloud(overrideUrl)
        if (pullResult.isFailure) return pullResult
        return pushToCloud(overrideUrl)
    }

    private suspend fun maybeAutoPush() {
        val config = prefs.getSyncConfig()
        if (config.autoSync && config.url.isNotBlank()) {
            bidirectionalSync(config.url)
        }
    }

    private suspend fun syncMutation(reapplyLocalChange: suspend () -> Unit) {
        val config = prefs.getSyncConfig()
        if (config.autoSync && config.url.isNotBlank()) {
            val pullResult = pullFromCloud(config.url)
            reapplyLocalChange()
            if (pullResult.isSuccess) {
                pushToCloud(config.url)
            }
        }
    }
}
