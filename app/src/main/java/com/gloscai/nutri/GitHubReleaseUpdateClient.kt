package com.gloscai.nutri

import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class GitHubReleaseUpdateClient(
    private val updatesDir: File,
    private val owner: String = "glosc-ai",
    private val repo: String = "Glosc-Nutri",
    private val baseUrl: String = "https://api.github.com"
) {
    fun checkLatest(currentVersionName: String): AppUpdateInfo {
        val body = requestText("${baseUrl.trimEnd('/')}/repos/$owner/$repo/releases/latest")
        val release = JSONObject(body)
        val tagName = release.optString("tag_name")
        val latestVersionName = tagName.normalizedVersionName()
        val releaseName = release.optString("name").ifBlank { tagName }
        val releaseNotes = release.optString("body")
        val htmlUrl = release.optString("html_url")
        val apkAsset = release.optJSONArray("assets")
            .objects()
            .filter { asset -> asset.optString("name").endsWith(".apk", ignoreCase = true) }
            .sortedWith(compareByDescending<JSONObject> { asset ->
                val name = asset.optString("name").lowercase(Locale.US)
                when {
                    "release" in name -> 3
                    "universal" in name -> 2
                    "debug" in name -> 1
                    else -> 0
                }
            }.thenByDescending { asset -> asset.optLong("size") })
            .firstOrNull()
        val apkName = apkAsset?.optString("name").orEmpty()
        val apkUrl = apkAsset?.optString("browser_download_url").orEmpty()
        val apkSize = apkAsset?.optLong("size") ?: 0L
        val newer = compareVersions(latestVersionName, currentVersionName) > 0
        val updateAvailable = newer && apkUrl.isNotBlank()
        val message = when {
            tagName.isBlank() -> "没有找到有效的版本号"
            !newer -> "当前已经是最新版本：$currentVersionName"
            apkUrl.isBlank() -> "发现新版本 $tagName，但 Release 没有附带 APK 安装包"
            else -> "发现新版本 $tagName"
        }
        return AppUpdateInfo(
            currentVersionName = currentVersionName,
            latestVersionName = latestVersionName,
            tagName = tagName,
            releaseName = releaseName,
            releaseNotes = releaseNotes,
            htmlUrl = htmlUrl,
            apkAssetName = apkName,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            updateAvailable = updateAvailable,
            message = message
        )
    }

    fun downloadApk(update: AppUpdateInfo): File {
        if (!update.updateAvailable || update.apkDownloadUrl.isBlank()) {
            throw IllegalStateException("没有可下载的 APK 更新包")
        }
        updatesDir.mkdirs()
        val safeTag = update.tagName.ifBlank { update.latestVersionName }
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(updatesDir, "glosc-nutri-$safeTag.apk")
        val temp = File(updatesDir, "${target.name}.download")
        downloadFile(update.apkDownloadUrl, temp)
        if (temp.length() <= 0L) {
            temp.delete()
            throw IllegalStateException("下载更新失败：APK 文件为空")
        }
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        return target
    }

    private fun requestText(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Glosc-Nutri-Android")
        }
        val code = connection.responseCode
        val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            .orEmpty()
        connection.disconnect()
        if (code !in 200..299) {
            val message = when (code) {
                404 -> "暂未发布 GitHub Release"
                403 -> "GitHub API 暂时不可用或请求受限"
                else -> "获取最新版本失败：HTTP $code"
            }
            throw IllegalStateException(message)
        }
        return body
    }

    private fun downloadFile(url: String, target: File) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20_000
            readTimeout = 120_000
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "Glosc-Nutri-Android")
        }
        val code = connection.responseCode
        if (code !in 200..299) {
            val body = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            connection.disconnect()
            throw IllegalStateException("下载更新失败：HTTP $code $body")
        }
        target.outputStream().use { output ->
            connection.inputStream.use { input -> input.copyTo(output) }
        }
        connection.disconnect()
    }

    companion object {
        internal fun compareVersions(latest: String, current: String): Int {
            val a = latest.versionParts()
            val b = current.versionParts()
            val max = maxOf(a.size, b.size)
            for (index in 0 until max) {
                val left = a.getOrElse(index) { 0 }
                val right = b.getOrElse(index) { 0 }
                if (left != right) return left.compareTo(right)
            }
            return 0
        }
    }
}

private fun String.normalizedVersionName(): String =
    trim().removePrefix("v").removePrefix("V")

private fun String.versionParts(): List<Int> =
    normalizedVersionName()
        .split('.', '-', '_')
        .mapNotNull { token -> token.takeWhile { it.isDigit() }.takeIf { it.isNotBlank() }?.toIntOrNull() }

private fun org.json.JSONArray?.objects(): List<JSONObject> {
    if (this == null) return emptyList()
    val list = mutableListOf<JSONObject>()
    for (index in 0 until length()) {
        optJSONObject(index)?.let { list.add(it) }
    }
    return list
}
