package com.example.data.fonts

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font as PlatformFont
import android.graphics.fonts.FontFamily as PlatformFontFamily
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import com.example.R
import com.example.model.AppFontSourceType
import com.example.model.FontConfig
import com.example.model.FontDownloadChannel
import com.example.model.FontDownloadProgress
import com.example.model.FontSelection
import com.example.model.ImportedFontRecord
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

data class DownloadableFontSpec(
    val id: String,
    val displayName: String,
    val styleTag: String,
    val description: String,
    val approxSizeLabel: String,
    val approxSizeBytes: Long,
    val extension: String,
    val githubRepoPath: String, // e.g. "lxgw/LxgwWenKai-Lite@main/fonts/TTF/LXGWWenKaiLite-Regular.ttf"
    val rawBranchPath: String   // e.g. "lxgw/LxgwWenKai-Lite/main/fonts/TTF/LXGWWenKaiLite-Regular.ttf"
) {
    fun resolveUrl(channel: FontDownloadChannel): String = when (channel) {
        FontDownloadChannel.GH_PROXY_ORG -> "https://gh-proxy.org/https://raw.githubusercontent.com/$rawBranchPath"
        FontDownloadChannel.GH_PROXY_CDN -> "https://cdn.gh-proxy.com/https://raw.githubusercontent.com/$rawBranchPath"
        FontDownloadChannel.GH_PROXY_HK -> "https://hk.gh-proxy.com/https://raw.githubusercontent.com/$rawBranchPath"
        FontDownloadChannel.FASTLY -> "https://fastly.jsdelivr.net/gh/$githubRepoPath"
        FontDownloadChannel.GITHUB_RAW -> "https://raw.githubusercontent.com/$rawBranchPath"
    }

    fun toSelection(): FontSelection = FontSelection(
        sourceType = AppFontSourceType.DOWNLOADABLE,
        fontId = id,
        displayName = displayName
    )
}

data class GoogleFontPreset(
    val familyName: String,
    val displayName: String,
    val styleTag: String
)

data class BuiltInFontPreset(
    val fontId: String,
    val displayName: String,
    val subtitle: String
) {
    fun toSelection(): FontSelection = FontSelection(
        sourceType = AppFontSourceType.BUILT_IN,
        fontId = fontId,
        displayName = displayName
    )
}

data class CachedGoogleFontInfo(
    val familyName: String,
    val filePath: String,
    val sizeBytes: Long
)

object FontCatalog {
    val BUILT_IN_PRESETS: List<BuiltInFontPreset> = listOf(
        BuiltInFontPreset("default", "Auralis 默认", "Outfit / Plus Jakarta Sans + 系统中文"),
        BuiltInFontPreset("system", "系统默认字体", "跟随当前 Android 系统无衬线字体"),
        BuiltInFontPreset("serif", "经典衬线体", "优雅阅读衬线质感，适合抒情与民谣歌词"),
        BuiltInFontPreset("mono", "等宽工程体", "JetBrains Mono 极客风格，音质数字对齐利落")
    )

    // Verified HTTP 200 across jsDelivr / Fastly / GCore / GitHub Raw
    val DOWNLOADABLE_FONTS: List<DownloadableFontSpec> = listOf(
        DownloadableFontSpec(
            id = "noto_sans_sc",
            displayName = "思源黑体 (Noto Sans SC)",
            styleTag = "无衬线",
            description = "现代均衡的高清晰黑体，界面与逐字歌词皆锐利舒适",
            approxSizeLabel = "8.0 MB",
            approxSizeBytes = 8_331_336L,
            extension = "otf",
            githubRepoPath = "notofonts/noto-cjk@main/Sans/SubsetOTF/SC/NotoSansSC-Regular.otf",
            rawBranchPath = "notofonts/noto-cjk/main/Sans/SubsetOTF/SC/NotoSansSC-Regular.otf"
        ),
        DownloadableFontSpec(
            id = "noto_serif_sc",
            displayName = "思源宋体 (Noto Serif SC)",
            styleTag = "出版衬线",
            description = "文艺唱片册般的印刷宋体气质，慢歌与古风歌词氛围极佳",
            approxSizeLabel = "11.1 MB",
            approxSizeBytes = 11_625_800L,
            extension = "otf",
            githubRepoPath = "notofonts/noto-cjk@main/Serif/SubsetOTF/SC/NotoSerifSC-Regular.otf",
            rawBranchPath = "notofonts/noto-cjk/main/Serif/SubsetOTF/SC/NotoSerifSC-Regular.otf"
        ),
        DownloadableFontSpec(
            id = "lxgw_wenkai",
            displayName = "霞鹜文楷 (LXGW WenKai)",
            styleTag = "手写楷韵",
            description = "温润秀气的开源楷体，兼具阅读清晰度与纸感温度",
            approxSizeLabel = "13.3 MB",
            approxSizeBytes = 13_950_000L,
            extension = "ttf",
            githubRepoPath = "lxgw/LxgwWenKai-Lite@main/fonts/TTF/LXGWWenKaiLite-Regular.ttf",
            rawBranchPath = "lxgw/LxgwWenKai-Lite/main/fonts/TTF/LXGWWenKaiLite-Regular.ttf"
        ),
        DownloadableFontSpec(
            id = "lxgw_wenkai_mono",
            displayName = "霞鹜文楷等宽",
            styleTag = "等宽楷体",
            description = "兼顾等宽数值排版与手写楷书韵味，歌词对齐规整",
            approxSizeLabel = "13.5 MB",
            approxSizeBytes = 14_150_000L,
            extension = "ttf",
            githubRepoPath = "lxgw/LxgwWenKai-Lite@main/fonts/TTF/LXGWWenKaiMonoLite-Regular.ttf",
            rawBranchPath = "lxgw/LxgwWenKai-Lite/main/fonts/TTF/LXGWWenKaiMonoLite-Regular.ttf"
        ),
        DownloadableFontSpec(
            id = "ma_shan_zheng",
            displayName = "马善政毛笔楷书",
            styleTag = "国风书法",
            description = "笔触张力十足的毛笔书法体，推荐单独用于歌词舞台",
            approxSizeLabel = "5.6 MB",
            approxSizeBytes = 5_870_000L,
            extension = "ttf",
            githubRepoPath = "google/fonts@main/ofl/mashanzheng/MaShanZheng-Regular.ttf",
            rawBranchPath = "google/fonts/main/ofl/mashanzheng/MaShanZheng-Regular.ttf"
        ),
        DownloadableFontSpec(
            id = "zcool_xiaowei",
            displayName = "站酷小薇文艺体",
            styleTag = "文艺杂志",
            description = "纤巧优雅的标题/歌词风味字体，留白感轻盈通透",
            approxSizeLabel = "9.8 MB",
            approxSizeBytes = 10_280_000L,
            extension = "ttf",
            githubRepoPath = "google/fonts@main/ofl/zcoolxiaowei/ZCOOLXiaoWei-Regular.ttf",
            rawBranchPath = "google/fonts/main/ofl/zcoolxiaowei/ZCOOLXiaoWei-Regular.ttf"
        )
    )

    val GOOGLE_FONT_PRESETS: List<GoogleFontPreset> = listOf(
        GoogleFontPreset("Noto Sans SC", "Noto Sans SC", "黑体"),
        GoogleFontPreset("Noto Serif SC", "Noto Serif SC", "宋体"),
        GoogleFontPreset("LXGW WenKai TC", "LXGW WenKai TC", "文楷"),
        GoogleFontPreset("Ma Shan Zheng", "Ma Shan Zheng", "书法"),
        GoogleFontPreset("ZCOOL XiaoWei", "ZCOOL XiaoWei", "文艺"),
        GoogleFontPreset("ZCOOL KuaiLe", "ZCOOL KuaiLe", "趣味"),
        GoogleFontPreset("Inter", "Inter", "西文现代"),
        GoogleFontPreset("Playfair Display", "Playfair Display", "西文衬线")
    )

    fun googleSlug(familyName: String): String =
        familyName.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_')
            .ifBlank { "google_font" }

    /**
     * Validates standard TrueType / OpenType / OpenType Collection binary magic headers.
     */
    fun isValidFontHeader(header: ByteArray): Boolean {
        if (header.size < 4) return false
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF
        val b3 = header[3].toInt() and 0xFF
        val isTtf = b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00
        val isOtf = b0 == 'O'.code && b1 == 'T'.code && b2 == 'T'.code && b3 == 'O'.code
        val isTrue = b0 == 't'.code && b1 == 'r'.code && b2 == 'u'.code && b3 == 'e'.code
        val isTtc = b0 == 't'.code && b1 == 't'.code && b2 == 'c'.code && b3 == 'f'.code
        return isTtf || isOtf || isTrue || isTtc
    }

    /**
     * Extracts the first truetype/opentype font URL from a Google Fonts CSS2 response.
     */
    fun extractFontUrlFromGoogleCss(css: String): String? {
        val regex = Regex("""url\(\s*['"]?(https://fonts\.gstatic\.com/[^'")\s]+)['"]?\s*\)""")
        val matches = regex.findAll(css).map { it.groupValues[1] }.toList()
        return matches.firstOrNull { it.endsWith(".ttf", ignoreCase = true) || it.endsWith(".otf", ignoreCase = true) }
            ?: matches.firstOrNull()
    }

    fun formatByteSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
        else String.format(Locale.US, "%d KB", (bytes / 1024L).coerceAtLeast(1L))
    }
}

class FontManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val catalogDir: File by lazy {
        File(context.filesDir, "fonts/catalog").apply { mkdirs() }
    }
    private val googleCacheDir: File by lazy {
        File(context.filesDir, "font_cache/google").apply { mkdirs() }
    }
    private val importedDir: File by lazy {
        File(context.filesDir, "fonts/imported").apply { mkdirs() }
    }

    private val resolvedCache = ConcurrentHashMap<String, FontFamily>()

    fun catalogFileFor(spec: DownloadableFontSpec): File =
        File(catalogDir, "${spec.id}.${spec.extension}")

    fun catalogFileForId(id: String): File? {
        val spec = FontCatalog.DOWNLOADABLE_FONTS.firstOrNull { it.id == id } ?: return null
        val file = catalogFileFor(spec)
        return file.takeIf { it.exists() && it.length() > 1024L }
    }

    fun listDownloadedCatalogIds(): Set<String> =
        FontCatalog.DOWNLOADABLE_FONTS.filter { catalogFileFor(it).let { f -> f.exists() && f.length() > 1024L } }
            .map { it.id }
            .toSet()

    fun deleteCatalogFont(id: String): Boolean {
        val spec = FontCatalog.DOWNLOADABLE_FONTS.firstOrNull { it.id == id } ?: return false
        val deleted = runCatching { catalogFileFor(spec).delete() }.getOrDefault(false)
        clearResolvedCache()
        return deleted
    }

    fun googleCacheFileFor(familyName: String): File =
        File(googleCacheDir, "${FontCatalog.googleSlug(familyName)}.ttf")

    fun listCachedGoogleFonts(): List<CachedGoogleFontInfo> {
        val files = googleCacheDir.listFiles { f -> f.isFile && f.length() > 1024L }.orEmpty()
        return files.map { f ->
            val slug = f.nameWithoutExtension
            val matchedPreset = FontCatalog.GOOGLE_FONT_PRESETS.firstOrNull {
                FontCatalog.googleSlug(it.familyName) == slug
            }
            CachedGoogleFontInfo(
                familyName = matchedPreset?.familyName ?: slug.replace('_', ' '),
                filePath = f.absolutePath,
                sizeBytes = f.length()
            )
        }.sortedBy { it.familyName.lowercase(Locale.ROOT) }
    }

    fun deleteGoogleFontCache(familyName: String? = null): Boolean {
        val ok = if (familyName == null) {
            googleCacheDir.listFiles().orEmpty().all { runCatching { it.delete() }.getOrDefault(false) }
        } else {
            runCatching { googleCacheFileFor(familyName).delete() }.getOrDefault(false)
        }
        clearResolvedCache()
        return ok
    }

    fun deleteImportedFont(record: ImportedFontRecord): Boolean {
        val ok = runCatching { File(record.localPath).delete() }.getOrDefault(false)
        clearResolvedCache()
        return ok
    }

    fun clearResolvedCache() {
        resolvedCache.clear()
    }

    data class CatalogDownloadOutcome(
        val file: File,
        val usedChannel: FontDownloadChannel
    )

    suspend fun downloadCatalogFont(
        spec: DownloadableFontSpec,
        channel: FontDownloadChannel,
        onProgress: (FontDownloadProgress) -> Unit
    ): Result<CatalogDownloadOutcome> = withContext(Dispatchers.IO) {
        val destFile = catalogFileFor(spec)
        if (destFile.exists() && destFile.length() > 1024L) {
            onProgress(
                FontDownloadProgress(
                    fraction = 1f,
                    downloadedBytes = destFile.length(),
                    totalBytes = destFile.length(),
                    activeChannelLabel = channel.label
                )
            )
            return@withContext Result.success(CatalogDownloadOutcome(destFile, channel))
        }
        val candidates = listOf(channel) + FontDownloadChannel.entries.filter { it != channel }
        var lastError: Throwable? = null
        for (candidate in candidates) {
            coroutineContext.ensureActive()
            val url = spec.resolveUrl(candidate)
            val attempt = downloadFontFile(
                url = url,
                destFile = destFile,
                expectedBytesHint = spec.approxSizeBytes,
                channelLabel = candidate.label,
                onProgress = onProgress
            )
            if (attempt.isSuccess) {
                return@withContext Result.success(CatalogDownloadOutcome(attempt.getOrThrow(), candidate))
            }
            lastError = attempt.exceptionOrNull()
        }
        Result.failure(lastError ?: IllegalStateException("所有下载线路均连接失败"))
    }

    suspend fun fetchAndCacheGoogleFont(
        rawFamilyName: String,
        onProgress: (FontDownloadProgress) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanName = rawFamilyName.trim()
        if (cleanName.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("请输入有效的 Google 字体名称"))
        }
        val cacheFile = googleCacheFileFor(cleanName)
        if (cacheFile.exists() && cacheFile.length() > 1024L) {
            onProgress(
                FontDownloadProgress(
                    fraction = 1f,
                    downloadedBytes = cacheFile.length(),
                    totalBytes = cacheFile.length(),
                    activeChannelLabel = "Google Fonts"
                )
            )
            return@withContext Result.success(cacheFile)
        }

        runCatching {
            val encoded = URLEncoder.encode(cleanName, "UTF-8")
            // Try variable weight CSS first, then fall back to default single weight CSS
            val cssUrls = listOf(
                "https://fonts.googleapis.com/css2?family=$encoded:wght@300..900&display=swap",
                "https://fonts.googleapis.com/css2?family=$encoded&display=swap"
            )
            var cssBody = ""
            var lastCode = 0
            for (cssUrl in cssUrls) {
                val cssReq = Request.Builder()
                    .url(cssUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; U; Android 4.1.1; en-us)")
                    .header("Accept-Encoding", "identity")
                    .build()
                client.newCall(cssReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        cssBody = resp.body?.string().orEmpty()
                    } else {
                        lastCode = resp.code
                    }
                }
                if (cssBody.isNotBlank()) break
            }
            if (cssBody.isBlank()) {
                error("Google Fonts 返回 HTTP $lastCode，请确认字体名称拼写正确或检查网络")
            }
            val ttfUrl = FontCatalog.extractFontUrlFromGoogleCss(cssBody)
                ?: error("未能从 Google Fonts 解析到可用字体文件地址")
            downloadFontFile(
                url = ttfUrl,
                destFile = cacheFile,
                expectedBytesHint = 6_000_000L,
                channelLabel = "Google Fonts",
                onProgress = onProgress
            ).getOrThrow()
        }
    }

    private suspend fun downloadFontFile(
        url: String,
        destFile: File,
        expectedBytesHint: Long,
        channelLabel: String,
        onProgress: (FontDownloadProgress) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val tmpFile = File(destFile.parentFile, "${destFile.name}.part")
        try {
            onProgress(
                FontDownloadProgress(
                    fraction = 0.01f,
                    downloadedBytes = 0L,
                    totalBytes = expectedBytesHint,
                    isEstimatedTotal = true,
                    activeChannelLabel = channelLabel
                )
            )
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "AuralisAndroid/1.1.0")
                .header("Accept-Encoding", "identity")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("下载失败 (HTTP ${resp.code})")
                }
                val body = resp.body ?: error("响应内容为空")
                val headerTotal = body.contentLength()
                val isEstimated = headerTotal <= 0L
                val totalBytes = if (headerTotal > 0L) headerTotal else expectedBytesHint.coerceAtLeast(1_048_576L)
                var downloaded = 0L
                var lastEmitMs = 0L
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
                            if (now - lastEmitMs >= 100L || downloaded == totalBytes) {
                                lastEmitMs = now
                                val frac = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0.01f, 0.99f)
                                onProgress(
                                    FontDownloadProgress(
                                        fraction = frac,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        isEstimatedTotal = isEstimated,
                                        activeChannelLabel = channelLabel
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }
            }
            val header = tmpFile.inputStream().use { input ->
                val h = ByteArray(4)
                val read = input.read(h)
                if (read == 4) h else ByteArray(0)
            }
            if (!FontCatalog.isValidFontHeader(header) || tmpFile.length() < 1024L) {
                tmpFile.delete()
                error("下载的文件不是有效的 TTF/OTF 字体")
            }
            if (destFile.exists()) destFile.delete()
            if (!tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }
            clearResolvedCache()
            onProgress(
                FontDownloadProgress(
                    fraction = 1f,
                    downloadedBytes = destFile.length(),
                    totalBytes = destFile.length(),
                    isEstimatedTotal = false,
                    activeChannelLabel = channelLabel
                )
            )
            Result.success(destFile)
        } catch (ce: CancellationException) {
            runCatching { tmpFile.delete() }
            throw ce
        } catch (e: Exception) {
            runCatching { tmpFile.delete() }
            Result.failure(e)
        }
    }

    suspend fun importLocalFont(uri: Uri): Result<ImportedFontRecord> = withContext(Dispatchers.IO) {
        runCatching {
            var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "custom_font.ttf"
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) {
                    c.getString(idx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                }
            }
            val ext = displayName.substringAfterLast('.', "ttf").lowercase(Locale.ROOT)
                .takeIf { it in setOf("ttf", "otf", "ttc") } ?: "ttf"
            val id = "imp_${System.currentTimeMillis()}"
            val outFile = File(importedDir, "$id.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            } ?: error("无法读取所选字体文件")

            val header = outFile.inputStream().use { input ->
                val h = ByteArray(4)
                if (input.read(h) == 4) h else ByteArray(0)
            }
            if (!FontCatalog.isValidFontHeader(header) || outFile.length() < 1024L) {
                outFile.delete()
                error("请选择有效的 TTF / OTF / TTC 字体文件")
            }
            clearResolvedCache()
            val cleanTitle = displayName.substringBeforeLast('.').ifBlank { "自定义字体" }
            ImportedFontRecord(
                id = id,
                displayName = cleanTitle,
                fileName = displayName,
                localPath = outFile.absolutePath,
                sizeBytes = outFile.length(),
                addedAtMs = System.currentTimeMillis()
            )
        }
    }

    /**
     * Resolves a [FontSelection] into a Compose [FontFamily].
     * Returns `null` when the app's native default typography (Outfit + Plus Jakarta Sans) should be used.
     *
     * For Google Online Fonts and custom/downloaded fonts, on Android 10+ (API 29+) we use
     * `Typeface.CustomFallbackBuilder` so uncached glyphs or offline missing files fall back seamlessly
     * to the user's configured [fallbackSelection] (defaulting to the app default font).
     */
    fun resolveComposeFontFamily(
        selection: FontSelection,
        fallbackSelection: FontSelection,
        importedFonts: List<ImportedFontRecord>
    ): FontFamily? {
        if (selection.isDefault) return null
        val cacheKey = "${selection.sourceType.name}:${selection.fontId}|fb:${fallbackSelection.sourceType.name}:${fallbackSelection.fontId}|imp:${importedFonts.size}"
        resolvedCache[cacheKey]?.let { return it }

        val built = when (selection.sourceType) {
            AppFontSourceType.BUILT_IN -> when (selection.fontId) {
                "system" -> FontFamily.SansSerif
                "serif" -> FontFamily.Serif
                "mono" -> JetBrainsMonoFontFamily
                else -> null
            }

            AppFontSourceType.DOWNLOADABLE -> {
                val file = catalogFileForId(selection.fontId)
                if (file != null) buildTypefaceFontFamily(file, fallbackSelection, importedFonts)
                else resolveFallbackOnly(fallbackSelection, importedFonts)
            }

            AppFontSourceType.GOOGLE_ONLINE -> {
                val file = googleCacheFileFor(selection.fontId).takeIf { it.exists() && it.length() > 1024L }
                if (file != null) buildTypefaceFontFamily(file, fallbackSelection, importedFonts)
                else resolveFallbackOnly(fallbackSelection, importedFonts)
            }

            AppFontSourceType.IMPORTED -> {
                val rec = importedFonts.firstOrNull { it.id == selection.fontId }
                val file = rec?.let { File(it.localPath) }?.takeIf { it.exists() && it.length() > 1024L }
                if (file != null) buildTypefaceFontFamily(file, fallbackSelection, importedFonts)
                else resolveFallbackOnly(fallbackSelection, importedFonts)
            }
        }
        if (built != null) {
            resolvedCache[cacheKey] = built
        }
        return built
    }

    private fun resolveFallbackOnly(
        fallbackSelection: FontSelection,
        importedFonts: List<ImportedFontRecord>
    ): FontFamily? {
        if (fallbackSelection.isDefault) return null
        return when (fallbackSelection.sourceType) {
            AppFontSourceType.BUILT_IN -> when (fallbackSelection.fontId) {
                "system" -> FontFamily.SansSerif
                "serif" -> FontFamily.Serif
                "mono" -> JetBrainsMonoFontFamily
                else -> null
            }
            AppFontSourceType.DOWNLOADABLE -> catalogFileForId(fallbackSelection.fontId)
                ?.let { runCatching { FontFamily(Typeface.createFromFile(it)) }.getOrNull() }
            AppFontSourceType.GOOGLE_ONLINE -> googleCacheFileFor(fallbackSelection.fontId)
                .takeIf { it.exists() && it.length() > 1024L }
                ?.let { runCatching { FontFamily(Typeface.createFromFile(it)) }.getOrNull() }
            AppFontSourceType.IMPORTED -> importedFonts.firstOrNull { it.id == fallbackSelection.fontId }
                ?.let { File(it.localPath) }
                ?.takeIf { it.exists() && it.length() > 1024L }
                ?.let { runCatching { FontFamily(Typeface.createFromFile(it)) }.getOrNull() }
        }
    }

    private fun resolveRawFallbackFile(
        fallbackSelection: FontSelection,
        importedFonts: List<ImportedFontRecord>
    ): File? = when (fallbackSelection.sourceType) {
        AppFontSourceType.DOWNLOADABLE -> catalogFileForId(fallbackSelection.fontId)
        AppFontSourceType.GOOGLE_ONLINE -> googleCacheFileFor(fallbackSelection.fontId)
            .takeIf { it.exists() && it.length() > 1024L }
        AppFontSourceType.IMPORTED -> importedFonts.firstOrNull { it.id == fallbackSelection.fontId }
            ?.let { File(it.localPath) }
            ?.takeIf { it.exists() && it.length() > 1024L }
        AppFontSourceType.BUILT_IN -> null
    }

    private fun buildTypefaceFontFamily(
        primaryFile: File,
        fallbackSelection: FontSelection,
        importedFonts: List<ImportedFontRecord>
    ): FontFamily? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val primaryPlatform = PlatformFont.Builder(primaryFile).build()
                val primaryFamily = PlatformFontFamily.Builder(primaryPlatform).build()
                val builder = Typeface.CustomFallbackBuilder(primaryFamily)

                val fbFile = resolveRawFallbackFile(fallbackSelection, importedFonts)
                if (fbFile != null && fbFile.absolutePath != primaryFile.absolutePath) {
                    runCatching {
                        val fbPlatform = PlatformFont.Builder(fbFile).build()
                        builder.addCustomFallback(PlatformFontFamily.Builder(fbPlatform).build())
                    }
                } else {
                    when (fallbackSelection.fontId) {
                        "serif" -> builder.setSystemFallback("serif")
                        "mono" -> builder.setSystemFallback("monospace")
                        "default" -> {
                            runCatching {
                                val appResFont = PlatformFont.Builder(context.resources, R.font.plus_jakarta_sans).build()
                                builder.addCustomFallback(PlatformFontFamily.Builder(appResFont).build())
                            }
                            builder.setSystemFallback("sans-serif")
                        }
                        else -> builder.setSystemFallback("sans-serif")
                    }
                }
                FontFamily(builder.build())
            } else {
                FontFamily(Typeface.createFromFile(primaryFile))
            }
        }.getOrElse {
            resolveFallbackOnly(fallbackSelection, importedFonts)
        }
    }

    fun isSelectionStaticWeight(selection: FontSelection, config: FontConfig): Boolean = when (selection.sourceType) {
        AppFontSourceType.BUILT_IN -> selection.fontId == "default" || selection.fontId == "mono"
        AppFontSourceType.DOWNLOADABLE -> catalogFileForId(selection.fontId)?.let { !hasVariableWeightTable(it) } ?: true
        AppFontSourceType.GOOGLE_ONLINE -> googleCacheFileFor(selection.fontId).takeIf { it.exists() }?.let { !hasVariableWeightTable(it) } ?: true
        AppFontSourceType.IMPORTED -> config.importedFonts.firstOrNull { it.id == selection.fontId }
            ?.let { File(it.localPath) }?.takeIf { it.exists() }?.let { !hasVariableWeightTable(it) } ?: true
    }

    private fun hasVariableWeightTable(file: File): Boolean = runCatching {
        file.inputStream().use { input ->
            val header = ByteArray(12)
            if (input.read(header) < 12) return@use false
            val numTables = ((header[4].toInt() and 0xFF) shl 8) or (header[5].toInt() and 0xFF)
            val tableBytes = ByteArray((numTables * 16).coerceAtMost(4096))
            val read = input.read(tableBytes)
            var offset = 0
            while (offset + 4 <= read) {
                if (tableBytes[offset] == 'f'.code.toByte() &&
                    tableBytes[offset + 1] == 'v'.code.toByte() &&
                    tableBytes[offset + 2] == 'a'.code.toByte() &&
                    tableBytes[offset + 3] == 'r'.code.toByte()
                ) {
                    return@use true
                }
                offset += 16
            }
            false
        }
    }.getOrDefault(false)

    fun isSelectionAvailableOffline(selection: FontSelection, config: FontConfig): Boolean = when (selection.sourceType) {
        AppFontSourceType.BUILT_IN -> true
        AppFontSourceType.DOWNLOADABLE -> catalogFileForId(selection.fontId) != null
        AppFontSourceType.GOOGLE_ONLINE -> googleCacheFileFor(selection.fontId).let { it.exists() && it.length() > 1024L }
        AppFontSourceType.IMPORTED -> config.importedFonts.any {
            it.id == selection.fontId && File(it.localPath).let { f -> f.exists() && f.length() > 1024L }
        }
    }
}
