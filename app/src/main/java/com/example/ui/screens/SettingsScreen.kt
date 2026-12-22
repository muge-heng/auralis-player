package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.fonts.CachedGoogleFontInfo
import com.example.data.fonts.DownloadableFontSpec
import com.example.data.fonts.FontCatalog
import com.example.data.update.AppUpdateState
import com.example.data.update.RemoteReleaseInfo
import com.example.data.update.UpdateDownloadChannel
import com.example.model.AiConfig
import com.example.model.AiProviderType
import com.example.model.AppVersionInfo
import com.example.model.AudioTransitionConfig
import com.example.model.AudioTransitionMode
import com.example.model.DangerZoneAction
import com.example.model.DeletionGuardMode
import com.example.model.FontConfig
import com.example.model.FontDownloadChannel
import com.example.model.FontDownloadProgress
import com.example.model.FontSelection
import com.example.model.HapticProfile
import com.example.model.ImportedFontRecord
import com.example.model.LyricSettings
import com.example.model.NavBarStyle
import com.example.model.ScanFilterConfig
import com.example.model.UiCustomizationConfig
import com.example.model.UiPreset
import com.example.model.lyricFontScaleLabel
import com.example.ui.components.MarkdownText
import com.example.ui.theme.EmeraldLossless
import com.example.ui.theme.RubyAccent
import com.example.ui.theme.adaptiveGoldColor
import com.example.viewmodel.PendingSettingsBackupImportPreview
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    navBarStyle: NavBarStyle,
    visualEffectsEnhanced: Boolean = false,
    showLibraryHero: Boolean,
    enableGeneralAudioMode: Boolean,
    deletionGuardMode: DeletionGuardMode = DeletionGuardMode.CONFIRM_DIALOG,
    hapticProfile: HapticProfile,
    scanFilter: ScanFilterConfig,
    lyricSettings: LyricSettings,
    audioTransition: AudioTransitionConfig = AudioTransitionConfig(),
    aiConfig: AiConfig,
    fontConfig: FontConfig = FontConfig(),
    downloadedCatalogFontIds: Set<String> = emptySet(),
    cachedGoogleFonts: List<CachedGoogleFontInfo> = emptyList(),
    downloadingFontProgress: Map<String, FontDownloadProgress> = emptyMap(),
    uiCustomization: UiCustomizationConfig = UiCustomizationConfig(),
    onSetDarkTheme: (Boolean) -> Unit,
    onSetNavBarStyle: (NavBarStyle) -> Unit,
    onSetVisualEffectsEnhanced: (Boolean) -> Unit = {},
    onSetShowLibraryHero: (Boolean) -> Unit,
    onSetEnableGeneralAudioMode: (Boolean) -> Unit,
    onSetDeletionGuardMode: (DeletionGuardMode) -> Unit = {},
    onSetHapticProfile: (HapticProfile) -> Unit,
    onUpdateScanFilter: (ScanFilterConfig) -> Unit,
    onUpdateLyricSettings: (LyricSettings) -> Unit,
    onUpdateAudioTransition: (AudioTransitionConfig) -> Unit = {},
    onSelectFont: (String, FontSelection) -> Unit = { _, _ -> },
    onSetLyricFollowsAppFont: (Boolean) -> Unit = {},
    onSetFontDownloadChannel: (FontDownloadChannel) -> Unit = {},
    onDownloadCatalogFont: (DownloadableFontSpec) -> Unit = {},
    onDeleteCatalogFont: (String) -> Unit = {},
    onFetchGoogleFont: (String) -> Unit = {},
    onDeleteGoogleFontCache: (String?) -> Unit = {},
    onImportLocalFont: () -> Unit = {},
    onDeleteImportedFont: (ImportedFontRecord) -> Unit = {},
    onUpdateUiCustomization: (UiCustomizationConfig) -> Unit = {},
    onApplyUiPreset: (UiPreset) -> Unit = {},
    onExecuteDangerZoneAction: (DangerZoneAction) -> Unit = {},
    onTriggerRescan: () -> Unit,
    onImportAudioFiles: () -> Unit,
    onImportFolder: () -> Unit,
    duplicateGroupCount: Int = 0,
    onOpenDuplicateManager: () -> Unit = {},
    onOpenEqualizer: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onExportSettingsBackup: (includeApiKey: Boolean) -> Unit = {},
    onImportSettingsBackup: () -> Unit = {},
    activeSection: SettingsSection = SettingsSection.HUB,
    onSelectSection: (SettingsSection) -> Unit = {},
    pendingBackupImport: PendingSettingsBackupImportPreview? = null,
    onConfirmImportSettingsBackup: (restoreApiKey: Boolean) -> Unit = {},
    onDismissImportSettingsBackup: () -> Unit = {},
    appUpdateState: AppUpdateState = AppUpdateState.Idle,
    selectedUpdateChannel: UpdateDownloadChannel = UpdateDownloadChannel.GH_PROXY_ORG,
    onCheckForUpdates: () -> Unit = {},
    onSelectUpdateChannel: (UpdateDownloadChannel) -> Unit = {},
    onDownloadUpdate: (RemoteReleaseInfo) -> Unit = {},
    onCancelUpdateDownload: () -> Unit = {},
    onInstallUpdate: (java.io.File) -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    contentBottomPadding: Int,
    subPageBottomPadding: Int = contentBottomPadding
) {
    var showReleaseNotesSheet by remember { mutableStateOf(false) }
    var showAppUpdateSheet by remember { mutableStateOf(false) }
    var showVisualEnhanceConfirmDialog by remember { mutableStateOf(false) }

    val openAppUpdateSheet: () -> Unit = {
        showAppUpdateSheet = true
        if (appUpdateState is AppUpdateState.Idle || appUpdateState is AppUpdateState.Error) {
            onCheckForUpdates()
        }
    }

    BackHandler(enabled = activeSection != SettingsSection.HUB) {
        val backTarget = when (activeSection) {
            SettingsSection.UI_CUSTOMIZATION_NP_HEADER,
            SettingsSection.UI_CUSTOMIZATION_NP_PILLS,
            SettingsSection.UI_CUSTOMIZATION_NP_CONTROLS -> SettingsSection.UI_CUSTOMIZATION
            else -> SettingsSection.HUB
        }
        onSelectSection(backTarget)
    }

    AnimatedContent(
        targetState = activeSection,
        transitionSpec = {
            val isReturningToHub = targetState == SettingsSection.HUB
            val isReturningToUiHub = targetState == SettingsSection.UI_CUSTOMIZATION && (
                initialState == SettingsSection.UI_CUSTOMIZATION_NP_HEADER ||
                    initialState == SettingsSection.UI_CUSTOMIZATION_NP_PILLS ||
                    initialState == SettingsSection.UI_CUSTOMIZATION_NP_CONTROLS
                )
            if (isReturningToHub || isReturningToUiHub) {
                (slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(180)))
            } else {
                (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(220)) { -it / 4 } + fadeOut(tween(180)))
            }
        },
        label = "settings_section_transition",
        modifier = Modifier.fillMaxSize()
    ) { section ->
        when (section) {
            SettingsSection.HUB -> SettingsHubContent(
                darkTheme = darkTheme,
                navBarStyle = navBarStyle,
                visualEffectsEnhanced = visualEffectsEnhanced,
                hapticProfile = hapticProfile,
                scanFilter = scanFilter,
                lyricSettings = lyricSettings,
                audioTransition = audioTransition,
                deletionGuardMode = deletionGuardMode,
                aiConfig = aiConfig,
                fontConfig = fontConfig,
                uiCustomization = uiCustomization,
                duplicateGroupCount = duplicateGroupCount,
                onOpenEqualizer = onOpenEqualizer,
                onOpenAiStudio = onOpenAiStudio,
                onTriggerRescan = onTriggerRescan,
                onImportAudioFiles = onImportAudioFiles,
                onImportFolder = onImportFolder,
                onOpenDuplicateManager = onOpenDuplicateManager,
                onNavigateSection = onSelectSection,
                onOpenReleaseNotes = { showReleaseNotesSheet = true },
                appUpdateState = appUpdateState,
                onOpenUpdateChecker = openAppUpdateSheet,
                contentBottomPadding = contentBottomPadding
            )

            SettingsSection.APPEARANCE -> AppearanceSettingsSubPage(
                darkTheme = darkTheme,
                navBarStyle = navBarStyle,
                visualEffectsEnhanced = visualEffectsEnhanced,
                hapticProfile = hapticProfile,
                onSetDarkTheme = onSetDarkTheme,
                onSetNavBarStyle = onSetNavBarStyle,
                onRequestEnableVisualEffects = { showVisualEnhanceConfirmDialog = true },
                onDisableVisualEffects = { onSetVisualEffectsEnhanced(false) },
                onSetHapticProfile = onSetHapticProfile,
                onBack = { onSelectSection(SettingsSection.HUB) },
                contentBottomPadding = subPageBottomPadding
            )

            SettingsSection.PLAYBACK_TRANSITION -> PlaybackTransitionSettingsSubPage(
                audioTransition = audioTransition,
                onUpdateAudioTransition = onUpdateAudioTransition,
                coverTapAction = uiCustomization.coverTapAction,
                onSelectCoverTapAction = { action ->
                    onUpdateUiCustomization(uiCustomization.copy(coverTapAction = action))
                },
                onBack = { onSelectSection(SettingsSection.HUB) },
                contentBottomPadding = subPageBottomPadding
            )

            SettingsSection.FONTS -> FontSettingsSubPage(
                fontConfig = fontConfig,
                downloadedCatalogIds = downloadedCatalogFontIds,
                cachedGoogleFonts = cachedGoogleFonts,
                downloadingFontProgress = downloadingFontProgress,
                onSelectFont = onSelectFont,
                onSetLyricFollowsAppFont = onSetLyricFollowsAppFont,
                onSetDownloadChannel = onSetFontDownloadChannel,
                onDownloadCatalogFont = onDownloadCatalogFont,
                onDeleteCatalogFont = onDeleteCatalogFont,
                onFetchGoogleFont = onFetchGoogleFont,
                onDeleteGoogleFontCache = onDeleteGoogleFontCache,
                onImportLocalFont = onImportLocalFont,
                onDeleteImportedFont = onDeleteImportedFont,
                onBack = { onSelectSection(SettingsSection.HUB) },
                contentBottomPadding = subPageBottomPadding
            )

            SettingsSection.UI_CUSTOMIZATION -> UiCustomizationSettingsSubPage(
                uiCustomization = uiCustomization,
                onUpdateUiCustomization = onUpdateUiCustomization,
                onApplyPreset = onApplyUiPreset,
                onOpenHeaderSubPage = { onSelectSection(SettingsSection.UI_CUSTOMIZATION_NP_HEADER) },
                onOpenPillsSubPage = { onSelectSection(SettingsSection.UI_CUSTOMIZATION_NP_PILLS) },
                onOpenControlsSubPage = { onSelectSection(SettingsSection.UI_CUSTOMIZATION_NP_CONTROLS) },
                onBack = { onSelectSection(SettingsSection.HUB) },
                contentBottomPadding = subPageBottomPadding
            )

            SettingsSection.UI_CUSTOMIZATION_NP_HEADER,
            SettingsSection.UI_CUSTOMIZATION_NP_PILLS,
            SettingsSection.UI_CUSTOMIZATION_NP_CONTROLS -> UiCustomizationPlayerSectionSubPage(
                section = section,
                uiCustomization = uiCustomization,
                onUpdateUiCustomization = onUpdateUiCustomization,
                onBack = { onSelectSection(SettingsSection.UI_CUSTOMIZATION) },
                contentBottomPadding = subPageBottomPadding
            )

            SettingsSection.LYRICS -> LyricsSettingsSubPage(
                lyricSettings = lyricSettings,
                onUpdateLyricSettings = onUpdateLyricSettings,
                onOpenFontSettings = { onSelectSection(SettingsSection.FONTS) },
                onBack = { onSelectSection(SettingsSection.HUB) },
                contentBottomPadding = subPageBottomPadding
            )

            SettingsSection.LIBRARY_SCAN -> LibraryAndScanSettingsSubPage(
                showLibraryHero = showLibraryHero,
                enableGeneralAudioMode = enableGeneralAudioMode,
                scanFilter = scanFilter,
                onSetShowLibraryHero = onSetShowLibraryHero,
                onSetEnableGeneralAudioMode = onSetEnableGeneralAudioMode,
                onUpdateScanFilter = onUpdateScanFilter,
                onTriggerRescan = onTriggerRescan,
                onBack = { onSelectSection(SettingsSection.HUB) },
                contentBottomPadding = subPageBottomPadding
            )

            SettingsSection.BACKUP_SYSTEM -> BackupAndSystemSettingsSubPage(
                deletionGuardMode = deletionGuardMode,
                onSetDeletionGuardMode = onSetDeletionGuardMode,
                onExportSettingsBackup = onExportSettingsBackup,
                onImportSettingsBackup = onImportSettingsBackup,
                onExecuteDangerZoneAction = onExecuteDangerZoneAction,
                onBack = { onSelectSection(SettingsSection.HUB) },
                contentBottomPadding = subPageBottomPadding
            )
        }
    }

    if (showVisualEnhanceConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showVisualEnhanceConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = RubyAccent
                )
            },
            title = { Text("开启视觉效果增强？") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "开启后将激活旗舰级实时光影渲染管线，包含：悬浮播放条与悬浮底栏的液态玻璃光学折射及色散边缘、全局专辑流光氛围画布、播放页 AGSL 流体极光着色器与专辑封面动态光晕。",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "性能与功耗提醒：该模式对 GPU 算力与内存带宽有更高要求，在部分中低端机型或低电量状态下可能出现耗电加快、机身发热或轻微掉帧。你可以随时在「工坊 → 外观与触感」中关闭以切回流畅平衡模式。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVisualEnhanceConfirmDialog = false
                        onSetVisualEffectsEnhanced(true)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RubyAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_enable_visual_effects_button")
                ) {
                    Text("确认开启")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVisualEnhanceConfirmDialog = false }) {
                    Text("暂不开启")
                }
            }
        )
    }

    if (pendingBackupImport != null) {
        SettingsBackupImportConfirmDialog(
            pending = pendingBackupImport,
            onConfirm = onConfirmImportSettingsBackup,
            onDismiss = onDismissImportSettingsBackup
        )
    }

    if (showReleaseNotesSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showReleaseNotesSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            ReleaseNotesSheetContent(
                onOpenUpdateChecker = {
                    showReleaseNotesSheet = false
                    openAppUpdateSheet()
                }
            )
        }
    }

    if (showAppUpdateSheet) {
        val updateSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAppUpdateSheet = false },
            sheetState = updateSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            AppUpdateSheetContent(
                state = appUpdateState,
                selectedChannel = selectedUpdateChannel,
                onCheckForUpdates = onCheckForUpdates,
                onSelectChannel = onSelectUpdateChannel,
                onDownloadUpdate = onDownloadUpdate,
                onCancelDownload = onCancelUpdateDownload,
                onInstallUpdate = onInstallUpdate,
                onOpenExternalUrl = onOpenExternalUrl
            )
        }
    }
}

@Composable
private fun SettingsHubContent(
    darkTheme: Boolean,
    navBarStyle: NavBarStyle,
    visualEffectsEnhanced: Boolean,
    hapticProfile: HapticProfile,
    scanFilter: ScanFilterConfig,
    lyricSettings: LyricSettings,
    audioTransition: AudioTransitionConfig,
    deletionGuardMode: DeletionGuardMode,
    aiConfig: AiConfig,
    fontConfig: FontConfig = FontConfig(),
    uiCustomization: UiCustomizationConfig = UiCustomizationConfig(),
    duplicateGroupCount: Int,
    onOpenEqualizer: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onTriggerRescan: () -> Unit,
    onImportAudioFiles: () -> Unit,
    onImportFolder: () -> Unit,
    onOpenDuplicateManager: () -> Unit,
    onNavigateSection: (SettingsSection) -> Unit,
    onOpenReleaseNotes: () -> Unit,
    appUpdateState: AppUpdateState = AppUpdateState.Idle,
    onOpenUpdateChecker: () -> Unit = {},
    contentBottomPadding: Int
) {
    val goldAccent = adaptiveGoldColor()
    val appearanceSummary = buildString {
        append(if (darkTheme) "深色画布" else "浅色画布")
        append(" · ")
        append(navBarStyle.label)
        if (visualEffectsEnhanced) append(" · 旗舰光影")
        append(" · ")
        append(hapticProfile.label)
    }
    val transitionSummary = buildString {
        append(audioTransition.mode.label)
        if (audioTransition.mode.supportsDurationSlider) {
            append(" · ")
            append(String.format(Locale.US, "%.1fs", audioTransition.durationMs / 1000f))
        }
        if (audioTransition.fadeOnPlayPause) append(" · 暂停淡出")
    }
    val lyricSummary = buildString {
        append("字重 ${lyricSettings.fontWeight}")
        append(" · ")
        append(lyricFontScaleLabel(lyricSettings.fontScale).substringBefore(" "))
        append(" · ")
        append(lyricSettings.activeOnlineSource.displayName)
        if (lyricSettings.enableElasticLyricWave) append(" · 弹性波浪")
        else if (lyricSettings.enableLyricBlur) append(" · 景深模糊")
    }
    val librarySummary =
        "${scanFilter.formatDurationSummaryShort()} · ≥${scanFilter.minSizeKb}KB · ${scanFilter.excludedFolders.size} 个屏蔽目录"
    val backupSystemSummary =
        "${deletionGuardMode.shortLabel} · 备份恢复 · 数据清理"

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
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(SettingsSection.HUB.title, style = MaterialTheme.typography.headlineLarge)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(RubyAccent.copy(alpha = 0.14f))
                            .border(0.75.dp, RubyAccent.copy(alpha = 0.42f), RoundedCornerShape(50))
                            .clickable(onClick = onOpenReleaseNotes)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("settings_header_version_badge")
                    ) {
                        Text(
                            text = "v${AppVersionInfo.CURRENT_VERSION}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = RubyAccent
                        )
                    }
                }
                Text(
                    text = SettingsSection.HUB.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Quick Studio Doors: Hardware EQ & AI Studio
        if (uiCustomization.showSettingsEqCard || !uiCustomization.hideAllAiFeatures) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (uiCustomization.showSettingsEqCard) {
                        QuickActionCard(
                            title = "硬件均衡器",
                            subtitle = "10 段频响 · 自定义预设",
                            icon = Icons.Rounded.Equalizer,
                            onClick = onOpenEqualizer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_quick_eq")
                        )
                    }
                    if (!uiCustomization.hideAllAiFeatures) {
                        QuickActionCard(
                            title = "AI 声学对话",
                            subtitle = if (aiConfig.activeProvider == AiProviderType.GEMINI) {
                                "Google Gemini · 接口预留"
                            } else {
                                "${aiConfig.deepSeekModelId} · 思考 ${aiConfig.reasoningEffort.shortLabel}"
                            },
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = onOpenAiStudio,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_quick_ai")
                        )
                    }
                }
            }
        }

        // Quick Audio Import & Duplicate Check Card
        item {
            SettingsCard(
                icon = Icons.Rounded.LibraryMusic,
                title = "曲库导入与整理",
                subtitle = "扫描设备音乐、导入单曲或文件夹，并一键整理重复音质"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTriggerRescan,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RubyAccent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("settings_import_smart_scan")
                    ) {
                        Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("智能扫描", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportAudioFiles,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_import_single")
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("导入单曲", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportFolder,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("settings_import_folder")
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("文件夹", maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (duplicateGroupCount > 0) goldAccent.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .border(
                            0.8.dp,
                            if (duplicateGroupCount > 0) goldAccent.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(onClick = onOpenDuplicateManager)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("settings_open_duplicate_manager"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = null,
                        tint = if (duplicateGroupCount > 0) goldAccent else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "重复曲目与音质整理",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (duplicateGroupCount > 0) {
                                "发现 $duplicateGroupCount 组重复曲目，支持一键保留高音质"
                            } else {
                                "当前曲库纯净 · 导入时自动去重与音质决策"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (duplicateGroupCount > 0) RubyAccent
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (duplicateGroupCount > 0) "$duplicateGroupCount 组" else "纯净",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (duplicateGroupCount > 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Categorized Multi-Level Preferences Menu
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            ) {
                SettingsCategoryRow(
                    icon = Icons.Rounded.DarkMode,
                    iconTint = RubyAccent,
                    title = SettingsSection.APPEARANCE.title,
                    summary = appearanceSummary,
                    badge = if (visualEffectsEnhanced) "光影增强" else null,
                    badgeColor = RubyAccent,
                    onClick = { onNavigateSection(SettingsSection.APPEARANCE) },
                    testTag = "settings_nav_appearance"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                SettingsCategoryRow(
                    icon = Icons.Rounded.FontDownload,
                    iconTint = Color(0xFF9C7AFF),
                    title = SettingsSection.FONTS.title,
                    summary = "${fontConfig.appFont.displayName} · 歌词${if (fontConfig.lyricFollowsAppFont) "跟随" else fontConfig.lyricFont.displayName} · ${fontConfig.downloadChannel.label}",
                    badge = if (!fontConfig.appFont.isDefault || !fontConfig.lyricFollowsAppFont) "已定制" else null,
                    badgeColor = Color(0xFF9C7AFF),
                    onClick = { onNavigateSection(SettingsSection.FONTS) },
                    testTag = "settings_nav_fonts"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                SettingsCategoryRow(
                    icon = Icons.Rounded.Palette,
                    iconTint = EmeraldLossless,
                    title = SettingsSection.UI_CUSTOMIZATION.title,
                    summary = "${uiCustomization.matchingPreset().label} · ${if (uiCustomization.hideAllAiFeatures) "已隐藏 AI" else "保留 AI"} · 分级显隐与预览",
                    badge = if (uiCustomization.hideAllAiFeatures) "纯净" else null,
                    badgeColor = EmeraldLossless,
                    onClick = { onNavigateSection(SettingsSection.UI_CUSTOMIZATION) },
                    testTag = "settings_nav_ui_customization"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                SettingsCategoryRow(
                    icon = Icons.Rounded.SwapHoriz,
                    iconTint = Color(0xFF42A5F5),
                    title = SettingsSection.PLAYBACK_TRANSITION.title,
                    summary = "$transitionSummary · 封面${uiCustomization.coverTapAction.shortLabel}",
                    badge = if (audioTransition.mode != AudioTransitionMode.GAPLESS) audioTransition.mode.shortLabel else null,
                    badgeColor = Color(0xFF42A5F5),
                    onClick = { onNavigateSection(SettingsSection.PLAYBACK_TRANSITION) },
                    testTag = "settings_nav_playback_transition"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                SettingsCategoryRow(
                    icon = Icons.Rounded.Lyrics,
                    iconTint = goldAccent,
                    title = SettingsSection.LYRICS.title,
                    summary = lyricSummary,
                    badge = if (lyricSettings.enableElasticLyricWave) "弹性波浪" else null,
                    badgeColor = RubyAccent,
                    onClick = { onNavigateSection(SettingsSection.LYRICS) },
                    testTag = "settings_nav_lyrics"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                SettingsCategoryRow(
                    icon = Icons.Rounded.FilterAlt,
                    iconTint = EmeraldLossless,
                    title = SettingsSection.LIBRARY_SCAN.title,
                    summary = librarySummary,
                    onClick = { onNavigateSection(SettingsSection.LIBRARY_SCAN) },
                    testTag = "settings_nav_library_scan"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                SettingsCategoryRow(
                    icon = Icons.Rounded.Backup,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = SettingsSection.BACKUP_SYSTEM.title,
                    summary = backupSystemSummary,
                    onClick = { onNavigateSection(SettingsSection.BACKUP_SYSTEM) },
                    testTag = "settings_nav_backup_system"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                val updateRowSummary = when (appUpdateState) {
                    is AppUpdateState.Checking -> "正在连接 GitHub 获取最新版本..."
                    is AppUpdateState.UpdateAvailable -> "发现新版本 v${appUpdateState.latestRelease.versionName} · 点击查看并更新"
                    is AppUpdateState.UpToDate -> "已是最新版本 (v${appUpdateState.currentVersion}) · 支持镜像下载"
                    is AppUpdateState.Downloading -> "正在下载更新 ${(appUpdateState.fraction * 100).toInt()}%"
                    is AppUpdateState.DownloadFailed -> "下载失败，点击重试或切换加速镜像"
                    is AppUpdateState.ReadyToInstall -> "安装包已就绪 (v${appUpdateState.release.versionName}) · 点击安装"
                    is AppUpdateState.Error -> "检查异常，点击重试或切换通道"
                    AppUpdateState.Idle -> "当前 v${AppVersionInfo.CURRENT_VERSION} · 获取最新版本与加速镜像下载"
                }
                val updateRowBadge = when (appUpdateState) {
                    is AppUpdateState.UpdateAvailable -> "有新版本"
                    is AppUpdateState.ReadyToInstall -> "待安装"
                    else -> null
                }
                SettingsCategoryRow(
                    icon = Icons.Rounded.SystemUpdate,
                    iconTint = EmeraldLossless,
                    title = "检查更新",
                    summary = updateRowSummary,
                    badge = updateRowBadge,
                    badgeColor = RubyAccent,
                    onClick = onOpenUpdateChecker,
                    testTag = "settings_nav_check_update"
                )
            }
        }

        // Compact About & Release Notes Entry Card
        item {
            val latestNote = AppVersionInfo.RELEASE_NOTES.first()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenReleaseNotes)
                    .padding(16.dp)
                    .testTag("settings_open_release_notes_button"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RubyAccent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NewReleases,
                            contentDescription = null,
                            tint = RubyAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "关于 ${AppVersionInfo.APP_DISPLAY_NAME}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(EmeraldLossless.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "v${latestNote.version}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldLossless
                                )
                            }
                        }
                        Text(
                            text = latestNote.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "查看版本日志",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "${AppVersionInfo.APK_COMPAT_LABEL} · 共记录 ${AppVersionInfo.RELEASE_NOTES.size} 个公开版本与早期演进脉络",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    summary: String,
    badge: String? = null,
    badgeColor: Color = RubyAccent,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badge.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeColor,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = RubyAccent)
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReleaseNotesSheetContent(
    onOpenUpdateChecker: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${AppVersionInfo.APP_DISPLAY_NAME} 版本更新日志",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "当前 v${AppVersionInfo.CURRENT_VERSION} · ${AppVersionInfo.APK_COMPAT_LABEL}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onOpenUpdateChecker) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("检查更新")
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(AppVersionInfo.RELEASE_NOTES, key = { it.version }) { release ->
                val isCurrent = release.version == AppVersionInfo.CURRENT_VERSION
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(
                            width = if (isCurrent) 1.dp else 0.5.dp,
                            color = if (isCurrent) RubyAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "v${release.version}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) RubyAccent else MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isCurrent) EmeraldLossless.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = release.tag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCurrent) EmeraldLossless else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = release.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        val releaseGold = adaptiveGoldColor()
                        release.highlights.forEach { bullet ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isCurrent) RubyAccent else releaseGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item(key = "pre_release_origin") {
                val originGold = adaptiveGoldColor()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(originGold.copy(alpha = 0.09f))
                        .border(
                            width = 0.75.dp,
                            color = originGold.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "v0.9.0 之前 · 早期演进脉络",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = originGold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(originGold.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "版本溯源",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = originGold
                            )
                        }
                    }
                    Text(
                        text = AppVersionInfo.PRE_RELEASE_NOTE,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppVersionInfo.PRE_RELEASE_MILESTONES.forEachIndexed { idx, milestone ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f))
                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(RubyAccent.copy(alpha = 0.14f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "阶段 ${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = RubyAccent
                                        )
                                    }
                                    Text(
                                        text = milestone.phase,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = milestone.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun AppUpdateSheetContent(
    state: AppUpdateState,
    selectedChannel: UpdateDownloadChannel,
    onCheckForUpdates: () -> Unit,
    onSelectChannel: (UpdateDownloadChannel) -> Unit,
    onDownloadUpdate: (RemoteReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallUpdate: (java.io.File) -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    var channelMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "检查更新",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "仓库 muge-heng/auralis-player · 本地 v${AppVersionInfo.CURRENT_VERSION}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onCheckForUpdates,
                enabled = state !is AppUpdateState.Checking && state !is AppUpdateState.Downloading
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "重新检查更新",
                    tint = RubyAccent
                )
            }
        }

        when (state) {
            AppUpdateState.Idle,
            AppUpdateState.Checking -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .padding(vertical = 28.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = RubyAccent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "正在从 GitHub Releases 获取最新版本与公告...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is AppUpdateState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(RubyAccent.copy(alpha = 0.08f))
                        .border(0.75.dp, RubyAccent.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = RubyAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "无法获取更新信息",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = RubyAccent
                        )
                    }
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCheckForUpdates,
                            colors = ButtonDefaults.buttonColors(containerColor = RubyAccent),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("重新检查")
                        }
                        OutlinedButton(
                            onClick = { onOpenExternalUrl("https://github.com/muge-heng/auralis-player/releases") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("浏览器查看")
                        }
                    }
                }
            }

            is AppUpdateState.UpToDate,
            is AppUpdateState.UpdateAvailable,
            is AppUpdateState.Downloading,
            is AppUpdateState.DownloadFailed,
            is AppUpdateState.ReadyToInstall -> {
                val release = when (state) {
                    is AppUpdateState.UpToDate -> state.latestRelease
                    is AppUpdateState.UpdateAvailable -> state.latestRelease
                    is AppUpdateState.Downloading -> state.release
                    is AppUpdateState.DownloadFailed -> state.release
                    is AppUpdateState.ReadyToInstall -> state.release
                }
                val isNewVersion = state is AppUpdateState.UpdateAvailable
                val isErrorState = state is AppUpdateState.DownloadFailed
                val statusLabel = when (state) {
                    is AppUpdateState.UpdateAvailable -> "发现新版本 v${release.versionName}"
                    is AppUpdateState.UpToDate -> "当前已是最新 (远端最新 v${release.versionName})"
                    is AppUpdateState.Downloading -> "正在下载 v${release.versionName}"
                    is AppUpdateState.DownloadFailed -> "下载失败 v${release.versionName}"
                    is AppUpdateState.ReadyToInstall -> "安装包已准备就绪 v${release.versionName}"
                }
                val statusAccent = when {
                    isNewVersion || isErrorState -> RubyAccent
                    else -> EmeraldLossless
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(0.75.dp, statusAccent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isNewVersion) Icons.Rounded.NewReleases else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = statusAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = statusAccent
                            )
                        }
                        if (release.publishedAt.length >= 10) {
                            Text(
                                text = release.publishedAt.take(10),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = release.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val assetMeta = buildString {
                        release.apkAssetName?.let { append(it) }
                        if (release.apkSizeBytes > 0L) {
                            if (isNotEmpty()) append(" · ")
                            append(FontCatalog.formatByteSize(release.apkSizeBytes))
                        }
                    }
                    if (assetMeta.isNotBlank()) {
                        Text(
                            text = assetMeta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    Text(
                        text = "更新公告",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState())
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f))
                            .padding(10.dp)
                    ) {
                        MarkdownText(
                            markdown = release.bodyMarkdown.ifBlank { "该版本暂未附带文字更新公告，可在浏览器中查看发布详情。" },
                            onOpenUrl = onOpenExternalUrl
                        )
                    }
                }

                // Channel selector dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            .clickable(enabled = state !is AppUpdateState.Downloading) {
                                channelMenuExpanded = true
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "下载渠道：${selectedChannel.label}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = selectedChannel.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "选择下载渠道",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = channelMenuExpanded,
                        onDismissRequest = { channelMenuExpanded = false }
                    ) {
                        UpdateDownloadChannel.entries.forEach { channel ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = channel.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (channel == selectedChannel) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = channel.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                leadingIcon = {
                                    if (channel == selectedChannel) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = RubyAccent
                                        )
                                    }
                                },
                                onClick = {
                                    channelMenuExpanded = false
                                    onSelectChannel(channel)
                                }
                            )
                        }
                    }
                }

                when (state) {
                    is AppUpdateState.Downloading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { state.fraction.coerceIn(0f, 1f) },
                                color = RubyAccent,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val totalLabel = if (state.totalBytes > 0L) FontCatalog.formatByteSize(state.totalBytes) else "未知大小"
                            val speedLabel = if (state.speedBytesPerSec > 0L) {
                                " · ${FontCatalog.formatByteSize(state.speedBytesPerSec)}/s"
                            } else {
                                ""
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${(state.fraction * 100).toInt()}% · ${FontCatalog.formatByteSize(state.downloadedBytes)} / $totalLabel$speedLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = onCancelDownload) {
                                    Text("取消下载", color = RubyAccent)
                                }
                            }
                        }
                    }

                    is AppUpdateState.DownloadFailed -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RubyAccent.copy(alpha = 0.09f))
                                    .border(0.6.dp, RubyAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = RubyAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onDownloadUpdate(release) },
                                    colors = ButtonDefaults.buttonColors(containerColor = RubyAccent),
                                    modifier = Modifier.weight(1.4f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (selectedChannel == UpdateDownloadChannel.EXTERNAL_BROWSER) "浏览器打开"
                                        else "重试下载"
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onOpenExternalUrl(release.htmlUrl) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("发布页")
                                }
                            }
                        }
                    }

                    is AppUpdateState.ReadyToInstall -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onInstallUpdate(state.apkFile) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldLossless),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("安装 v${release.versionName}")
                            }
                            OutlinedButton(
                                onClick = { onOpenExternalUrl(release.htmlUrl) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("发布页")
                            }
                        }
                    }

                    else -> {
                        val primaryLabel = when {
                            selectedChannel == UpdateDownloadChannel.EXTERNAL_BROWSER -> "外部浏览器打开"
                            state is AppUpdateState.UpdateAvailable -> "拉取更新 v${release.versionName}"
                            else -> "下载此版本 APK"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onDownloadUpdate(release) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isNewVersion) RubyAccent else MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Icon(
                                    imageVector = if (selectedChannel == UpdateDownloadChannel.EXTERNAL_BROWSER) {
                                        Icons.Rounded.OpenInNew
                                    } else {
                                        Icons.Rounded.Download
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(primaryLabel)
                            }
                            OutlinedButton(
                                onClick = { onOpenExternalUrl(release.htmlUrl) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("发布页")
                            }
                        }
                    }
                }
            }
        }
    }
}
