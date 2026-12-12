package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore by preferencesDataStore(name = "clouddroid_studio_prefs")

data class StudioPreferences(
    val darkStudioTheme: Boolean = true,
    val showHardwareBezel: Boolean = true,
    val showGridOverlay: Boolean = true
)

class StudioPreferencesRepository(private val context: Context) {
    private object Keys {
        val DARK_STUDIO_THEME = booleanPreferencesKey("dark_studio_theme")
        val SHOW_HARDWARE_BEZEL = booleanPreferencesKey("show_hardware_bezel")
        val SHOW_GRID_OVERLAY = booleanPreferencesKey("show_grid_overlay")
    }

    val preferencesFlow: Flow<StudioPreferences> = context.studioDataStore.data.map { prefs ->
        StudioPreferences(
            darkStudioTheme = prefs[Keys.DARK_STUDIO_THEME] ?: true,
            showHardwareBezel = prefs[Keys.SHOW_HARDWARE_BEZEL] ?: true,
            showGridOverlay = prefs[Keys.SHOW_GRID_OVERLAY] ?: true
        )
    }

    suspend fun setDarkStudioTheme(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.DARK_STUDIO_THEME] = enabled }
    }

    suspend fun setShowHardwareBezel(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.SHOW_HARDWARE_BEZEL] = enabled }
    }

    suspend fun setShowGridOverlay(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.SHOW_GRID_OVERLAY] = enabled }
    }
}
