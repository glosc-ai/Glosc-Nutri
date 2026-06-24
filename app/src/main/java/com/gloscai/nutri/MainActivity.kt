package com.gloscai.nutri

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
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
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import com.google.firebase.analytics.FirebaseAnalytics
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private lateinit var analytics: FirebaseAnalytics
    private lateinit var store: LocalStore
    private lateinit var updateClient: GitHubReleaseUpdateClient
    private lateinit var root: LinearLayout
    private lateinit var contentHost: FrameLayout
    private lateinit var navBar: LinearLayout
    private var backCallback: OnBackInvokedCallback? = null

    private var logs: MutableList<FoodLog> = mutableListOf()
    private var settings: AppSettings = AppSettings()
    private var profile: UserProfile = UserProfile()
    private var recommendation: AiRecommendation? = null
    private var fetchedModelIds: List<String> = emptyList()
    private var updateStatus: AppUpdateStatus? = null
    private var updateLoading: Boolean = false
    private var updateError: String = ""
    private var shownUpdateTag: String = ""
    private var onboardingCompleted: Boolean = false
    private var onboardingDraftReady: Boolean = false
    private var onboardingStepIndex: Int = 0
    private var onboardingTouchStartX: Float = 0f
    private var onboardingTouchStartY: Float = 0f
    private var onboardingEndpoint: String = AppSettings().endpoint
    private var onboardingApiKey: String = ""
    private var onboardingModel: String = AppSettings().model
    private var onboardingGender: String = "other"
    private var onboardingAge: String = ""
    private var onboardingHeight: String = ""
    private var onboardingWeight: String = ""
    private var onboardingActivity: String = "moderate"
    private var onboardingPreferences: String = ""
    private var currentTab: Tab = Tab.DASHBOARD
    private var historyCalendarInitialized: Boolean = false
    private var historyCalendarYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    private var historyCalendarMonth: Int = Calendar.getInstance().get(Calendar.MONTH)
    private var selectedHistoryDayKey: String = NutritionMath.dayKey(System.currentTimeMillis())
    private var currentScreenName: String? = null

    private var draftItems: MutableList<FoodItem> = mutableListOf()
    private var draftSuggestion: String = ""
    private var draftImageDataUrl: String? = null
    private var draftImagePreview: Bitmap? = null
    private var draftFoodText: String = ""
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
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        analytics = FirebaseAnalytics.getInstance(this)
        store = LocalStore(this)
        updateClient = GitHubReleaseUpdateClient(File(filesDir, "updates"))
        registerBackCallback()
        reloadState()
        buildShell()
        if (onboardingCompleted) {
            showTab(Tab.DASHBOARD)
            checkForUpdates(silent = true)
        } else {
            showOnboarding(resetDraft = true)
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (handleOnboardingSwipe(event)) return true
        return super.dispatchTouchEvent(event)
    }

    @Suppress("DEPRECATION")
    @SuppressLint("GestureBackNavigation")
    override fun onBackPressed() {
        if (!handleBackNavigation()) super.onBackPressed()
    }

    override fun onDestroy() {
        unregisterBackCallback()
        super.onDestroy()
    }

    private fun handleBackNavigation(): Boolean {
        if (clearFocusedInput()) return true
        if (isOnboardingVisible()) {
            if (onboardingStepIndex > 0) {
                goToOnboardingStep(onboardingStepIndex - 1)
            } else {
                finishOnboardingWithoutChangingDraft()
            }
            return true
        }
        if (currentTab != Tab.DASHBOARD) {
            showTab(Tab.DASHBOARD)
            return true
        }
        return false
    }

    private fun registerBackCallback() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val callback = OnBackInvokedCallback {
                if (!handleBackNavigation()) finish()
            }
            backCallback = callback
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback
            )
        }
    }

    private fun unregisterBackCallback() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
        }
        backCallback = null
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
        onboardingCompleted = store.loadOnboardingCompleted()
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
            setBackgroundColor(COLOR_SURFACE)
        }
        root.addView(contentHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(navBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(72)))
        setContentView(root)
    }

    private fun showTab(tab: Tab) {
        currentTab = tab
        navBar.visibility = View.VISIBLE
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
        logScreenView("tab_${tab.name.lowercase()}")
    }

    private fun showOnboarding(resetDraft: Boolean = false) {
        if (resetDraft || !onboardingDraftReady) {
            initOnboardingDraft()
        }
        navBar.visibility = View.GONE
        contentHost.removeAllViews()
        contentHost.addView(
            buildOnboardingPage(),
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        logScreenView("onboarding_step_${onboardingStepIndex + 1}")
    }

    private fun logScreenView(screenName: String) {
        if (currentScreenName == screenName) return
        currentScreenName = screenName
        analytics.logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
            }
        )
    }

    private fun initOnboardingDraft() {
        onboardingDraftReady = true
        onboardingStepIndex = 0
        onboardingEndpoint = settings.endpoint
        onboardingApiKey = settings.apiKey
        onboardingModel = settings.model
        onboardingGender = profile.gender.takeIf { it in GENDER_VALUES } ?: "other"
        onboardingAge = profile.age.takeIf { it > 0 }?.toString().orEmpty()
        onboardingHeight = profile.heightCm.takeIf { it > 0 }?.round1().orEmpty()
        onboardingWeight = profile.weightKg.takeIf { it > 0 }?.round1().orEmpty()
        onboardingActivity = profile.activityLevel.takeIf { it in ACTIVITY_VALUES } ?: "moderate"
        onboardingPreferences = profile.foodPreferences
    }

    private fun handleOnboardingSwipe(event: MotionEvent): Boolean {
        if (!::navBar.isInitialized || navBar.visibility != View.GONE) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                onboardingTouchStartX = event.x
                onboardingTouchStartY = event.y
            }
            MotionEvent.ACTION_UP -> {
                val deltaX = event.x - onboardingTouchStartX
                val deltaY = event.y - onboardingTouchStartY
                if (abs(deltaX) > dp(72) && abs(deltaX) > abs(deltaY) * 1.35f) {
                    return if (deltaX < 0) {
                        goToOnboardingStep(onboardingStepIndex + 1)
                    } else {
                        goToOnboardingStep(onboardingStepIndex - 1)
                    }
                }
            }
        }
        return false
    }

    private fun goToOnboardingStep(step: Int): Boolean {
        val target = step.coerceIn(0, ONBOARDING_STEP_COUNT - 1)
        if (target == onboardingStepIndex) return false
        onboardingStepIndex = target
        showOnboarding()
        return true
    }

    private fun isOnboardingVisible(): Boolean {
        return ::navBar.isInitialized && navBar.visibility == View.GONE
    }

    private fun clearFocusedInput(): Boolean {
        val focused = currentFocus
        if (focused !is EditText) return false
        val keyboard = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        keyboard?.hideSoftInputFromWindow(focused.windowToken, 0)
        focused.clearFocus()
        return true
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
                setTextColor(if (selected) COLOR_PRIMARY_ON else COLOR_TEXT_SECONDARY)
                background = rounded(if (selected) COLOR_BRAND else Color.TRANSPARENT, dp(18).toFloat())
                setOnClickListener { showTab(tab) }
            }
            val params = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                setMargins(dp(3), 0, dp(3), 0)
            }
            navBar.addView(item, params)
        }
    }

    private fun buildOnboardingPage(): View {
        return page(onboardingTitle(), onboardingSubtitle()) { body ->
            body.addView(onboardingProgress())
            when (onboardingStepIndex) {
                0 -> buildOnboardingIntroStep(body)
                1 -> buildOnboardingAiStep(body)
                2 -> buildOnboardingProfileStep(body)
                else -> buildOnboardingFinishStep(body)
            }
            body.addView(onboardingNavigation())
        }
    }

    private fun onboardingTitle(): String {
        return when (onboardingStepIndex) {
            0 -> "初始化设定"
            1 -> "AI 接口"
            2 -> "身体档案"
            else -> "确认完成"
        }
    }

    private fun onboardingSubtitle(): String {
        return when (onboardingStepIndex) {
            0 -> "先完成基础配置，让餐食识别、营养看板和下一餐建议更贴合你的使用场景。"
            1 -> "配置用于图片识别、文字营养估算和下一餐推荐的接口。"
            2 -> "补充基础身体信息，便于估算消耗和判断摄入是否均衡。"
            else -> "检查初始化信息，完成后进入今日看板。"
        }
    }

    private fun buildOnboardingIntroStep(body: LinearLayout) {
        body.addView(card {
            addTitle("需要完成 3 项信息")
            addParagraph("AI 接口用于识别餐食、估算营养和生成推荐。")
            addParagraph("身体档案用于估算每日消耗和摄入缺口。")
            addParagraph("饮食偏好会作为推荐约束，避免不合适的食物。")
        })
        body.addView(card {
            addTitle("本机保存")
            addParagraph("API key、身体档案、饮食记录和推荐结果仅保存在本机。")
        })
    }

    private fun buildOnboardingAiStep(body: LinearLayout) {
        body.addView(card {
            addTitle("AI 接口")
            addParagraph("默认使用 one.gloscai.com/v1，后续可在设置页修改。")
            addLabel("Base URL")
            addInput(onboardingEndpoint, "https://one.gloscai.com/v1") {
                onboardingEndpoint = it
            }
            addLabel("API key")
            addInput(onboardingApiKey, "sk-...", password = true) {
                onboardingApiKey = it
            }
            addApiKeyGuide()
            addLabel("模型")
            val modelPicker = addModelDropdown(onboardingModel) {
                onboardingModel = it
            }
            addSpacer(8)
            addButton("获取模型列表", tone = ButtonTone.SECONDARY) {
                refreshModelDropdown(
                    endpoint = onboardingEndpoint,
                    apiKey = onboardingApiKey,
                    selectedModel = onboardingModel,
                    picker = modelPicker
                ) {
                    onboardingModel = it
                }
            }
        })
    }

    private fun buildOnboardingProfileStep(body: LinearLayout) {
        body.addView(card {
            addTitle("身体档案")
            addLabel("性别")
            val genderSpinner = Spinner(this@MainActivity)
            genderSpinner.adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                GENDER_LABELS
            )
            genderSpinner.setSelection(max(0, GENDER_VALUES.indexOf(onboardingGender)))
            genderSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    onboardingGender = GENDER_VALUES[position]
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
            addView(genderSpinner, matchWrap())

            addLabel("年龄")
            addInput(onboardingAge, "例如 30", number = true) {
                onboardingAge = it
            }
            addLabel("身高 cm")
            addInput(onboardingHeight, "例如 175", number = true) {
                onboardingHeight = it
            }
            addLabel("体重 kg")
            addInput(onboardingWeight, "例如 70", number = true) {
                onboardingWeight = it
            }
            addLabel("活动水平")
            val activitySpinner = Spinner(this@MainActivity)
            activitySpinner.adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                ACTIVITY_LABELS
            )
            activitySpinner.setSelection(max(0, ACTIVITY_VALUES.indexOf(onboardingActivity)))
            activitySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    onboardingActivity = ACTIVITY_VALUES[position]
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
            addView(activitySpinner, matchWrap())

            addLabel("饮食偏好/忌口/过敏")
            addInput(onboardingPreferences, "例如：不吃牛肉，乳糖不耐，少辣", minLineCount = 2) {
                onboardingPreferences = it
            }
        })
    }

    private fun buildOnboardingFinishStep(body: LinearLayout) {
        body.addView(card {
            addTitle("初始化摘要")
            addParagraph("AI 接口：${onboardingEndpoint.trim().ifBlank { AppSettings().endpoint }}")
            addParagraph("模型：${onboardingModel.trim().ifBlank { AppSettings().model }}")
            addParagraph("API key：${if (onboardingApiKey.isBlank()) "未填写" else "已填写"}")
            addParagraph("身体档案：${profileDraftSummary()}")
            addParagraph("饮食偏好：${onboardingPreferences.trim().ifBlank { "未填写" }}")
        })
        body.addView(card {
            addTitle("下一步")
            addParagraph("完成后会进入今日看板。拍照、选图或文字描述餐食即可开始记录。")
        })
    }

    private fun profileDraftSummary(): String {
        val parts = mutableListOf<String>()
        GENDER_LABELS.getOrNull(GENDER_VALUES.indexOf(onboardingGender))?.let { parts.add(it) }
        onboardingAge.toIntOrNull()?.takeIf { it > 0 }?.let { parts.add("${it}岁") }
        onboardingHeight.toDoubleOrNull()?.takeIf { it > 0 }?.let { parts.add("${it.round1()}cm") }
        onboardingWeight.toDoubleOrNull()?.takeIf { it > 0 }?.let { parts.add("${it.round1()}kg") }
        ACTIVITY_LABELS.getOrNull(ACTIVITY_VALUES.indexOf(onboardingActivity))?.let { parts.add(it) }
        return parts.joinToString(" / ").ifBlank { "未填写" }
    }

    private fun onboardingProgress(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(14))
        }
        repeat(ONBOARDING_STEP_COUNT) { index ->
            row.addView(View(this).apply {
                background = rounded(if (index <= onboardingStepIndex) COLOR_BRAND else COLOR_BORDER, dp(4).toFloat())
            }, LinearLayout.LayoutParams(0, dp(6), 1f).apply {
                setMargins(dp(3), 0, dp(3), 0)
            })
        }
        return row
    }

    private fun onboardingNavigation(): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val backLabel = if (onboardingStepIndex == 0) "暂时跳过" else "上一步"
            addButton(backLabel, tone = ButtonTone.SECONDARY) {
                if (onboardingStepIndex == 0) {
                    skipOnboarding()
                } else {
                    goToOnboardingStep(onboardingStepIndex - 1)
                }
            }
            val nextLabel = if (onboardingStepIndex == ONBOARDING_STEP_COUNT - 1) "完成初始化" else "下一步"
            addButton(nextLabel, tone = ButtonTone.PRIMARY) {
                if (onboardingStepIndex == ONBOARDING_STEP_COUNT - 1) {
                    finishOnboarding()
                } else {
                    goToOnboardingStep(onboardingStepIndex + 1)
                }
            }
        }.apply {
            layoutParams = matchWrap().apply { setMargins(0, dp(4), 0, dp(10)) }
        }
    }

    private fun finishOnboarding() {
        settings = AppSettings(
            endpoint = onboardingEndpoint.trim().ifBlank { AppSettings().endpoint },
            apiKey = onboardingApiKey.trim(),
            model = onboardingModel.trim().ifBlank { AppSettings().model }
        )
        profile = UserProfile(
            gender = onboardingGender,
            age = onboardingAge.toIntOrNull() ?: 0,
            heightCm = onboardingHeight.toDoubleOrNull() ?: 0.0,
            weightKg = onboardingWeight.toDoubleOrNull() ?: 0.0,
            activityLevel = onboardingActivity,
            foodPreferences = onboardingPreferences.trim()
        )
        store.saveSettings(settings)
        store.saveProfile(profile)
        store.saveOnboardingCompleted(true)
        onboardingDraftReady = false
        reloadState()
        showToast("初始化已完成")
        showTab(Tab.DASHBOARD)
    }

    private fun skipOnboarding() {
        store.saveOnboardingCompleted(true)
        onboardingDraftReady = false
        reloadState()
        showToast("可以稍后在设置页补充")
        showTab(Tab.DASHBOARD)
    }

    private fun finishOnboardingWithoutChangingDraft() {
        store.saveOnboardingCompleted(true)
        onboardingDraftReady = false
        reloadState()
        showTab(currentTab)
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
                val input = addInput(draftFoodText, "例如：鸡胸肉150g，米饭半碗，西兰花一份", minLineCount = 3) {
                    draftFoodText = it
                }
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
        return page("历史记录", "按日期查看、编辑或删除本机保存的饮食记录。") { body ->
            if (logs.isEmpty()) {
                body.addView(emptyState("暂无历史记录", "保存饮食记录后会显示在这里。") {
                    showTab(Tab.RECORD)
                })
            } else {
                ensureHistoryCalendarSelection()
                val logsByDay = logs.groupBy { NutritionMath.dayKey(it.loggedAt) }
                val selectedLogs = logsByDay[selectedHistoryDayKey].orEmpty()
                    .sortedByDescending { it.loggedAt }

                body.addView(buildHistoryCalendar(logsByDay))
                body.addView(buildSelectedHistoryDaySummary(selectedLogs))

                selectedLogs.forEach { log ->
                    body.addView(logCard(log, compact = false))
                }
            }
        }
    }

    private fun ensureHistoryCalendarSelection() {
        if (historyCalendarInitialized) return
        val initialTime = logs.maxByOrNull { it.loggedAt }?.loggedAt ?: System.currentTimeMillis()
        val calendar = calendarFromMillis(initialTime)
        historyCalendarYear = calendar.get(Calendar.YEAR)
        historyCalendarMonth = calendar.get(Calendar.MONTH)
        selectedHistoryDayKey = NutritionMath.dayKey(initialTime)
        historyCalendarInitialized = true
    }

    private fun buildHistoryCalendar(logsByDay: Map<String, List<FoodLog>>): View {
        return card {
            addHistoryCalendarHeader()
            addHistoryWeekdayHeader()
            addHistoryMonthGrid(logsByDay)
        }
    }

    private fun LinearLayout.addHistoryCalendarHeader() {
        val row = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(historyNavButton("上月") {
            moveHistoryMonth(-1)
        }, LinearLayout.LayoutParams(dp(64), dp(40)).apply {
            setMargins(0, 0, dp(8), 0)
        })
        row.addView(TextView(this@MainActivity).apply {
            text = "${historyCalendarYear} 年 ${historyCalendarMonth + 1} 月"
            gravity = Gravity.CENTER
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(COLOR_TEXT_PRIMARY)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(historyNavButton("下月") {
            moveHistoryMonth(1)
        }, LinearLayout.LayoutParams(dp(64), dp(40)).apply {
            setMargins(dp(8), 0, 0, 0)
        })
        addView(row, matchWrap().apply { setMargins(0, 0, 0, dp(12)) })
    }

    private fun LinearLayout.addHistoryWeekdayHeader() {
        val row = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
            row.addView(TextView(this@MainActivity).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(COLOR_TEXT_SECONDARY)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        addView(row, matchWrap().apply { setMargins(0, 0, 0, dp(6)) })
    }

    private fun LinearLayout.addHistoryMonthGrid(logsByDay: Map<String, List<FoodLog>>) {
        val firstDay = calendarAt(historyCalendarYear, historyCalendarMonth, 1)
        val leadingDays = (firstDay.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val daysInMonth = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
        val todayKey = NutritionMath.dayKey(System.currentTimeMillis())

        repeat(HISTORY_CALENDAR_ROWS) { week ->
            val row = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            repeat(HISTORY_CALENDAR_COLUMNS) { weekday ->
                val cellIndex = week * HISTORY_CALENDAR_COLUMNS + weekday
                val day = cellIndex - leadingDays + 1
                val cell = if (day in 1..daysInMonth) {
                    val key = historyDayKey(historyCalendarYear, historyCalendarMonth, day)
                    val dayLogs = logsByDay[key].orEmpty()
                    historyDayCell(
                        day = day,
                        key = key,
                        logs = dayLogs,
                        selected = key == selectedHistoryDayKey,
                        today = key == todayKey
                    )
                } else {
                    View(this@MainActivity)
                }
                row.addView(cell, LinearLayout.LayoutParams(0, dp(58), 1f).apply {
                    setMargins(dp(2), dp(2), dp(2), dp(2))
                })
            }
            addView(row, matchWrap())
        }
    }

    private fun historyDayCell(
        day: Int,
        key: String,
        logs: List<FoodLog>,
        selected: Boolean,
        today: Boolean
    ): View {
        val hasLogs = logs.isNotEmpty()
        val backgroundColor = when {
            selected -> COLOR_BRAND
            hasLogs -> COLOR_MUTED
            else -> COLOR_SURFACE
        }
        val strokeColor = when {
            selected -> COLOR_BRAND_DARK
            today -> COLOR_ACCENT
            hasLogs -> COLOR_BORDER
            else -> COLOR_FIELD
        }
        val textColor = if (selected) COLOR_PRIMARY_ON else COLOR_TEXT_PRIMARY
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            setPadding(dp(2), dp(5), dp(2), dp(4))
            background = rounded(backgroundColor, dp(10).toFloat(), strokeColor)
            isClickable = true
            setOnClickListener {
                selectedHistoryDayKey = key
                showTab(Tab.HISTORY)
            }
            addView(TextView(this@MainActivity).apply {
                text = day.toString()
                gravity = Gravity.CENTER
                textSize = 13f
                typeface = if (selected || today || hasLogs) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(textColor)
                includeFontPadding = false
            }, matchWrap())
            if (hasLogs) {
                val totals = NutritionMath.summarize(logs.flatMap { it.items })
                addView(TextView(this@MainActivity).apply {
                    text = "${logs.size}餐"
                    gravity = Gravity.CENTER
                    textSize = 9f
                    setTextColor(if (selected) COLOR_PRIMARY_ON else COLOR_BRAND_DARK)
                    includeFontPadding = false
                }, matchWrap())
                addView(TextView(this@MainActivity).apply {
                    text = totals.calories.roundToInt().toString()
                    gravity = Gravity.CENTER
                    textSize = 9f
                    setTextColor(if (selected) COLOR_PRIMARY_ON else COLOR_TEXT_SECONDARY)
                    includeFontPadding = false
                }, matchWrap())
            }
        }
    }

    private fun buildSelectedHistoryDaySummary(selectedLogs: List<FoodLog>): View {
        return card {
            if (selectedLogs.isEmpty()) {
                addTitle("${selectedHistoryDayKey} · 无记录")
                addParagraph("选择日历中有标记的日期，或添加一条新的饮食记录。")
                addButton("添加记录", tone = ButtonTone.PRIMARY) {
                    clearDraft()
                    draftLoggedAtText = "$selectedHistoryDayKey 12:00"
                    showTab(Tab.RECORD)
                }
            } else {
                val totals = NutritionMath.summarize(selectedLogs.flatMap { it.items })
                addTitle("${selectedHistoryDayKey} · ${selectedLogs.size} 餐")
                addRow {
                    addStat("热量", totals.calories.roundToInt().toString(), "kcal", COLOR_ACCENT)
                    addStat("健康分", selectedLogs.map { it.healthScore }.average().roundToInt().toString(), "/100", COLOR_BRAND)
                }
                addSpacer(10)
                addRow {
                    addStat("蛋白质", totals.protein.round1(), "g", COLOR_BRAND_DARK)
                    addStat("碳水", totals.carbs.round1(), "g", COLOR_TEXT_PRIMARY)
                }
            }
        }
    }

    private fun historyNavButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            setTextColor(COLOR_TEXT_PRIMARY)
            background = rounded(COLOR_SURFACE, dp(12).toFloat(), COLOR_BORDER)
            setOnClickListener { onClick() }
        }
    }

    private fun moveHistoryMonth(delta: Int) {
        val calendar = calendarAt(historyCalendarYear, historyCalendarMonth, 1).apply {
            add(Calendar.MONTH, delta)
        }
        historyCalendarYear = calendar.get(Calendar.YEAR)
        historyCalendarMonth = calendar.get(Calendar.MONTH)
        selectedHistoryDayKey = firstHistoryLogDayInVisibleMonth()
            ?: historyDayKey(historyCalendarYear, historyCalendarMonth, 1)
        showTab(Tab.HISTORY)
    }

    private fun firstHistoryLogDayInVisibleMonth(): String? {
        return logs
            .filter { isInHistoryVisibleMonth(it.loggedAt) }
            .maxByOrNull { it.loggedAt }
            ?.let { NutritionMath.dayKey(it.loggedAt) }
    }

    private fun isInHistoryVisibleMonth(timeMillis: Long): Boolean {
        val calendar = calendarFromMillis(timeMillis)
        return calendar.get(Calendar.YEAR) == historyCalendarYear &&
            calendar.get(Calendar.MONTH) == historyCalendarMonth
    }

    private fun historyDayKey(year: Int, month: Int, day: Int): String {
        return NutritionMath.dayKey(calendarAt(year, month, day).timeInMillis)
    }

    private fun calendarFromMillis(timeMillis: Long): Calendar {
        return Calendar.getInstance().apply {
            timeInMillis = timeMillis
        }
    }

    private fun calendarAt(year: Int, month: Int, day: Int): Calendar {
        return Calendar.getInstance().apply {
            clear()
            set(year, month, day, 0, 0, 0)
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
                addApiKeyGuide()
                addLabel("模型")
                var selectedModel = settings.model
                val modelPicker = addModelDropdown(selectedModel) {
                    selectedModel = it
                }
                addSpacer(8)
                addButton("获取模型列表", tone = ButtonTone.SECONDARY) {
                    refreshModelDropdown(
                        endpoint = endpointInput.text.toString(),
                        apiKey = apiKeyInput.text.toString(),
                        selectedModel = selectedModel,
                        picker = modelPicker
                    ) {
                        selectedModel = it
                    }
                }
                addButton("保存 AI 设置", tone = ButtonTone.PRIMARY) {
                    settings = AppSettings(
                        endpoint = endpointInput.text.toString().trim(),
                        apiKey = apiKeyInput.text.toString().trim(),
                        model = selectedModel.trim()
                    )
                    store.saveSettings(settings)
                    showToast("AI 设置已保存")
                    showTab(Tab.SETTINGS)
                }
            })

            body.addView(buildUpdatePanel())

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
                addButton("重新打开初始化引导", tone = ButtonTone.SECONDARY) {
                    store.saveOnboardingCompleted(false)
                    reloadState()
                    showOnboarding(resetDraft = true)
                }
                addSpacer(8)
                addButton("清空本地数据", tone = ButtonTone.DANGER) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("清空本地数据")
                        .setMessage("这会删除所有本机饮食记录、设置和档案。")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("清空") { _, _ ->
                            store.clearAll()
                            reloadState()
                            clearDraft()
                            showOnboarding(resetDraft = true)
                        }
                        .show()
                }
            })
        }
    }

    private fun buildUpdatePanel(): View {
        return card {
            addTitle("版本更新")
            addParagraph("当前版本：${currentVersionName()}。更新包会从 GitHub Release 获取。")
            if (updateLoading) {
                addParagraph("正在处理更新...")
            }
            if (updateError.isNotBlank()) {
                addParagraph(updateError)
            }

            val status = updateStatus
            if (status == null && !updateLoading) {
                addParagraph("尚未检查更新。")
            } else {
                status?.let { addParagraph(it.message) }
                status?.info?.let { info ->
                    if (info.updateAvailable) {
                        addParagraph("最新版本：${info.tagName} · ${formatBytes(info.apkSizeBytes)}")
                        val notes = info.releaseNotes.lineSequence()
                            .map { it.trim() }
                            .firstOrNull { it.isNotBlank() }
                            .orEmpty()
                        if (notes.isNotBlank()) {
                            addParagraph(notes.take(140))
                        }
                    }
                }
            }

            addButton("检查更新", tone = ButtonTone.SECONDARY) {
                checkForUpdates(silent = false)
            }

            val update = status?.info?.takeIf { it.updateAvailable }
            val downloadedPath = status?.downloadedApkPath
            when {
                !downloadedPath.isNullOrBlank() -> {
                    addButton("安装已下载版本", tone = ButtonTone.PRIMARY) {
                        installUpdateApk(downloadedPath)
                    }
                }
                update != null -> {
                    addButton("下载并安装", tone = ButtonTone.PRIMARY) {
                        downloadUpdate(update)
                    }
                }
            }
            if (update?.htmlUrl?.isNotBlank() == true) {
                addButton("打开 Release 页面", tone = ButtonTone.SECONDARY) {
                    openUrl(update.htmlUrl)
                }
            }
        }
    }

    private fun checkForUpdates(silent: Boolean = false) {
        if (updateLoading) {
            if (!silent) showToast("更新任务正在进行")
            return
        }
        updateLoading = true
        updateError = ""
        if (!silent && currentTab == Tab.SETTINGS) showTab(Tab.SETTINGS)

        Thread {
            runCatching { updateClient.checkLatest(currentVersionName()) }
                .onSuccess { info ->
                    runOnUiThread {
                        updateLoading = false
                        updateStatus = AppUpdateStatus(info = info, message = info.message)
                        if (currentTab == Tab.SETTINGS) showTab(Tab.SETTINGS)
                        if (info.updateAvailable) {
                            if (!silent || shownUpdateTag != info.tagName) {
                                shownUpdateTag = info.tagName
                                showUpdateDialog(info)
                            }
                        } else if (!silent) {
                            showToast(info.message)
                        }
                    }
                }
                .onFailure { error ->
                    runOnUiThread {
                        updateLoading = false
                        val message = error.message ?: "检查更新失败"
                        if (!silent) {
                            updateError = ""
                            updateStatus = AppUpdateStatus(info = null, message = message)
                            if (currentTab == Tab.SETTINGS) showTab(Tab.SETTINGS)
                            showToast(message)
                        }
                    }
                }
        }.start()
    }

    private fun downloadUpdate(info: AppUpdateInfo) {
        if (updateLoading) {
            showToast("更新任务正在进行")
            return
        }
        updateLoading = true
        updateError = ""
        val progress = ProgressBar(this)
        val dialog = AlertDialog.Builder(this)
            .setTitle("正在下载更新...")
            .setView(progress)
            .setCancelable(false)
            .create()
        dialog.show()

        Thread {
            runCatching { updateClient.downloadApk(info) }
                .onSuccess { file ->
                    runOnUiThread {
                        dialog.dismiss()
                        updateLoading = false
                        updateStatus = AppUpdateStatus(
                            info = info,
                            message = "更新包已下载：${file.name}",
                            downloadedApkPath = file.absolutePath
                        )
                        if (currentTab == Tab.SETTINGS) showTab(Tab.SETTINGS)
                        installUpdateApk(file.absolutePath)
                    }
                }
                .onFailure { error ->
                    runOnUiThread {
                        dialog.dismiss()
                        updateLoading = false
                        updateError = error.message ?: "下载更新失败"
                        if (currentTab == Tab.SETTINGS) showTab(Tab.SETTINGS)
                        showToast(updateError)
                    }
                }
        }.start()
    }

    private fun installUpdateApk(path: String) {
        val file = File(path)
        if (!file.exists()) {
            showToast("更新包不存在，请重新下载")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            AlertDialog.Builder(this)
                .setTitle("允许安装更新")
                .setMessage("需要允许本应用安装未知来源应用，授权后回到设置页继续安装。")
                .setNegativeButton("取消", null)
                .setPositiveButton("去授权") { _, _ ->
                    runCatching {
                        startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:$packageName")
                            )
                        )
                    }.onFailure {
                        startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                    }
                }
                .show()
            return
        }

        val uri = UpdateApkProvider.uriFor(this, file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
            .onFailure { showToast(it.message ?: "无法打开安装器") }
    }

    private fun showUpdateDialog(info: AppUpdateInfo) {
        if (isFinishing) return
        val details = buildString {
            append("发现新版本 ${info.tagName}")
            if (info.apkSizeBytes > 0L) append("（${formatBytes(info.apkSizeBytes)}）")
            val notes = info.releaseNotes.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotBlank() }
                .orEmpty()
            if (notes.isNotBlank()) {
                append("\n\n")
                append(notes.take(180))
            }
        }
        AlertDialog.Builder(this)
            .setTitle("可用更新")
            .setMessage(details)
            .setNegativeButton("稍后", null)
            .setPositiveButton("下载") { _, _ -> downloadUpdate(info) }
            .show()
    }

    @Suppress("DEPRECATION")
    private fun currentVersionName(): String {
        return runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "0.0.0"
        }.getOrDefault("0.0.0")
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "未知大小"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "${kb.round1()} KB"
        return "${(kb / 1024.0).round1()} MB"
    }

    private fun openUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            showToast("无法打开链接")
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
        draftFoodText = ""
        showTab(Tab.RECORD)
    }

    private fun clearDraft() {
        editingLogId = null
        draftItems = mutableListOf()
        draftSuggestion = ""
        draftImageDataUrl = null
        draftImagePreview = null
        draftFoodText = ""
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
        scroll.addView(body, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return scroll
    }

    private fun card(build: LinearLayout.() -> Unit): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = rounded(COLOR_SURFACE, dp(16).toFloat(), COLOR_BORDER)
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
            setTextColor(COLOR_PRIMARY_ON)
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
            background = rounded(COLOR_SURFACE, dp(16).toFloat(), COLOR_BORDER)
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

    private fun LinearLayout.addApiKeyGuide() {
        addView(TextView(this@MainActivity).apply {
            text = "没有 API key？去 Glosc AI One 获取"
            textSize = 13f
            setTextColor(COLOR_BRAND_DARK)
            paint.isUnderlineText = true
            setPadding(0, dp(6), 0, dp(2))
            setOnClickListener { openUrl(API_KEY_URL) }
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
            background = rounded(COLOR_FIELD, dp(12).toFloat(), COLOR_BORDER)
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

    private fun LinearLayout.addModelDropdown(
        selectedModel: String,
        onSelected: (String) -> Unit
    ): ModelPicker {
        val adapter = ArrayAdapter<String>(
            this@MainActivity,
            android.R.layout.simple_spinner_dropdown_item
        )
        val spinner = Spinner(this@MainActivity).apply {
            this.adapter = adapter
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val value = adapter.getItem(position).orEmpty()
                    if (value != MODEL_LIST_PLACEHOLDER) onSelected(value)
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
        addView(spinner, matchWrap())
        val picker = ModelPicker(spinner, adapter)
        updateModelDropdown(picker, selectedModel, includeSelectedModel = fetchedModelIds.isEmpty())
        return picker
    }

    private fun updateModelDropdown(
        picker: ModelPicker,
        selectedModel: String,
        includeSelectedModel: Boolean
    ): String {
        val options = modelDropdownOptions(selectedModel, includeSelectedModel)
        picker.adapter.clear()
        options.forEach { picker.adapter.add(it) }
        picker.adapter.notifyDataSetChanged()
        val selected = selectedModel.trim().takeIf { it.isNotBlank() && options.contains(it) }
            ?: options.firstOrNull { it != MODEL_LIST_PLACEHOLDER }
            ?: ""
        val index = options.indexOf(selected).takeIf { it >= 0 } ?: 0
        picker.spinner.setSelection(index)
        return selected
    }

    private fun modelDropdownOptions(selectedModel: String, includeSelectedModel: Boolean): List<String> {
        val values = mutableListOf<String>()
        val selected = selectedModel.trim()
        if (includeSelectedModel && selected.isNotBlank()) values.add(selected)
        fetchedModelIds.map { it.trim() }.filter { it.isNotBlank() }.forEach { values.add(it) }
        return values.distinct().ifEmpty { listOf(MODEL_LIST_PLACEHOLDER) }
    }

    private fun refreshModelDropdown(
        endpoint: String,
        apiKey: String,
        selectedModel: String,
        picker: ModelPicker,
        onSelected: (String) -> Unit
    ) {
        val requestSettings = AppSettings(
            endpoint = endpoint.trim().ifBlank { AppSettings().endpoint },
            apiKey = apiKey.trim(),
            model = selectedModel.trim()
        )
        runAiTask("正在获取模型列表...", {
            AiClient.fetchModels(requestSettings)
        }) { models ->
            fetchedModelIds = models
            val nextSelected = updateModelDropdown(
                picker,
                selectedModel,
                includeSelectedModel = false
            )
            if (nextSelected.isNotBlank()) onSelected(nextSelected)
            showToast("已获取 ${models.size} 个模型")
        }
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
            ButtonTone.PRIMARY -> Triple(COLOR_BRAND, COLOR_PRIMARY_ON, null)
            ButtonTone.SECONDARY -> Triple(COLOR_SURFACE, COLOR_TEXT_PRIMARY, COLOR_BORDER)
            ButtonTone.DANGER -> Triple(COLOR_SURFACE, COLOR_DANGER, COLOR_DANGER)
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

    private data class ModelPicker(
        val spinner: Spinner,
        val adapter: ArrayAdapter<String>
    )

    companion object {
        private const val REQUEST_PICK_IMAGE = 1001
        private const val REQUEST_CAMERA = 1002
        private const val ONBOARDING_STEP_COUNT = 4
        private const val HISTORY_CALENDAR_ROWS = 6
        private const val HISTORY_CALENDAR_COLUMNS = 7
        private const val MODEL_LIST_PLACEHOLDER = "请先获取模型列表"
        private const val API_KEY_URL = "https://one.gloscai.com/keys"
        private val GENDER_VALUES = listOf("male", "female", "other")
        private val GENDER_LABELS = listOf("男", "女", "其他")
        private val ACTIVITY_VALUES = listOf("sedentary", "light", "moderate", "active", "extreme")
        private val ACTIVITY_LABELS = listOf("久坐", "轻度", "中等", "活跃", "高强度")

        private val COLOR_BRAND = Color.rgb(247, 196, 73)
        private val COLOR_BRAND_DARK = Color.rgb(86, 166, 137)
        private val COLOR_PRIMARY_ON = Color.rgb(61, 47, 24)
        private val COLOR_ACCENT = Color.rgb(255, 135, 104)
        private val COLOR_BACKGROUND = Color.rgb(255, 248, 226)
        private val COLOR_SURFACE = Color.rgb(255, 253, 246)
        private val COLOR_FIELD = Color.rgb(255, 250, 236)
        private val COLOR_MUTED = Color.rgb(255, 240, 197)
        private val COLOR_BORDER = Color.rgb(242, 213, 150)
        private val COLOR_TEXT_PRIMARY = Color.rgb(49, 40, 28)
        private val COLOR_TEXT_SECONDARY = Color.rgb(123, 104, 73)
        private val COLOR_DANGER = Color.rgb(210, 72, 72)
    }
}
