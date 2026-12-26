package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.languageDataStore: DataStore<Preferences> by preferencesDataStore(name = "ebb_preferences")

class LanguageStore(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("app_language")

    val languageFlow: Flow<AppLanguage> = context.applicationContext.languageDataStore.data
        .map { prefs ->
            when (prefs[keyLanguage]) {
                AppLanguage.EN.code -> AppLanguage.EN
                else -> AppLanguage.BN
            }
        }

    suspend fun setLanguage(language: AppLanguage) {
        context.applicationContext.languageDataStore.edit { prefs ->
            prefs[keyLanguage] = language.code
        }
    }
}
