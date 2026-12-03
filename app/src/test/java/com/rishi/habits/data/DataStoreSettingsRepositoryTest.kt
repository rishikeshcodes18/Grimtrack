package com.rishi.habits.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import java.io.IOException
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.DayOfWeek

class DataStoreSettingsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()
    private lateinit var file: File

    @Before
    fun setUp() {
        file = File(folder.root, "settings.preferences_pb")
    }

    @After
    fun tearDown() = scopes.forEach { it.cancel() }

    private fun newStore() = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scopes += it }
        .let { scope -> PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }) to scope }

    private fun newRepo() = newStore().let { (store, scope) -> DataStoreSettingsRepository(store, scope) }

    @Test
    fun defaults_whenEmpty() {
        assertEquals(AppSettings(), newRepo().settings.value)
    }

    @Test
    fun writeThenNewInstance_readsSameValues() = runBlocking {
        val (store1, scope1) = newStore()
        val changed = AppSettings(ThemeMode.DARK, DayOfWeek.SUNDAY, 3, false)
        DataStoreSettingsRepository(store1, scope1).update { changed }
        // Close the first DataStore (wait until it is really closed) before a second one opens the same file.
        scope1.coroutineContext[Job]!!.cancelAndJoin()
        assertEquals(changed, newRepo().settings.value)
    }

    @Test
    fun corruptFile_opensWithDefaults() {
        file.writeBytes(byteArrayOf(0x7f, 0x01, -0x80, 0x55, 0x13, -0x01, 0x42))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scopes += it }
        val store = settingsDataStore(scope) { file }
        assertEquals(AppSettings(), DataStoreSettingsRepository(store, scope).settings.value)
    }

    private fun failingStore(error: Throwable) = object : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw error }
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            throw UnsupportedOperationException()
    }

    @Test
    fun ioErrorOnRead_givesDefaults() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scopes += it }
        val repo = DataStoreSettingsRepository(failingStore(IOException("disk")), scope)
        assertEquals(AppSettings(), repo.settings.value)
    }

    @Test
    fun otherErrorOnRead_isRethrown() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scopes += it }
        assertThrows(IllegalStateException::class.java) {
            DataStoreSettingsRepository(failingStore(IllegalStateException("bug")), scope)
        }
    }

    @Test
    fun update_emitsOnFlow() = runBlocking {
        val repo = newRepo()
        repo.update { it.copy(theme = ThemeMode.LIGHT) }
        // The state follows the store.
        val seen = repo.settings.first { it.theme == ThemeMode.LIGHT }
        assertEquals(ThemeMode.LIGHT, seen.theme)
    }

    @Test
    fun defaults_reminderOn_at2000_notAsked() {
        val settings = newRepo().settings.value
        assertEquals(true, settings.reminderOn)
        assertEquals(1200, settings.reminderMinutes)
        assertEquals(false, settings.notifAsked)
    }

    @Test
    fun reminder_roundTrip() = runBlocking {
        val (store1, scope1) = newStore()
        val changed = AppSettings(reminderOn = false, reminderMinutes = 455, notifAsked = true)
        DataStoreSettingsRepository(store1, scope1).update { changed }
        scope1.coroutineContext[Job]!!.cancelAndJoin()
        assertEquals(changed, newRepo().settings.value)
    }

    private fun readStoredMinutes(stored: Int): Int = runBlocking {
        val (store, scope) = newStore()
        store.edit { it[intPreferencesKey(SettingsKeys.REMINDER_MINUTES)] = stored }
        val minutes = DataStoreSettingsRepository(store, scope).settings.value.reminderMinutes
        scope.coroutineContext[Job]!!.cancelAndJoin()
        minutes
    }

    @Test
    fun reminderMinutesOutOfRange_fallsBackTo2000() {
        assertEquals(1200, readStoredMinutes(-1))
        assertEquals(1200, readStoredMinutes(1440))
    }

    @Test
    fun reminderMinutesOffStep_snapsDown() {
        assertEquals(1200, readStoredMinutes(1204))
        assertEquals(1435, readStoredMinutes(1439))
    }

    @Test
    fun badStoredValues_fallBackToDefaults() = runBlocking {
        val (store, scope) = newStore()
        store.edit {
            it[stringPreferencesKey(SettingsKeys.THEME)] = "purple"
            it[stringPreferencesKey(SettingsKeys.WEEK_START)] = "TUESDAY"
        }
        assertEquals(AppSettings(), DataStoreSettingsRepository(store, scope).settings.value)
    }
}
