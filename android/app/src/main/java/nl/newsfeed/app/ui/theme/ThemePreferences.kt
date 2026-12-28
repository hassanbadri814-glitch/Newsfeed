package nl.newsfeed.app.ui.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class ThemeMode(val labelNl: String) {
    OLED("OLED"),
    DARK("Donker"),
    LIGHT("Licht"),
}

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "newsfeed_ui_prefs")

class ThemePreferences(private val context: Context) {
    private val keyThemeMode = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = context.themeDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            when (prefs[keyThemeMode]) {
                ThemeMode.OLED.name -> ThemeMode.OLED
                ThemeMode.LIGHT.name -> ThemeMode.LIGHT
                ThemeMode.DARK.name -> ThemeMode.DARK
                else -> ThemeMode.OLED
            }
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.themeDataStore.edit { prefs ->
            prefs[keyThemeMode] = mode.name
        }
    }
}
