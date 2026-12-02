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
        val QUESTIONNAIRE_STYLE = stringPreferencesKey("questionnaire_visual_style")
    }

    val questionnaireStyleFlow: Flow<String?> = context.authDataStore.data.map { prefs ->
        prefs[Keys.QUESTIONNAIRE_STYLE]
    }

    suspend fun saveQuestionnaireStyle(styleId: String) {
        context.authDataStore.edit { prefs ->
            prefs[Keys.QUESTIONNAIRE_STYLE] = styleId
        }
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

    suspend fun getMonthlyCheckInJson(clientId: Int, yearMonth: String): String? {
        val key = stringPreferencesKey("pfp_monthly_checkin_${clientId}_$yearMonth")
        return context.authDataStore.data.map { it[key] }.first()
    }

    suspend fun saveMonthlyCheckInJson(clientId: Int, yearMonth: String, json: String) {
        val key = stringPreferencesKey("pfp_monthly_checkin_${clientId}_$yearMonth")
        context.authDataStore.edit { prefs ->
            prefs[key] = json
        }
    }

    suspend fun getCompletedCheckInMonths(clientId: Int): Set<String> {
        val key = stringPreferencesKey("pfp_checkin_completed_months_$clientId")
        val raw = context.authDataStore.data.map { it[key] }.first().orEmpty()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    suspend fun saveCompletedCheckInMonths(clientId: Int, months: Set<String>) {
        val key = stringPreferencesKey("pfp_checkin_completed_months_$clientId")
        context.authDataStore.edit { prefs ->
            prefs[key] = months.sorted().joinToString(",")
        }
    }

    suspend fun getMonthlyReminderSettings(): StoredMonthlyReminderSettings {
        return context.authDataStore.data.map { prefs ->
            val enabled = prefs[stringPreferencesKey("pfp_monthly_reminder_enabled")]?.toBooleanStrictOrNull() ?: true
            val day = prefs[stringPreferencesKey("pfp_monthly_reminder_day")]?.toIntOrNull()?.coerceIn(1, 28) ?: 2
            val hour = prefs[stringPreferencesKey("pfp_monthly_reminder_hour")]?.toIntOrNull()?.coerceIn(8, 21) ?: 11
            StoredMonthlyReminderSettings(
                enabled = enabled,
                dayOfMonth = day,
                hourOfDay = hour
            )
        }.first()
    }

    suspend fun saveMonthlyReminderSettings(
        enabled: Boolean,
        dayOfMonth: Int,
        hourOfDay: Int = 11
    ) {
        context.authDataStore.edit { prefs ->
            prefs[stringPreferencesKey("pfp_monthly_reminder_enabled")] = enabled.toString()
            prefs[stringPreferencesKey("pfp_monthly_reminder_day")] = dayOfMonth.coerceIn(1, 28).toString()
            prefs[stringPreferencesKey("pfp_monthly_reminder_hour")] = hourOfDay.coerceIn(8, 21).toString()
        }
    }

    suspend fun saveLastActivePlanClient(
        userKey: Int,
        clientId: Int,
        savedAtIso: String,
        knownMaxClientId: Int = clientId
    ) {
        if (clientId <= 0) return
        context.authDataStore.edit { prefs ->
            prefs[stringPreferencesKey("pfp_latest_plan_client_id_$userKey")] = clientId.toString()
            prefs[stringPreferencesKey("pfp_latest_plan_saved_at_$userKey")] = savedAtIso
            prefs[stringPreferencesKey("pfp_latest_plan_max_id_$userKey")] = maxOf(clientId, knownMaxClientId).toString()
        }
    }

    suspend fun getLastActivePlanClient(userKey: Int): StoredLatestPlanRef? {
        return context.authDataStore.data.map { prefs ->
            val id = prefs[stringPreferencesKey("pfp_latest_plan_client_id_$userKey")]?.toIntOrNull()
            val savedAt = prefs[stringPreferencesKey("pfp_latest_plan_saved_at_$userKey")]?.trim()
            val maxId = prefs[stringPreferencesKey("pfp_latest_plan_max_id_$userKey")]?.toIntOrNull() ?: id ?: 0
            if (id != null && id > 0 && !savedAt.isNullOrEmpty()) {
                StoredLatestPlanRef(
                    clientId = id,
                    savedAtIso = savedAt,
                    knownMaxClientId = maxOf(id, maxId)
                )
            } else {
                null
            }
        }.first()
    }

    suspend fun saveRecalculatedPlanSnapshot(
        clientId: Int,
        calculationJson: String,
        savedAtIso: String
    ) {
        if (clientId <= 0 || calculationJson.isBlank()) return
        context.authDataStore.edit { prefs ->
            prefs[stringPreferencesKey("pfp_recalc_plan_json_$clientId")] = calculationJson
            prefs[stringPreferencesKey("pfp_recalc_plan_saved_at_$clientId")] = savedAtIso
        }
    }

    suspend fun getRecalculatedPlanSnapshot(clientId: Int): StoredRecalculatedPlan? {
        if (clientId <= 0) return null
        return context.authDataStore.data.map { prefs ->
            val json = prefs[stringPreferencesKey("pfp_recalc_plan_json_$clientId")]?.trim()
            val savedAt = prefs[stringPreferencesKey("pfp_recalc_plan_saved_at_$clientId")]?.trim()
            if (!json.isNullOrEmpty() && !savedAt.isNullOrEmpty()) {
                StoredRecalculatedPlan(
                    clientId = clientId,
                    calculationJson = json,
                    savedAtIso = savedAt
                )
            } else {
                null
            }
        }.first()
    }

    suspend fun clearRecalculatedPlanSnapshot(clientId: Int) {
        if (clientId <= 0) return
        context.authDataStore.edit { prefs ->
            prefs.remove(stringPreferencesKey("pfp_recalc_plan_json_$clientId"))
            prefs.remove(stringPreferencesKey("pfp_recalc_plan_saved_at_$clientId"))
        }
    }
}

data class StoredMonthlyReminderSettings(
    val enabled: Boolean = true,
    val dayOfMonth: Int = 2,
    val hourOfDay: Int = 11
)

data class StoredLatestPlanRef(
    val clientId: Int,
    val savedAtIso: String,
    val knownMaxClientId: Int = clientId
)

data class StoredRecalculatedPlan(
    val clientId: Int,
    val calculationJson: String,
    val savedAtIso: String
)




