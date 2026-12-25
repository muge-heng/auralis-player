package com.example.data.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.model.AppVersionInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

enum class UpdateDownloadChannel(
    val label: String,
    val subtitle: String
) {
    GH_PROXY_ORG("高速镜像 1 (gh-proxy.org)", "国内加速镜像下载 APK"),
    GH_PROXY_CDN("高速镜像 2 (cdn.gh-proxy.com)", "CDN 加速节点下载 APK"),
    GH_PROXY_HK("香港镜像 3 (hk.gh-proxy.com)", "香港中转节点下载 APK"),
    GITHUB_DIRECT("GitHub 原生直连", "官方 Releases 直连下载"),
    EXTERNAL_BROWSER("外部浏览器打开", "在系统浏览器打开下载链接或发布页")
}

data class RemoteReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val bodyMarkdown: String,
    val publishedAt: String,
    val htmlUrl: String,
    val apkAssetName: String?,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long
)

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(
        val currentVersion: String,
        val latestRelease: RemoteReleaseInfo
    ) : AppUpdateState
    data class UpdateAvailable(
        val currentVersion: String,
        val latestRelease: RemoteReleaseInfo
    ) : AppUpdateState
    data class Downloading(
        val release: RemoteReleaseInfo,
        val channel: UpdateDownloadChannel,
        val fraction: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long = 0L
    ) : AppUpdateState
    data class DownloadFailed(
        val release: RemoteReleaseInfo,
        val channel: UpdateDownloadChannel,
        val message: String
    ) : AppUpdateState
    data class ReadyToInstall(
        val release: RemoteReleaseInfo,
        val apkFile: File
    ) : AppUpdateState
    data class Error(val message: String) : AppUpdateState
}

class AppUpdateManager(private val context: Context) {

    // Force HTTP/1.1 for release metadata/HTML probes to prevent OkHttp HTTP/2 RST failures
    // ("Required SETTINGS preface not received") on cellular carrier NAT networks.
    private val metaClient = OkHttpClient.Builder()
        .protocols(listOf(okhttp3.Protocol.HTTP_1_1))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val client = OkHttpClient.Builder()
        .protocols(listOf(okhttp3.Protocol.HTTP_1_1))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val updateCacheDir: File by lazy {
        File(context.cacheDir, "apk_updates").apply { mkdirs() }
    }

    suspend fun checkLatestRelease(
        currentVersion: String = AppVersionInfo.CURRENT_VERSION
    ): Result<RemoteReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            // 1. Primary path: rate-limit-free GitHub Web release + expanded_assets (with gh-proxy.org fallback)
            val webAttempt = runCatching { fetchLatestViaWeb(currentVersion) }
            if (webAttempt.isSuccess) {
                return@runCatching webAttempt.getOrThrow()
            }

            // 2. Fallback path: REST API (over HTTP/1.1) in case Web layout fails unexpectedly
            val latestReq = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AuralisAndroid/$currentVersion")
                .build()
            var bodyStr: String? = null
            var lastCode = 0
            metaClient.newCall(latestReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    bodyStr = resp.body?.string()
                } else {
                    lastCode = resp.code
                }
            }
            if (bodyStr.isNullOrBlank() && lastCode == 404) {
                val listReq = Request.Builder()
                    .url(RELEASES_LIST_API)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "AuralisAndroid/$currentVersion")
                    .build()
                metaClient.newCall(listReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        bodyStr = resp.body?.string()
                    } else {
                        lastCode = resp.code
                    }
                }
            }
            if (!bodyStr.isNullOrBlank()) {
                return@runCatching parseReleaseJson(bodyStr.orEmpty())
            }
            val webErrMsg = webAttempt.exceptionOrNull()?.message
            if (!webErrMsg.isNullOrBlank()) {
                error("获取最新版本失败：$webErrMsg (API HTTP $lastCode)")
            }
            error("GitHub API 请求失败 (HTTP $lastCode)")
        }
    }

    private fun executeWebTextWithProxyFallback(
        targetUrl: String,
        currentVersion: String
    ): Pair<String, String> {
        val candidates = listOf(targetUrl, "https://gh-proxy.org/$targetUrl")
        var lastError: Throwable? = null
        for (url in candidates) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "AuralisAndroid/$currentVersion")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .build()
                metaClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("HTTP ${resp.code}")
                    }
                    val html = resp.body?.string().orEmpty()
                    if (html.isBlank()) error("空响应体")
                    return resp.request.url.toString() to html
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw IllegalStateException(lastError?.message ?: "无法连接更新服务")
    }

    private fun fetchLatestViaWeb(currentVersion: String): RemoteReleaseInfo {
        val (finalUrl, html) = executeWebTextWithProxyFallback(LATEST_RELEASE_WEB_URL, currentVersion)

        val tagFromUrl = finalUrl.substringAfter("/releases/tag/", "")
            .substringBefore('?')
            .substringBefore('#')
            .trim()
        val tagFromHtml = Regex("""/$REPO_OWNER/$REPO_NAME/releases/tag/([^"'\s<>/?#]+)""")
            .find(html)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val tagName = tagFromUrl.ifBlank { tagFromHtml }
        if (tagName.isBlank()) {
            error("未能从发布页解析最新版本号")
        }
        val ver = normalizeVersion(tagName)

        val titleFromHtml = Regex("""<h1[^>]*class="[^"]*d-inline[^"]*"[^>]*>(.*?)</h1>""", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.groupValues?.getOrNull(1)
            ?.replace(Regex("<[^>]+>"), "")
            ?.let(::decodeBasicHtmlEntities)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val publishedAt = Regex("""<relative-time[^>]*datetime="([^"]+)"""")
            .find(html)?.groupValues?.getOrNull(1)?.take(10).orEmpty()
        val markdownFromHtml = convertGitHubReleaseHtmlToMarkdown(html)

        var title = titleFromHtml ?: "Auralis $tagName"
        var bodyMarkdown = markdownFromHtml
        var finalPublishedAt = publishedAt

        // Fallback to Atom feed only if main page markdown section wasn't present (e.g. proxy strip)
        if (bodyMarkdown.isBlank()) {
            runCatching {
                val (_, atomXml) = executeWebTextWithProxyFallback(RELEASES_ATOM_URL, currentVersion)
                val firstEntry = atomXml.substringAfter("<entry>", "").substringBefore("</entry>", "")
                if (firstEntry.isNotBlank()) {
                    val rawTitle = firstEntry.substringAfter("<title>", "").substringBefore("</title>", "").trim()
                    if (rawTitle.isNotBlank() && titleFromHtml == null) {
                        title = decodeBasicHtmlEntities(rawTitle)
                    }
                    val rawUpdated = firstEntry.substringAfter("<updated>", "").substringBefore("</updated>", "").trim()
                    if (rawUpdated.length >= 10 && finalPublishedAt.isBlank()) {
                        finalPublishedAt = rawUpdated.take(10)
                    }
                    val rawContent = firstEntry.substringAfter("<content", "").substringAfter(">", "").substringBefore("</content>", "")
                    val atomMd = convertHtmlFragmentToMarkdown(decodeBasicHtmlEntities(rawContent))
                    if (atomMd.isNotBlank()) bodyMarkdown = atomMd
                }
            }
        }

        val expandedUrl = "$RELEASES_PAGE_URL/expanded_assets/$tagName"
        val parsedAsset = runCatching {
            val (_, expHtml) = executeWebTextWithProxyFallback(expandedUrl, currentVersion)
            parseExpandedAssetsHtml(expHtml, REPO_OWNER, REPO_NAME)
        }.getOrNull()

        val canonicalTag = if (tagName.startsWith("v", ignoreCase = true)) tagName else "v$ver"
        val assetName = parsedAsset?.name ?: "Auralis-$canonicalTag.apk"
        val assetUrl = parsedAsset?.downloadUrl
            ?: "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/$tagName/$assetName"
        val assetSizeBytes = parsedAsset?.sizeBytes ?: 0L

        return RemoteReleaseInfo(
            tagName = tagName,
            versionName = ver,
            title = title,
            bodyMarkdown = bodyMarkdown.ifBlank {
                "已检测到最新版本 $tagName，可在下方选择加速镜像下载。"
            },
            publishedAt = finalPublishedAt,
            htmlUrl = "$RELEASES_PAGE_URL/tag/$tagName",
            apkAssetName = assetName,
            apkDownloadUrl = assetUrl,
            apkSizeBytes = assetSizeBytes
        )
    }

    suspend fun downloadUpdateApk(
        release: RemoteReleaseInfo,
        channel: UpdateDownloadChannel,
        onProgress: (fraction: Float, downloadedBytes: Long, totalBytes: Long, speedBytesPerSec: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val rawApkUrl = release.apkDownloadUrl
            ?: return@withContext Result.failure(IllegalStateException("该版本暂未附带 APK 安装包资产，请在浏览器中查看发布页"))
        val resolvedUrl = resolveDownloadUrl(rawApkUrl, channel)
        val rawName = release.apkAssetName ?: "Auralis-v${release.versionName}.apk"
        val safeName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(updateCacheDir, safeName)
        val tmpFile = File(updateCacheDir, "$safeName.part")
        var activeCall: okhttp3.Call? = null
        val jobHandle = coroutineContext[kotlinx.coroutines.Job]?.invokeOnCompletion { cause ->
            if (cause != null) {
                runCatching { activeCall?.cancel() }
            }
        }

        try {
            val expectedTotal = release.apkSizeBytes.coerceAtLeast(0L)
            onProgress(0.01f, 0L, expectedTotal, 0L)

            val req = Request.Builder()
                .url(resolvedUrl)
                .header("User-Agent", "AuralisAndroid/${AppVersionInfo.CURRENT_VERSION}")
                .header("Accept-Encoding", "identity")
                .build()

            val call = client.newCall(req)
            activeCall = call
            call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("下载失败 (HTTP ${resp.code})")
                }
                val body = resp.body ?: error("服务器响应体为空")
                val headerLen = body.contentLength()
                val totalBytes = when {
                    headerLen > 0L -> headerLen
                    expectedTotal > 0L -> expectedTotal
                    else -> 20L * 1024L * 1024L
                }
                var downloaded = 0L
                var lastEmitMs = System.currentTimeMillis()
                var lastSpeedBytes = 0L
                var lastSpeedMs = lastEmitMs
                var currentSpeed = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            downloaded += n
                            val now = System.currentTimeMillis()
                            val speedDt = now - lastSpeedMs
                            if (speedDt >= 350L) {
                                currentSpeed = (((downloaded - lastSpeedBytes) * 1000L) / speedDt).coerceAtLeast(0L)
                                lastSpeedBytes = downloaded
                                lastSpeedMs = now
                            }
                            if (now - lastEmitMs >= 120L || downloaded == totalBytes) {
                                lastEmitMs = now
                                val frac = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0.01f, 0.99f)
                                onProgress(frac, downloaded, totalBytes, currentSpeed)
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (!isValidApkZipHeader(tmpFile) || tmpFile.length() < 100L * 1024L) {
                tmpFile.delete()
                error("下载的文件不是有效的 APK 安装包，请切换其他下载渠道重试")
            }

            if (destFile.exists()) destFile.delete()
            if (!tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }
            onProgress(1f, destFile.length(), destFile.length(), 0L)
            Result.success(destFile)
        } catch (ce: CancellationException) {
            runCatching { tmpFile.delete() }
            throw ce
        } catch (e: Exception) {
            runCatching { tmpFile.delete() }
            Result.failure(e)
        } finally {
            jobHandle?.dispose()
        }
    }

    fun buildInstallIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    companion object {
        const val REPO_OWNER = "muge-heng"
        const val REPO_NAME = "auralis-player"
        const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
        private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
        private const val RELEASES_LIST_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=1"
        private const val LATEST_RELEASE_WEB_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"
        private const val RELEASES_ATOM_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases.atom"

        fun normalizeVersion(raw: String): String {
            return raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .trim()
        }

        fun compareSemVer(remote: String, current: String): Int {
            fun parseParts(ver: String): List<Int> {
                val core = normalizeVersion(ver)
                    .substringBefore('-')
                    .substringBefore('+')
                if (core.isBlank()) return listOf(0)
                return core.split('.').map { part ->
                    part.filter { it.isDigit() }.toIntOrNull() ?: 0
                }
            }
            val a = parseParts(remote)
            val b = parseParts(current)
            val maxLen = maxOf(a.size, b.size)
            for (i in 0 until maxLen) {
                val av = a.getOrElse(i) { 0 }
                val bv = b.getOrElse(i) { 0 }
                if (av != bv) return av.compareTo(bv)
            }
            return 0
        }

        fun resolveDownloadUrl(rawUrl: String, channel: UpdateDownloadChannel): String {
            val trimmed = rawUrl.trim()
            return when (channel) {
                UpdateDownloadChannel.GH_PROXY_ORG -> "https://gh-proxy.org/$trimmed"
                UpdateDownloadChannel.GH_PROXY_CDN -> "https://cdn.gh-proxy.com/$trimmed"
                UpdateDownloadChannel.GH_PROXY_HK -> "https://hk.gh-proxy.com/$trimmed"
                UpdateDownloadChannel.GITHUB_DIRECT,
                UpdateDownloadChannel.EXTERNAL_BROWSER -> trimmed
            }
        }

        data class ParsedWebApkAsset(
            val name: String,
            val downloadUrl: String,
            val sizeBytes: Long
        )

        fun parseExpandedAssetsHtml(
            rawHtml: String,
            owner: String = REPO_OWNER,
            repo: String = REPO_NAME
        ): ParsedWebApkAsset? {
            if (rawHtml.isBlank()) return null
            val apkHrefRegex = Regex("""href="((?:https://github\.com)?/$owner/$repo/releases/download/[^"]+\.apk)"""", RegexOption.IGNORE_CASE)
            val match = apkHrefRegex.find(rawHtml) ?: return null
            val rawHref = match.groupValues[1]
            val downloadUrl = if (rawHref.startsWith("http", ignoreCase = true)) {
                rawHref
            } else {
                "https://github.com$rawHref"
            }
            val assetName = downloadUrl.substringAfterLast('/')
            val trailingChunk = rawHtml.substring(match.range.first, minOf(rawHtml.length, match.range.last + 1200))
            val sizeMatch = Regex("""([0-9]+(?:\.[0-9]+)?)\s*(Bytes|KB|MB|GB)""", RegexOption.IGNORE_CASE)
                .find(trailingChunk)
            val sizeBytes = sizeMatch?.let { m ->
                val value = m.groupValues[1].toDoubleOrNull() ?: 0.0
                when (m.groupValues[2].uppercase()) {
                    "BYTES" -> value.toLong()
                    "KB" -> (value * 1024.0).toLong()
                    "MB" -> (value * 1024.0 * 1024.0).toLong()
                    "GB" -> (value * 1024.0 * 1024.0 * 1024.0).toLong()
                    else -> 0L
                }
            } ?: 0L
            return ParsedWebApkAsset(
                name = assetName,
                downloadUrl = downloadUrl,
                sizeBytes = sizeBytes
            )
        }

        fun convertGitHubReleaseHtmlToMarkdown(fullPageHtml: String): String {
            val idx = fullPageHtml.indexOf("markdown-body")
            if (idx < 0) return ""
            val contentStart = fullPageHtml.indexOf('>', idx)
            if (contentStart < 0) return ""
            // Walk nested <div> tags so we slice the exact closing </div> of markdown-body
            var depth = 1
            var cursor = contentStart + 1
            var contentEnd = fullPageHtml.length
            val divTagRegex = Regex("""<(/?)div\b[^>]*>""", RegexOption.IGNORE_CASE)
            for (tag in divTagRegex.findAll(fullPageHtml, cursor)) {
                if (tag.groupValues[1] == "/") {
                    depth--
                    if (depth == 0) {
                        contentEnd = tag.range.first
                        break
                    }
                } else {
                    depth++
                }
            }
            val fragment = fullPageHtml.substring(contentStart + 1, contentEnd)
            return convertHtmlFragmentToMarkdown(fragment)
        }

        fun convertHtmlFragmentToMarkdown(fragment: String): String {
            if (fragment.isBlank()) return ""
            val sb = StringBuilder(fragment.length)
            var i = 0
            var listDepth = 0
            val len = fragment.length

            while (i < len) {
                val ch = fragment[i]
                if (ch == '<') {
                    val closeIdx = fragment.indexOf('>', i + 1)
                    if (closeIdx < 0) {
                        sb.append(fragment.substring(i))
                        break
                    }
                    val rawTag = fragment.substring(i + 1, closeIdx).trim()
                    val isClosing = rawTag.startsWith("/")
                    val isSelfClosing = rawTag.endsWith("/")
                    val tagName = rawTag.removePrefix("/").substringBefore(' ').substringBefore('/').lowercase()

                    when (tagName) {
                        "h1" -> sb.append(if (isClosing) "\n\n" else "\n# ")
                        "h2" -> sb.append(if (isClosing) "\n\n" else "\n## ")
                        "h3" -> sb.append(if (isClosing) "\n\n" else "\n### ")
                        "h4" -> sb.append(if (isClosing) "\n\n" else "\n#### ")
                        "strong", "b" -> sb.append("**")
                        "em", "i" -> sb.append("*")
                        "code" -> sb.append("`")
                        "br" -> sb.append("\n")
                        "p" -> sb.append(if (isClosing) "\n\n" else "")
                        "ul", "ol" -> {
                            if (isClosing) {
                                listDepth = (listDepth - 1).coerceAtLeast(0)
                                if (listDepth == 0) sb.append("\n")
                            } else if (!isSelfClosing) {
                                listDepth++
                            }
                        }
                        "li" -> {
                            if (!isClosing) {
                                val indent = "  ".repeat((listDepth - 1).coerceAtLeast(0))
                                sb.append("\n").append(indent).append("- ")
                            }
                        }
                        "a" -> {
                            if (!isClosing) {
                                val href = Regex("""href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                                    .find(rawTag)?.groupValues?.getOrNull(1)
                                val linkEnd = fragment.indexOf("</a>", closeIdx + 1, ignoreCase = true)
                                if (href != null && linkEnd > closeIdx) {
                                    val innerText = fragment.substring(closeIdx + 1, linkEnd)
                                        .replace(Regex("<[^>]+>"), "")
                                        .trim()
                                    val decodedHref = decodeBasicHtmlEntities(href)
                                    val decodedLabel = decodeBasicHtmlEntities(innerText).ifBlank { decodedHref }
                                    sb.append("[").append(decodedLabel).append("](").append(decodedHref).append(")")
                                    i = linkEnd + 4
                                    continue
                                }
                            }
                        }
                    }
                    i = closeIdx + 1
                } else {
                    val nextTag = fragment.indexOf('<', i)
                    val end = if (nextTag < 0) len else nextTag
                    val rawText = fragment.substring(i, end)
                    // Collapse source-code newlines inside tags while preserving spaces inside sentences
                    val normalized = rawText.replace('\r', ' ').replace('\n', ' ')
                    sb.append(decodeBasicHtmlEntities(normalized))
                    i = end
                }
            }

            return sb.toString()
                .lines()
                .map { line ->
                    line.trimEnd().let { trimmedEnd ->
                        if (trimmedEnd.startsWith("  ")) trimmedEnd else trimmedEnd.trimStart()
                    }
                }
                .joinToString("\n")
                .replace(Regex("\n{3,}"), "\n\n")
                .trim()
        }

        private fun decodeBasicHtmlEntities(raw: String): String {
            return raw
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&nbsp;", " ")
        }

        fun parseReleaseJson(rawJson: String): RemoteReleaseInfo {
            val cleanJson = rawJson.trim().removePrefix("\uFEFF")
            val moshi = Moshi.Builder().build()
            val parsed = runCatching {
                moshi.adapter(Any::class.java).fromJson(cleanJson)
            }.getOrElse { err ->
                error("无法解析 GitHub Release 响应：${err.message}")
            }
            @Suppress("UNCHECKED_CAST")
            val obj: Map<String, Any?> = when (parsed) {
                is Map<*, *> -> parsed as Map<String, Any?>
                is List<*> -> {
                    if (parsed.isEmpty()) error("仓库暂未发布任何 Release")
                    (parsed.firstOrNull() as? Map<String, Any?>)
                        ?: error("GitHub Release 数据格式异常")
                }
                else -> error("无法解析 GitHub Release 响应")
            }

            fun strField(map: Map<String, Any?>, key: String): String =
                (map[key] as? String).orEmpty()

            val tagName = strField(obj, "tag_name").trim()
            val rawName = strField(obj, "name")
            val versionName = normalizeVersion(tagName).ifBlank {
                normalizeVersion(rawName)
            }
            val title = rawName.ifBlank { "Auralis $tagName" }
            val bodyMarkdown = strField(obj, "body").removePrefix("\uFEFF").trim()
                .ifBlank { "该版本未填写详细更新公告，可点击下方在浏览器中查看发布详情。" }
            val publishedAt = strField(obj, "published_at").take(10)
            val htmlUrl = strField(obj, "html_url").ifBlank { RELEASES_PAGE_URL }

            var apkName: String? = null
            var apkUrl: String? = null
            var apkSize = 0L
            val assets = obj["assets"] as? List<*>
            if (assets != null) {
                for (entry in assets) {
                    @Suppress("UNCHECKED_CAST")
                    val asset = entry as? Map<String, Any?> ?: continue
                    val name = strField(asset, "name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkName = name
                        apkUrl = strField(asset, "browser_download_url").ifBlank { null }
                        apkSize = (asset["size"] as? Number)?.toLong() ?: 0L
                        break
                    }
                }
            }

            return RemoteReleaseInfo(
                tagName = tagName.ifBlank { "v$versionName" },
                versionName = versionName.ifBlank { "0.0.0" },
                title = title,
                bodyMarkdown = bodyMarkdown,
                publishedAt = publishedAt,
                htmlUrl = htmlUrl,
                apkAssetName = apkName,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize
            )
        }

        private fun isValidApkZipHeader(file: File): Boolean = runCatching {
            file.inputStream().use { input ->
                val h = ByteArray(4)
                if (input.read(h) < 4) return@use false
                (h[0].toInt() and 0xFF) == 0x50 &&
                    (h[1].toInt() and 0xFF) == 0x4B &&
                    (h[2].toInt() and 0xFF) == 0x03 &&
                    (h[3].toInt() and 0xFF) == 0x04
            }
        }.getOrDefault(false)
    }
}
