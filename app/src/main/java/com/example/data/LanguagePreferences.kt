package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "botform_prefs")

class LanguagePreferences(private val context: Context) {
    private val langKey = stringPreferencesKey("lg")

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        when (prefs[langKey]) {
            AppLanguage.FA.code -> AppLanguage.FA
            AppLanguage.EN.code -> AppLanguage.EN
            else -> if (Locale.getDefault().language.equals("fa", ignoreCase = true)) {
                AppLanguage.FA
            } else {
                AppLanguage.EN
            }
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[langKey] = language.code
        }
    }
}
