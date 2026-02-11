# 客户端项目

## 介绍
这是一个基于 Tauri 框架的客户端项目，旨在提供一个轻量级、高性能的桌面应用程序。Tauri 允许我们使用 Web 技术（如 HTML、CSS 和 JavaScript）来构建跨平台的桌面应用，同时保持原生应用的性能和安全性。

## 目标
本目录作为“壳应用”，在 WebView 中加载根目录 Nuxt 应用（/app 代码）。

- 开发态：`tauri dev` 直接加载 `http://localhost:3000`（由根目录 `nuxt dev` 提供，包含 `/api/*` Nitro 接口）。
- 发布态：打包一个最小壳页面，然后在 WebView 内跳转到线上站点（默认 `https://nutri.gloscai.com`）。

## 本地开发（Windows）
先装依赖：

- 根目录：`npm install`
- 本目录：`npm install`

启动桌面壳（会自动启动根目录 Nuxt dev 服务器）：

- `cd Tauri`
- `npm run tauri dev`

## 配置线上地址
发布包默认跳转到 `https://nutri.gloscai.com`。

如需改成其他地址，在构建前设置环境变量：

- `VITE_APP_URL=https://你的域名`

## 移动端（Android/iOS）
Tauri v2 移动端需要 Rust + Android Studio/SDK（以及 iOS 的 Xcode）。

- Android 初始化：`cd Tauri` 然后 `npm run tauri android init`
- Android 调试：`npm run tauri android dev`
- Android 构建：`npm run tauri android build`

说明：移动端调试时也会走 `devUrl=http://localhost:3000`，必要时把 Nuxt dev 的 `--host 0.0.0.0` 保持开启。

## 其他

### Code Signing
```sh
"C:\\Program Files\\Android\\Android Studio\\jbr\\bin\\keytool.exe" -genkey -v -keystore $env:USERPROFILE\upload-keystore.jks -storetype JKS -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```