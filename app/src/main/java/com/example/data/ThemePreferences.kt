package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.magallSetDataStore by preferencesDataStore(name = "magallset_prefs")

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_preference")
    private val styleKey = stringPreferencesKey("presentation_style")

    val themePreference: Flow<ThemePreference> = context.magallSetDataStore.data.map { prefs ->
        ThemePreference.fromRaw(prefs[themeKey])
    }

    val presentationStyle: Flow<PresentationStyle> = context.magallSetDataStore.data.map { prefs ->
        PresentationStyle.fromRaw(prefs[styleKey])
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.magallSetDataStore.edit { prefs ->
            prefs[themeKey] = theme.name
        }
    }

    suspend fun setPresentationStyle(style: PresentationStyle) {
        context.magallSetDataStore.edit { prefs ->
            prefs[styleKey] = style.name
        }
    }
}
