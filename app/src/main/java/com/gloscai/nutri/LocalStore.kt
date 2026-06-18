package com.gloscai.nutri

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LocalStore(context: Context) {
    private val prefs = context.getSharedPreferences("glosc_nutri_store", Context.MODE_PRIVATE)

    fun loadLogs(): MutableList<FoodLog> {
        val raw = prefs.getString(KEY_LOGS, "[]") ?: "[]"
        val array = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        val logs = mutableListOf<FoodLog>()
        for (index in 0 until array.length()) {
            val json = array.optJSONObject(index) ?: continue
            runCatching { FoodLog.fromJson(json) }.getOrNull()?.let { logs.add(it) }
        }
        return logs.sortedByDescending { it.loggedAt }.toMutableList()
    }

    fun saveLogs(logs: List<FoodLog>) {
        val array = JSONArray()
        logs.sortedByDescending { it.loggedAt }.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_LOGS, array.toString()).apply()
    }

    fun upsertLog(log: FoodLog) {
        val logs = loadLogs()
        val index = logs.indexOfFirst { it.id == log.id }
        if (index >= 0) {
            logs[index] = log
        } else {
            logs.add(log)
        }
        saveLogs(logs)
    }

    fun deleteLog(id: String) {
        saveLogs(loadLogs().filterNot { it.id == id })
    }

    fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null)
        val json = raw?.let { runCatching { JSONObject(it) }.getOrNull() }
        return AppSettings.fromJson(json)
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().putString(KEY_SETTINGS, settings.toJson().toString()).apply()
    }

    fun loadProfile(): UserProfile {
        val raw = prefs.getString(KEY_PROFILE, null)
        val json = raw?.let { runCatching { JSONObject(it) }.getOrNull() }
        return UserProfile.fromJson(json)
    }

    fun saveProfile(profile: UserProfile) {
        prefs.edit().putString(KEY_PROFILE, profile.toJson().toString()).apply()
    }

    fun loadRecommendation(): AiRecommendation? {
        val raw = prefs.getString(KEY_RECOMMENDATION, null)
        val json = raw?.let { runCatching { JSONObject(it) }.getOrNull() }
        return AiRecommendation.fromJson(json)
    }

    fun saveRecommendation(recommendation: AiRecommendation) {
        prefs.edit().putString(KEY_RECOMMENDATION, recommendation.toJson().toString()).apply()
    }

    fun loadOnboardingCompleted(): Boolean {
        return prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
    }

    fun saveOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_LOGS = "food_logs"
        private const val KEY_SETTINGS = "settings"
        private const val KEY_PROFILE = "profile"
        private const val KEY_RECOMMENDATION = "recommendation"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }
}
