package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.fonts.CachedGoogleFontInfo
import com.example.data.fonts.DownloadableFontSpec
import com.example.data.fonts.FontCatalog
import com.example.model.AppFontSourceType
import com.example.model.CoverTapAction
import com.example.model.FontConfig
import com.example.model.FontDownloadChannel
import com.example.model.FontSelection
import com.example.model.ImportedFontRecord
import com.example.model.UiCustomizationConfig
import com.example.model.UiPreset
import com.example.ui.theme.EmeraldLossless
import com.example.ui.theme.LocalAuralisLyricFontFamily
import com.example.ui.theme.RubyAccent
import com.example.ui.theme.adaptiveGoldColor

private enum class FontAssignTarget(val label: String) {
    APP("应用全局字体"),
    LYRIC("歌词专用字体"),
    FALLBACK("离线回退字体")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FontSettingsSubPage(
    fontConfig: FontConfig,
    downloadedCatalogIds: Set<String>,
    cachedGoogleFonts: List<CachedGoogleFontInfo>,
    downloadingFontProgress: Map<String, Float>,
    onSelectFont: (target: String, selection: FontSelection) -> Unit,
    onSetLyricFollowsAppFont: (Boolean) -> Unit,
    onSetDownloadChannel: (FontDownloadChannel) -> Unit,
    onDownloadCatalogFont: (DownloadableFontSpec) -> Unit,
    onDeleteCatalogFont: (String) -> Unit,
    onFetchGoogleFont: (String) -> Unit,
    onDeleteGoogleFontCache: (String?) -> Unit,
    onImportLocalFont: () -> Unit,
    onDeleteImportedFont: (ImportedFontRecord) -> Unit,
    onBack: () -> Unit,
    contentBottomPadding: Int
) {
    var activeTarget by remember { mutableStateOf(FontAssignTarget.APP) }
    var customGoogleName by remember { mutableStateOf("") }
    val goldAccent = adaptiveGoldColor()
    val lyricFontFamily = LocalAuralisLyricFontFamily.current

    val activeSelection = when (activeTarget) {
        FontAssignTarget.APP -> fontConfig.appFont
        FontAssignTarget.LYRIC -> fontConfig.lyricFont
        FontAssignTarget.FALLBACK -> fontConfig.offlineFallbackFont
    }

    fun applyToActiveTarget(selection: FontSelection) {
        val targetKey = when (activeTarget) {
            FontAssignTarget.APP -> "app"
            FontAssignTarget.LYRIC -> "lyric"
            FontAssignTarget.FALLBACK -> "fallback"
        }
        onSelectFont(targetKey, selection)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = (contentBottomPadding + 28).dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SettingsSubPageHeader(
                title = SettingsSection.FONTS.title,
                subtitle = SettingsSection.FONTS.subtitle,
                onBack = onBack
            )
        }

        // Live Preview Card + Target Selector
        item {
            SettingsCard(
                icon = Icons.Rounded.FormatSize,
                title = "实时预览与作用对象",
                subtitle = "支持为全局界面、歌词舞台与离线回退分别指定字体"
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Auralis · 高保真私人唱片馆",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "声波起伏间，字迹清晰温润 · Lossless 24bit/96kHz",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        Text(
                            text = "星光落进耳机的第 37 秒",
                            fontFamily = lyricFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "全局：${fontConfig.appFont.displayName}  ·  歌词：${if (fontConfig.lyricFollowsAppFont) "跟随全局" else fontConfig.lyricFont.displayName}\n离线回退：${fontConfig.offlineFallbackFont.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = goldAccent
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FontAssignTarget.entries.forEach { target ->
                        val selected = activeTarget == target
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (selected) RubyAccent else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    0.7.dp,
                                    if (selected) RubyAccent else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(11.dp)
                                )
                                .clickable { activeTarget = target }
                                .padding(vertical = 8.dp)
                                .testTag("font_target_${target.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = target.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("歌词跟随全局字体", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "关闭后可单独为逐字歌词舞台指定更具氛围的宋体或楷体",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = fontConfig.lyricFollowsAppFont,
                        onCheckedChange = onSetLyricFollowsAppFont,
                        modifier = Modifier.testTag("font_lyric_follow_app_switch")
                    )
                }

                if (activeTarget == FontAssignTarget.FALLBACK) {
                    Text(
                        text = "说明：当使用 Google 在线字体且处于离线状态，或当前字体缺少部分生僻汉字时，将自动无缝回退至所选离线字体（默认回退 Auralis 默认字体）。",
                        style = MaterialTheme.typography.labelSmall,
                        color = goldAccent
                    )
                }
            }
        }

        // 1. Built-in Offline Fonts
        item {
            SettingsCard(
                icon = Icons.Rounded.FontDownload,
                title = "内置预设字体（立即可用）",
                subtitle = "无需联网，点击即刻应用至「${activeTarget.label}」"
            ) {
                FontCatalog.BUILT_IN_PRESETS.forEach { preset ->
                    val sel = preset.toSelection()
                    val isSelected = activeSelection.sourceType == AppFontSourceType.BUILT_IN &&
                        activeSelection.fontId == preset.fontId
                    FontOptionRow(
                        title = preset.displayName,
                        subtitle = preset.subtitle,
                        badge = "内置",
                        selected = isSelected,
                        onClick = { applyToActiveTarget(sel) },
                        testTag = "font_builtin_${preset.fontId}"
                    )
                }
            }
        }

        // 2. Manual Local Font Import (.ttf / .otf / .ttc)
        item {
            SettingsCard(
                icon = Icons.Rounded.FileUpload,
                title = "手动导入本地字体文件",
                subtitle = "支持导入手机中的 .ttf / .otf / .ttc 字体并持久保存至应用私有目录"
            ) {
                Button(
                    onClick = onImportLocalFont,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RubyAccent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("font_import_local_button")
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("选择本地字体文件 (.ttf / .otf / .ttc)")
                }

                if (fontConfig.importedFonts.isEmpty()) {
                    Text(
                        text = "尚未导入自定义字体文件。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    fontConfig.importedFonts.forEach { rec ->
                        val isSelected = activeSelection.sourceType == AppFontSourceType.IMPORTED &&
                            activeSelection.fontId == rec.id
                        FontOptionRow(
                            title = rec.displayName,
                            subtitle = "${rec.fileName} · ${FontCatalog.formatByteSize(rec.sizeBytes)}",
                            badge = "本地",
                            selected = isSelected,
                            onClick = {
                                applyToActiveTarget(
                                    FontSelection(
                                        sourceType = AppFontSourceType.IMPORTED,
                                        fontId = rec.id,
                                        displayName = rec.displayName
                                    )
                                )
                            },
                            trailingAction = {
                                IconButton(
                                    onClick = { onDeleteImportedFont(rec) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除导入字体",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            testTag = "font_imported_${rec.id}"
                        )
                    }
                }
            }
        }

        // 3. Open-Source Downloadable Fonts with Selectable Channels/Mirrors
        item {
            SettingsCard(
                icon = Icons.Rounded.CloudDownload,
                title = "开源字体下载库（多渠道）",
                subtitle = "自由切换 CDN 镜像渠道下载开源中文字体，下载后完全离线可用"
            ) {
                Text("下载渠道选择", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontDownloadChannel.entries.forEach { ch ->
                        val selected = fontConfig.downloadChannel == ch
                        FilterChip(
                            selected = selected,
                            onClick = { onSetDownloadChannel(ch) },
                            label = { Text(ch.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RubyAccent.copy(alpha = 0.18f),
                                selectedLabelColor = RubyAccent
                            ),
                            modifier = Modifier.testTag("font_channel_${ch.name.lowercase()}")
                        )
                    }
                }
                Text(
                    text = fontConfig.downloadChannel.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FontCatalog.DOWNLOADABLE_FONTS.forEach { spec ->
                    val isDownloaded = spec.id in downloadedCatalogIds
                    val progress = downloadingFontProgress[spec.id]
                    val isSelected = activeSelection.sourceType == AppFontSourceType.DOWNLOADABLE &&
                        activeSelection.fontId == spec.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) RubyAccent.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                width = if (isSelected) 1.dp else 0.6.dp,
                                color = if (isSelected) RubyAccent else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = progress == null) {
                                if (isDownloaded) {
                                    applyToActiveTarget(spec.toSelection())
                                } else {
                                    onDownloadCatalogFont(spec)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("font_catalog_${spec.id}"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isSelected -> Icons.Rounded.CheckCircle
                                    isDownloaded -> Icons.Rounded.RadioButtonUnchecked
                                    else -> Icons.Rounded.Download
                                },
                                contentDescription = null,
                                tint = when {
                                    isSelected -> RubyAccent
                                    isDownloaded -> EmeraldLossless
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = spec.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(goldAccent.copy(alpha = 0.16f))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = spec.styleTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = goldAccent
                                        )
                                    }
                                }
                                Text(
                                    text = "${spec.description} · ${if (isDownloaded) "已下载离线可用" else "约 ${spec.approxSizeLabel}"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isDownloaded) {
                                IconButton(
                                    onClick = { onDeleteCatalogFont(spec.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除已下载字体",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                                color = RubyAccent
                            )
                        }
                    }
                }
            }
        }

        // 4. Google Online Fonts (with automatic local caching + offline fallback)
        if (activeTarget != FontAssignTarget.FALLBACK) {
            item {
                val totalCacheBytes = cachedGoogleFonts.sumOf { it.sizeBytes }
                SettingsCard(
                    icon = Icons.Rounded.Public,
                    title = "Google 在线字体（自动缓存）",
                    subtitle = "联网自动下载并缓存到本地；离线或未缓存字形将自动回退至「${fontConfig.offlineFallbackFont.displayName}」"
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FontCatalog.GOOGLE_FONT_PRESETS.forEach { preset ->
                            val cached = cachedGoogleFonts.any {
                                it.familyName.equals(preset.familyName, ignoreCase = true)
                            }
                            val sel = activeSelection.sourceType == AppFontSourceType.GOOGLE_ONLINE &&
                                activeSelection.fontId.equals(preset.familyName, ignoreCase = true)
                            val key = "google_${FontCatalog.googleSlug(preset.familyName)}"
                            val loading = downloadingFontProgress.containsKey(key)
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    if (cached) {
                                        applyToActiveTarget(
                                            FontSelection(
                                                sourceType = AppFontSourceType.GOOGLE_ONLINE,
                                                fontId = preset.familyName,
                                                displayName = preset.displayName
                                            )
                                        )
                                    } else if (!loading) {
                                        onFetchGoogleFont(preset.familyName)
                                    }
                                },
                                label = {
                                    Text(
                                        text = when {
                                            loading -> "${preset.displayName}…"
                                            cached -> "${preset.displayName} · 已缓存"
                                            else -> "${preset.displayName} (${preset.styleTag})"
                                        },
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldLossless.copy(alpha = 0.20f),
                                    selectedLabelColor = EmeraldLossless
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customGoogleName,
                            onValueChange = { customGoogleName = it },
                            placeholder = { Text("输入任意 Google 字体名，如 Lora") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("font_google_custom_input")
                        )
                        Button(
                            onClick = {
                                val cleaned = customGoogleName.trim()
                                if (cleaned.isNotEmpty()) {
                                    onFetchGoogleFont(cleaned)
                                    customGoogleName = ""
                                }
                            },
                            enabled = customGoogleName.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("font_google_custom_fetch")
                        ) {
                            Text("加载")
                        }
                    }

                    if (cachedGoogleFonts.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "已缓存 ${cachedGoogleFonts.size} 款 Google 字体 · 共 ${FontCatalog.formatByteSize(totalCacheBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { onDeleteGoogleFontCache(null) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("清理缓存", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FontOptionRow(
    title: String,
    subtitle: String,
    badge: String,
    selected: Boolean,
    onClick: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) RubyAccent.copy(alpha = 0.13f)
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .border(
                width = if (selected) 1.dp else 0.6.dp,
                color = if (selected) RubyAccent else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) RubyAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailingAction?.invoke()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UiCustomizationSettingsSubPage(
    uiCustomization: UiCustomizationConfig,
    onUpdateUiCustomization: (UiCustomizationConfig) -> Unit,
    onApplyPreset: (UiPreset) -> Unit,
    onBack: () -> Unit,
    contentBottomPadding: Int
) {
    val activePreset = remember(uiCustomization) { uiCustomization.matchingPreset() }
    val goldAccent = adaptiveGoldColor()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = (contentBottomPadding + 28).dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SettingsSubPageHeader(
                title = SettingsSection.UI_CUSTOMIZATION.title,
                subtitle = SettingsSection.UI_CUSTOMIZATION.subtitle,
                onBack = onBack
            )
        }

        // Preset Picker Card
        item {
            SettingsCard(
                icon = Icons.Rounded.Tune,
                title = "一键预设方案",
                subtitle = "快速切换整套界面精简程度，之后仍可随时微调单项开关"
            ) {
                val presetList = listOf(UiPreset.FLAGSHIP, UiPreset.NO_AI, UiPreset.MINIMAL, UiPreset.HIFI)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presetList.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { preset ->
                                val selected = activePreset == preset
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) RubyAccent.copy(alpha = 0.14f)
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .border(
                                            width = if (selected) 1.dp else 0.6.dp,
                                            color = if (selected) RubyAccent else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onApplyPreset(preset) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("ui_preset_${preset.name.lowercase()}"),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (selected) RubyAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (activePreset == UiPreset.CUSTOM) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "当前方案：自定义组合",
                                style = MaterialTheme.typography.labelMedium,
                                color = goldAccent
                            )
                            OutlinedButton(
                                onClick = { onApplyPreset(UiPreset.FLAGSHIP) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("还原完整旗舰", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Global AI Hide Master Switch
        item {
            SettingsCard(
                icon = Icons.Rounded.VisibilityOff,
                title = "AI 功能显隐控制",
                subtitle = "开启后立即移除应用内所有 AI 入口，打造纯粹本地播放器"
            ) {
                UiToggleRow(
                    title = "隐藏所有 AI 功能",
                    subtitle = "同步隐藏底栏/侧栏 AI 标签页、首页 Hero 与紧凑头 AI 按钮、播放页顶部与底部 AI 图标及工坊 AI 卡片",
                    checked = uiCustomization.hideAllAiFeatures,
                    onCheckedChange = { hide ->
                        onUpdateUiCustomization(uiCustomization.copy(hideAllAiFeatures = hide))
                    },
                    testTag = "ui_toggle_hide_all_ai"
                )
            }
        }

        // Album Cover Tap Interaction Card
        item {
            SettingsCard(
                icon = Icons.Rounded.TouchApp,
                title = "专辑封面点击交互",
                subtitle = "轻触播放页大封面时触发的默认动作（不影响左右滑切歌与下滑收起）"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoverTapAction.entries.forEach { action ->
                        val selected = uiCustomization.coverTapAction == action
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    if (selected) RubyAccent.copy(alpha = 0.13f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.6.dp,
                                    color = if (selected) RubyAccent else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(13.dp)
                                )
                                .clickable {
                                    onUpdateUiCustomization(uiCustomization.copy(coverTapAction = action))
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("ui_cover_tap_${action.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) RubyAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = action.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Now Playing UI Simplification Card
        item {
            SettingsCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "播放页界面精简",
                subtitle = "按需显示或隐藏播放页顶部标题栏、工具胶囊、播控辅助键与底部功能栏"
            ) {
                UiToggleRow(
                    title = "顶部专辑名与规格副标题",
                    checked = uiCustomization.showNpAlbumHeader,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpAlbumHeader = it)) }
                )
                UiToggleRow(
                    title = "顶部右侧 AI 按钮",
                    subtitle = if (uiCustomization.hideAllAiFeatures) "已受「隐藏所有 AI 功能」总开关隐藏" else null,
                    checked = uiCustomization.showNpTopAiButton,
                    enabled = !uiCustomization.hideAllAiFeatures,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpTopAiButton = it)) }
                )
                UiToggleRow(
                    title = "封面呼吸光晕与边缘高光",
                    checked = uiCustomization.showNpCoverGlow,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpCoverGlow = it)) }
                )
                UiToggleRow(
                    title = "封面下方单行歌词预览胶囊",
                    checked = uiCustomization.showNpLyricPreviewPill,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpLyricPreviewPill = it)) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                UiToggleRow(
                    title = "音质徽章（FLAC / Hi-Res）",
                    checked = uiCustomization.showNpQualityBadge,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpQualityBadge = it)) }
                )
                UiToggleRow(
                    title = "倍速控制胶囊",
                    checked = uiCustomization.showNpSpeedPill,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpSpeedPill = it)) }
                )
                UiToggleRow(
                    title = "A-B 复读胶囊",
                    checked = uiCustomization.showNpAbLoopPill,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpAbLoopPill = it)) }
                )
                UiToggleRow(
                    title = "睡眠定时胶囊",
                    checked = uiCustomization.showNpSleepTimerPill,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpSleepTimerPill = it)) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                UiToggleRow(
                    title = "进度条两侧时间数字",
                    checked = uiCustomization.showNpScrubberTime,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpScrubberTime = it)) }
                )
                UiToggleRow(
                    title = "随机 / 顺序播放按钮",
                    checked = uiCustomization.showNpShuffleButton,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpShuffleButton = it)) }
                )
                UiToggleRow(
                    title = "循环模式按钮",
                    checked = uiCustomization.showNpRepeatButton,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpRepeatButton = it)) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                UiToggleRow(
                    title = "底排「歌词舞台」按钮",
                    checked = uiCustomization.showNpDeckLyricsButton,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckLyricsButton = it)) }
                )
                UiToggleRow(
                    title = "底排「均衡器」按钮",
                    checked = uiCustomization.showNpDeckEqButton,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckEqButton = it)) }
                )
                UiToggleRow(
                    title = "底排「AI 乐评」按钮",
                    subtitle = if (uiCustomization.hideAllAiFeatures) "已受「隐藏所有 AI 功能」总开关隐藏" else null,
                    checked = uiCustomization.showNpDeckAiButton,
                    enabled = !uiCustomization.hideAllAiFeatures,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckAiButton = it)) }
                )
                UiToggleRow(
                    title = "底排「待播队列」按钮",
                    checked = uiCustomization.showNpDeckQueueButton,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckQueueButton = it)) }
                )
            }
        }

        // Library & MiniPlayer Simplification
        item {
            SettingsCard(
                icon = Icons.Rounded.Tune,
                title = "曲库与悬浮条精简",
                subtitle = "减少视觉元素，突出封面与歌名"
            ) {
                UiToggleRow(
                    title = "悬浮播放条显示无损/Hi-Res 徽章",
                    checked = uiCustomization.showMiniPlayerQualityBadge,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showMiniPlayerQualityBadge = it)) }
                )
                UiToggleRow(
                    title = "曲库显示音质筛选胶囊栏",
                    checked = uiCustomization.showLibraryFormatChips,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showLibraryFormatChips = it)) }
                )
            }
        }
    }
}

@Composable
private fun UiToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
