package com.gloscai.nutri

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

object AiClient {
    fun fetchModels(settings: AppSettings): List<String> {
        if (settings.apiKey.trim().isEmpty()) {
            throw IllegalStateException("请先填写 API key 后获取模型列表")
        }
        val connection = (URL(settings.modelsUrl()).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 30_000
            readTimeout = 30_000
            setRequestProperty("Authorization", "Bearer ${settings.apiKey.trim()}")
            setRequestProperty("Accept", "application/json")
        }

        val code = connection.responseCode
        val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            .orEmpty()
        connection.disconnect()

        if (code !in 200..299) {
            throw IllegalStateException("获取模型列表失败 ($code): $body")
        }

        return parseModelIds(body).ifEmpty {
            throw IllegalStateException("模型列表为空")
        }
    }

    fun analyzeText(settings: AppSettings, text: String): AiNutritionResult {
        requireReady(settings)
        val languageName = "Simplified Chinese"
        val messages = JSONArray()
            .put(message("system", nutritionSystem(languageName)))
            .put(
                message(
                    "user",
                    """
                    用户会输入食物名称，可能包含多个食物和份量。

                    任务：
                    1. 将输入解析为食物条目列表。
                    2. 每个条目输出：
                       - name: 使用${languageName}的食物名
                       - weight: 估算或识别出的份量克数，数字
                       - calories/protein/fat/carbs: 当前份量的总营养值，数字，不要单位
                    3. 输出一句简短饮食建议。

                    规则：如果用户没有提供主食，默认用米饭作为主食。

                    只返回合法 JSON，不要 Markdown，不要解释。格式：
                    {
                      "items": [
                        {"name": "米饭", "weight": 150, "calories": 174, "protein": 3.9, "fat": 0.5, "carbs": 38.2}
                      ],
                      "suggestion": "..."
                    }

                    用户输入：
                    ${text.trim()}
                    """.trimIndent()
                )
            )
        return parseNutritionResult(requestContent(settings, messages, 1200))
    }

    fun analyzeImage(settings: AppSettings, imageDataUrl: String): AiNutritionResult {
        requireReady(settings)
        val languageName = "Simplified Chinese"
        val content = JSONArray()
            .put(
                JSONObject()
                    .put("type", "text")
                    .put(
                        "text",
                        """
                        你将收到一张食物图片。

                        任务：
                        1. 识别图片中的食物。
                        2. 输出食物条目列表。
                        3. 每个条目输出：
                           - name: 使用${languageName}的食物名
                           - weight: 估算份量克数，数字
                           - calories/protein/fat/carbs: 当前份量的总营养值，数字，不要单位
                        4. 输出一句简短饮食建议。

                        规则：如果用户没有提供主食，默认用米饭作为主食。

                        只返回合法 JSON，不要 Markdown，不要解释。格式：
                        {
                          "items": [
                            {"name": "米饭", "weight": 150, "calories": 174, "protein": 3.9, "fat": 0.5, "carbs": 38.2}
                          ],
                          "suggestion": "..."
                        }
                        """.trimIndent()
                    )
            )
            .put(
                JSONObject()
                    .put("type", "image_url")
                    .put("image_url", JSONObject().put("url", imageDataUrl))
            )

        val messages = JSONArray()
            .put(message("system", nutritionSystem(languageName)))
            .put(JSONObject().put("role", "user").put("content", content))
        return parseNutritionResult(requestContent(settings, messages, 1200))
    }

    fun generateRecommendation(
        settings: AppSettings,
        logs: List<FoodLog>,
        profile: UserProfile,
        summary: NutritionSummary
    ): AiRecommendation {
        requireReady(settings)
        if (logs.isEmpty()) {
            throw IllegalStateException("请先添加饮食记录后再生成建议")
        }
        val bmiText = NutritionMath.bmi(profile)?.let { String.format(Locale.US, "%.1f", it) } ?: "unknown"
        val preferenceText = profile.foodPreferences.trim().ifBlank { "none" }
        val messages = JSONArray()
            .put(
                message(
                    "system",
                    """
                    你是一名专业、友善、务实的营养师。
                    请基于用户最近饮食记录给出循证、可执行、不过度医疗化的建议。
                    必须尊重用户的忌口、过敏、饮食偏好。
                    始终使用简体中文回答。
                    """.trimIndent()
                )
            )
            .put(
                message(
                    "user",
                    """
                    请分析用户最近 ${summary.windowDays} 天饮食记录，并给出下一餐建议。

                    用户档案：
                    - gender: ${profile.gender}
                    - age: ${profile.age.takeIf { it > 0 } ?: "unknown"}
                    - height_cm: ${profile.heightCm.takeIf { it > 0 } ?: "unknown"}
                    - weight_kg: ${profile.weightKg.takeIf { it > 0 } ?: "unknown"}
                    - bmi: $bmiText
                    - activityLevel: ${profile.activityLevel}
                    - foodPreferences: $preferenceText

                    摄入统计：
                    - totalCalories: ${summary.totals.calories.roundToInt()}
                    - protein: ${summary.totals.protein.round1()} g
                    - fat: ${summary.totals.fat.round1()} g
                    - carbs: ${summary.totals.carbs.round1()} g
                    - completionRate: ${(summary.completionRate * 100).roundToInt()}%
                    - balance: ${summary.balanceMessage}

                    饮食日记：
                    ${summary.foodDiary}

                    输出要求：
                    1. 如果 foodPreferences 不是 none，把它当作严格约束，不要推荐违反约束的食物。
                    2. nutritionBalance: 简短评估当前饮食平衡、主要缺口或过量。
                    3. nextMeal: 给出一个具体下一餐方案，包含标题、3-6 个食物及份量、简短原因。
                    4. suggestions: 3-6 条短句建议，适合 UI 展示。

                    只返回合法 JSON，不要 Markdown，不要解释。格式：
                    {
                      "nutritionBalance": "...",
                      "nextMeal": {
                        "title": "...",
                        "items": [{"name": "...", "serving": "..."}],
                        "reason": "..."
                      },
                      "suggestions": ["...", "..."]
                    }
                    """.trimIndent()
                )
            )
        return parseRecommendation(requestContent(settings, messages, 1600))
    }

    private fun nutritionSystem(languageName: String): String {
        return """
        You are a nutritionist AI that converts meal photos or meal descriptions into structured nutrition data.
        Always respond in $languageName.
        Prefer practical estimates when exact portion sizes are unclear.
        Return only valid JSON.
        """.trimIndent()
    }

    private fun message(role: String, content: String): JSONObject {
        return JSONObject().put("role", role).put("content", content)
    }

    private fun requestContent(settings: AppSettings, messages: JSONArray, maxTokens: Int): String {
        return try {
            postChat(settings, messages, maxTokens, useJsonFormat = true)
        } catch (error: IllegalStateException) {
            val text = error.message.orEmpty()
            if (text.contains("response_format", ignoreCase = true) || text.contains("(400)")) {
                postChat(settings, messages, maxTokens, useJsonFormat = false)
            } else {
                throw error
            }
        }
    }

    private fun postChat(
        settings: AppSettings,
        messages: JSONArray,
        maxTokens: Int,
        useJsonFormat: Boolean
    ): String {
        val payload = JSONObject()
            .put("model", settings.model.trim())
            .put("messages", messages)
            .put("temperature", 0.2)
            .put("max_tokens", maxTokens)
        if (useJsonFormat) {
            payload.put("response_format", JSONObject().put("type", "json_object"))
        }

        val connection = (URL(settings.chatCompletionsUrl()).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 30_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer ${settings.apiKey.trim()}")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }

        OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(payload.toString())
        }

        val code = connection.responseCode
        val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            .orEmpty()
        connection.disconnect()

        if (code !in 200..299) {
            throw IllegalStateException("AI request failed ($code): $body")
        }

        val response = JSONObject(body)
        val choices = response.optJSONArray("choices") ?: JSONArray()
        if (choices.length() == 0) {
            throw IllegalStateException("AI response has no choices")
        }
        val message = choices.getJSONObject(0).optJSONObject("message")
            ?: throw IllegalStateException("AI response has no message")
        return when (val content = message.opt("content")) {
            is String -> content
            is JSONArray -> {
                val builder = StringBuilder()
                for (index in 0 until content.length()) {
                    val part = content.optJSONObject(index)
                    if (part != null) builder.append(part.optString("text"))
                }
                builder.toString()
            }
            else -> content?.toString().orEmpty()
        }.ifBlank {
            throw IllegalStateException("AI response content is empty")
        }
    }

    private fun parseNutritionResult(content: String): AiNutritionResult {
        val root = JSONObject(extractJsonObject(content))
        val data = root.optJSONObject("data") ?: root
        val itemsJson = data.optJSONArray("items") ?: JSONArray()
        val items = mutableListOf<FoodItem>()
        for (index in 0 until itemsJson.length()) {
            val itemJson = itemsJson.optJSONObject(index) ?: continue
            val item = FoodItem.fromJson(itemJson)
            if (item.name.isNotBlank()) items.add(item)
        }
        if (items.isEmpty()) {
            throw IllegalStateException("AI 未返回可用食物条目")
        }
        return AiNutritionResult(items, data.optString("suggestion"))
    }

    private fun parseModelIds(body: String): List<String> {
        val parsed = JSONTokener(body).nextValue()
        val models = when (parsed) {
            is JSONObject -> parsed.optJSONArray("data") ?: parsed.optJSONArray("models") ?: JSONArray()
            is JSONArray -> parsed
            else -> JSONArray()
        }
        val ids = mutableListOf<String>()
        for (index in 0 until models.length()) {
            when (val item = models.opt(index)) {
                is String -> ids.add(item.trim())
                is JSONObject -> ids.add(item.optString("id", item.optString("name")).trim())
            }
        }
        return ids.filter { it.isNotBlank() }.distinct()
    }

    private fun parseRecommendation(content: String): AiRecommendation {
        val root = JSONObject(extractJsonObject(content))
        val nextMeal = root.optJSONObject("nextMeal") ?: JSONObject()
        val itemArray = nextMeal.optJSONArray("items") ?: JSONArray()
        val mealItems = mutableListOf<MealSuggestionItem>()
        for (index in 0 until itemArray.length()) {
            val raw = itemArray.opt(index)
            when (raw) {
                is JSONObject -> mealItems.add(MealSuggestionItem.fromJson(raw))
                is String -> mealItems.add(MealSuggestionItem(raw, ""))
            }
        }
        val suggestionArray = root.optJSONArray("suggestions") ?: JSONArray()
        val suggestions = mutableListOf<String>()
        for (index in 0 until suggestionArray.length()) {
            suggestionArray.optString(index).takeIf { it.isNotBlank() }?.let { suggestions.add(it) }
        }
        return AiRecommendation(
            nutritionBalance = root.optString("nutritionBalance"),
            nextMealTitle = nextMeal.optString("title"),
            nextMealItems = mealItems,
            nextMealReason = nextMeal.optString("reason"),
            suggestions = suggestions.take(6)
        )
    }

    private fun extractJsonObject(text: String): String {
        val cleaned = text.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        if (start < 0) throw IllegalStateException("AI response is not JSON: $text")
        var depth = 0
        var inString = false
        var escape = false
        for (index in start until cleaned.length) {
            val char = cleaned[index]
            if (escape) {
                escape = false
                continue
            }
            if (char == '\\' && inString) {
                escape = true
                continue
            }
            if (char == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (char == '{') depth += 1
                if (char == '}') depth -= 1
                if (depth == 0) return cleaned.substring(start, index + 1)
            }
        }
        throw IllegalStateException("AI response JSON is incomplete: $text")
    }

    private fun requireReady(settings: AppSettings) {
        if (settings.apiKey.trim().isEmpty()) {
            throw IllegalStateException("请先在设置页填写 API key")
        }
        if (settings.model.trim().isEmpty()) {
            throw IllegalStateException("请先在设置页填写模型名称")
        }
    }

    private fun Double.round1(): Double = (this * 10.0).roundToInt() / 10.0
}
