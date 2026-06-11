package ru.witashcik.mobraz.chatlab.data.storage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.authDataStore by preferencesDataStore(name = "auth")

class AuthStorage(private val context: Context) {
    suspend fun readUsername(): String? {
        return context.authDataStore.data.first()[USERNAME]
    }

    suspend fun readPassword(): String? {
        return context.authDataStore.data.first()[PASSWORD]
    }

    suspend fun readToken(): String? {
        return context.authDataStore.data.first()[TOKEN]
    }

    suspend fun saveCredentials(username: String, password: String) {
        context.authDataStore.edit { preferences ->
            preferences[USERNAME] = username
            preferences[PASSWORD] = password
        }
    }

    suspend fun saveToken(token: String) {
        context.authDataStore.edit { preferences ->
            preferences[TOKEN] = token
        }
    }

    suspend fun clearToken() {
        context.authDataStore.edit { preferences ->
            preferences.remove(TOKEN)
        }
    }

    suspend fun clearAll() {
        context.authDataStore.edit { preferences ->
            preferences.clear()
        }
    }

    private companion object {
        val USERNAME = stringPreferencesKey("username")
        val PASSWORD = stringPreferencesKey("password")
        val TOKEN = stringPreferencesKey("token")
    }
}
