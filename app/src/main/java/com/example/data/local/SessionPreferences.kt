package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "pfp_agent_session")

data class StoredSessionConfig(
    val jwtToken: String? = null,
    val baseUrl: String = SessionPreferences.DEFAULT_BASE_URL,
    val projectKey: String = SessionPreferences.DEFAULT_PROJECT_KEY,
    val lastEmail: String = ""
)

class SessionPreferences(private val context: Context) {

    companion object {
        const val DEFAULT_BASE_URL = "https://pfp-api.bank-future.com/api/"
        const val DEFAULT_PROJECT_KEY = "pk_7f1ccfe5b2598134a575320d"
    }

    private object Keys {
        val JWT_TOKEN = stringPreferencesKey("jwt_token")
        val BASE_URL = stringPreferencesKey("base_url")
        val PROJECT_KEY = stringPreferencesKey("project_key")
        val LAST_EMAIL = stringPreferencesKey("last_email")
    }

    val sessionFlow: Flow<StoredSessionConfig> = context.authDataStore.data.map { prefs ->
        val storedUrl = prefs[Keys.BASE_URL]?.trim().orEmpty()
        val storedKey = prefs[Keys.PROJECT_KEY]?.trim().orEmpty()
        StoredSessionConfig(
            jwtToken = prefs[Keys.JWT_TOKEN],
            baseUrl = storedUrl.ifBlank { DEFAULT_BASE_URL },
            projectKey = storedKey.ifBlank { DEFAULT_PROJECT_KEY },
            lastEmail = prefs[Keys.LAST_EMAIL].orEmpty()
        )
    }

    suspend fun saveServerConfig(baseUrl: String, projectKey: String) {
        val effectiveKey = projectKey.trim().ifBlank { DEFAULT_PROJECT_KEY }
        context.authDataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = baseUrl
            prefs[Keys.PROJECT_KEY] = effectiveKey
        }
    }

    suspend fun saveAuthToken(token: String, email: String? = null) {
        context.authDataStore.edit { prefs ->
            prefs[Keys.JWT_TOKEN] = token
            if (!email.isNullOrBlank()) {
                prefs[Keys.LAST_EMAIL] = email
            }
        }
    }

    suspend fun saveLastEmail(email: String) {
        context.authDataStore.edit { prefs ->
            prefs[Keys.LAST_EMAIL] = email
        }
    }

    suspend fun clearAuthToken() {
        context.authDataStore.edit { prefs ->
            prefs.remove(Keys.JWT_TOKEN)
        }
    }

    suspend fun getLastRolloverMonth(clientId: Int): String? {
        val key = stringPreferencesKey("pfp_last_rollover_month_$clientId")
        return context.authDataStore.data.map { it[key] }.first()
    }

    suspend fun saveLastRolloverMonth(clientId: Int, yearMonth: String) {
        val key = stringPreferencesKey("pfp_last_rollover_month_$clientId")
        context.authDataStore.edit { prefs ->
            prefs[key] = yearMonth
        }
    }

    suspend fun getRebalanceDismissedMonth(clientId: Int): String? {
        val key = stringPreferencesKey("pfp_rebalance_dismissed_month_$clientId")
        return context.authDataStore.data.map { it[key] }.first()
    }

    suspend fun saveRebalanceDismissedMonth(clientId: Int, yearMonth: String) {
        val key = stringPreferencesKey("pfp_rebalance_dismissed_month_$clientId")
        context.authDataStore.edit { prefs ->
            prefs[key] = yearMonth
        }
    }

    suspend fun getRebalanceCompletedMonth(clientId: Int): String? {
        val key = stringPreferencesKey("pfp_rebalance_completed_month_$clientId")
        return context.authDataStore.data.map { it[key] }.first()
    }

    suspend fun saveRebalanceCompletedMonth(clientId: Int, yearMonth: String) {
        val key = stringPreferencesKey("pfp_rebalance_completed_month_$clientId")
        context.authDataStore.edit { prefs ->
            prefs[key] = yearMonth
        }
    }

    suspend fun clearLifecycleMarks(clientId: Int) {
        context.authDataStore.edit { prefs ->
            prefs.remove(stringPreferencesKey("pfp_last_rollover_month_$clientId"))
            prefs.remove(stringPreferencesKey("pfp_rebalance_dismissed_month_$clientId"))
            prefs.remove(stringPreferencesKey("pfp_rebalance_completed_month_$clientId"))
        }
    }
}

