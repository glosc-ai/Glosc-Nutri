package com.gloscai.nutri

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class MealType(val key: String, val label: String) {
    BREAKFAST("breakfast", "早餐"),
    LUNCH("lunch", "午餐"),
    DINNER("dinner", "晚餐"),
    SNACK("snack", "加餐");

    companion object {
        fun fromKey(key: String?): MealType {
            return values().firstOrNull { it.key == key } ?: SNACK
        }

        fun guessForNow(hour: Int): MealType {
            return when (hour) {
                in 5..10 -> BREAKFAST
                in 11..14 -> LUNCH
                in 17..21 -> DINNER
                else -> SNACK
            }
        }
    }
}

data class FoodItem(
    var name: String,
    var weight: Double = 0.0,
    var calories: Double = 0.0,
    var protein: Double = 0.0,
    var fat: Double = 0.0,
    var carbs: Double = 0.0
) {
    fun toJson(): JSONObject {
        return JSONObject()
            .put("name", name)
            .put("weight", weight)
            .put("calories", calories)
            .put("protein", protein)
            .put("fat", fat)
            .put("carbs", carbs)
    }

    fun copyMutable(): FoodItem {
        return copy()
    }

    companion object {
        fun fromJson(json: JSONObject): FoodItem {
            return FoodItem(
                name = json.optString("name"),
                weight = json.doubleOrZero("weight"),
                calories = json.doubleOrZero("calories"),
                protein = json.doubleOrZero("protein"),
                fat = json.doubleOrZero("fat"),
                carbs = json.doubleOrZero("carbs")
            )
        }
    }
}

data class NutritionTotals(
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val fat: Double = 0.0,
    val carbs: Double = 0.0
)

data class FoodLog(
    val id: String = UUID.randomUUID().toString(),
    var mealType: MealType,
    var loggedAt: Long,
    var items: MutableList<FoodItem>,
    var suggestion: String = "",
    var healthScore: Int = 0
) {
    fun totals(): NutritionTotals = NutritionMath.summarize(items)

    fun toJson(): JSONObject {
        val itemArray = JSONArray()
        items.forEach { itemArray.put(it.toJson()) }
        return JSONObject()
            .put("id", id)
            .put("mealType", mealType.key)
            .put("loggedAt", loggedAt)
            .put("items", itemArray)
            .put("suggestion", suggestion)
            .put("healthScore", healthScore)
    }

    companion object {
        fun fromJson(json: JSONObject): FoodLog {
            val itemsJson = json.optJSONArray("items") ?: JSONArray()
            val parsedItems = mutableListOf<FoodItem>()
            for (index in 0 until itemsJson.length()) {
                val itemJson = itemsJson.optJSONObject(index) ?: continue
                parsedItems.add(FoodItem.fromJson(itemJson))
            }
            val log = FoodLog(
                id = json.optString("id", UUID.randomUUID().toString()),
                mealType = MealType.fromKey(json.optString("mealType")),
                loggedAt = json.optLong("loggedAt", System.currentTimeMillis()),
                items = parsedItems,
                suggestion = json.optString("suggestion")
            )
            log.healthScore = json.optInt("healthScore", NutritionMath.computeHealthScore(log.totals()))
            return log
        }
    }
}

data class UserProfile(
    var gender: String = "other",
    var age: Int = 0,
    var heightCm: Double = 0.0,
    var weightKg: Double = 0.0,
    var activityLevel: String = "moderate",
    var foodPreferences: String = ""
) {
    fun toJson(): JSONObject {
        return JSONObject()
            .put("gender", gender)
            .put("age", age)
            .put("heightCm", heightCm)
            .put("weightKg", weightKg)
            .put("activityLevel", activityLevel)
            .put("foodPreferences", foodPreferences)
    }

    companion object {
        fun fromJson(json: JSONObject?): UserProfile {
            if (json == null) return UserProfile()
            return UserProfile(
                gender = json.optString("gender", "other"),
                age = json.optInt("age", 0),
                heightCm = json.doubleOrZero("heightCm"),
                weightKg = json.doubleOrZero("weightKg"),
                activityLevel = json.optString("activityLevel", "moderate"),
                foodPreferences = json.optString("foodPreferences")
            )
        }
    }
}

data class AppSettings(
    var endpoint: String = "https://one.gloscai.com/v1",
    var apiKey: String = "",
    var model: String = "google/gemini-3-flash"
) {
    private fun apiBaseUrl(): String {
        val normalized = endpoint.trim()
            .ifBlank { "https://one.gloscai.com/v1" }
            .let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
            .trimEnd('/')
        return when {
            normalized.endsWith("/chat/completions") -> normalized.removeSuffix("/chat/completions")
            normalized.endsWith("/models") -> normalized.removeSuffix("/models")
            else -> normalized
        }
    }

    fun chatCompletionsUrl(): String = "${apiBaseUrl()}/chat/completions"

    fun modelsUrl(): String = "${apiBaseUrl()}/models"

    fun toJson(): JSONObject {
        return JSONObject()
            .put("endpoint", endpoint)
            .put("apiKey", apiKey)
            .put("model", model)
    }

    companion object {
        fun fromJson(json: JSONObject?): AppSettings {
            if (json == null) return AppSettings()
            return AppSettings(
                endpoint = json.optString("endpoint", "https://one.gloscai.com/v1"),
                apiKey = json.optString("apiKey"),
                model = json.optString("model", "google/gemini-3-flash")
            )
        }
    }
}

data class AiNutritionResult(
    val items: List<FoodItem>,
    val suggestion: String
)

data class MealSuggestionItem(
    val name: String,
    val serving: String
) {
    fun toJson(): JSONObject = JSONObject().put("name", name).put("serving", serving)

    companion object {
        fun fromJson(json: JSONObject): MealSuggestionItem {
            return MealSuggestionItem(
                name = json.optString("name"),
                serving = json.optString("serving")
            )
        }
    }
}

data class AiRecommendation(
    val nutritionBalance: String,
    val nextMealTitle: String,
    val nextMealItems: List<MealSuggestionItem>,
    val nextMealReason: String,
    val suggestions: List<String>,
    val generatedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject {
        val items = JSONArray()
        nextMealItems.forEach { items.put(it.toJson()) }
        val suggestionArray = JSONArray()
        suggestions.forEach { suggestionArray.put(it) }
        return JSONObject()
            .put("nutritionBalance", nutritionBalance)
            .put("nextMealTitle", nextMealTitle)
            .put("nextMealItems", items)
            .put("nextMealReason", nextMealReason)
            .put("suggestions", suggestionArray)
            .put("generatedAt", generatedAt)
    }

    companion object {
        fun fromJson(json: JSONObject?): AiRecommendation? {
            if (json == null) return null
            val mealItems = mutableListOf<MealSuggestionItem>()
            val itemsJson = json.optJSONArray("nextMealItems") ?: JSONArray()
            for (index in 0 until itemsJson.length()) {
                val item = itemsJson.optJSONObject(index) ?: continue
                mealItems.add(MealSuggestionItem.fromJson(item))
            }
            val suggestionList = mutableListOf<String>()
            val suggestionsJson = json.optJSONArray("suggestions") ?: JSONArray()
            for (index in 0 until suggestionsJson.length()) {
                suggestionList.add(suggestionsJson.optString(index))
            }
            return AiRecommendation(
                nutritionBalance = json.optString("nutritionBalance"),
                nextMealTitle = json.optString("nextMealTitle"),
                nextMealItems = mealItems,
                nextMealReason = json.optString("nextMealReason"),
                suggestions = suggestionList,
                generatedAt = json.optLong("generatedAt", System.currentTimeMillis())
            )
        }
    }
}

data class AppUpdateInfo(
    val currentVersionName: String,
    val latestVersionName: String,
    val tagName: String,
    val releaseName: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val updateAvailable: Boolean,
    val message: String
)

data class AppUpdateStatus(
    val info: AppUpdateInfo?,
    val message: String,
    val downloadedApkPath: String? = null
)

fun JSONObject.doubleOrZero(name: String): Double {
    return when (val value = opt(name)) {
        is Number -> value.toDouble()
        is String -> value.toDoubleOrNull() ?: 0.0
        else -> 0.0
    }
}
