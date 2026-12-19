package com.maywr.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.maywr.app.ui.skin.UiSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// Единое хранилище пользовательских настроек приложения
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "maywr_settings"
)

/**
 * Репозиторий пользовательских настроек (UI-скин и будущие параметры).
 */
class UserSettingsRepository(context: Context) {

    private val appContext = context.applicationContext

    private val uiSkinKey = stringPreferencesKey("ui_skin")

    /** Поток выбранного скина; при ошибке чтения возвращает значения по умолчанию. */
    val uiSkin: Flow<UiSkin> = appContext.settingsDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { preferences ->
            UiSkin.fromStorageKey(preferences[uiSkinKey])
        }

    /** Сохраняет выбранный скин. */
    suspend fun setUiSkin(skin: UiSkin) {
        appContext.settingsDataStore.edit { preferences ->
            preferences[uiSkinKey] = skin.storageKey
        }
    }
}
