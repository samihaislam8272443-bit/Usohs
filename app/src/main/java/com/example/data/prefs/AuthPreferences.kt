package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class RememberedAccountHint(
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = ""
) {
    val hasAccount: Boolean get() = email.isNotBlank() || displayName.isNotBlank()
}

class AuthPreferences(private val context: Context) {
    private val lastNameKey = stringPreferencesKey("last_google_name")
    private val lastEmailKey = stringPreferencesKey("last_google_email")
    private val lastPhotoKey = stringPreferencesKey("last_google_photo")

    val rememberedAccount: Flow<RememberedAccountHint> =
        context.circleBookDataStore.data.map { prefs ->
            RememberedAccountHint(
                displayName = prefs[lastNameKey].orEmpty(),
                email = prefs[lastEmailKey].orEmpty(),
                photoUrl = prefs[lastPhotoKey].orEmpty()
            )
        }

    suspend fun saveSignedInAccount(displayName: String, email: String, photoUrl: String) {
        context.circleBookDataStore.edit { prefs ->
            prefs[lastNameKey] = displayName.trim().take(80)
            prefs[lastEmailKey] = email.trim().take(160)
            prefs[lastPhotoKey] = photoUrl.trim().take(1024)
        }
    }

    suspend fun clearRememberedAccount() {
        context.circleBookDataStore.edit { prefs ->
            prefs.remove(lastNameKey)
            prefs.remove(lastEmailKey)
            prefs.remove(lastPhotoKey)
        }
    }
}
