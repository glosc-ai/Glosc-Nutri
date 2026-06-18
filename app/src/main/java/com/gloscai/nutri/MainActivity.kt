package com.gloscai.nutri

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayOutputStream
import java.util.Calendar
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private lateinit var store: LocalStore
    private lateinit var root: LinearLayout
    private lateinit var contentHost: FrameLayout
    private lateinit var navBar: LinearLayout

    private var logs: MutableList<FoodLog> = mutableListOf()
    private var settings: AppSettings = AppSettings()
    private var profile: UserProfile = UserProfile()
    private var recommendation: AiRecommendation? = null
    private var currentTab: Tab = Tab.DASHBOARD

    private var draftItems: MutableList<FoodItem> = mutableListOf()
    private var draftSuggestion: String = ""
    private var draftImageDataUrl: String? = null
    private var draftImagePreview: Bitmap? = null
    private var draftMealType: MealType = MealType.guessForNow(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    private var draftLoggedAtText: String = NutritionMath.defaultTimestampText()
    private var editingLogId: String? = null

    private enum class Tab(val label: String) {
        DASHBOARD("看板"),
        RECORD("记录"),
        RECOMMEND("推荐"),
        HISTORY("历史"),
        SETTINGS("设置")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = LocalStore(this)
        reloadState()
        buildShell()
        showTab(Tab.DASHBOARD)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return

        when (requestCode) {
            REQUEST_PICK_IMAGE -> {
                val uri = data?.data ?: return
                runCatching {
                    val bitmap = bitmapFromUri(uri)
                    draftImagePreview = bitmap
                    draftImageDataUrl = bitmapToDataUrl(bitmap)
                    showToast("图片已选择，可以开始 AI 分析")
                    showTab(Tab.RECORD)
                }.onFailure { showToast(it.message ?: "读取图片失败") }
            }
            REQUEST_CAMERA -> {
                val bitmap = data?.extras?.get("data") as? Bitmap ?: return
                draftImagePreview = bitmap
                draftImageDataUrl = bitmapToDataUrl(bitmap)
                showToast("照片已获取，可以开始 AI 分析")
                showTab(Tab.RECORD)
            }
        }
    }

    private fun reloadState() {
        logs = store.loadLogs()
        settings = store.loadSettings()
        profile = store.loadProfile()
        recommendation = store.loadRecommendation()
    }

    private fun buildShell() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(COLOR_BACKGROUND)
        }
        contentHost = FrameLayout(this)
        navBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(Color.WHITE)
        }
        root.addView(contentHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(navBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(72)))
        setContentView(root)
    }

    private fun showTab(tab: Tab) {
        currentTab = tab
        renderNav()
        contentHost.removeAllViews()
        val page = when (tab) {
            Tab.DASHBOARD -> buildDashboardPage()
            Tab.RECORD -> buildRecordPage()
            Tab.RECOMMEND -> buildRecommendPage()
            Tab.HISTORY -> buildHistoryPage()
            Tab.SETTINGS -> buildSettingsPage()
        }
        contentHost.addView(
            page,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun renderNav() {
        navBar.removeAllViews()
        Tab.values().forEach { tab ->
            val selected = tab == currentTab
            val item = TextView(this).apply {
                text = tab.label
                gravity = Gravity.CENTER
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (selected) Color.WHITE else COLOR_TEXT_SECONDARY)
                background = rounded(if (selected) COLOR_BRAND else Color.TRANSPARENT, dp(18).toFloat())
                setOnClickListener { showTab(tab) }
            }
            val params = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                setMargins(dp(3), 0, dp(3), 0)
            }
            navBar.addView(item, params)
        }
    }

    private fun buildDashboardPage(): View {
        val todayLogs = NutritionMath.todayLogs(logs)
        val todayTotals = NutritionMath.summarize(todayLogs.flatMap { it.items })
        val summary = NutritionMath.summary(logs, profile, 7)
        val averageScore = if (todayLogs.isNotEmpty()) {
            todayLogs.map { it.healthScore }.average().roundToInt()
        } else {
            0
        }

        return page("今日看板", "拍照记录饮食，查看热量、蛋白质、脂肪和碳水摄入。") { body ->
            if (settings.apiKey.isBlank()) {
                body.addView(card {
                    addTitle("先配置 API key")
                    addParagraph("进入设置页填写 one.gloscai.com/v1 的 API key 和模型名称后，即可使用图片识别与 AI 建议。")
                    addButton("去设置", tone = ButtonTone.PRIMARY) { showTab(Tab.SETTINGS) }
                })
            }

            body.addView(card {
                addRow {
                    addStat("热量", todayTotals.calories.roundToInt().toString(), "kcal", COLOR_ACCENT)
                    addStat("健康分", averageScore.toString(), "/100", COLOR_BRAND)
                }
                addSpacer(10)
                addRow {
                    addStat("蛋白质", todayTotals.protein.round1(), "g", COLOR_BRAND_DARK)
                    addStat("碳水", todayTotals.carbs.round1(), "g", COLOR_TEXT_PRIMARY)
                }
                addSpacer(10)
                addRow {
                    addStat("脂肪", todayTotals.fat.round1(), "g", COLOR_ACCENT)
                    addStat("7日打卡", "${(summary.completionRate * 100).roundToInt()}", "%", COLOR_BRAND)
                }
            })

            body.addView(card {
                addTitle("摄入与消耗")
                addParagraph(summary.balanceMessage)
                addSpacer(6)
                addParagraph("近 7 日摄入 ${summary.totals.calories.roundToInt()} kcal，蛋白质 ${summary.totals.protein.round1()} g。")
            })

            body.addView(sectionHeader("最近记录"))
            if (logs.isEmpty()) {
                body.addView(emptyState("还没有饮食记录", "从拍照或文字描述开始添加第一餐。") {
                    showTab(Tab.RECORD)
                })
            } else {
                logs.take(5).forEach { body.addView(logCard(it, compact = true)) }
            }

            body.addView(primaryBottomAction("添加饮食记录") {
                clearDraft()
                showTab(Tab.RECORD)
            })
        }
    }

    private fun buildRecordPage(): View {
        return page(
            if (editingLogId == null) "记录饮食" else "编辑记录",
            "选择照片、拍照或输入餐食描述，让 AI 估算营养后再保存。"
        ) { body ->
            body.addView(card {
                addLabel("餐别")
                val mealSpinner = Spinner(this@MainActivity)
                val meals = MealType.values().toList()
                mealSpinner.adapter = ArrayAdapter(
                    this@MainActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    meals.map { it.label }
                )
                mealSpinner.setSelection(max(0, meals.indexOf(draftMealType)))
                mealSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                        draftMealType = meals[position]
                    }

                    override fun onNothingSelected(parent: AdapterView<*>?) = Unit
                }
                addView(mealSpinner, matchWrap())

                addSpacer(10)
                addLabel("记录时间")
                addInput(draftLoggedAtText, "yyyy-MM-dd HH:mm") { draftLoggedAtText = it }
            })

            body.addView(card {
                addTitle("图片识别")
                val preview = ImageView(this@MainActivity).apply {
                    adjustViewBounds = true
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    background = rounded(COLOR_MUTED, dp(12).toFloat())
                    draftImagePreview?.let { setImageBitmap(it) }
                }
                addView(preview, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(180)).apply {
                    setMargins(0, dp(8), 0, dp(12))
                })
                addRow {
                    addButton("选择照片", tone = ButtonTone.SECONDARY) { openImagePicker() }
                    addButton("拍照", tone = ButtonTone.SECONDARY) { openCamera() }
                }
                addSpacer(8)
                addButton("AI 分析图片", tone = ButtonTone.PRIMARY) {
                    val image = draftImageDataUrl
                    if (image.isNullOrBlank()) {
                        showToast("请先选择照片或拍照")
                    } else {
                        runAiTask("AI 正在分析图片...", {
                            AiClient.analyzeImage(settings, image)
                        }) { result ->
                            applyAiNutrition(result)
                            showTab(Tab.RECORD)
                        }
                    }
                }
            })

            body.addView(card {
                addTitle("文字记录")
                val input = addInput("", "例如：鸡胸肉150g，米饭半碗，西兰花一份", minLineCount = 3) { }
                addSpacer(8)
                addButton("AI 获取营养", tone = ButtonTone.PRIMARY) {
                    val text = input.text.toString().trim()
                    if (text.isBlank()) {
                        showToast("请输入餐食描述")
                    } else {
                        runAiTask("AI 正在估算营养...", {
                            AiClient.analyzeText(settings, text)
                        }) { result ->
                            applyAiNutrition(result)
                            showTab(Tab.RECORD)
                        }
                    }
                }
            })

            body.addView(card {
                addTitle("确认食物")
                if (draftSuggestion.isNotBlank()) addParagraph(draftSuggestion)
                if (draftItems.isEmpty()) {
                    addParagraph("AI 结果或手动添加的食物会显示在这里。保存前可以修改名称、重量和营养值。")
                }
                draftItems.forEachIndexed { index, item ->
                    addFoodEditor(index, item)
                }
                addButton("添加空食物", tone = ButtonTone.SECONDARY) {
                    draftItems.add(FoodItem(name = ""))
                    showTab(Tab.RECORD)
                }
            })

            body.addView(primaryBottomAction(if (editingLogId == null) "保存记录" else "保存修改") {
                saveDraftLog()
            })
            if (editingLogId != null) {
                body.addView(secondaryBottomAction("取消编辑") {
                    clearDraft()
                    showTab(Tab.HISTORY)
                })
            }
        }
    }

    private fun buildRecommendPage(): View {
        val summary = NutritionMath.summary(logs, profile, 7)
        return page("AI 推荐", "结合最近饮食、身体档案和偏好，生成下一餐建议。") { body ->
            body.addView(card {
                addTitle("近 7 日概览")
                addRow {
                    addStat("总热量", summary.totals.calories.roundToInt().toString(), "kcal", COLOR_ACCENT)
                    addStat("完成率", "${(summary.completionRate * 100).roundToInt()}", "%", COLOR_BRAND)
                }
                addSpacer(8)
                addParagraph(summary.balanceMessage)
            })

            body.addView(card {
                addTitle("热量趋势")
                val maxValue = max(1, summary.trends.maxOfOrNull { it.second.roundToInt() } ?: 1)
                summary.trends.forEach { (day, value) ->
                    val row = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                    }
                    row.addView(TextView(this@MainActivity).apply {
                        text = day.substring(5)
                        textSize = 12f
                        setTextColor(COLOR_TEXT_SECONDARY)
                    }, LinearLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.WRAP_CONTENT))
                    row.addView(ProgressBar(this@MainActivity, null, android.R.attr.progressBarStyleHorizontal).apply {
                        max = maxValue
                        progress = value.roundToInt().coerceAtLeast(0)
                    }, LinearLayout.LayoutParams(0, dp(18), 1f))
                    row.addView(TextView(this@MainActivity).apply {
                        text = "${value.roundToInt()}"
                        gravity = Gravity.END
                        textSize = 12f
                        setTextColor(COLOR_TEXT_SECONDARY)
                    }, LinearLayout.LayoutParams(dp(54), ViewGroup.LayoutParams.WRAP_CONTENT))
                    addView(row, matchWrap().apply { setMargins(0, dp(5), 0, dp(5)) })
                }
            })

            recommendation?.let { rec ->
                body.addView(card {
                    addTitle("营养分析")
                    addParagraph(rec.nutritionBalance.ifBlank { "暂无分析内容。" })
                    addSpacer(10)
                    addTitle(rec.nextMealTitle.ifBlank { "下一餐建议" })
                    rec.nextMealItems.forEach { item ->
                        addParagraph("• ${item.name}${if (item.serving.isNotBlank()) "，${item.serving}" else ""}")
                    }
                    if (rec.nextMealReason.isNotBlank()) addParagraph(rec.nextMealReason)
                    if (rec.suggestions.isNotEmpty()) {
                        addSpacer(10)
                        addTitle("行动建议")
                        rec.suggestions.forEach { addParagraph("• $it") }
                    }
                })
            } ?: body.addView(emptyState("还没有 AI 推荐", "添加记录后点击生成，AI 会给出下一餐方案。", null))

            body.addView(primaryBottomAction("生成 AI 建议") {
                if (logs.isEmpty()) {
                    showToast("请先添加饮食记录")
                } else {
                    runAiTask("AI 正在生成营养建议...", {
                        AiClient.generateRecommendation(settings, logs, profile, summary)
                    }) { result ->
                        recommendation = result
                        store.saveRecommendation(result)
                        showTab(Tab.RECOMMEND)
                    }
                }
            })
        }
    }

    private fun buildHistoryPage(): View {
        return page("历史记录", "查看、编辑或删除本机保存的饮食记录。") { body ->
            if (logs.isEmpty()) {
                body.addView(emptyState("暂无历史记录", "保存饮食记录后会显示在这里。") {
                    showTab(Tab.RECORD)
                })
            } else {
                logs.forEach { log ->
                    body.addView(logCard(log, compact = false))
                }
            }
        }
    }

    private fun buildSettingsPage(): View {
        return page("设置", "配置 API key、模型、身体档案和饮食偏好。") { body ->
            body.addView(card {
                addTitle("AI 接口")
                addLabel("Base URL")
                val endpointInput = addInput(settings.endpoint, "https://one.gloscai.com/v1") { }
                addLabel("API key")
                val apiKeyInput = addInput(settings.apiKey, "sk-...", password = true) { }
                addLabel("模型")
                val modelInput = addInput(settings.model, "例如 google/gemini-3-flash") { }
                addSpacer(8)
                listOf("google/gemini-3-flash", "gpt-4o-mini", "gpt-4.1-mini").forEach { model ->
                    addButton(model, tone = ButtonTone.SECONDARY) {
                        modelInput.setText(model)
                    }
                    addSpacer(6)
                }
                addButton("保存 AI 设置", tone = ButtonTone.PRIMARY) {
                    settings = AppSettings(
                        endpoint = endpointInput.text.toString().trim(),
                        apiKey = apiKeyInput.text.toString().trim(),
                        model = modelInput.text.toString().trim()
                    )
                    store.saveSettings(settings)
                    showToast("AI 设置已保存")
                    showTab(Tab.SETTINGS)
                }
            })

            body.addView(card {
                addTitle("身体档案")
                addLabel("性别")
                val genderValues = listOf("male", "female", "other")
                val genderLabels = listOf("男", "女", "其他")
                val genderSpinner = Spinner(this@MainActivity)
                genderSpinner.adapter = ArrayAdapter(
                    this@MainActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    genderLabels
                )
                genderSpinner.setSelection(max(0, genderValues.indexOf(profile.gender)))
                addView(genderSpinner, matchWrap())

                addLabel("年龄")
                val ageInput = addInput(profile.age.takeIf { it > 0 }?.toString().orEmpty(), "例如 30", number = true) { }
                addLabel("身高 cm")
                val heightInput = addInput(profile.heightCm.takeIf { it > 0 }?.round1().orEmpty(), "例如 175", number = true) { }
                addLabel("体重 kg")
                val weightInput = addInput(profile.weightKg.takeIf { it > 0 }?.round1().orEmpty(), "例如 70", number = true) { }
                addLabel("活动水平")
                val activityValues = listOf("sedentary", "light", "moderate", "active", "extreme")
                val activityLabels = listOf("久坐", "轻度", "中等", "活跃", "高强度")
                val activitySpinner = Spinner(this@MainActivity)
                activitySpinner.adapter = ArrayAdapter(
                    this@MainActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    activityLabels
                )
                activitySpinner.setSelection(max(0, activityValues.indexOf(profile.activityLevel)))
                addView(activitySpinner, matchWrap())

                addLabel("饮食偏好/忌口/过敏")
                val prefInput = addInput(profile.foodPreferences, "例如：不吃牛肉，乳糖不耐，少辣", minLineCount = 2) { }
                addButton("保存身体档案", tone = ButtonTone.PRIMARY) {
                    profile = UserProfile(
                        gender = genderValues[genderSpinner.selectedItemPosition],
                        age = ageInput.text.toString().toIntOrNull() ?: 0,
                        heightCm = heightInput.text.toString().toDoubleOrNull() ?: 0.0,
                        weightKg = weightInput.text.toString().toDoubleOrNull() ?: 0.0,
                        activityLevel = activityValues[activitySpinner.selectedItemPosition],
                        foodPreferences = prefInput.text.toString().trim()
                    )
                    store.saveProfile(profile)
                    showToast("身体档案已保存")
                    showTab(Tab.SETTINGS)
                }
            })

            body.addView(card {
                addTitle("本地数据")
                addParagraph("登录、授权、会员与充值已移除。所有饮食记录、API 设置和档案仅保存在本机。")
                addButton("清空本地数据", tone = ButtonTone.DANGER) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("清空本地数据")
                        .setMessage("这会删除所有本机饮食记录、设置和档案。")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("清空") { _, _ ->
                            store.clearAll()
                            reloadState()
                            clearDraft()
                            showTab(Tab.DASHBOARD)
                        }
                        .show()
                }
            })
        }
    }

    private fun logCard(log: FoodLog, compact: Boolean): View {
        val totals = log.totals()
        return card {
            val title = "${log.mealType.label} · ${totals.calories.roundToInt()} kcal"
            addTitle(title)
            addParagraph(NutritionMath.formatTimestamp(log.loggedAt))
            addParagraph(log.items.joinToString("、") { it.name.ifBlank { "未命名" } })
            if (!compact) {
                addParagraph("蛋白质 ${totals.protein.round1()} g · 碳水 ${totals.carbs.round1()} g · 脂肪 ${totals.fat.round1()} g")
                if (log.suggestion.isNotBlank()) addParagraph(log.suggestion)
                addRow {
                    addButton("编辑", tone = ButtonTone.SECONDARY) {
                        startEdit(log)
                    }
                    addButton("删除", tone = ButtonTone.DANGER) {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("删除记录")
                            .setMessage("确定删除这条饮食记录吗？")
                            .setNegativeButton("取消", null)
                            .setPositiveButton("删除") { _, _ ->
                                store.deleteLog(log.id)
                                reloadState()
                                showTab(Tab.HISTORY)
                            }
                            .show()
                    }
                }
            }
        }
    }

    private fun LinearLayout.addFoodEditor(index: Int, item: FoodItem) {
        val container = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(COLOR_MUTED, dp(12).toFloat())
        }
        container.addView(TextView(this@MainActivity).apply {
            text = "食物 ${index + 1}"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(COLOR_TEXT_PRIMARY)
        })
        container.addLabel("名称")
        container.addInput(item.name, "食物名称") { item.name = it }
        container.addLabel("重量 g")
        container.addInput(item.weight.takeIf { it > 0 }?.round1().orEmpty(), "克", number = true) {
            item.weight = it.toDoubleOrNull() ?: 0.0
        }
        container.addRow {
            addNumberField("热量 kcal", item.calories) { item.calories = it }
            addNumberField("蛋白质 g", item.protein) { item.protein = it }
        }
        container.addRow {
            addNumberField("碳水 g", item.carbs) { item.carbs = it }
            addNumberField("脂肪 g", item.fat) { item.fat = it }
        }
        container.addButton("移除此食物", tone = ButtonTone.DANGER) {
            draftItems.removeAt(index)
            showTab(Tab.RECORD)
        }
        addView(container, matchWrap().apply { setMargins(0, dp(10), 0, dp(4)) })
    }

    private fun LinearLayout.addNumberField(label: String, value: Double, onChange: (Double) -> Unit) {
        val field = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
        }
        field.addLabel(label)
        field.addInput(value.round1(), "0", number = true) {
            onChange(it.toDoubleOrNull() ?: 0.0)
        }
        addView(field, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(dp(3), 0, dp(3), 0)
        })
    }

    private fun applyAiNutrition(result: AiNutritionResult) {
        draftItems = result.items.map { it.copyMutable() }.toMutableList()
        draftSuggestion = result.suggestion
    }

    private fun saveDraftLog() {
        val cleanItems = draftItems
            .map { it.copyMutable().apply { name = name.trim() } }
            .filter { it.name.isNotBlank() }
            .toMutableList()
        if (cleanItems.isEmpty()) {
            showToast("请至少添加一个食物")
            return
        }
        val loggedAt = NutritionMath.parseTimestamp(draftLoggedAtText) ?: System.currentTimeMillis()
        val log = FoodLog(
            id = editingLogId ?: UUID.randomUUID().toString(),
            mealType = draftMealType,
            loggedAt = loggedAt,
            items = cleanItems,
            suggestion = draftSuggestion
        )
        log.healthScore = NutritionMath.computeHealthScore(log.totals())
        store.upsertLog(log)
        reloadState()
        clearDraft()
        showToast("记录已保存")
        showTab(Tab.DASHBOARD)
    }

    private fun startEdit(log: FoodLog) {
        editingLogId = log.id
        draftMealType = log.mealType
        draftLoggedAtText = NutritionMath.formatTimestamp(log.loggedAt)
        draftItems = log.items.map { it.copyMutable() }.toMutableList()
        draftSuggestion = log.suggestion
        draftImageDataUrl = null
        draftImagePreview = null
        showTab(Tab.RECORD)
    }

    private fun clearDraft() {
        editingLogId = null
        draftItems = mutableListOf()
        draftSuggestion = ""
        draftImageDataUrl = null
        draftImagePreview = null
        draftMealType = MealType.guessForNow(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        draftLoggedAtText = NutritionMath.defaultTimestampText()
    }

    private fun openImagePicker() {
        runCatching {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(Intent.createChooser(intent, "选择食物照片"), REQUEST_PICK_IMAGE)
        }.onFailure { showToast("无法打开相册") }
    }

    private fun openCamera() {
        runCatching {
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            startActivityForResult(intent, REQUEST_CAMERA)
        }.onFailure { showToast("无法打开相机") }
    }

    private fun bitmapFromUri(uri: Uri): Bitmap {
        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("无法读取图片")
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalStateException("图片格式不支持")
    }

    private fun bitmapToDataUrl(bitmap: Bitmap): String {
        val scaled = scaleBitmap(bitmap, 1280)
        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 86, output)
        val encoded = android.util.Base64.encodeToString(output.toByteArray(), android.util.Base64.NO_WRAP)
        return "data:image/jpeg;base64,$encoded"
    }

    private fun scaleBitmap(bitmap: Bitmap, maxSide: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longSide = max(width, height)
        if (longSide <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / longSide.toFloat()
        return Bitmap.createScaledBitmap(bitmap, (width * ratio).roundToInt(), (height * ratio).roundToInt(), true)
    }

    private fun <T> runAiTask(message: String, task: () -> T, onSuccess: (T) -> Unit) {
        val progress = ProgressBar(this)
        val dialog = AlertDialog.Builder(this)
            .setTitle(message)
            .setView(progress)
            .setCancelable(false)
            .create()
        dialog.show()
        Thread {
            runCatching { task() }
                .onSuccess { result ->
                    runOnUiThread {
                        dialog.dismiss()
                        onSuccess(result)
                    }
                }
                .onFailure { error ->
                    runOnUiThread {
                        dialog.dismiss()
                        showToast(error.message ?: "AI 请求失败")
                    }
                }
        }.start()
    }

    private fun page(title: String, subtitle: String, build: (LinearLayout) -> Unit): View {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }
        body.addView(TextView(this).apply {
            text = title
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(COLOR_TEXT_PRIMARY)
        }, matchWrap())
        body.addView(TextView(this).apply {
            text = subtitle
            textSize = 15f
            setTextColor(COLOR_TEXT_SECONDARY)
            setPadding(0, dp(6), 0, dp(18))
        }, matchWrap())
        build(body)
        scroll.addView(body, ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return scroll
    }

    private fun card(build: LinearLayout.() -> Unit): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = rounded(Color.WHITE, dp(16).toFloat(), COLOR_BORDER)
            build()
        }.apply {
            layoutParams = matchWrap().apply { setMargins(0, 0, 0, dp(14)) }
        }
    }

    private fun emptyState(title: String, subtitle: String, action: (() -> Unit)?): View {
        return card {
            gravity = Gravity.CENTER_HORIZONTAL
            addTitle(title)
            addParagraph(subtitle)
            action?.let {
                addSpacer(8)
                addButton("开始记录", tone = ButtonTone.PRIMARY) { it() }
            }
        }
    }

    private fun sectionHeader(title: String): View {
        return TextView(this).apply {
            text = title
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(COLOR_TEXT_PRIMARY)
            setPadding(0, dp(8), 0, dp(10))
        }
    }

    private fun primaryBottomAction(label: String, onClick: () -> Unit): View {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = rounded(COLOR_BRAND, dp(16).toFloat())
            setOnClickListener { onClick() }
        }.apply {
            layoutParams = matchWrap().apply { setMargins(0, dp(4), 0, dp(10)) }
        }
    }

    private fun secondaryBottomAction(label: String, onClick: () -> Unit): View {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 15f
            setTextColor(COLOR_TEXT_PRIMARY)
            background = rounded(Color.WHITE, dp(16).toFloat(), COLOR_BORDER)
            setOnClickListener { onClick() }
        }.apply {
            layoutParams = matchWrap().apply { setMargins(0, 0, 0, dp(10)) }
        }
    }

    private fun LinearLayout.addTitle(text: String) {
        addView(TextView(this@MainActivity).apply {
            this.text = text
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(COLOR_TEXT_PRIMARY)
        }, matchWrap())
    }

    private fun LinearLayout.addParagraph(text: String) {
        addView(TextView(this@MainActivity).apply {
            this.text = text
            textSize = 14f
            setTextColor(COLOR_TEXT_SECONDARY)
            setLineSpacing(0f, 1.12f)
            setPadding(0, dp(6), 0, dp(2))
        }, matchWrap())
    }

    private fun LinearLayout.addLabel(text: String) {
        addView(TextView(this@MainActivity).apply {
            this.text = text
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(COLOR_TEXT_SECONDARY)
            setPadding(0, dp(10), 0, dp(5))
        }, matchWrap())
    }

    private fun LinearLayout.addInput(
        value: String,
        hint: String,
        number: Boolean = false,
        password: Boolean = false,
        minLineCount: Int = 1,
        onChange: (String) -> Unit
    ): EditText {
        val input = EditText(this@MainActivity).apply {
            setText(value)
            this.hint = hint
            textSize = 15f
            setTextColor(COLOR_TEXT_PRIMARY)
            setHintTextColor(COLOR_TEXT_SECONDARY)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            minLines = minLineCount
            background = rounded(Color.WHITE, dp(12).toFloat(), COLOR_BORDER)
            inputType = when {
                password -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                number -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                minLineCount > 1 -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                else -> InputType.TYPE_CLASS_TEXT
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    onChange(s?.toString().orEmpty())
                }
            })
        }
        addView(input, matchWrap())
        return input
    }

    private fun LinearLayout.addRow(build: LinearLayout.() -> Unit) {
        val row = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            build()
        }
        addView(row, matchWrap())
    }

    private fun LinearLayout.addStat(label: String, value: String, unit: String, color: Int) {
        val box = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(COLOR_MUTED, dp(12).toFloat())
        }
        box.addView(TextView(this@MainActivity).apply {
            text = label
            textSize = 12f
            setTextColor(COLOR_TEXT_SECONDARY)
        })
        box.addView(TextView(this@MainActivity).apply {
            text = "$value $unit"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(color)
        })
        addView(box, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(dp(4), 0, dp(4), 0)
        })
    }

    private fun LinearLayout.addButton(label: String, tone: ButtonTone, onClick: () -> Unit) {
        val (backgroundColor, textColor, strokeColor) = when (tone) {
            ButtonTone.PRIMARY -> Triple(COLOR_BRAND, Color.WHITE, null)
            ButtonTone.SECONDARY -> Triple(Color.WHITE, COLOR_TEXT_PRIMARY, COLOR_BORDER)
            ButtonTone.DANGER -> Triple(Color.WHITE, COLOR_DANGER, COLOR_DANGER)
        }
        val button = Button(this@MainActivity).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            setTextColor(textColor)
            background = rounded(backgroundColor, dp(12).toFloat(), strokeColor)
            setOnClickListener { onClick() }
        }
        val params = if (orientation == LinearLayout.HORIZONTAL) {
            LinearLayout.LayoutParams(0, dp(46), 1f)
        } else {
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46))
        }
        addView(button, params.apply {
            setMargins(dp(4), dp(4), dp(4), dp(4))
        })
    }

    private fun LinearLayout.addSpacer(height: Int) {
        addView(View(this@MainActivity), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun matchWrap(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun rounded(color: Int, radius: Float, strokeColor: Int? = null): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            strokeColor?.let { setStroke(dp(1), it) }
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).roundToInt()
    }

    private fun Double.round1(): String {
        return if (this % 1.0 == 0.0) {
            roundToInt().toString()
        } else {
            String.format("%.1f", this)
        }
    }

    private enum class ButtonTone {
        PRIMARY,
        SECONDARY,
        DANGER
    }

    companion object {
        private const val REQUEST_PICK_IMAGE = 1001
        private const val REQUEST_CAMERA = 1002

        private val COLOR_BRAND = Color.rgb(16, 185, 129)
        private val COLOR_BRAND_DARK = Color.rgb(4, 120, 87)
        private val COLOR_ACCENT = Color.rgb(249, 115, 22)
        private val COLOR_BACKGROUND = Color.rgb(248, 250, 252)
        private val COLOR_MUTED = Color.rgb(243, 244, 246)
        private val COLOR_BORDER = Color.rgb(229, 231, 235)
        private val COLOR_TEXT_PRIMARY = Color.rgb(17, 24, 39)
        private val COLOR_TEXT_SECONDARY = Color.rgb(107, 114, 128)
        private val COLOR_DANGER = Color.rgb(220, 38, 38)
    }
}
