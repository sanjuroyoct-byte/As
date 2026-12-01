package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TestDao {
    @Query("SELECT * FROM tests ORDER BY createdAt DESC")
    fun observeAllTests(): Flow<List<TestEntity>>

    @Query("SELECT * FROM tests ORDER BY createdAt DESC")
    suspend fun getAllTestsOnce(): List<TestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTest(test: TestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTests(tests: List<TestEntity>)

    @Query("UPDATE tests SET isAssigned = :assigned WHERE id = :testId")
    suspend fun updateAssigned(testId: String, assigned: Boolean)

    @Query("UPDATE tests SET resultVisibility = :visibility WHERE id = :testId")
    suspend fun updateTestVisibility(testId: String, visibility: String)

    @Query("DELETE FROM tests WHERE id = :testId")
    suspend fun deleteTestById(testId: String)
}

@Dao
interface AttemptDao {
    @Query("SELECT * FROM attempts ORDER BY submittedAt DESC")
    fun observeAllAttempts(): Flow<List<AttemptEntity>>

    @Query("SELECT * FROM attempts ORDER BY submittedAt DESC")
    suspend fun getAllAttemptsOnce(): List<AttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempt(attempt: AttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempts(attempts: List<AttemptEntity>)

    @Query("UPDATE attempts SET resultVisibility = :visibility WHERE id = :attemptId")
    suspend fun updateAttemptVisibility(attemptId: String, visibility: String)

    @Query("DELETE FROM attempts WHERE id = :attemptId")
    suspend fun deleteAttemptById(attemptId: String)
}
