package externius.rdmg.helpers

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private const val PREFS_NAME = "theme_prefs"
private const val KEY_NAME_NIGHT_MODE = "night_mode"

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFS_NAME,
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, PREFS_NAME))
    },
)

object ThemeHelper {
    private val KEY_NIGHT_MODE = intPreferencesKey(KEY_NAME_NIGHT_MODE)

    const val MODE_SYSTEM = -1
    const val MODE_NIGHT = 2
    const val MODE_LIGHT = 1

    fun getSavedThemeModeFlow(context: Context): Flow<Int> {
        return context.dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { preferences ->
                preferences[KEY_NIGHT_MODE] ?: MODE_SYSTEM
            }
            .distinctUntilChanged()
    }

    suspend fun getSavedThemeMode(context: Context): Int {
        return getSavedThemeModeFlow(context).first()
    }

    suspend fun setThemeMode(context: Context, mode: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_NIGHT_MODE] = mode
        }
    }
}
