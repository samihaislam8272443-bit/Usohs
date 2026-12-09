package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ufera_auth_prefs"
)

data class RememberedAccountHint(
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val uid: String = ""
) {
    val hasAccount: Boolean
        get() = email.isNotBlank() || displayName.isNotBlank() || uid.isNotBlank()
}

class AuthPreferences(private val context: Context) {

    companion object {
        private val KEY_USER_ID = stringPreferencesKey("auth_user_id")
        private val KEY_USER_EMAIL = stringPreferencesKey("auth_user_email")
        private val KEY_DISPLAY_NAME = stringPreferencesKey("auth_display_name")
        private val KEY_PHOTO_URL = stringPreferencesKey("auth_photo_url")
    }

    val userIdFlow: Flow<String?> = context.authDataStore.data.map { prefs ->
        prefs[KEY_USER_ID]
    }

    val userEmailFlow: Flow<String?> = context.authDataStore.data.map { prefs ->
        prefs[KEY_USER_EMAIL]
    }

    val rememberedAccountFlow: Flow<RememberedAccountHint> = context.authDataStore.data.map { prefs ->
        RememberedAccountHint(
            displayName = prefs[KEY_DISPLAY_NAME] ?: "",
            email = prefs[KEY_USER_EMAIL] ?: "",
            photoUrl = prefs[KEY_PHOTO_URL] ?: "",
            uid = prefs[KEY_USER_ID] ?: ""
        )
    }

    val rememberedAccount: Flow<RememberedAccountHint>
        get() = rememberedAccountFlow

    suspend fun saveSession(
        userId: String,
        email: String = "",
        displayName: String = "",
        photoUrl: String = ""
    ) {
        context.authDataStore.edit { prefs ->
            prefs[KEY_USER_ID] = userId
            prefs[KEY_USER_EMAIL] = email
            prefs[KEY_DISPLAY_NAME] = displayName
            prefs[KEY_PHOTO_URL] = photoUrl
        }
    }

    suspend fun saveSignedInAccount(
        userId: String = "",
        email: String = "",
        displayName: String = "",
        photoUrl: String = ""
    ) {
        saveSession(
            userId = userId,
            email = email,
            displayName = displayName,
            photoUrl = photoUrl
        )
    }

    suspend fun clearRememberedAccount() {
        clearSession()
    }

    suspend fun clearSession() {
        context.authDataStore.edit { prefs ->
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_USER_EMAIL)
            prefs.remove(KEY_DISPLAY_NAME)
            prefs.remove(KEY_PHOTO_URL)
        }
    }
}
