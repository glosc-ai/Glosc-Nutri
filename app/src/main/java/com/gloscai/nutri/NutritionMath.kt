package com.gloscai.nutri

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

data class NutritionSummary(
    val windowDays: Int,
    val logs: List<FoodLog>,
    val totals: NutritionTotals,
    val trends: List<Pair<String, Double>>,
    val completionRate: Double,
    val burnCalories: Int?,
    val netCalories: Int?,
    val balanceMessage: String,
    val foodDiary: String
)

object NutritionMath {
    private val dayFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    fun summarize(items: List<FoodItem>): NutritionTotals {
        return items.fold(NutritionTotals()) { acc, item ->
            NutritionTotals(
                calories = acc.calories + item.calories,
                protein = acc.protein + item.protein,
                fat = acc.fat + item.fat,
                carbs = acc.carbs + item.carbs
            )
        }
    }

    fun computeHealthScore(totals: NutritionTotals): Int {
        var score = 80
        if (totals.calories < 1200 || totals.calories > 2600) score -= 15
        if (totals.protein < 40) score -= 10
        if (totals.carbs > 300) score -= 8
        if (totals.fat > 90) score -= 7
        return score.coerceIn(0, 100)
    }

    fun formatTimestamp(value: Long): String = displayFormatter.format(Date(value))

    fun parseTimestamp(value: String): Long? {
        return runCatching { displayFormatter.parse(value.trim())?.time }.getOrNull()
    }

    fun defaultTimestampText(): String = formatTimestamp(System.currentTimeMillis())

    fun dayKey(timeMillis: Long): String = dayFormatter.format(Date(timeMillis))

    fun isSameDay(left: Long, right: Long): Boolean = dayKey(left) == dayKey(right)

    fun summary(logs: List<FoodLog>, profile: UserProfile, days: Int = 7): NutritionSummary {
        val since = startOfToday().apply { add(Calendar.DAY_OF_YEAR, -(days - 1)) }.timeInMillis
        val windowLogs = logs.filter { it.loggedAt >= since }.sortedBy { it.loggedAt }
        val keys = lastDayKeys(days)
        val caloriesByDay = keys.associateWith { 0.0 }.toMutableMap()
        var totals = NutritionTotals()
        windowLogs.forEach { log ->
            val logTotals = log.totals()
            totals = NutritionTotals(
                calories = totals.calories + logTotals.calories,
                protein = totals.protein + logTotals.protein,
                fat = totals.fat + logTotals.fat,
                carbs = totals.carbs + logTotals.carbs
            )
            val key = dayKey(log.loggedAt)
            caloriesByDay[key] = (caloriesByDay[key] ?: 0.0) + logTotals.calories
        }
        val daysWithLogs = keys.count { key -> windowLogs.any { dayKey(it.loggedAt) == key } }
        val burn = estimateDailyBurnCalories(profile)?.let { it * days }
        val net = burn?.let { totals.calories.roundToInt() - it }
        val message = balanceMessage(burn, net)
        return NutritionSummary(
            windowDays = days,
            logs = windowLogs,
            totals = totals,
            trends = keys.map { it to (caloriesByDay[it] ?: 0.0) },
            completionRate = (daysWithLogs.toDouble() / max(days, 1)).coerceIn(0.0, 1.0),
            burnCalories = burn,
            netCalories = net,
            balanceMessage = message,
            foodDiary = buildFoodDiary(windowLogs)
        )
    }

    fun todayLogs(logs: List<FoodLog>): List<FoodLog> {
        val now = System.currentTimeMillis()
        return logs.filter { isSameDay(it.loggedAt, now) }.sortedByDescending { it.loggedAt }
    }

    fun estimateDailyBurnCalories(profile: UserProfile): Int? {
        val factor = when (profile.activityLevel) {
            "sedentary" -> 1.2
            "light" -> 1.375
            "moderate" -> 1.55
            "active" -> 1.725
            "extreme" -> 1.9
            else -> null
        } ?: return null
        if (profile.weightKg <= 0 || profile.heightCm <= 0 || profile.age <= 0) return null
        val sexConstant = when (profile.gender) {
            "male" -> 5.0
            "female" -> -161.0
            else -> -78.0
        }
        val bmr = 10.0 * profile.weightKg + 6.25 * profile.heightCm - 5.0 * profile.age + sexConstant
        val tdee = bmr * factor
        return if (tdee.isFinite() && tdee > 0) tdee.roundToInt() else null
    }

    fun bmi(profile: UserProfile): Double? {
        if (profile.heightCm <= 0 || profile.weightKg <= 0) return null
        return profile.weightKg / (profile.heightCm / 100.0).pow(2)
    }

    private fun balanceMessage(burnCalories: Int?, netCalories: Int?): String {
        if (burnCalories == null || netCalories == null) {
            return "完善身高、体重、年龄和运动量后，可分析摄入与消耗是否均衡。"
        }
        val ratio = abs(netCalories).toDouble() / max(burnCalories, 1)
        return when {
            ratio <= 0.1 -> "最近摄入与估算消耗较均衡，继续保持稳定记录。"
            netCalories > 0 -> "最近摄入高于估算消耗约 ${netCalories} kcal，可减少高油高糖或增加活动。"
            else -> "最近摄入低于估算消耗约 ${abs(netCalories)} kcal，可适当补充主食和优质蛋白。"
        }
    }

    private fun buildFoodDiary(logs: List<FoodLog>): String {
        if (logs.isEmpty()) return "(no logs)"
        val builder = StringBuilder()
        logs.groupBy { dayKey(it.loggedAt) }.forEach { (day, dayLogs) ->
            builder.append(day).append(":\n")
            dayLogs.sortedBy { it.loggedAt }.forEach { log ->
                val items = log.items.joinToString(", ") { item ->
                    "${item.name} (${item.calories.roundToInt()} kcal)"
                }
                builder.append("- ").append(log.mealType.key).append(": ").append(items).append('\n')
            }
        }
        return builder.toString().trim()
    }

    private fun startOfToday(): Calendar {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun lastDayKeys(days: Int): List<String> {
        val calendar = startOfToday().apply { add(Calendar.DAY_OF_YEAR, -(days - 1)) }
        val keys = mutableListOf<String>()
        repeat(days) {
            keys.add(dayFormatter.format(calendar.time))
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return keys
    }
}

