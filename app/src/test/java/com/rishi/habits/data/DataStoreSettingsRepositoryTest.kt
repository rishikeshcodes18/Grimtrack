package com.rishi.habits.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
        val first = newRepo()
        val changed = AppSettings(ThemeMode.DARK, DayOfWeek.SUNDAY, 3, false)
        first.update { changed }
        scopes.forEach { it.cancel() }
        scopes.clear()
        assertEquals(changed, newRepo().settings.value)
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
    fun badStoredValues_fallBackToDefaults() = runBlocking {
        val (store, scope) = newStore()
        store.edit {
            it[stringPreferencesKey(SettingsKeys.THEME)] = "purple"
            it[stringPreferencesKey(SettingsKeys.WEEK_START)] = "TUESDAY"
        }
        assertEquals(AppSettings(), DataStoreSettingsRepository(store, scope).settings.value)
    }
}
