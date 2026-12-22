package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.model.FontDownloadProgress
import com.example.model.FontSelection
import com.example.model.ImportedFontRecord
import com.example.model.UiCustomizationConfig
import com.example.model.UiPreset
import com.example.ui.theme.EmeraldLossless
import com.example.ui.theme.LocalAuralisLyricFontFamily
import com.example.ui.theme.RubyAccent
import com.example.ui.theme.adaptiveGoldColor
import java.util.Locale

private enum class FontAssignTarget(val shortLabel: String, val label: String) {
    APP("全局", "应用全局字体"),
    LYRIC("歌词", "歌词专用字体"),
    FALLBACK("回退", "离线回退字体")
}

private enum class FontSourceTab(val label: String) {
    BUILT_IN("内置"),
    DOWNLOADABLE("开源下载"),
    GOOGLE("Google 在线"),
    LOCAL("本地导入")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FontSettingsSubPage(
    fontConfig: FontConfig,
    downloadedCatalogIds: Set<String>,
    cachedGoogleFonts: List<CachedGoogleFontInfo>,
    downloadingFontProgress: Map<String, FontDownloadProgress>,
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
    var activeTab by remember { mutableStateOf(FontSourceTab.BUILT_IN) }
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SettingsSubPageHeader(
                title = SettingsSection.FONTS.title,
                subtitle = "分源管理内置、开源多渠道、Google 在线缓存与本地导入字体",
                onBack = onBack
            )
        }

        // Compact live preview & target switcher
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Auralis · 高保真私人唱片馆",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "星光落进耳机的第 37 秒",
                        fontFamily = lyricFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "全局：${fontConfig.appFont.displayName}  ·  歌词：${if (fontConfig.lyricFollowsAppFont) "跟随全局" else fontConfig.lyricFont.displayName}\n离线回退：${fontConfig.offlineFallbackFont.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = goldAccent
                    )
                }

                // Target segmented pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FontAssignTarget.entries.forEach { target ->
                        val selected = activeTarget == target
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) RubyAccent else Color.Transparent)
                                .clickable { activeTarget = target }
                                .padding(vertical = 8.dp)
                                .testTag("font_target_${target.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "设至${target.shortLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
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
                            text = "关闭后可单独为歌词舞台指定字体",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = fontConfig.lyricFollowsAppFont,
                        onCheckedChange = onSetLyricFollowsAppFont,
                        modifier = Modifier.testTag("font_lyric_follow_app_switch")
                    )
                }
            }
        }

        // Clean 4-tab source switcher (replaces giant vertical scroll wall)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FontSourceTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val badgeCount = when (tab) {
                        FontSourceTab.BUILT_IN -> 0
                        FontSourceTab.DOWNLOADABLE -> downloadedCatalogIds.size
                        FontSourceTab.GOOGLE -> cachedGoogleFonts.size
                        FontSourceTab.LOCAL -> fontConfig.importedFonts.size
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent
                            )
                            .border(
                                width = if (selected) 0.9.dp else 0.dp,
                                color = if (selected) RubyAccent.copy(alpha = 0.55f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { activeTab = tab }
                            .padding(vertical = 9.dp, horizontal = 2.dp)
                            .testTag("font_source_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (badgeCount > 0) "${tab.label}($badgeCount)" else tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) RubyAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "font_source_tab_content"
            ) { tab ->
                when (tab) {
                    FontSourceTab.BUILT_IN -> SettingsCard(
                        icon = Icons.Rounded.FontDownload,
                        title = "内置预设字体",
                        subtitle = "无需联网，点击即刻应用至「${activeTarget.label}」"
                    ) {
                        FontCatalog.BUILT_IN_PRESETS.forEach { preset ->
                            val selection = preset.toSelection()
                            FontOptionRow(
                                title = preset.displayName,
                                subtitle = preset.subtitle,
                                badge = "内置",
                                badgeColor = EmeraldLossless,
                                selected = activeSelection == selection,
                                onClick = { applyToActiveTarget(selection) },
                                testTag = "font_builtin_${preset.fontId}"
                            )
                        }
                    }

                    FontSourceTab.DOWNLOADABLE -> SettingsCard(
                        icon = Icons.Rounded.CloudDownload,
                        title = "开源中文字体（多渠道自动回退）",
                        subtitle = "Fastly 与 GitHub Raw 支持精确进度；失败将自动尝试其余线路"
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FontDownloadChannel.entries.forEach { ch ->
                                FilterChip(
                                    selected = fontConfig.downloadChannel == ch,
                                    onClick = { onSetDownloadChannel(ch) },
                                    label = { Text(ch.label, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RubyAccent.copy(alpha = 0.16f),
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
                            val downloaded = spec.id in downloadedCatalogIds
                            val dlProgress = downloadingFontProgress[spec.id]
                            val sel = spec.toSelection()
                            val isSelected = activeSelection == sel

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
                                    .clickable {
                                        if (downloaded) applyToActiveTarget(sel)
                                        else if (dlProgress == null) onDownloadCatalogFont(spec)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("font_catalog_${spec.id}"),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isSelected -> Icons.Rounded.CheckCircle
                                            downloaded -> Icons.Rounded.RadioButtonUnchecked
                                            else -> Icons.Rounded.Download
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            isSelected -> RubyAccent
                                            downloaded -> MaterialTheme.colorScheme.onSurfaceVariant
                                            else -> goldAccent
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = spec.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            FontMiniTag(
                                                label = if (downloaded) "已下载" else spec.styleTag,
                                                color = if (downloaded) EmeraldLossless else goldAccent
                                            )
                                        }
                                        Text(
                                            text = "${spec.description} · 约 ${spec.approxSizeLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                    if (downloaded) {
                                        IconButton(
                                            onClick = { onDeleteCatalogFont(spec.id) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "删除已下载字体",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                if (dlProgress != null) {
                                    val pct = (dlProgress.fraction * 100f).toInt().coerceIn(1, 99)
                                    val dlStr = FontCatalog.formatByteSize(dlProgress.downloadedBytes)
                                    val totalStr = if (dlProgress.totalBytes > 0L) {
                                        (if (dlProgress.isEstimatedTotal) "≈" else "") + FontCatalog.formatByteSize(dlProgress.totalBytes)
                                    } else {
                                        spec.approxSizeLabel
                                    }
                                    LinearProgressIndicator(
                                        progress = { dlProgress.fraction.coerceIn(0.02f, 0.99f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(99.dp)),
                                        color = RubyAccent,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${dlProgress.activeChannelLabel} · $dlStr / $totalStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = RubyAccent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    FontSourceTab.GOOGLE -> SettingsCard(
                        icon = Icons.Rounded.Public,
                        title = "Google 在线字体（自动缓存）",
                        subtitle = "首次联网自动缓存到本地；离线或未缓存字形自动回退至「${fontConfig.offlineFallbackFont.displayName}」"
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FontCatalog.GOOGLE_FONT_PRESETS.forEach { preset ->
                                val isCached = cachedGoogleFonts.any {
                                    FontCatalog.googleSlug(it.familyName) == FontCatalog.googleSlug(preset.familyName)
                                }
                                val sel = FontSelection(
                                    sourceType = AppFontSourceType.GOOGLE_ONLINE,
                                    fontId = preset.familyName,
                                    displayName = preset.displayName
                                )
                                val isSelected = activeSelection == sel
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (isCached) applyToActiveTarget(sel)
                                        else onFetchGoogleFont(preset.familyName)
                                    },
                                    label = {
                                        Text(
                                            text = if (isCached) "${preset.displayName} (已缓存)" else "${preset.displayName} (${preset.styleTag})",
                                            maxLines = 1
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RubyAccent.copy(alpha = 0.16f),
                                        selectedLabelColor = RubyAccent
                                    ),
                                    modifier = Modifier.testTag("font_google_preset_${FontCatalog.googleSlug(preset.familyName)}")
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
                                label = { Text("输入 Google 字体名，如 Lora") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (customGoogleName.isNotBlank()) {
                                        onFetchGoogleFont(customGoogleName.trim())
                                    }
                                },
                                enabled = customGoogleName.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RubyAccent)
                            ) {
                                Text("加载")
                            }
                        }

                        val activeGoogleDls = downloadingFontProgress.filterKeys { it.startsWith("google_") }
                        activeGoogleDls.forEach { (key, p) ->
                            val pct = (p.fraction * 100f).toInt().coerceIn(1, 99)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                LinearProgressIndicator(
                                    progress = { p.fraction.coerceIn(0.03f, 0.99f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(99.dp)),
                                    color = RubyAccent
                                )
                                Text(
                                    text = "正在缓存 ${key.removePrefix("google_").replace('_', ' ')} · ${FontCatalog.formatByteSize(p.downloadedBytes)} ($pct%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (cachedGoogleFonts.isNotEmpty()) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                thickness = 0.6.dp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "已缓存 ${cachedGoogleFonts.size} 款离线副本",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = { onDeleteGoogleFontCache(null) }) {
                                    Text("清空缓存", color = RubyAccent)
                                }
                            }
                            cachedGoogleFonts.forEach { info ->
                                val sel = FontSelection(
                                    sourceType = AppFontSourceType.GOOGLE_ONLINE,
                                    fontId = info.familyName,
                                    displayName = info.familyName
                                )
                                FontOptionRow(
                                    title = info.familyName,
                                    subtitle = "离线缓存 · ${FontCatalog.formatByteSize(info.sizeBytes)}",
                                    badge = "Google",
                                    badgeColor = EmeraldLossless,
                                    selected = activeSelection == sel,
                                    onClick = { applyToActiveTarget(sel) },
                                    onDelete = { onDeleteGoogleFontCache(info.familyName) }
                                )
                            }
                        }
                    }

                    FontSourceTab.LOCAL -> SettingsCard(
                        icon = Icons.Rounded.FileUpload,
                        title = "手动导入本地字体文件",
                        subtitle = "支持 .ttf / .otf / .ttc，导入后永久保存至应用私有目录"
                    ) {
                        Button(
                            onClick = onImportLocalFont,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RubyAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("font_import_local_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("从设备选择字体文件 (.ttf / .otf / .ttc)")
                        }
                        if (fontConfig.importedFonts.isEmpty()) {
                            Text(
                                text = "尚未导入自定义字体文件。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            fontConfig.importedFonts.forEach { rec ->
                                val sel = FontSelection(
                                    sourceType = AppFontSourceType.IMPORTED,
                                    fontId = rec.id,
                                    displayName = rec.displayName
                                )
                                FontOptionRow(
                                    title = rec.displayName,
                                    subtitle = "${rec.fileName} · ${FontCatalog.formatByteSize(rec.sizeBytes)}",
                                    badge = "本地",
                                    badgeColor = goldAccent,
                                    selected = activeSelection == sel,
                                    onClick = { applyToActiveTarget(sel) },
                                    onDelete = { onDeleteImportedFont(rec) }
                                )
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
    badgeColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) RubyAccent.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .border(
                width = if (selected) 1.dp else 0.6.dp,
                color = if (selected) RubyAccent else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) RubyAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FontMiniTag(label = badge, color = badgeColor)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onDelete != null) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "删除字体",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FontMiniTag(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 1.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// =========================================================================
// Cover Tap Action Card (Hosted in PlaybackTransitionSettingsSubPage)
// =========================================================================

@Composable
internal fun CoverTapActionSettingsCard(
    selectedAction: CoverTapAction,
    onSelectAction: (CoverTapAction) -> Unit
) {
    var showPreview by remember { mutableStateOf(false) }

    SettingsCard(
        icon = Icons.Rounded.TouchApp,
        title = "专辑封面点击交互",
        subtitle = "轻触播放页大封面时触发的默认动作（不影响左右滑切歌与下滑收起）"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "当前：${selectedAction.label}",
                style = MaterialTheme.typography.labelMedium,
                color = adaptiveGoldColor()
            )
            TextButton(onClick = { showPreview = true }) {
                Icon(
                    imageVector = Icons.Rounded.HelpOutline,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("查看示意", style = MaterialTheme.typography.labelMedium)
            }
        }
        CoverTapAction.entries.forEach { action ->
            val selected = selectedAction == action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) RubyAccent.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .border(
                        width = if (selected) 1.dp else 0.6.dp,
                        color = if (selected) RubyAccent else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelectAction(action) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("cover_tap_action_${action.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) RubyAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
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

    if (showPreview) {
        AlertDialog(
            onDismissRequest = { showPreview = false },
            title = { Text("封面点击动作示意", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "轻触封面时会触发轻微回弹与边缘高光反馈，随后按所选动作响应：",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(0.7.dp, RubyAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("正面封面", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF3E4A7A), Color(0xFF1F2335))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("轻触一下", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(0.7.dp, EmeraldLossless.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("翻转声学铭牌", style = MaterialTheme.typography.labelSmall, color = EmeraldLossless)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF161826))
                                    .padding(6.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("FLAC 24-bit", style = MaterialTheme.typography.labelSmall, color = Color.White, fontSize = 9.sp)
                                    Text("48kHz · 1609k", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f), fontSize = 8.sp)
                                    Text("内嵌 KRC 逐字", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.55f), fontSize = 8.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPreview = false }) { Text("知道了") }
            }
        )
    }
}

// =========================================================================
// UI Customization Level-2 Hub + Level-3 Sub-Pages with Visual '?' Previews
// =========================================================================

private data class UiTogglePreviewSpec(
    val title: String,
    val description: String,
    val kind: UiPreviewKind
)

private enum class UiPreviewKind {
    HIDE_ALL_AI,
    ALBUM_HEADER,
    COVER_GLOW,
    LYRIC_PREVIEW_PILL,
    QUALITY_BADGE,
    SPEED_PILL,
    AB_LOOP_PILL,
    SLEEP_TIMER_PILL,
    SCRUBBER_TIME,
    SHUFFLE_BTN,
    REPEAT_BTN,
    DECK_LYRICS,
    DECK_EQ,
    DECK_QUEUE,
    TOP_AI,
    DECK_AI,
    MINI_BADGE,
    LIB_CHIPS
}

@Composable
internal fun UiCustomizationSettingsSubPage(
    uiCustomization: UiCustomizationConfig,
    onUpdateUiCustomization: (UiCustomizationConfig) -> Unit,
    onApplyPreset: (UiPreset) -> Unit,
    onOpenPlayerSubPage: () -> Unit,
    onOpenLibrarySubPage: () -> Unit,
    onBack: () -> Unit,
    contentBottomPadding: Int
) {
    val activePreset = remember(uiCustomization) { uiCustomization.matchingPreset() }
    val goldAccent = adaptiveGoldColor()
    var previewSpec by remember { mutableStateOf<UiTogglePreviewSpec?>(null) }

    val playerVisibleCount = listOf(
        uiCustomization.showNpAlbumHeader,
        uiCustomization.showNpCoverGlow,
        uiCustomization.showNpLyricPreviewPill,
        uiCustomization.showNpQualityBadge,
        uiCustomization.showNpSpeedPill,
        uiCustomization.showNpAbLoopPill,
        uiCustomization.showNpSleepTimerPill,
        uiCustomization.showNpScrubberTime,
        uiCustomization.showNpShuffleButton,
        uiCustomization.showNpRepeatButton,
        uiCustomization.showNpDeckLyricsButton,
        uiCustomization.showNpDeckEqButton,
        uiCustomization.showNpDeckQueueButton
    ).count { it }

    val libVisibleCount = listOf(
        uiCustomization.showMiniPlayerQualityBadge,
        uiCustomization.showLibraryFormatChips,
        uiCustomization.effectiveShowNpTopAi,
        uiCustomization.effectiveShowNpDeckAi
    ).count { it }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = (contentBottomPadding + 28).dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SettingsSubPageHeader(
                title = SettingsSection.UI_CUSTOMIZATION.title,
                subtitle = "一键预设、隐藏全部 AI，或进入三级页面精细定制各区域显隐",
                onBack = onBack
            )
        }

        // Live miniature preview of Now Playing layout
        item {
            NowPlayingMiniWireframeCard(config = uiCustomization, presetLabel = activePreset.label)
        }

        // Preset selector
        item {
            SettingsCard(
                icon = Icons.Rounded.Tune,
                title = "一键预设方案",
                subtitle = "快速切换整套界面精简程度，再按需进入下方三级页面微调"
            ) {
                val presets = listOf(
                    UiPreset.FLAGSHIP,
                    UiPreset.NO_AI,
                    UiPreset.MINIMAL,
                    UiPreset.HIFI
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.chunked(2).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPresets.forEach { preset ->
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
                                        .padding(12.dp)
                                        .testTag("ui_preset_${preset.name.lowercase()}"),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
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
                }
            }
        }

        // Master AI switch with '?' preview
        item {
            SettingsCard(
                icon = Icons.Rounded.VisibilityOff,
                title = "AI 功能显隐总控",
                subtitle = "开启后立即移除应用内所有 AI 入口，打造纯粹本地播放器"
            ) {
                UiCustomToggleRow(
                    title = "隐藏所有 AI 功能",
                    subtitle = "同步隐藏底栏 AI 标签、首页 AI 按钮、播放页 AI 图标与工坊 AI 卡片",
                    checked = uiCustomization.hideAllAiFeatures,
                    onCheckedChange = { hide ->
                        onUpdateUiCustomization(
                            uiCustomization.copy(
                                hideAllAiFeatures = hide,
                                showNpTopAiButton = if (hide) false else true,
                                showNpDeckAiButton = if (hide) false else true
                            )
                        )
                    },
                    onShowHelp = {
                        previewSpec = UiTogglePreviewSpec(
                            title = "隐藏所有 AI 功能",
                            description = "对比开启与关闭后的底部导航栏及播放页入口变化。",
                            kind = UiPreviewKind.HIDE_ALL_AI
                        )
                    },
                    testTag = "ui_toggle_hide_all_ai"
                )
            }
        }

        // Clean Level-3 Navigation Cards
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                UiLevel3NavRow(
                    icon = Icons.Rounded.Layers,
                    iconTint = RubyAccent,
                    title = "播放页元素显隐",
                    subtitle = "顶部专辑栏、光晕、规格/倍速/复读胶囊、底部播控栏（含对比图示）",
                    badge = "$playerVisibleCount/13 显示",
                    onClick = onOpenPlayerSubPage,
                    testTag = "ui_nav_player_elements"
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    thickness = 0.6.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                UiLevel3NavRow(
                    icon = Icons.Rounded.LibraryMusic,
                    iconTint = goldAccent,
                    title = "曲库、底栏与 AI 入口细项",
                    subtitle = "MiniPlayer 音质角标、曲库筛选栏、播放页单点 AI 图标（含对比图示）",
                    badge = "$libVisibleCount/4 显示",
                    onClick = onOpenLibrarySubPage,
                    testTag = "ui_nav_library_elements"
                )
            }
        }

        item {
            OutlinedButton(
                onClick = { onApplyPreset(UiPreset.FLAGSHIP) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ui_customization_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("恢复默认「完整旗舰」界面布局")
            }
        }
    }

    previewSpec?.let { spec ->
        UiToggleVisualPreviewDialog(
            spec = spec,
            onDismiss = { previewSpec = null }
        )
    }
}

@Composable
internal fun UiCustomizationPlayerSubPage(
    uiCustomization: UiCustomizationConfig,
    onUpdateUiCustomization: (UiCustomizationConfig) -> Unit,
    onBack: () -> Unit,
    contentBottomPadding: Int
) {
    var previewSpec by remember { mutableStateOf<UiTogglePreviewSpec?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = (contentBottomPadding + 28).dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SettingsSubPageHeader(
                title = SettingsSection.UI_CUSTOMIZATION_PLAYER.title,
                subtitle = "点击每一项右侧的「?」即可查看开启与隐藏的效果对比",
                onBack = onBack
            )
        }

        item {
            NowPlayingMiniWireframeCard(
                config = uiCustomization,
                presetLabel = uiCustomization.matchingPreset().label
            )
        }

        item {
            SettingsCard(
                icon = Icons.Rounded.Layers,
                title = "顶部与封面氛围",
                subtitle = "控制播放页上半部分的专辑标题、光晕与歌词预览"
            ) {
                UiCustomToggleRow(
                    title = "顶部专辑名与规格副标",
                    subtitle = "收起后顶部留白更纯净，突出大图封面",
                    checked = uiCustomization.showNpAlbumHeader,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpAlbumHeader = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("顶部专辑名与规格副标", "关闭后顶部仅保留下拉收起箭头。", UiPreviewKind.ALBUM_HEADER) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
                UiCustomToggleRow(
                    title = "专辑封面动态氛围光晕",
                    subtitle = "控制封面背后随主题色呼吸的柔和光晕",
                    checked = uiCustomization.showNpCoverGlow,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpCoverGlow = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("专辑封面动态氛围光晕", "关闭后封面呈现更克制的极简黑胶质感。", UiPreviewKind.COVER_GLOW) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
                UiCustomToggleRow(
                    title = "封面下方单行歌词预览胶囊",
                    subtitle = "轻触胶囊仍可进入逐字歌词舞台",
                    checked = uiCustomization.showNpLyricPreviewPill,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpLyricPreviewPill = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("单行歌词预览胶囊", "关闭后封面与歌名之间更加紧凑清爽。", UiPreviewKind.LYRIC_PREVIEW_PILL) }
                )
            }
        }

        item {
            SettingsCard(
                icon = Icons.Rounded.Tune,
                title = "规格与声学工具胶囊",
                subtitle = "歌名下方的一排快捷功能胶囊"
            ) {
                UiCustomToggleRow(
                    title = "音质规格徽章",
                    subtitle = "显示 HI-RES FLAC / LOSSLESS / MP3 等标识",
                    checked = uiCustomization.showNpQualityBadge,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpQualityBadge = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("音质规格徽章", "隐藏后减少文字徽章干扰。", UiPreviewKind.QUALITY_BADGE) }
                )
                UiCustomToggleRow(
                    title = "倍速胶囊 (1.0x)",
                    subtitle = "隐藏后仍可在设置或音频控制中调整",
                    checked = uiCustomization.showNpSpeedPill,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpSpeedPill = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("倍速胶囊", "控制播放速度快捷切换胶囊显隐。", UiPreviewKind.SPEED_PILL) }
                )
                UiCustomToggleRow(
                    title = "A-B 复读胶囊",
                    subtitle = "控制区间循环学习工具按钮",
                    checked = uiCustomization.showNpAbLoopPill,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpAbLoopPill = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("A-B 复读胶囊", "适合外语精听与扒谱，纯听歌可隐藏。", UiPreviewKind.AB_LOOP_PILL) }
                )
                UiCustomToggleRow(
                    title = "睡眠定时胶囊",
                    subtitle = "控制定时关闭播放入口按钮",
                    checked = uiCustomization.showNpSleepTimerPill,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpSleepTimerPill = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("睡眠定时胶囊", "控制歌名下方的定时按钮显隐。", UiPreviewKind.SLEEP_TIMER_PILL) }
                )
            }
        }

        item {
            SettingsCard(
                icon = Icons.Rounded.PlayArrow,
                title = "底部播控与功能栏",
                subtitle = "进度时间、随机/循环与最底部图标栏"
            ) {
                UiCustomToggleRow(
                    title = "进度条两侧时间数字",
                    subtitle = "关闭后只保留极简光轨进度条",
                    checked = uiCustomization.showNpScrubberTime,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpScrubberTime = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("进度条两侧时间数字", "切换是否显示 0:36 / -3:54 时间刻度。", UiPreviewKind.SCRUBBER_TIME) }
                )
                UiCustomToggleRow(
                    title = "随机播放按钮",
                    subtitle = "主播控区左侧随机开关",
                    checked = uiCustomization.showNpShuffleButton,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpShuffleButton = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("随机播放按钮", "隐藏后主播控仅保留上一首/播放/下一首。", UiPreviewKind.SHUFFLE_BTN) }
                )
                UiCustomToggleRow(
                    title = "循环模式按钮",
                    subtitle = "主播控区右侧列表/单曲循环开关",
                    checked = uiCustomization.showNpRepeatButton,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpRepeatButton = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("循环模式按钮", "控制主播控区右侧循环模式切换键。", UiPreviewKind.REPEAT_BTN) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
                UiCustomToggleRow(
                    title = "底栏歌词按钮",
                    subtitle = "播放页最底行逐字歌词入口",
                    checked = uiCustomization.showNpDeckLyricsButton,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckLyricsButton = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("底栏歌词按钮", "其余可见按钮会自动居中均匀排布。", UiPreviewKind.DECK_LYRICS) }
                )
                UiCustomToggleRow(
                    title = "底栏均衡器按钮",
                    subtitle = "播放页最底行 10 段 EQ 入口",
                    checked = uiCustomization.showNpDeckEqButton,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckEqButton = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("底栏均衡器按钮", "隐藏后仍可从工坊主页打开硬件均衡器。", UiPreviewKind.DECK_EQ) }
                )
                UiCustomToggleRow(
                    title = "底栏队列按钮",
                    subtitle = "播放页最底行播放列表入口",
                    checked = uiCustomization.showNpDeckQueueButton,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckQueueButton = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("底栏队列按钮", "控制最底部播放队列图标显隐。", UiPreviewKind.DECK_QUEUE) }
                )
            }
        }
    }

    previewSpec?.let { spec ->
        UiToggleVisualPreviewDialog(
            spec = spec,
            onDismiss = { previewSpec = null }
        )
    }
}

@Composable
internal fun UiCustomizationLibrarySubPage(
    uiCustomization: UiCustomizationConfig,
    onUpdateUiCustomization: (UiCustomizationConfig) -> Unit,
    onBack: () -> Unit,
    contentBottomPadding: Int
) {
    var previewSpec by remember { mutableStateOf<UiTogglePreviewSpec?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = (contentBottomPadding + 28).dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SettingsSubPageHeader(
                title = SettingsSection.UI_CUSTOMIZATION_LIBRARY.title,
                subtitle = "精简曲库筛选条、迷你播放器角标与单点 AI 图标",
                onBack = onBack
            )
        }

        item {
            SettingsCard(
                icon = Icons.Rounded.LibraryMusic,
                title = "曲库与迷你播放器",
                subtitle = "减少日常列表浏览时的视觉信息密度"
            ) {
                UiCustomToggleRow(
                    title = "MiniPlayer 音质角标",
                    subtitle = "在底栏迷你播放条标题旁显示 FLAC / HI-RES 标签",
                    checked = uiCustomization.showMiniPlayerQualityBadge,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showMiniPlayerQualityBadge = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("MiniPlayer 音质角标", "对比显示与隐藏迷你条右侧格式角标的效果。", UiPreviewKind.MINI_BADGE) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
                UiCustomToggleRow(
                    title = "曲库格式筛选芯片栏",
                    subtitle = "隐藏「全部格式 / 无损 / Hi-Res / 流行压缩」筛选行",
                    checked = uiCustomization.showLibraryFormatChips,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showLibraryFormatChips = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("曲库格式筛选芯片栏", "隐藏后可多露出约一行曲目列表。", UiPreviewKind.LIB_CHIPS) }
                )
            }
        }

        item {
            SettingsCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "播放页 AI 按钮细项",
                subtitle = if (uiCustomization.hideAllAiFeatures) "当前已开启「隐藏所有 AI 功能」，以下两项均已强制隐藏" else "保留 AI 标签页时，仍可单独收起播放页 AI 图标"
            ) {
                UiCustomToggleRow(
                    title = "顶部 AI 快捷图标",
                    subtitle = "播放页右上角圆形 AI 导赏按钮",
                    checked = uiCustomization.showNpTopAiButton,
                    enabled = !uiCustomization.hideAllAiFeatures,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpTopAiButton = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("顶部 AI 快捷图标", "对比播放页右上角是否保留圆形 AI 按钮。", UiPreviewKind.TOP_AI) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
                UiCustomToggleRow(
                    title = "底栏 AI 图标",
                    subtitle = "播放页最底行 AI 声学对话入口",
                    checked = uiCustomization.showNpDeckAiButton,
                    enabled = !uiCustomization.hideAllAiFeatures,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckAiButton = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("底栏 AI 图标", "隐藏后底部功能栏自动均匀重排。", UiPreviewKind.DECK_AI) }
                )
            }
        }
    }

    previewSpec?.let { spec ->
        UiToggleVisualPreviewDialog(
            spec = spec,
            onDismiss = { previewSpec = null }
        )
    }
}

@Composable
private fun UiLevel3NavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                FontMiniTag(label = badge, color = iconTint)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun UiCustomToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    onShowHelp: () -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.55f)
            )
        }
        IconButton(
            onClick = onShowHelp,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.HelpOutline,
                contentDescription = "查看${title}效果对比",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                modifier = Modifier.size(18.dp)
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun NowPlayingMiniWireframeCard(
    config: UiCustomizationConfig,
    presetLabel: String
) {
    val goldAccent = adaptiveGoldColor()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1E1E2E), Color(0xFF13131D))
                )
            )
            .border(0.8.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "播放页实时布局预览",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
                fontWeight = FontWeight.SemiBold
            )
            FontMiniTag(label = presetLabel, color = goldAccent)
        }

        // Mini phone screen mockup reflecting live switches
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0E0F16))
                .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)))
                if (config.showNpAlbumHeader) {
                    Text("闪耀双瞳 · FLAC 24-bit", fontSize = 8.sp, color = Color.White.copy(alpha = 0.72f))
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                if (config.effectiveShowNpTopAi) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = goldAccent, modifier = Modifier.size(12.dp))
                } else {
                    Spacer(modifier = Modifier.size(12.dp))
                }
            }

            Box(
                modifier = Modifier
                    .width(72.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            if (config.showNpCoverGlow) listOf(Color(0xFFE04868), Color(0xFF3E4A7A))
                            else listOf(Color(0xFF2B2D3C), Color(0xFF1D1E28))
                        )
                    )
                    .border(
                        width = if (config.showNpCoverGlow) 1.dp else 0.5.dp,
                        color = if (config.showNpCoverGlow) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(12.dp)
                    )
            )

            if (config.showNpLyricPreviewPill) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("星光落进耳机的第 37 秒", fontSize = 7.sp, color = Color.White.copy(alpha = 0.75f))
                }
            }

            if (config.hasAnyNpUtilityPill) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (config.showNpQualityBadge) MiniPreviewChip("HI-RES", goldAccent)
                    if (config.showNpSpeedPill) MiniPreviewChip("1.0x", Color.White.copy(alpha = 0.72f))
                    if (config.showNpAbLoopPill) MiniPreviewChip("A-B", Color.White.copy(alpha = 0.72f))
                    if (config.showNpSleepTimerPill) MiniPreviewChip("定时", Color.White.copy(alpha = 0.72f))
                }
            }

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = 0.18f))) {
                    Box(modifier = Modifier.fillMaxWidth(0.38f).height(3.dp).clip(RoundedCornerShape(99.dp)).background(Color.White))
                }
                if (config.showNpScrubberTime) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("0:36", fontSize = 7.sp, color = Color.White.copy(alpha = 0.5f))
                        Text("-3:54", fontSize = 7.sp, color = Color.White.copy(alpha = 0.5f))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                if (config.showNpShuffleButton) Icon(Icons.Rounded.Shuffle, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(12.dp))
                Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(14.dp))
                Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Pause, null, tint = Color.Black, modifier = Modifier.size(13.dp))
                }
                Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(14.dp))
                if (config.showNpRepeatButton) Icon(Icons.Rounded.Repeat, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(12.dp))
            }

            if (config.hasAnyNpDeckButton) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (config.showNpDeckLyricsButton) Icon(Icons.Rounded.Lyrics, null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(11.dp))
                    if (config.showNpDeckEqButton) Icon(Icons.Rounded.Equalizer, null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(11.dp))
                    if (config.effectiveShowNpDeckAi) Icon(Icons.Rounded.AutoAwesome, null, tint = goldAccent, modifier = Modifier.size(11.dp))
                    if (config.showNpDeckQueueButton) Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(11.dp))
                }
            }
        }
    }
}

@Composable
private fun MiniPreviewChip(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(text = label, fontSize = 7.sp, color = color)
    }
}

@Composable
private fun UiToggleVisualPreviewDialog(
    spec: UiTogglePreviewSpec,
    onDismiss: () -> Unit
) {
    val goldAccent = adaptiveGoldColor()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(spec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = spec.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PreviewStateBox(
                        label = if (spec.kind == UiPreviewKind.HIDE_ALL_AI) "关闭（含 AI）" else "显示状态",
                        accent = EmeraldLossless,
                        modifier = Modifier.weight(1f)
                    ) {
                        RenderUiPreviewSnippet(spec.kind, isAlternate = false, goldAccent = goldAccent)
                    }
                    PreviewStateBox(
                        label = if (spec.kind == UiPreviewKind.HIDE_ALL_AI) "开启（无 AI）" else "隐藏状态",
                        accent = RubyAccent,
                        modifier = Modifier.weight(1f)
                    ) {
                        RenderUiPreviewSnippet(spec.kind, isAlternate = true, goldAccent = goldAccent)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("知道了") }
        }
    )
}

@Composable
private fun PreviewStateBox(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF10111A))
            .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = label, fontSize = 10.sp, color = accent, fontWeight = FontWeight.SemiBold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun RenderUiPreviewSnippet(
    kind: UiPreviewKind,
    isAlternate: Boolean,
    goldAccent: Color
) {
    when (kind) {
        UiPreviewKind.HIDE_ALL_AI -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Text("曲库", fontSize = 9.sp, color = Color.White)
            Text("歌单", fontSize = 9.sp, color = Color.White.copy(alpha = 0.7f))
            if (!isAlternate) Text("AI", fontSize = 9.sp, color = goldAccent, fontWeight = FontWeight.Bold)
            Text("工坊", fontSize = 9.sp, color = Color.White.copy(alpha = 0.7f))
        }
        UiPreviewKind.ALBUM_HEADER -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("v", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
            if (!isAlternate) Text("专辑名 · 24bit", fontSize = 8.sp, color = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
        }
        UiPreviewKind.COVER_GLOW -> Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (!isAlternate) Brush.radialGradient(listOf(RubyAccent, Color(0xFF282A3A)))
                    else Brush.linearGradient(listOf(Color(0xFF2B2D3C), Color(0xFF1D1E28)))
                )
        )
        UiPreviewKind.LYRIC_PREVIEW_PILL -> if (!isAlternate) MiniPreviewChip("温暖的雪", Color.White) else Text("（留白更简洁）", fontSize = 8.sp, color = Color.White.copy(alpha = 0.4f))
        UiPreviewKind.QUALITY_BADGE -> if (!isAlternate) MiniPreviewChip("HI-RES FLAC", goldAccent) else MiniPreviewChip("1.0x", Color.White.copy(alpha = 0.6f))
        UiPreviewKind.SPEED_PILL -> if (!isAlternate) MiniPreviewChip("1.0x", Color.White) else MiniPreviewChip("A-B", Color.White.copy(alpha = 0.6f))
        UiPreviewKind.AB_LOOP_PILL -> if (!isAlternate) MiniPreviewChip("A-B 复读", Color.White) else MiniPreviewChip("定时", Color.White.copy(alpha = 0.6f))
        UiPreviewKind.SLEEP_TIMER_PILL -> if (!isAlternate) MiniPreviewChip("定时", Color.White) else Text("（隐藏）", fontSize = 8.sp, color = Color.White.copy(alpha = 0.4f))
        UiPreviewKind.SCRUBBER_TIME -> Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = 0.3f)))
            if (!isAlternate) Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0:36", fontSize = 7.sp, color = Color.White.copy(alpha = 0.7f))
                Text("-3:54", fontSize = 7.sp, color = Color.White.copy(alpha = 0.7f))
            }
        }
        UiPreviewKind.SHUFFLE_BTN, UiPreviewKind.REPEAT_BTN -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!(isAlternate && kind == UiPreviewKind.SHUFFLE_BTN)) Icon(Icons.Rounded.Shuffle, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(12.dp))
            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
            if (!(isAlternate && kind == UiPreviewKind.REPEAT_BTN)) Icon(Icons.Rounded.Repeat, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(12.dp))
        }
        UiPreviewKind.DECK_LYRICS, UiPreviewKind.DECK_EQ, UiPreviewKind.DECK_QUEUE, UiPreviewKind.DECK_AI -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            if (!(isAlternate && kind == UiPreviewKind.DECK_LYRICS)) Icon(Icons.Rounded.Lyrics, null, tint = Color.White, modifier = Modifier.size(13.dp))
            if (!(isAlternate && kind == UiPreviewKind.DECK_EQ)) Icon(Icons.Rounded.Equalizer, null, tint = Color.White, modifier = Modifier.size(13.dp))
            if (!(isAlternate && kind == UiPreviewKind.DECK_AI)) Icon(Icons.Rounded.AutoAwesome, null, tint = goldAccent, modifier = Modifier.size(13.dp))
            if (!(isAlternate && kind == UiPreviewKind.DECK_QUEUE)) Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = Color.White, modifier = Modifier.size(13.dp))
        }
        UiPreviewKind.TOP_AI -> Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!isAlternate) Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = goldAccent, modifier = Modifier.size(13.dp))
            } else Text("（隐藏）", fontSize = 8.sp, color = Color.White.copy(alpha = 0.4f))
        }
        UiPreviewKind.MINI_BADGE -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("雪中的心愿", fontSize = 9.sp, color = Color.White)
            if (!isAlternate) MiniPreviewChip("FLAC", goldAccent)
        }
        UiPreviewKind.LIB_CHIPS -> if (!isAlternate) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            MiniPreviewChip("全部", RubyAccent)
            MiniPreviewChip("无损", Color.White.copy(alpha = 0.7f))
        } else Text("（多显示一行曲目）", fontSize = 8.sp, color = Color.White.copy(alpha = 0.45f))
    }
}
