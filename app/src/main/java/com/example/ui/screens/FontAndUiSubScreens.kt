package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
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
                        subtitle = "点击未缓存项将联网拉取并自动保存至本地；离线或未缓存字形回退至「${fontConfig.offlineFallbackFont.displayName}」"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customGoogleName,
                                onValueChange = { customGoogleName = it },
                                label = { Text("输入 Google 字体名", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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

                        val cachedBySlug = remember(cachedGoogleFonts) {
                            cachedGoogleFonts.associateBy { FontCatalog.googleSlug(it.familyName) }
                        }
                        val presetSlugs = remember {
                            FontCatalog.GOOGLE_FONT_PRESETS.map { FontCatalog.googleSlug(it.familyName) }.toSet()
                        }
                        val extraCustomCached = remember(cachedGoogleFonts) {
                            cachedGoogleFonts.filter { FontCatalog.googleSlug(it.familyName) !in presetSlugs }
                        }

                        // Show active downloads for any custom family name not in preset list
                        val extraGoogleDls = downloadingFontProgress.filter { (key, _) ->
                            key.startsWith("google_") && key.removePrefix("google_") !in presetSlugs
                        }
                        extraGoogleDls.forEach { (key, p) ->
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
                                text = "推荐与已缓存列表 · 已缓存 ${cachedGoogleFonts.size} 款",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (cachedGoogleFonts.isNotEmpty()) {
                                TextButton(onClick = { onDeleteGoogleFontCache(null) }) {
                                    Text("清空缓存", color = RubyAccent)
                                }
                            }
                        }

                        // Unified single list: curated presets + any custom cached fonts
                        FontCatalog.GOOGLE_FONT_PRESETS.forEach { preset ->
                            val slug = FontCatalog.googleSlug(preset.familyName)
                            val cachedInfo = cachedBySlug[slug]
                            val dlProgress = downloadingFontProgress["google_$slug"]
                            val sel = FontSelection(
                                sourceType = AppFontSourceType.GOOGLE_ONLINE,
                                fontId = preset.familyName,
                                displayName = preset.displayName
                            )
                            GoogleUnifiedFontRow(
                                displayName = preset.displayName,
                                styleTag = preset.styleTag,
                                cachedInfo = cachedInfo,
                                downloadProgress = dlProgress,
                                selected = activeSelection == sel,
                                goldAccent = goldAccent,
                                onClick = {
                                    if (cachedInfo != null) applyToActiveTarget(sel)
                                    else if (dlProgress == null) onFetchGoogleFont(preset.familyName)
                                },
                                onDelete = cachedInfo?.let { info ->
                                    { onDeleteGoogleFontCache(info.familyName) }
                                },
                                testTag = "font_google_preset_$slug"
                            )
                        }

                        extraCustomCached.forEach { info ->
                            val sel = FontSelection(
                                sourceType = AppFontSourceType.GOOGLE_ONLINE,
                                fontId = info.familyName,
                                displayName = info.familyName
                            )
                            GoogleUnifiedFontRow(
                                displayName = info.familyName,
                                styleTag = "自定义",
                                cachedInfo = info,
                                downloadProgress = null,
                                selected = activeSelection == sel,
                                goldAccent = goldAccent,
                                onClick = { applyToActiveTarget(sel) },
                                onDelete = { onDeleteGoogleFontCache(info.familyName) }
                            )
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
private fun GoogleUnifiedFontRow(
    displayName: String,
    styleTag: String,
    cachedInfo: CachedGoogleFontInfo?,
    downloadProgress: FontDownloadProgress?,
    selected: Boolean,
    goldAccent: Color,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    testTag: String? = null
) {
    val isCached = cachedInfo != null
    Column(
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
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when {
                    selected -> Icons.Rounded.CheckCircle
                    isCached -> Icons.Rounded.RadioButtonUnchecked
                    else -> Icons.Rounded.Download
                },
                contentDescription = null,
                tint = when {
                    selected -> RubyAccent
                    isCached -> MaterialTheme.colorScheme.onSurfaceVariant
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
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    FontMiniTag(
                        label = if (isCached) "已缓存" else styleTag,
                        color = if (isCached) EmeraldLossless else goldAccent
                    )
                }
                Text(
                    text = if (cachedInfo != null) {
                        "离线可用 · ${FontCatalog.formatByteSize(cachedInfo.sizeBytes)} · 点击立即应用"
                    } else {
                        "未缓存 · 点击联网下载并自动离线缓存"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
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
                        contentDescription = "删除 Google 字体缓存",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        if (downloadProgress != null) {
            val pct = (downloadProgress.fraction * 100f).toInt().coerceIn(1, 99)
            LinearProgressIndicator(
                progress = { downloadProgress.fraction.coerceIn(0.03f, 0.99f) },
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
                    text = "正在缓存 · ${FontCatalog.formatByteSize(downloadProgress.downloadedBytes)}",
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
        var isFlippedDemo by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            while (true) {
                delay(1750L)
                isFlippedDemo = !isFlippedDemo
            }
        }
        val demoRotY by animateFloatAsState(
            targetValue = if (isFlippedDemo) 180f else 0f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
            label = "cover_tap_demo_flip"
        )
        val density = LocalDensity.current

        AlertDialog(
            onDismissRequest = { showPreview = false },
            title = { Text("封面点击动作动态示意", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "默认「翻转声学铭牌」下轻触封面将 3D 翻面展现规格、歌词来源与文件路径（点击下方卡片可手动切换）：",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .width(150.dp)
                            .aspectRatio(1f)
                            .graphicsLayer {
                                rotationY = demoRotY
                                cameraDistance = 12f * density.density
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { isFlippedDemo = !isFlippedDemo }
                    ) {
                        if (demoRotY <= 90f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFFDF4B6D), Color(0xFF3E4A7A), Color(0xFF1D1E2E))
                                        )
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                    .padding(12.dp),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                Text(
                                    text = "正面 · 专辑封面\n（轻触翻面）",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { rotationY = 180f }
                                    .background(Color(0xFF13141E))
                                    .border(1.dp, EmeraldLossless.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("声学铭牌", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.Bold)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("FLAC 24-bit / 48kHz", fontSize = 10.sp, color = Color.White)
                                    Text("54.5 MB · 4:51", fontSize = 9.sp, color = Color.White.copy(alpha = 0.72f))
                                    Text("内嵌 KRC 逐字歌词", fontSize = 9.sp, color = EmeraldLossless)
                                }
                                Text("详细信息  |  歌词舞台", fontSize = 9.sp, color = Color.White.copy(alpha = 0.65f))
                            }
                        }
                    }
                    Text(
                        text = if (isFlippedDemo) "当前展示：背面声学铭牌" else "当前展示：正面专辑封面",
                        style = MaterialTheme.typography.labelSmall,
                        color = adaptiveGoldColor()
                    )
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
    LIB_CHIPS,
    SETTINGS_EQ
}

@Composable
internal fun UiCustomizationSettingsSubPage(
    uiCustomization: UiCustomizationConfig,
    onUpdateUiCustomization: (UiCustomizationConfig) -> Unit,
    onApplyPreset: (UiPreset) -> Unit,
    onOpenHeaderSubPage: () -> Unit,
    onOpenPillsSubPage: () -> Unit,
    onOpenControlsSubPage: () -> Unit,
    onBack: () -> Unit,
    contentBottomPadding: Int
) {
    val activePreset = remember(uiCustomization) { uiCustomization.matchingPreset() }
    val goldAccent = adaptiveGoldColor()
    var previewSpec by remember { mutableStateOf<UiTogglePreviewSpec?>(null) }

    val headerVisibleCount = listOf(
        uiCustomization.showNpAlbumHeader,
        uiCustomization.effectiveShowNpTopAi,
        uiCustomization.showNpCoverGlow,
        uiCustomization.showNpLyricPreviewPill
    ).count { it }

    val pillsVisibleCount = listOf(
        uiCustomization.showNpQualityBadge,
        uiCustomization.showNpSpeedPill,
        uiCustomization.showNpAbLoopPill,
        uiCustomization.showNpSleepTimerPill
    ).count { it }

    val controlsVisibleCount = listOf(
        uiCustomization.showNpScrubberTime,
        uiCustomization.showNpShuffleButton,
        uiCustomization.showNpRepeatButton,
        uiCustomization.showNpDeckLyricsButton,
        uiCustomization.showNpDeckEqButton,
        uiCustomization.effectiveShowNpDeckAi,
        uiCustomization.showNpDeckQueueButton
    ).count { it }

    val playerVisibleCount = headerVisibleCount + pillsVisibleCount + controlsVisibleCount

    val libVisibleCount = listOf(
        uiCustomization.showMiniPlayerQualityBadge,
        uiCustomization.showLibraryFormatChips,
        uiCustomization.showSettingsEqCard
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
                subtitle = SettingsSection.UI_CUSTOMIZATION.subtitle,
                onBack = onBack
            )
        }

        // Live miniature preview of Now Playing layout in true phone portrait proportions
        item {
            NowPlayingMiniWireframeCard(
                config = uiCustomization,
                presetLabel = activePreset.label,
                playerVisibleCount = playerVisibleCount,
                libVisibleCount = libVisibleCount
            )
        }

        // Preset selector
        item {
            SettingsCard(
                icon = Icons.Rounded.Tune,
                title = "一键预设方案",
                subtitle = "快速切换整套界面精简程度，再按需微调各分项"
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

        // AI Visibility Control (master switch + dual top/deck AI switches)
        item {
            SettingsCard(
                icon = Icons.Rounded.VisibilityOff,
                title = "AI 功能显隐",
                subtitle = "总控可一键移除全部 AI 入口；未关闭时也可在此或播放页分项中单独调整"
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
                            description = "观察开启总控后底部导航栏从 4 项精简为 3 项的变化（支持点击预览框暂停/切换）。",
                            kind = UiPreviewKind.HIDE_ALL_AI
                        )
                    },
                    testTag = "ui_toggle_hide_all_ai"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
                UiCustomToggleRow(
                    title = "播放页顶部 AI 快捷图标",
                    subtitle = if (uiCustomization.hideAllAiFeatures) "受总控开关限制，已隐藏" else "右上角圆形 AI 导赏按钮（与播放页分项同步）",
                    checked = uiCustomization.showNpTopAiButton,
                    enabled = !uiCustomization.hideAllAiFeatures,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpTopAiButton = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("顶部 AI 快捷图标", "观察播放页右上角圆形 AI 入口显示与隐藏效果。", UiPreviewKind.TOP_AI) }
                )
                UiCustomToggleRow(
                    title = "播放页底栏 AI 图标",
                    subtitle = if (uiCustomization.hideAllAiFeatures) "受总控开关限制，已隐藏" else "播放页最底行 AI 入口（与播放页分项同步）",
                    checked = uiCustomization.showNpDeckAiButton,
                    enabled = !uiCustomization.hideAllAiFeatures,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckAiButton = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("底栏 AI 图标", "观察底栏功能图标重排并居中对齐的动画。", UiPreviewKind.DECK_AI) }
                )
            }
        }

        // Main screen & list compact card right inline (avoids an unnecessary 2-item sub-page)
        item {
            SettingsCard(
                icon = Icons.Rounded.LibraryMusic,
                title = "主界面与列表细节",
                subtitle = "精简底栏迷你播放条角标与曲库格式筛选芯片"
            ) {
                UiCustomToggleRow(
                    title = "MiniPlayer 音质角标",
                    subtitle = "在底栏迷你播放条标题旁显示 FLAC / HI-RES 标签",
                    checked = uiCustomization.showMiniPlayerQualityBadge,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showMiniPlayerQualityBadge = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("MiniPlayer 音质角标", "观察迷你播放条标题右侧格式徽章的显示与收起动画。", UiPreviewKind.MINI_BADGE) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
                UiCustomToggleRow(
                    title = "曲库格式筛选芯片栏",
                    subtitle = "隐藏「全部格式 / 无损 / Hi-Res / 流行压缩」筛选行",
                    checked = uiCustomization.showLibraryFormatChips,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showLibraryFormatChips = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("曲库格式筛选芯片栏", "观察筛选条收起后下方曲目列表上移露出更多空间的效果。", UiPreviewKind.LIB_CHIPS) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
                UiCustomToggleRow(
                    title = "设置页均衡器入口",
                    subtitle = "隐藏「声学工坊」顶部的「硬件均衡器」快捷卡片",
                    checked = uiCustomization.showSettingsEqCard,
                    onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showSettingsEqCard = it)) },
                    onShowHelp = { previewSpec = UiTogglePreviewSpec("设置页均衡器入口", "观察隐藏声学工坊顶部硬件均衡器卡片后的清爽布局。", UiPreviewKind.SETTINGS_EQ) }
                )
            }
        }

        // Balanced 3-category Level-3 player customization navigation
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
                    title = SettingsSection.UI_CUSTOMIZATION_NP_HEADER.title,
                    subtitle = SettingsSection.UI_CUSTOMIZATION_NP_HEADER.subtitle,
                    badge = "$headerVisibleCount/4 显示",
                    onClick = onOpenHeaderSubPage,
                    testTag = "ui_nav_player_header"
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    thickness = 0.6.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                UiLevel3NavRow(
                    icon = Icons.Rounded.Tune,
                    iconTint = goldAccent,
                    title = SettingsSection.UI_CUSTOMIZATION_NP_PILLS.title,
                    subtitle = SettingsSection.UI_CUSTOMIZATION_NP_PILLS.subtitle,
                    badge = "$pillsVisibleCount/4 显示",
                    onClick = onOpenPillsSubPage,
                    testTag = "ui_nav_player_pills"
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    thickness = 0.6.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                UiLevel3NavRow(
                    icon = Icons.Rounded.PlayArrow,
                    iconTint = EmeraldLossless,
                    title = SettingsSection.UI_CUSTOMIZATION_NP_CONTROLS.title,
                    subtitle = SettingsSection.UI_CUSTOMIZATION_NP_CONTROLS.subtitle,
                    badge = "$controlsVisibleCount/7 显示",
                    onClick = onOpenControlsSubPage,
                    testTag = "ui_nav_player_controls"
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
internal fun UiCustomizationPlayerSectionSubPage(
    section: SettingsSection,
    uiCustomization: UiCustomizationConfig,
    onUpdateUiCustomization: (UiCustomizationConfig) -> Unit,
    onBack: () -> Unit,
    contentBottomPadding: Int
) {
    var previewSpec by remember { mutableStateOf<UiTogglePreviewSpec?>(null) }

    val playerVisibleCount = listOf(
        uiCustomization.showNpAlbumHeader,
        uiCustomization.effectiveShowNpTopAi,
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
        uiCustomization.effectiveShowNpDeckAi,
        uiCustomization.showNpDeckQueueButton
    ).count { it }

    val libVisibleCount = listOf(
        uiCustomization.showMiniPlayerQualityBadge,
        uiCustomization.showLibraryFormatChips,
        uiCustomization.showSettingsEqCard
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
                title = section.title,
                subtitle = "点击每一项右侧的「?」可播放动态效果示意",
                onBack = onBack
            )
        }

        item {
            NowPlayingMiniWireframeCard(
                config = uiCustomization,
                presetLabel = uiCustomization.matchingPreset().label,
                playerVisibleCount = playerVisibleCount,
                libVisibleCount = libVisibleCount
            )
        }

        when (section) {
            SettingsSection.UI_CUSTOMIZATION_NP_HEADER -> item {
                SettingsCard(
                    icon = Icons.Rounded.Layers,
                    title = "顶部与封面氛围",
                    subtitle = "控制播放页上半部分的专辑标题、顶部 AI、光晕与歌词预览"
                ) {
                    UiCustomToggleRow(
                        title = "顶部专辑名与规格副标",
                        subtitle = "收起后顶部留白更纯净，突出大图封面",
                        checked = uiCustomization.showNpAlbumHeader,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpAlbumHeader = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("顶部专辑名与规格副标", "观察顶部栏标题文字淡出后的留白变化。", UiPreviewKind.ALBUM_HEADER) }
                    )
                    UiCustomToggleRow(
                        title = "顶部 AI 快捷图标",
                        subtitle = if (uiCustomization.hideAllAiFeatures) "受全局 AI 隐藏总控限制" else "播放页右上角圆形 AI 导赏按钮（与上级同步）",
                        checked = uiCustomization.showNpTopAiButton,
                        enabled = !uiCustomization.hideAllAiFeatures,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpTopAiButton = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("顶部 AI 快捷图标", "观察播放页右上角圆形 AI 入口显示与隐藏效果。", UiPreviewKind.TOP_AI) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
                    UiCustomToggleRow(
                        title = "专辑封面动态氛围光晕",
                        subtitle = "控制封面背后随主题色呼吸的柔和光晕",
                        checked = uiCustomization.showNpCoverGlow,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpCoverGlow = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("专辑封面动态氛围光晕", "观察封面背后氛围光环与边缘光线的明暗变化。", UiPreviewKind.COVER_GLOW) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
                    UiCustomToggleRow(
                        title = "封面下方单行歌词预览胶囊",
                        subtitle = "轻触胶囊仍可进入逐字歌词舞台",
                        checked = uiCustomization.showNpLyricPreviewPill,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpLyricPreviewPill = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("单行歌词预览胶囊", "观察封面下方歌词胶囊出现与收起的过程。", UiPreviewKind.LYRIC_PREVIEW_PILL) }
                    )
                }
            }

            SettingsSection.UI_CUSTOMIZATION_NP_PILLS -> item {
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
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("音质规格徽章", "观察 HI-RES 徽章从工具胶囊栏移出后的重排动画。", UiPreviewKind.QUALITY_BADGE) }
                    )
                    UiCustomToggleRow(
                        title = "倍速胶囊 (1.0x)",
                        subtitle = "隐藏后仍可在设置或音频控制中调整",
                        checked = uiCustomization.showNpSpeedPill,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpSpeedPill = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("倍速胶囊", "观察「1.0x」胶囊收起后相邻胶囊的自然合拢。", UiPreviewKind.SPEED_PILL) }
                    )
                    UiCustomToggleRow(
                        title = "A-B 复读胶囊",
                        subtitle = "控制区间循环学习工具按钮",
                        checked = uiCustomization.showNpAbLoopPill,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpAbLoopPill = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("A-B 复读胶囊", "观察「A-B 复读」胶囊隐藏时其余胶囊平滑重排。", UiPreviewKind.AB_LOOP_PILL) }
                    )
                    UiCustomToggleRow(
                        title = "睡眠定时胶囊",
                        subtitle = "控制定时关闭播放入口按钮",
                        checked = uiCustomization.showNpSleepTimerPill,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpSleepTimerPill = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("睡眠定时胶囊", "观察歌名下方「定时」胶囊显隐动画。", UiPreviewKind.SLEEP_TIMER_PILL) }
                    )
                }
            }

            else -> item {
                SettingsCard(
                    icon = Icons.Rounded.PlayArrow,
                    title = "底部播控与功能栏",
                    subtitle = "进度时间、随机/循环与最底部功能图标（含底栏 AI 开关）"
                ) {
                    UiCustomToggleRow(
                        title = "进度条两侧时间数字",
                        subtitle = "关闭后只保留极简光轨进度条",
                        checked = uiCustomization.showNpScrubberTime,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpScrubberTime = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("进度条两侧时间数字", "观察 0:36 / -3:54 时间刻度显示与收起动画。", UiPreviewKind.SCRUBBER_TIME) }
                    )
                    UiCustomToggleRow(
                        title = "随机播放按钮",
                        subtitle = "主播控区左侧随机开关",
                        checked = uiCustomization.showNpShuffleButton,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpShuffleButton = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("随机播放按钮", "观察主播控区左侧随机键渐隐效果。", UiPreviewKind.SHUFFLE_BTN) }
                    )
                    UiCustomToggleRow(
                        title = "循环模式按钮",
                        subtitle = "主播控区右侧列表/单曲循环开关",
                        checked = uiCustomization.showNpRepeatButton,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpRepeatButton = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("循环模式按钮", "观察主播控区右侧循环模式键渐隐效果。", UiPreviewKind.REPEAT_BTN) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
                    UiCustomToggleRow(
                        title = "底栏歌词按钮",
                        subtitle = "播放页最底行逐字歌词入口",
                        checked = uiCustomization.showNpDeckLyricsButton,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckLyricsButton = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("底栏歌词按钮", "观察其余可见图标平滑居中重排动画。", UiPreviewKind.DECK_LYRICS) }
                    )
                    UiCustomToggleRow(
                        title = "底栏均衡器按钮",
                        subtitle = "播放页最底行 10 段 EQ 入口",
                        checked = uiCustomization.showNpDeckEqButton,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckEqButton = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("底栏均衡器按钮", "隐藏后仍可从工坊主页打开硬件均衡器。", UiPreviewKind.DECK_EQ) }
                    )
                    UiCustomToggleRow(
                        title = "底栏 AI 图标",
                        subtitle = if (uiCustomization.hideAllAiFeatures) "受全局 AI 隐藏总控限制" else "播放页最底行 AI 入口（与界面自定义主页同步）",
                        checked = uiCustomization.showNpDeckAiButton,
                        enabled = !uiCustomization.hideAllAiFeatures,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckAiButton = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("底栏 AI 图标", "观察隐藏底栏 AI 图标后 4 栏转为 3 栏居中效果。", UiPreviewKind.DECK_AI) }
                    )
                    UiCustomToggleRow(
                        title = "底栏队列按钮",
                        subtitle = "播放页最底行播放列表入口",
                        checked = uiCustomization.showNpDeckQueueButton,
                        onCheckedChange = { onUpdateUiCustomization(uiCustomization.copy(showNpDeckQueueButton = it)) },
                        onShowHelp = { previewSpec = UiTogglePreviewSpec("底栏队列按钮", "观察最底部队列入口显示与收起动画。", UiPreviewKind.DECK_QUEUE) }
                    )
                }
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
    presetLabel: String,
    playerVisibleCount: Int,
    libVisibleCount: Int
) {
    val goldAccent = adaptiveGoldColor()
    Row(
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
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // True portrait phone ratio container (never stretched wide)
        Column(
            modifier = Modifier
                .width(126.dp)
                .aspectRatio(9f / 18.5f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0E0F16))
                .border(1.1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color.White.copy(alpha = 0.25f))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)))
                    if (config.showNpAlbumHeader) {
                        WireframeMicroText("24-bit", Color.White.copy(alpha = 0.72f), fontSizeSp = 6.5f)
                    } else {
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    if (config.effectiveShowNpTopAi) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = goldAccent, modifier = Modifier.size(9.dp))
                    } else {
                        Spacer(modifier = Modifier.size(9.dp))
                    }
                }
            }

            // Properly proportioned square album artwork
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                if (config.showNpCoverGlow) listOf(Color(0xFFE04868), Color(0xFF3E4A7A))
                                else listOf(Color(0xFF2B2D3C), Color(0xFF1D1E28))
                            )
                        )
                        .border(
                            width = if (config.showNpCoverGlow) 1.dp else 0.5.dp,
                            color = if (config.showNpCoverGlow) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(10.dp)
                        )
                )

                if (config.showNpLyricPreviewPill) {
                    WireframeMicroPill(
                        text = "温暖的雪",
                        textColor = Color.White.copy(alpha = 0.78f),
                        bgColor = Color.White.copy(alpha = 0.11f),
                        fontSizeSp = 6.0f,
                        horizontalPadDp = 6f,
                        verticalPadDp = 2f
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (config.hasAnyNpUtilityPill) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (config.showNpQualityBadge) WireframeMicroPill("HR", goldAccent, goldAccent.copy(alpha = 0.22f))
                        if (config.showNpSpeedPill) WireframeMicroPill("1x", Color.White.copy(alpha = 0.78f), Color.White.copy(alpha = 0.12f))
                        if (config.showNpAbLoopPill) WireframeMicroPill("AB", Color.White.copy(alpha = 0.78f), Color.White.copy(alpha = 0.12f))
                        if (config.showNpSleepTimerPill) WireframeMicroPill("定", Color.White.copy(alpha = 0.78f), Color.White.copy(alpha = 0.12f))
                    }
                }

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = 0.2f))) {
                        Box(modifier = Modifier.fillMaxWidth(0.4f).height(2.dp).clip(RoundedCornerShape(99.dp)).background(Color.White))
                    }
                    if (config.showNpScrubberTime) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            WireframeMicroText("0:36", Color.White.copy(alpha = 0.55f), fontSizeSp = 5.5f)
                            WireframeMicroText("-3:54", Color.White.copy(alpha = 0.55f), fontSizeSp = 5.5f)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (config.showNpShuffleButton) Icon(Icons.Rounded.Shuffle, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(8.dp))
                    Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(10.dp))
                    Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Pause, null, tint = Color.Black, modifier = Modifier.size(9.dp))
                    }
                    Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(10.dp))
                    if (config.showNpRepeatButton) Icon(Icons.Rounded.Repeat, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(8.dp))
                }

                if (config.hasAnyNpDeckButton) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        if (config.showNpDeckLyricsButton) Icon(Icons.Rounded.Lyrics, null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(8.dp))
                        if (config.showNpDeckEqButton) Icon(Icons.Rounded.Equalizer, null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(8.dp))
                        if (config.effectiveShowNpDeckAi) Icon(Icons.Rounded.AutoAwesome, null, tint = goldAccent, modifier = Modifier.size(8.dp))
                        if (config.showNpDeckQueueButton) Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(8.dp))
                    }
                }
            }
        }

        // Right column: live summary aligned cleanly next to the portrait preview
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "播放页实时预览",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            FontMiniTag(label = presetLabel, color = goldAccent)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (config.hideAllAiFeatures) "AI 状态：已隐藏全部 AI 入口" else "AI 状态：保留 AI 功能",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (config.hideAllAiFeatures) EmeraldLossless else Color.White.copy(alpha = 0.85f)
                )
                Text(
                    text = "播放页元素：已显示 $playerVisibleCount / 15 项",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Text(
                    text = "主界面元素：已显示 $libVisibleCount / 2 项",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
            Text(
                text = "真实竖屏比例实时渲染。调整下方开关或进入子页面微调，左侧构图即时变化。",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.56f)
            )
        }
    }
}

@Composable
private fun WireframeMicroText(
    text: String,
    color: Color,
    fontSizeSp: Float = 5.5f
) {
    Text(
        text = text,
        style = TextStyle(
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp + 1.5f).sp,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            color = color
        ),
        maxLines = 1,
        softWrap = false
    )
}

@Composable
private fun WireframeMicroPill(
    text: String,
    textColor: Color,
    bgColor: Color,
    fontSizeSp: Float = 5.5f,
    horizontalPadDp: Float = 4.5f,
    verticalPadDp: Float = 1.5f
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bgColor)
            .padding(horizontal = horizontalPadDp.dp, vertical = verticalPadDp.dp),
        contentAlignment = Alignment.Center
    ) {
        WireframeMicroText(text = text, color = textColor, fontSizeSp = fontSizeSp)
    }
}

@Composable
private fun MiniPreviewChip(
    label: String,
    color: Color,
    highlighted: Boolean = false
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(color.copy(alpha = if (highlighted) 0.24f else 0.16f))
            .then(
                if (highlighted) Modifier.border(0.9.dp, color, RoundedCornerShape(99.dp))
                else Modifier
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text = label, fontSize = 8.sp, color = color, fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun UiToggleVisualPreviewDialog(
    spec: UiTogglePreviewSpec,
    onDismiss: () -> Unit
) {
    val goldAccent = adaptiveGoldColor()
    var demoVisible by remember(spec.kind) { mutableStateOf(true) }
    var paused by remember(spec.kind) { mutableStateOf(false) }

    LaunchedEffect(spec.kind, paused) {
        if (!paused) {
            while (true) {
                delay(1450L)
                demoVisible = !demoVisible
            }
        }
    }

    val stateLabel = if (spec.kind == UiPreviewKind.HIDE_ALL_AI) {
        if (demoVisible) "关闭总控（保留 AI 入口）" else "开启总控（已隐藏全部 AI）"
    } else {
        if (demoVisible) "当前示意：开启显示" else "当前示意：隐藏收起"
    }
    val stateAccent = if (demoVisible) EmeraldLossless else RubyAccent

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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF10111A))
                        .border(0.9.dp, stateAccent.copy(alpha = 0.50f), RoundedCornerShape(14.dp))
                        .clickable {
                            paused = true
                            demoVisible = !demoVisible
                        }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stateLabel,
                            fontSize = 11.sp,
                            color = stateAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (paused) "点击继续轮播" else "点击手动切换",
                            fontSize = 9.sp,
                            color = Color.White.copy(alpha = 0.45f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF171825))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RenderAnimatedUiPreview(
                            kind = spec.kind,
                            visible = demoVisible,
                            goldAccent = goldAccent
                        )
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
private fun RenderAnimatedUiPreview(
    kind: UiPreviewKind,
    visible: Boolean,
    goldAccent: Color
) {
    val horizEnter = fadeIn(tween(260)) + expandHorizontally(tween(260))
    val horizExit = fadeOut(tween(220)) + shrinkHorizontally(tween(220))
    val vertEnter = fadeIn(tween(260)) + expandVertically(tween(260))
    val vertExit = fadeOut(tween(220)) + shrinkVertically(tween(220))

    when (kind) {
        UiPreviewKind.HIDE_ALL_AI -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .animateContentSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("曲库", fontSize = 10.sp, color = Color.White)
            Text("歌单", fontSize = 10.sp, color = Color.White.copy(alpha = 0.72f))
            AnimatedVisibility(visible = visible, enter = horizEnter, exit = horizExit) {
                MiniPreviewChip(label = "AI 对话", color = goldAccent, highlighted = true)
            }
            Text("工坊", fontSize = 10.sp, color = Color.White.copy(alpha = 0.72f))
        }

        UiPreviewKind.ALBUM_HEADER, UiPreviewKind.TOP_AI -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text("v", fontSize = 10.sp, color = Color.White)
            }
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.ALBUM_HEADER) visible else true,
                enter = fadeIn(tween(240)),
                exit = fadeOut(tween(220))
            ) {
                Text(
                    text = "闪耀双瞳 · 24-BIT",
                    fontSize = 9.sp,
                    color = if (kind == UiPreviewKind.ALBUM_HEADER) goldAccent else Color.White.copy(alpha = 0.72f)
                )
            }
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.TOP_AI) visible else true,
                enter = horizEnter,
                exit = horizExit
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .then(
                            if (kind == UiPreviewKind.TOP_AI) Modifier.border(1.dp, goldAccent, CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = goldAccent, modifier = Modifier.size(12.dp))
                }
            }
        }

        UiPreviewKind.COVER_GLOW -> {
            val glowAlpha by animateFloatAsState(
                targetValue = if (visible) 1f else 0f,
                animationSpec = tween(420),
                label = "preview_cover_glow_alpha"
            )
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer { alpha = glowAlpha }
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(RubyAccent.copy(alpha = 0.65f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF4A568C), Color(0xFF232638))))
                        .border(
                            width = (0.6f + 0.8f * glowAlpha).dp,
                            color = Color.White.copy(alpha = 0.14f + 0.35f * glowAlpha),
                            shape = RoundedCornerShape(10.dp)
                        )
                )
            }
        }

        UiPreviewKind.LYRIC_PREVIEW_PILL -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.animateContentSize()
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFE04868), Color(0xFF3E4A7A))))
            )
            AnimatedVisibility(visible = visible, enter = vertEnter, exit = vertExit) {
                MiniPreviewChip(label = "星光落进耳机的第 37 秒", color = Color.White, highlighted = true)
            }
        }

        // Contextual 4-pill bar: target pill animates smoothly while real neighbors stay put!
        UiPreviewKind.QUALITY_BADGE,
        UiPreviewKind.SPEED_PILL,
        UiPreviewKind.AB_LOOP_PILL,
        UiPreviewKind.SLEEP_TIMER_PILL -> Row(
            modifier = Modifier.animateContentSize(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.QUALITY_BADGE) visible else true,
                enter = horizEnter,
                exit = horizExit
            ) {
                MiniPreviewChip("HI-RES", goldAccent, highlighted = kind == UiPreviewKind.QUALITY_BADGE)
            }
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.SPEED_PILL) visible else true,
                enter = horizEnter,
                exit = horizExit
            ) {
                MiniPreviewChip("1.0x", Color.White, highlighted = kind == UiPreviewKind.SPEED_PILL)
            }
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.AB_LOOP_PILL) visible else true,
                enter = horizEnter,
                exit = horizExit
            ) {
                MiniPreviewChip("A-B 复读", RubyAccent, highlighted = kind == UiPreviewKind.AB_LOOP_PILL)
            }
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.SLEEP_TIMER_PILL) visible else true,
                enter = horizEnter,
                exit = horizExit
            ) {
                MiniPreviewChip("定时", Color.White, highlighted = kind == UiPreviewKind.SLEEP_TIMER_PILL)
            }
        }

        UiPreviewKind.SCRUBBER_TIME -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.42f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color.White)
                )
            }
            AnimatedVisibility(visible = visible, enter = vertEnter, exit = vertExit) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("0:36", fontSize = 9.sp, color = goldAccent)
                    Text("-3:54", fontSize = 9.sp, color = Color.White.copy(alpha = 0.72f))
                }
            }
        }

        UiPreviewKind.SHUFFLE_BTN, UiPreviewKind.REPEAT_BTN -> Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.animateContentSize()
        ) {
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.SHUFFLE_BTN) visible else true,
                enter = horizEnter,
                exit = horizExit
            ) {
                Icon(
                    Icons.Rounded.Shuffle,
                    null,
                    tint = if (kind == UiPreviewKind.SHUFFLE_BTN) RubyAccent else Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
            }
            Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(14.dp))
            }
            Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(16.dp))
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.REPEAT_BTN) visible else true,
                enter = horizEnter,
                exit = horizExit
            ) {
                Icon(
                    Icons.Rounded.Repeat,
                    null,
                    tint = if (kind == UiPreviewKind.REPEAT_BTN) RubyAccent else Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        UiPreviewKind.DECK_LYRICS, UiPreviewKind.DECK_EQ, UiPreviewKind.DECK_AI, UiPreviewKind.DECK_QUEUE -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.DECK_LYRICS) visible else true,
                enter = horizEnter,
                exit = horizExit
            ) {
                Icon(Icons.Rounded.Lyrics, null, tint = if (kind == UiPreviewKind.DECK_LYRICS) RubyAccent else Color.White, modifier = Modifier.size(16.dp))
            }
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.DECK_EQ) visible else true,
                enter = horizEnter,
                exit = horizExit
            ) {
                Icon(Icons.Rounded.Equalizer, null, tint = if (kind == UiPreviewKind.DECK_EQ) RubyAccent else Color.White, modifier = Modifier.size(16.dp))
            }
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.DECK_AI) visible else true,
                enter = horizEnter,
                exit = horizExit
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = goldAccent, modifier = Modifier.size(16.dp))
            }
            AnimatedVisibility(
                visible = if (kind == UiPreviewKind.DECK_QUEUE) visible else true,
                enter = horizEnter,
                exit = horizExit
            ) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = if (kind == UiPreviewKind.DECK_QUEUE) RubyAccent else Color.White, modifier = Modifier.size(16.dp))
            }
        }

        UiPreviewKind.MINI_BADGE -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .animateContentSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)).background(RubyAccent.copy(alpha = 0.65f)))
            Text("雪中的心愿", fontSize = 10.sp, color = Color.White)
            AnimatedVisibility(visible = visible, enter = horizEnter, exit = horizExit) {
                MiniPreviewChip("FLAC", goldAccent, highlighted = true)
            }
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.Pause, null, tint = Color.White, modifier = Modifier.size(14.dp))
        }

        UiPreviewKind.LIB_CHIPS -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AnimatedVisibility(visible = visible, enter = vertEnter, exit = vertExit) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MiniPreviewChip("全部格式", RubyAccent, highlighted = true)
                    MiniPreviewChip("无损", Color.White.copy(alpha = 0.72f))
                    MiniPreviewChip("Hi-Res", Color.White.copy(alpha = 0.72f))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("雪中的心愿 · 星瞳 (FLAC)", fontSize = 9.sp, color = Color.White.copy(alpha = 0.85f))
            }
        }

        UiPreviewKind.SETTINGS_EQ -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(visible = visible, enter = horizEnter, exit = horizExit) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(RubyAccent.copy(alpha = 0.16f))
                        .border(0.8.dp, RubyAccent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Equalizer, null, tint = RubyAccent, modifier = Modifier.size(14.dp))
                    Text("硬件均衡器", fontSize = 9.sp, color = Color.White)
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.LibraryMusic, null, tint = goldAccent, modifier = Modifier.size(14.dp))
                Text("曲库导入与整理", fontSize = 9.sp, color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}
