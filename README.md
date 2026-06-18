# Glosc Nutri Android

Glosc Nutri Android 是原生 Kotlin Android 版本。旧的 Nuxt/Tauri/后端实现已经移除，应用不再包含登录、授权、会员或充值流程。

## 核心变化

- 用户数据保存在本机设备中。
- AI 直接请求 OpenAI-compatible 接口：`https://one.gloscai.com/v1/chat/completions`。
- 用户只需要在设置页填写 API key，并输入或选择模型名称。
- 支持拍照/选图识别、文字餐食分析、饮食记录、营养看板、历史记录、AI 下一餐建议。

## 构建

需要本机安装 JDK 和 Android SDK。

```bash
./gradlew assembleDebug
```

Debug APK 输出位置：

```text
app/build/outputs/apk/debug/app-debug.apk
```

