package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.SyncConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "medprep_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val CLOUD_SYNC_URL = stringPreferencesKey("cloud_sync_url")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
        val HAS_SEEDED_WEEK4 = booleanPreferencesKey("has_seeded_week4")
        val DELETED_TEST_IDS = stringSetPreferencesKey("deleted_test_ids")
        val ADMIN_PIN = stringPreferencesKey("admin_pin")
    }

    val syncConfigFlow: Flow<SyncConfig> = context.dataStore.data.map { prefs ->
        SyncConfig(
            url = prefs[Keys.CLOUD_SYNC_URL] ?: "",
            autoSync = prefs[Keys.AUTO_SYNC] ?: true,
            lastSyncedAt = prefs[Keys.LAST_SYNCED_AT] ?: 0L
        )
    }

    suspend fun getSyncConfig(): SyncConfig = syncConfigFlow.first()

    suspend fun setCloudSyncUrl(url: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLOUD_SYNC_URL] = url.trim()
        }
    }

    suspend fun setAutoSync(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_SYNC] = enabled
        }
    }

    suspend fun setLastSyncedAt(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED_AT] = timestamp
        }
    }

    suspend fun hasSeededWeek4(): Boolean {
        return context.dataStore.data.map { it[Keys.HAS_SEEDED_WEEK4] ?: false }.first()
    }

    suspend fun markWeek4Seeded() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED_WEEK4] = true
        }
    }

    suspend fun getDeletedTestIds(): Set<String> {
        return context.dataStore.data.map { it[Keys.DELETED_TEST_IDS] ?: emptySet() }.first()
    }

    suspend fun addDeletedTestId(testId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DELETED_TEST_IDS] ?: emptySet()
            prefs[Keys.DELETED_TEST_IDS] = current + testId
        }
    }

    suspend fun mergeDeletedTestIds(ids: Set<String>) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DELETED_TEST_IDS] ?: emptySet()
            prefs[Keys.DELETED_TEST_IDS] = current + ids
        }
    }

    suspend fun removeDeletedTestId(testId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DELETED_TEST_IDS] ?: emptySet()
            prefs[Keys.DELETED_TEST_IDS] = current - testId
        }
    }

    val adminPinFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.ADMIN_PIN] ?: "1234"
    }

    suspend fun getAdminPin(): String = adminPinFlow.first()

    suspend fun setAdminPin(pin: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ADMIN_PIN] = pin
        }
    }
}
