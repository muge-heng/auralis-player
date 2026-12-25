package com.example

import com.example.data.ai.DeepSeekChatClient
import com.example.data.lyrics.LyricParser
import com.example.data.scanner.MetadataExtractor
import com.example.model.AI_MAX_TOKEN_PRESETS
import com.example.model.AiAttachmentBadge
import com.example.model.AiAttachmentBadgeCodec
import com.example.model.AiAttachmentBadgeType
import com.example.model.AiConfig
import com.example.model.AiErrorReport
import com.example.model.DEFAULT_AI_MAX_OUTPUT_TOKENS
import com.example.model.EQ_BAND_COUNT
import com.example.model.LyricSettings
import com.example.model.LyricSource
import com.example.model.ReasoningEffortLevel
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.model.formatTokenCountLabel
import com.example.model.lyricFontScaleLabel
import com.example.model.normalizeEqBands
import com.example.model.parseTokenCountInput
import com.example.model.snapLyricFontScale
import com.example.playback.PlaybackState
import com.example.ui.components.buildArtistAutoPlaylists
import com.example.ui.components.extractArtistNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun reasoningEffortDefaultsAndExtendedTiersAreAccurate() {
        assertEquals(
            setOf(
                ReasoningEffortLevel.OFF,
                ReasoningEffortLevel.LOW,
                ReasoningEffortLevel.HIGH,
                ReasoningEffortLevel.MAX
            ),
            ReasoningEffortLevel.defaultEnabledSet
        )
        assertEquals(
            listOf(
                ReasoningEffortLevel.MEDIUM,
                ReasoningEffortLevel.XHIGH,
                ReasoningEffortLevel.ULTRA
            ),
            ReasoningEffortLevel.optionalExtendedLevels
        )
    }

    @Test
    fun errorReportBuildsStructuredFeedbackPromptForModel() {
        val report = AiErrorReport(
            summary = "HTTP 400 · invalid reasoning_effort",
            httpStatusCode = 400,
            endpoint = "https://api.deepseek.com/chat/completions",
            modelId = "deepseek-flash",
            reasoningEffort = "ultra",
            rawDetail = """{"error":{"message":"unsupported reasoning_effort value"}}"""
        )
        val prompt = report.buildModelFeedbackPrompt()
        assertTrue(prompt.contains("400"))
        assertTrue(prompt.contains("deepseek-flash"))
        assertTrue(prompt.contains("ultra"))
        assertTrue(prompt.contains("unsupported reasoning_effort value"))
    }

    @Test
    fun lyricSettingsAndSourcesSupportFontWeightAndChineseProviders() {
        val settings = LyricSettings(
            fontWeight = 500,
            activeOnlineSource = LyricSource.QQ_MUSIC,
            enableLyricBlur = true,
            enableImmersiveLyrics = true
        )
        assertTrue(settings.fontWeightLabel.contains("500"))
        assertTrue(settings.enableLyricBlur)
        assertTrue(settings.enableImmersiveLyrics)
        assertEquals(
            listOf(LyricSource.NETEASE, LyricSource.QQ_MUSIC, LyricSource.KUGOU, LyricSource.LRCLIB),
            LyricSource.selectableProviders
        )
    }

    @Test
    fun normalizeEqBandsInterpolatesFiveBandToTenBandSmoothly() {
        val legacyFive = listOf(4f, 2f, 0f, -2f, 4f)
        val ten = normalizeEqBands(legacyFive)
        assertEquals(EQ_BAND_COUNT, ten.size)
        assertEquals(4f, ten.first(), 0.01f)
        assertEquals(4f, ten.last(), 0.01f)
        val extreme = normalizeEqBands(listOf(25f, -20f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 15f))
        assertEquals(12f, extreme.first(), 0.01f)
        assertEquals(-12f, extreme[1], 0.01f)
        assertEquals(12f, extreme.last(), 0.01f)
    }

    @Test
    fun lyricFontScaleSnapsToDiscreteTiersCleanly() {
        assertEquals(0.85f, snapLyricFontScale(0.82f), 0.001f)
        assertEquals(1.00f, snapLyricFontScale(1.02f), 0.001f)
        assertEquals(1.20f, snapLyricFontScale(1.19f), 0.001f)
        assertEquals(1.35f, snapLyricFontScale(1.50f), 0.001f)
        assertEquals("标准 (100%)", lyricFontScaleLabel(1.00f))
        assertEquals("超大 (135%)", lyricFontScaleLabel(1.35f))
    }

    @Test
    fun audioClassificationSeparatesVoiceMemoFromTaggedMusic() {
        assertTrue(
            MetadataExtractor.classifyAudioAsGeneral(
                rawTitleTag = null,
                artist = "未知艺术家",
                album = "未知专辑",
                artworkPath = null,
                genre = "",
                year = 0,
                isLossless = false,
                isMusicFlag = false
            )
        )
        assertFalse(
            MetadataExtractor.classifyAudioAsGeneral(
                rawTitleTag = "暖暖",
                artist = "梁静茹",
                album = "亲亲",
                artworkPath = "/cache/cover.jpg",
                genre = "Pop",
                year = 2006,
                isLossless = true,
                isMusicFlag = true
            )
        )
    }

    @Test
    fun playbackStateResolvesPreviousAndNextTracksCorrectly() {
        fun sampleTrack(id: String, title: String) = Track(
            id = id,
            contentUri = "content://media/$id",
            title = title,
            artist = "Artist",
            album = "Album",
            durationMs = 180_000L,
            sizeBytes = 5_000_000L,
            folderPath = "Music",
            fileName = "$title.flac",
            mimeType = "audio/flac",
            codecLabel = "FLAC"
        )
        val t1 = sampleTrack("1", "Song 1")
        val t2 = sampleTrack("2", "Song 2")
        val t3 = sampleTrack("3", "Song 3")

        val midState = PlaybackState(queue = listOf(t1, t2, t3), currentIndex = 1, repeatMode = RepeatMode.OFF)
        assertEquals("Song 1", midState.previousTrack?.title)
        assertEquals("Song 3", midState.nextTrack?.title)

        val firstState = PlaybackState(queue = listOf(t1, t2, t3), currentIndex = 0, repeatMode = RepeatMode.ALL)
        assertEquals("Song 3", firstState.previousTrack?.title)

        val endState = PlaybackState(queue = listOf(t1, t2, t3), currentIndex = 2, repeatMode = RepeatMode.ALL)
        assertEquals("Song 1", endState.nextTrack?.title)

        val emptyState = PlaybackState(queue = emptyList(), currentIndex = -1)
        assertNull(emptyState.previousTrack)
        assertNull(emptyState.nextTrack)
    }

    @Test
    fun deduplicatorNormalizesTitlesAndGuardsDistinctVersions() {
        assertEquals(
            com.example.data.scanner.TrackDeduplicator.normalizeTitle("暖暖 (Hi-Res).flac"),
            com.example.data.scanner.TrackDeduplicator.normalizeTitle("暖暖 [无损] - 副本")
        )
        assertEquals(
            "",
            com.example.data.scanner.TrackDeduplicator.extractVersionMarker("暖暖 (Hi-Res)")
        )
        assertEquals(
            "live",
            com.example.data.scanner.TrackDeduplicator.extractVersionMarker("暖暖 (Live)")
        )
        assertEquals(
            "伴奏",
            com.example.data.scanner.TrackDeduplicator.extractVersionMarker("暖暖 (伴奏)")
        )
    }

    @Test
    fun deduplicatorAutoSkipsEquivalentDuplicatesAndSurfacesQualityConflicts() {
        fun track(
            id: String,
            title: String = "暖暖",
            artist: String = "梁静茹",
            codec: String = "MP3",
            isLossless: Boolean = false,
            isHiRes: Boolean = false,
            bitrateKbps: Int = 128,
            sampleRateHz: Int = 44100,
            bitDepth: Int = 16,
            sizeBytes: Long = 3_800_000L
        ) = Track(
            id = id,
            contentUri = "content://media/$id",
            title = title,
            artist = artist,
            album = "亲亲",
            durationMs = 243_000L,
            sizeBytes = sizeBytes,
            folderPath = "Music",
            fileName = "$title.$codec",
            mimeType = if (isLossless) "audio/flac" else "audio/mpeg",
            codecLabel = codec,
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
            bitDepth = bitDepth,
            isLossless = isLossless,
            isHiRes = isHiRes
        )

        val existingMp3 = track(id = "ex_mp3", bitrateKbps = 128)
        val sameQualityCopy = track(id = "in_mp3_copy", bitrateKbps = 128)
        val hiResFlac = track(
            id = "in_flac_hires",
            title = "暖暖 (Hi-Res)",
            codec = "FLAC",
            isLossless = true,
            isHiRes = true,
            bitrateKbps = 2800,
            sampleRateHz = 96000,
            bitDepth = 24,
            sizeBytes = 68_000_000L
        )
        val liveVersion = track(id = "in_live", title = "暖暖 (Live)", codec = "FLAC", isLossless = true, bitrateKbps = 980)

        // 1. Equivalent quality duplicate -> auto-skipped
        val skipAnalysis = com.example.data.scanner.TrackDeduplicator.analyzeImportCandidates(
            incoming = listOf(sameQualityCopy),
            existing = listOf(existingMp3)
        )
        assertEquals(0, skipAnalysis.newTracks.size)
        assertEquals(1, skipAnalysis.autoSkippedCount)
        assertEquals(0, skipAnalysis.qualityConflicts.size)

        // 2. Different quality -> quality conflict with Hi-Res FLAC recommended; Live version -> treated as distinct new track
        val conflictAnalysis = com.example.data.scanner.TrackDeduplicator.analyzeImportCandidates(
            incoming = listOf(hiResFlac, liveVersion),
            existing = listOf(existingMp3)
        )
        assertEquals(1, conflictAnalysis.newTracks.size)
        assertEquals("in_live", conflictAnalysis.newTracks.first().id)
        assertEquals(1, conflictAnalysis.qualityConflicts.size)
        val conflict = conflictAnalysis.qualityConflicts.first()
        assertTrue(conflict.recommendedIncoming)
        assertEquals("in_flac_hires", conflict.bestTrack.id)

        // 3. Library duplicate clustering sorts highest quality first
        val groups = com.example.data.scanner.TrackDeduplicator.detectLibraryDuplicates(
            listOf(existingMp3, sameQualityCopy, hiResFlac, liveVersion)
        )
        assertEquals(1, groups.size)
        assertEquals(3, groups.first().tracks.size)
        assertEquals("in_flac_hires", groups.first().bestTrack.id)
        assertTrue(groups.first().hasQualityDifference)
    }

    @Test
    fun maxOutputTokensDefaultsTo384KAndParsesPresetsAndCustomValues() {
        assertEquals(393_216, DEFAULT_AI_MAX_OUTPUT_TOKENS)
        assertEquals(393_216, AiConfig().maxOutputTokens)
        assertEquals(listOf("64K", "128K", "256K", "384K"), AI_MAX_TOKEN_PRESETS.map { it.second })
        assertEquals("384K", formatTokenCountLabel(393_216))
        assertEquals("64K", formatTokenCountLabel(65_536))
        assertEquals(65_536, parseTokenCountInput("64K"))
        assertEquals(131_072, parseTokenCountInput("128k"))
        assertEquals(393_216, parseTokenCountInput("384K"))
        assertEquals(8192, parseTokenCountInput("8192"))
        assertNull(parseTokenCountInput("abc"))
    }

    @Test
    fun attachmentBadgeCodecRoundTripsAndSupportsLegacyLabels() {
        val encoded = AiAttachmentBadgeCodec.encode(
            trackTitle = "流明 (Lumen)",
            catalogCount = 12,
            lyricCount = 2,
            usedVision = true,
            usedWebSearch = true
        )
        val decoded = AiAttachmentBadgeCodec.decode(encoded, usedVisionFallback = false)
        assertEquals(5, decoded.size)
        assertEquals(AiAttachmentBadgeType.TRACK, decoded[0].type)
        assertEquals("正在播放 · 流明 (Lumen)", decoded[0].label)
        assertEquals(AiAttachmentBadgeType.CATALOG, decoded[1].type)
        assertEquals(AiAttachmentBadgeType.LYRICS, decoded[2].type)
        assertEquals(AiAttachmentBadgeType.VISION, decoded[3].type)
        assertEquals(AiAttachmentBadgeType.WEB_SEARCH, decoded[4].type)

        val legacy = AiAttachmentBadgeCodec.decode("暖暖 · 梁静茹", usedVisionFallback = false)
        assertEquals(1, legacy.size)
        assertEquals(AiAttachmentBadgeType.TRACK, legacy.first().type)
        assertEquals("暖暖 · 梁静茹", legacy.first().label)
    }

    @Test
    fun artistAutoPlaylistsSplitsCollaborationsAndCountsAccurately() {
        fun makeTrack(id: String, title: String, artist: String, lossless: Boolean = true) = Track(
            id = id,
            contentUri = "content://media/$id",
            title = title,
            artist = artist,
            album = "Album $id",
            durationMs = 200_000L,
            sizeBytes = 10_000_000L,
            folderPath = "Music",
            fileName = "$title.flac",
            mimeType = "audio/flac",
            codecLabel = "FLAC",
            isLossless = lossless
        )

        assertEquals(listOf("扇宝", "星瞳"), extractArtistNames("扇宝/星瞳"))
        assertEquals(listOf("周杰伦", "费玉清"), extractArtistNames("周杰伦、费玉清"))

        val tracks = listOf(
            makeTrack("1", "流明", "星瞳"),
            makeTrack("2", "合唱曲", "扇宝/星瞳"),
            makeTrack("3", "独唱曲", "扇宝", lossless = false)
        )
        val autoPlaylists = buildArtistAutoPlaylists(tracks)
        assertEquals(2, autoPlaylists.size)
        val xingtong = autoPlaylists.first { it.artistName == "星瞳" }
        val shanbao = autoPlaylists.first { it.artistName == "扇宝" }
        assertEquals(2, xingtong.tracks.size)
        assertEquals(2, xingtong.losslessCount)
        assertEquals(2, shanbao.tracks.size)
        assertEquals(1, shanbao.losslessCount)
    }

    @Test
    fun systemPromptDeduplicatesPlayingTrackLyricsWhenPresentInSelectedCatalog() {
        val currentTrack = Track(
            id = "track_lumen",
            contentUri = "content://media/lumen",
            title = "流明 (Lumen)",
            artist = "星瞳",
            album = "星·征途",
            durationMs = 215_000L,
            sizeBytes = 25_000_000L,
            folderPath = "Music",
            fileName = "lumen.flac",
            mimeType = "audio/flac",
            codecLabel = "FLAC",
            isLossless = true
        )
        val otherTrack = currentTrack.copy(id = "track_other", title = "屏中人")
        val uniqueLyricLine = "UNIQUE_LYRIC_MARKER_LUMEN_CHORUS"
        val prompt = DeepSeekChatClient().buildSystemPrompt(
            config = AiConfig(enableWebSearch = true),
            attachTrackContext = true,
            track = currentTrack,
            lyricsSnippet = uniqueLyricLine,
            attachLibraryCatalog = true,
            librarySample = listOf(currentTrack, otherTrack),
            catalogLyricsByTrackId = mapOf(currentTrack.id to uniqueLyricLine)
        )
        val occurrences = Regex(uniqueLyricLine).findAll(prompt).count()
        assertEquals(1, occurrences)
        assertTrue(prompt.contains("【当前正在播放】"))
        assertTrue(prompt.contains("deepseek_web_search"))
    }

    @Test
    fun markdownParserHandlesGfmTablesIncludingBrokenTrailingPipes() {
        val md = """
            一首都踩在这条线的关键节点上：
            |时间|事件|
            |---|---|
            |2017.12.01|在QQ炫舞手游预热的《舞动人》MMD视频中初次登场|
            |2018.05.26|以陈伟霆“小师妹”身份出道，首唱《Shining You》
            |
            |2019.11.08|发行正式出道单曲《YO!》
            |
            |2025.11.07|单曲《Paradise》发行|
        """.trimIndent()

        val blocks = com.example.ui.components.parseMarkdownBlocks(md)
        val table = blocks.filterIsInstance<com.example.ui.components.MarkdownBlock.Table>().single()
        assertEquals(listOf("时间", "事件"), table.headers)
        assertEquals(4, table.rows.size)
        assertEquals("2017.12.01", table.rows[0][0])
        assertEquals("2018.05.26", table.rows[1][0])
        assertTrue(table.rows[1][1].contains("Shining You"))
        assertEquals("2019.11.08", table.rows[2][0])
        assertEquals("2025.11.07", table.rows[3][0])
    }

    @Test
    fun markdownParserConvertsToolTracesAndReferenceLinksWithoutEmojis() {
        val md = """
            > [[SEARCH]] **联网搜索**：星瞳 虚拟偶像 专辑
            
            > 🔍 **联网搜索**：https://baike.baidu.com/item/%E6%98%9F%E7%9E%B3/55966162
            
            > [[RESULT]] **已检索到 42 条网页资料**（星瞳百度百科）
            
            ### 参考来源
            - [星瞳 - 百度百科](https://baike.baidu.com/item/xingtong)
        """.trimIndent()

        val blocks = com.example.ui.components.parseMarkdownBlocks(md)
        val traces = blocks.filterIsInstance<com.example.ui.components.MarkdownBlock.ToolTrace>()
        assertEquals(3, traces.size)
        assertEquals(com.example.ui.components.ToolTraceKind.SEARCH, traces[0].kind)
        assertEquals("联网搜索", traces[0].label)
        assertEquals(com.example.ui.components.ToolTraceKind.FETCH, traces[1].kind)
        assertEquals("读取网页", traces[1].label)
        assertTrue(traces[1].detail.contains("星瞳"))
        assertEquals(com.example.ui.components.ToolTraceKind.RESULT, traces[2].kind)

        val refLinks = blocks.filterIsInstance<com.example.ui.components.MarkdownBlock.ReferenceLink>()
        assertEquals(1, refLinks.size)
        assertEquals("星瞳 - 百度百科", refLinks[0].title)
        assertEquals("https://baike.baidu.com/item/xingtong", refLinks[0].url)
    }

    @Test
    fun playlistCoverResolverHandlesAutoSingleCustomAndSeededRandomModes() {
        fun trackWithArt(id: String, art: String?) = Track(
            id = id,
            contentUri = "content://media/$id",
            title = "Song $id",
            artist = "星瞳",
            album = "Album $id",
            durationMs = 210_000L,
            sizeBytes = 12_000_000L,
            folderPath = "Music",
            fileName = "$id.flac",
            mimeType = "audio/flac",
            codecLabel = "FLAC",
            artworkPath = art
        )

        val tracks = listOf(
            trackWithArt("t1", "/art/1.jpg"),
            trackWithArt("t2", "/art/2.jpg"),
            trackWithArt("t3", "/art/3.jpg"),
            trackWithArt("t4", "/art/4.jpg"),
            trackWithArt("t5", "/art/5.jpg"),
            trackWithArt("t6", null)
        )

        // 1. Default Auto Collage takes first 4 distinct artworks
        val auto = com.example.ui.components.resolvePlaylistCover(tracks, null)
        assertFalse(auto.renderAsSingle)
        assertEquals(listOf("t1", "t2", "t3", "t4"), auto.slots.map { it.trackId })

        // 2. Single Track mode forces full-bleed single cover for chosen track
        val single = com.example.ui.components.resolvePlaylistCover(
            tracks,
            com.example.model.PlaylistCoverConfig(
                mode = com.example.model.PlaylistCoverMode.SINGLE_TRACK,
                trackIds = listOf("t5")
            )
        )
        assertTrue(single.renderAsSingle)
        assertEquals(listOf("t5"), single.slots.map { it.trackId })

        // 3. Custom Collage preserves exact user order across 4 chosen songs
        val custom = com.example.ui.components.resolvePlaylistCover(
            tracks,
            com.example.model.PlaylistCoverConfig(
                mode = com.example.model.PlaylistCoverMode.CUSTOM_COLLAGE,
                trackIds = listOf("t5", "t3", "t1", "t4")
            )
        )
        assertFalse(custom.renderAsSingle)
        assertEquals(listOf("t5", "t3", "t1", "t4"), custom.slots.map { it.trackId })

        // 4. Random Collage is deterministic for the same seed and picks 4 tracks with art
        val randA = com.example.ui.components.resolvePlaylistCover(
            tracks,
            com.example.model.PlaylistCoverConfig(
                mode = com.example.model.PlaylistCoverMode.RANDOM_COLLAGE,
                randomSeed = 42L
            )
        )
        val randASame = com.example.ui.components.resolvePlaylistCover(
            tracks,
            com.example.model.PlaylistCoverConfig(
                mode = com.example.model.PlaylistCoverMode.RANDOM_COLLAGE,
                randomSeed = 42L
            )
        )
        assertFalse(randA.renderAsSingle)
        assertEquals(4, randA.slots.size)
        assertEquals(randA.slots.map { it.trackId }, randASame.slots.map { it.trackId })
        assertTrue(randA.slots.none { it.trackId == "t6" })
    }

    @Test
    fun appVersionInfoTracksSemanticVersionAndPreReleaseOrigin() {
        assertEquals("1.1.2", com.example.model.AppVersionInfo.CURRENT_VERSION)
        assertEquals("1.1.1", com.example.model.AppVersionInfo.PREVIOUS_VERSION)
        assertEquals("0.9.0", com.example.model.AppVersionInfo.FIRST_PUBLIC_VERSION)
        assertTrue(com.example.model.AppVersionInfo.RELEASE_NOTES.size >= 17)
        assertEquals("1.1.2", com.example.model.AppVersionInfo.RELEASE_NOTES.first().version)
        assertEquals("1.1.1", com.example.model.AppVersionInfo.RELEASE_NOTES[1].version)
        assertEquals("1.1.0", com.example.model.AppVersionInfo.RELEASE_NOTES[2].version)
        assertEquals("1.0.3", com.example.model.AppVersionInfo.RELEASE_NOTES[3].version)
        assertEquals("1.0.2", com.example.model.AppVersionInfo.RELEASE_NOTES[4].version)
        assertEquals("1.0.1", com.example.model.AppVersionInfo.RELEASE_NOTES[5].version)
        assertEquals("1.0.0", com.example.model.AppVersionInfo.RELEASE_NOTES[6].version)
        assertEquals("0.9.9", com.example.model.AppVersionInfo.RELEASE_NOTES[7].version)
        assertEquals("0.9.8", com.example.model.AppVersionInfo.RELEASE_NOTES[8].version)
        assertEquals("0.9.7", com.example.model.AppVersionInfo.RELEASE_NOTES[9].version)
        assertEquals("0.9.6", com.example.model.AppVersionInfo.RELEASE_NOTES[10].version)
        assertEquals("0.9.5", com.example.model.AppVersionInfo.RELEASE_NOTES[11].version)
        assertEquals("0.9.4", com.example.model.AppVersionInfo.RELEASE_NOTES[12].version)
        assertEquals("0.9.3", com.example.model.AppVersionInfo.RELEASE_NOTES[13].version)
        assertEquals("0.9.2", com.example.model.AppVersionInfo.RELEASE_NOTES[14].version)
        assertEquals("0.9.1", com.example.model.AppVersionInfo.RELEASE_NOTES[15].version)
        assertEquals("0.9.0", com.example.model.AppVersionInfo.RELEASE_NOTES[16].version)
        assertTrue(com.example.model.AppVersionInfo.PRE_RELEASE_NOTE.contains("GitHub"))
        assertTrue(com.example.model.AppVersionInfo.PRE_RELEASE_MILESTONES.size >= 3)
    }

    @Test
    fun nowPlayingSheetCollapseHeuristicHandlesCrispFlicksLongFastSwipesAndUpwardCancel() {
        // 1. Short crisp downward flick (32px, 600px/s) -> must collapse
        assertTrue(
            com.example.ui.screens.shouldCollapseNowPlayingSheet(
                expansion = 0.98f,
                velocityYPxPerSec = 600f,
                totalDragDownPx = 32f,
                containerHeightPx = 2200f
            )
        )
        // 2. Long fast downward swipe (450px, 2800px/s) -> must collapse
        assertTrue(
            com.example.ui.screens.shouldCollapseNowPlayingSheet(
                expansion = 0.78f,
                velocityYPxPerSec = 2800f,
                totalDragDownPx = 450f,
                containerHeightPx = 2200f
            )
        )
        // 3. Slow gentle drag beyond 72px (0 velocity at release) -> must collapse
        assertTrue(
            com.example.ui.screens.shouldCollapseNowPlayingSheet(
                expansion = 0.95f,
                velocityYPxPerSec = 0f,
                totalDragDownPx = 80f,
                containerHeightPx = 2200f
            )
        )
        // 4. Tiny accidental nudge (10px, low velocity) -> stays open
        assertFalse(
            com.example.ui.screens.shouldCollapseNowPlayingSheet(
                expansion = 0.995f,
                velocityYPxPerSec = 80f,
                totalDragDownPx = 10f,
                containerHeightPx = 2200f
            )
        )
        // 5. Intentional fast upward reversal (-800px/s) -> cancels collapse and stays open
        assertFalse(
            com.example.ui.screens.shouldCollapseNowPlayingSheet(
                expansion = 0.85f,
                velocityYPxPerSec = -800f,
                totalDragDownPx = 120f,
                containerHeightPx = 2200f
            )
        )
    }

    @Test
    fun audioBookmarksJsonRoundTripsAndSortsChronologically() {
        val original = mapOf(
            "rec_1" to listOf(
                com.example.model.AudioBookmark(id = "b2", positionMs = 125_000L, label = "结论摘要", createdAtMs = 200L),
                com.example.model.AudioBookmark(id = "b1", positionMs = 15_000L, label = "开场要点", createdAtMs = 100L)
            )
        )
        val encoded = com.example.data.local.PreferencesRepository.serializeAudioBookmarksJson(original)
        val decoded = com.example.data.local.PreferencesRepository.parseAudioBookmarksJson(encoded)
        val list = decoded["rec_1"].orEmpty()
        assertEquals(2, list.size)
        assertEquals("b1", list[0].id)
        assertEquals(15_000L, list[0].positionMs)
        assertEquals("开场要点", list[0].label)
        assertEquals("b2", list[1].id)
        assertEquals(125_000L, list[1].positionMs)
        assertEquals("结论摘要", list[1].label)

        assertEquals("2.50 MB", com.example.ui.components.formatFileSize(2_621_440L))
        assertEquals("未知大小", com.example.ui.components.formatFileSize(0L))
    }

    @Test
    fun glassVisualProfileScalesTransparencyBlurAndAgslRefractionProperly() {
        val standardBlurDark = com.example.ui.components.computeGlassVisualProfile(
            darkTheme = true,
            enhanced = false,
            supportsHardwareBlur = true,
            supportsAgslShader = true
        )
        assertTrue(standardBlurDark.useBackdropBlur)
        assertFalse(standardBlurDark.useAgslRefraction)
        assertTrue(standardBlurDark.veilTopAlpha < 0.4f)

        val enhancedAgslDark = com.example.ui.components.computeGlassVisualProfile(
            darkTheme = true,
            enhanced = true,
            supportsHardwareBlur = true,
            supportsAgslShader = true
        )
        assertTrue(enhancedAgslDark.useBackdropBlur)
        assertTrue(enhancedAgslDark.useAgslRefraction)
        assertTrue(enhancedAgslDark.blurRadiusDp > standardBlurDark.blurRadiusDp)
        assertTrue(enhancedAgslDark.veilTopAlpha < standardBlurDark.veilTopAlpha)
        assertTrue(enhancedAgslDark.refractionPx > 0f)

        val legacyFallback = com.example.ui.components.computeGlassVisualProfile(
            darkTheme = false,
            enhanced = true,
            supportsHardwareBlur = false,
            supportsAgslShader = false
        )
        assertFalse(legacyFallback.useBackdropBlur)
        assertFalse(legacyFallback.useAgslRefraction)
        assertTrue(legacyFallback.veilBottomAlpha < 0.70f)
    }

    @Test
    fun statusToastLevelInfersSemanticUrgencyAccurately() {
        assertEquals(
            com.example.ui.components.StatusToastLevel.ERROR,
            com.example.ui.components.inferStatusToastLevel("刻录写入失败：系统拒绝写入")
        )
        assertEquals(
            com.example.ui.components.StatusToastLevel.WARNING,
            com.example.ui.components.inferStatusToastLevel("未授予本地音频权限")
        )
        assertEquals(
            com.example.ui.components.StatusToastLevel.SUCCESS,
            com.example.ui.components.inferStatusToastLevel("已导出歌词文件：song.lrc")
        )
        assertEquals(
            com.example.ui.components.StatusToastLevel.INFO,
            com.example.ui.components.inferStatusToastLevel("所选曲目均已在该歌单中")
        )
    }

    @Test
    fun deletionGuardModeParsesStoredValuesWithSafeDefault() {
        assertEquals(
            com.example.model.DeletionGuardMode.CONFIRM_DIALOG,
            com.example.model.DeletionGuardMode.fromStored(null)
        )
        assertEquals(
            com.example.model.DeletionGuardMode.CONFIRM_DIALOG,
            com.example.model.DeletionGuardMode.fromStored("UNKNOWN")
        )
        assertEquals(
            com.example.model.DeletionGuardMode.TOP_UNDO_BANNER,
            com.example.model.DeletionGuardMode.fromStored("TOP_UNDO_BANNER")
        )
    }

    @Test
    fun audioLyricsTagWriterRoundTripsMp3Id3v23AndBareMp3() {
        val sampleLyrics = "[00:01.20]星光洒落在黑胶唱片之上\n[00:05.80]Auralis Lossless Stage"
        val audioPayload = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64.toByte(), 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12)

        // 1. Bare MP3 (no ID3 header) -> prepends ID3v2.4 USLT & preserves exact audio payload
        val bareResult = com.example.data.lyrics.AudioLyricsTagWriter.embedLyrics(
            originalBytes = audioPayload,
            lyricsText = sampleLyrics,
            fileName = "song.mp3",
            mimeType = "audio/mpeg"
        ).getOrThrow()
        assertEquals("MP3", bareResult.formatLabel)
        assertEquals(sampleLyrics, MetadataExtractor.extractEmbeddedLyricsFromBytes(bareResult.patchedBytes))
        assertTrue(
            bareResult.patchedBytes.copyOfRange(
                bareResult.patchedBytes.size - audioPayload.size,
                bareResult.patchedBytes.size
            ).contentEquals(audioPayload)
        )

        // 2. ID3v2.3 MP3 with existing TIT2 frame -> preserves TIT2 + audio payload & updates USLT
        val tit2Payload = byteArrayOf(3) + "Lumen".toByteArray(Charsets.UTF_8)
        val tit2Frame = "TIT2".toByteArray(Charsets.ISO_8859_1) +
            byteArrayOf(0, 0, 0, tit2Payload.size.toByte(), 0, 0) +
            tit2Payload
        val tagSize = tit2Frame.size
        val id3v23Header = byteArrayOf(
            'I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(),
            3, 0, 0,
            ((tagSize ushr 21) and 0x7F).toByte(),
            ((tagSize ushr 14) and 0x7F).toByte(),
            ((tagSize ushr 7) and 0x7F).toByte(),
            (tagSize and 0x7F).toByte()
        )
        val mp3WithId3v23 = id3v23Header + tit2Frame + audioPayload
        val patched23 = com.example.data.lyrics.AudioLyricsTagWriter.embedLyrics(
            originalBytes = mp3WithId3v23,
            lyricsText = sampleLyrics,
            fileName = "lumen.mp3",
            mimeType = "audio/mpeg"
        ).getOrThrow()
        assertEquals(sampleLyrics, MetadataExtractor.extractEmbeddedLyricsFromBytes(patched23.patchedBytes))
        assertTrue(String(patched23.patchedBytes, Charsets.ISO_8859_1).contains("TIT2"))
        assertTrue(
            patched23.patchedBytes.copyOfRange(
                patched23.patchedBytes.size - audioPayload.size,
                patched23.patchedBytes.size
            ).contentEquals(audioPayload)
        )
    }

    @Test
    fun audioLyricsTagWriterRoundTripsFlacVorbisCommentPreservingBlocksAndAudio() {
        val sampleLyrics = "[00:00.50]无损母带 FLAC 内嵌歌词测试\n[00:04.00]Second Line"
        val streamInfoPayload = ByteArray(34) { (it + 1).toByte() }
        val streamInfoBlock = byteArrayOf(0x00, 0x00, 0x00, 34) + streamInfoPayload

        // Existing VORBIS_COMMENT block (type 4) with TITLE & old LYRICS
        val vendorBytes = "reference libFLAC".toByteArray(Charsets.UTF_8)
        val titleField = "TITLE=流明".toByteArray(Charsets.UTF_8)
        val oldLyricsField = "LYRICS=Old Lyric".toByteArray(Charsets.UTF_8)
        fun le32(v: Int) = byteArrayOf(
            (v and 0xFF).toByte(),
            ((v ushr 8) and 0xFF).toByte(),
            ((v ushr 16) and 0xFF).toByte(),
            ((v ushr 24) and 0xFF).toByte()
        )
        val vcPayload = le32(vendorBytes.size) + vendorBytes +
            le32(2) +
            le32(titleField.size) + titleField +
            le32(oldLyricsField.size) + oldLyricsField
        val vcBlock = byteArrayOf(
            0x04,
            ((vcPayload.size ushr 16) and 0xFF).toByte(),
            ((vcPayload.size ushr 8) and 0xFF).toByte(),
            (vcPayload.size and 0xFF).toByte()
        ) + vcPayload

        // Last metadata block: PICTURE (type 6, isLast = 0x80 -> 0x86)
        val picPayload = byteArrayOf(11, 22, 33, 44, 55, 66)
        val picBlock = byteArrayOf(0x86.toByte(), 0x00, 0x00, picPayload.size.toByte()) + picPayload
        val flacFrames = byteArrayOf(0xFF.toByte(), 0xF8.toByte(), 0x55, 0x66, 0x77, 0x88.toByte())

        val originalFlac = "fLaC".toByteArray(Charsets.ISO_8859_1) + streamInfoBlock + vcBlock + picBlock + flacFrames
        val outcome = com.example.data.lyrics.AudioLyricsTagWriter.embedLyrics(
            originalBytes = originalFlac,
            lyricsText = sampleLyrics,
            fileName = "lumen.flac",
            mimeType = "audio/flac"
        ).getOrThrow()

        assertEquals("FLAC", outcome.formatLabel)
        assertEquals(sampleLyrics, MetadataExtractor.extractEmbeddedLyricsFromBytes(outcome.patchedBytes))
        assertTrue(String(outcome.patchedBytes, Charsets.UTF_8).contains("TITLE=流明"))
        assertFalse(String(outcome.patchedBytes, Charsets.UTF_8).contains("Old Lyric"))
        assertTrue(
            outcome.patchedBytes.copyOfRange(
                outcome.patchedBytes.size - flacFrames.size,
                outcome.patchedBytes.size
            ).contentEquals(flacFrames)
        )
    }

    @Test
    fun audioLyricsTagWriterRoundTripsMp4AndShiftsStcoOffsetsAccurately() {
        fun be32(v: Int) = byteArrayOf(
            ((v ushr 24) and 0xFF).toByte(),
            ((v ushr 16) and 0xFF).toByte(),
            ((v ushr 8) and 0xFF).toByte(),
            (v and 0xFF).toByte()
        )
        fun box(type: String, payload: ByteArray): ByteArray =
            be32(8 + payload.size) + type.toByteArray(Charsets.ISO_8859_1) + payload

        val ftyp = box("ftyp", "M4A ".toByteArray(Charsets.ISO_8859_1) + ByteArray(8))
        val mdatPayload = byteArrayOf(0x10, 0x20, 0x30, 0x40, 0x50, 0x60, 0x70, 0x80.toByte())
        val mdat = box("mdat", mdatPayload)

        // Build moov with trak -> mdia -> minf -> stbl -> stco pointing to mdatPayload start
        // First compute moov size with a placeholder offset, then set exact offset
        fun buildMoov(chunkOffset: Int): ByteArray {
            val stco = box("stco", be32(0) + be32(1) + be32(chunkOffset))
            val stbl = box("stbl", stco)
            val minf = box("minf", stbl)
            val mdia = box("mdia", minf)
            val trak = box("trak", mdia)
            return box("moov", trak)
        }

        val initialMoovSize = buildMoov(0).size
        val initialChunkOffset = ftyp.size + initialMoovSize + 8 // start of mdatPayload
        val originalMp4 = ftyp + buildMoov(initialChunkOffset) + mdat

        val sampleLyrics = "[00:02.00]MP4 精准偏移量重算测试"
        val outcome = com.example.data.lyrics.AudioLyricsTagWriter.embedLyrics(
            originalBytes = originalMp4,
            lyricsText = sampleLyrics,
            fileName = "track.m4a",
            mimeType = "audio/mp4"
        ).getOrThrow()

        assertEquals("MP4/M4A", outcome.formatLabel)
        assertEquals(sampleLyrics, MetadataExtractor.extractEmbeddedLyricsFromBytes(outcome.patchedBytes))

        val delta = outcome.patchedBytes.size - originalMp4.size
        assertTrue(delta > 0)

        // Locate 'stco' box in patched output and verify the chunk offset increased by exact delta
        val patched = outcome.patchedBytes
        var stcoOffsetValue = -1
        for (i in 0 until patched.size - 16) {
            if (patched[i] == 's'.code.toByte() &&
                patched[i + 1] == 't'.code.toByte() &&
                patched[i + 2] == 'c'.code.toByte() &&
                patched[i + 3] == 'o'.code.toByte()
            ) {
                val valPos = i + 12 // 4 type + 4 version/flags + 4 entryCount
                stcoOffsetValue = ((patched[valPos].toInt() and 0xFF) shl 24) or
                    ((patched[valPos + 1].toInt() and 0xFF) shl 16) or
                    ((patched[valPos + 2].toInt() and 0xFF) shl 8) or
                    (patched[valPos + 3].toInt() and 0xFF)
                break
            }
        }
        assertEquals(initialChunkOffset + delta, stcoOffsetValue)
        // Verify that reading at the updated stco offset lands directly on mdatPayload!
        assertTrue(
            patched.copyOfRange(stcoOffsetValue, stcoOffsetValue + mdatPayload.size)
                .contentEquals(mdatPayload)
        )
    }

    @Test
    fun audioLyricsTagWriterSuggestsSanitizedExportFileNames() {
        val track = Track(
            id = "t1",
            contentUri = "content://media/1",
            title = "流明: Part/1",
            artist = "星瞳",
            album = "星·征途",
            durationMs = 200_000L,
            sizeBytes = 10_000_000L,
            folderPath = "Music",
            fileName = "lumen.flac",
            mimeType = "audio/flac",
            codecLabel = "FLAC"
        )
        val (lrcName, _) = com.example.data.lyrics.AudioLyricsTagWriter.suggestExportFileNameAndMime(
            track = track,
            formatName = "LRC",
            rawContent = "[00:01.00]Hello"
        )
        assertEquals("流明_ Part_1 - 星瞳.lrc", lrcName)

        val (qrcName, _) = com.example.data.lyrics.AudioLyricsTagWriter.suggestExportFileNameAndMime(
            track = track,
            formatName = "QRC",
            rawContent = "[0,1000]Hello(0,500)"
        )
        assertTrue(qrcName.endsWith(".qrc"))

        val (txtName, txtMime) = com.example.data.lyrics.AudioLyricsTagWriter.suggestExportFileNameAndMime(
            track = track.copy(artist = "未知艺术家"),
            formatName = "PLAIN",
            rawContent = "纯文本歌词"
        )
        assertEquals("流明_ Part_1.txt", txtName)
        assertEquals("text/plain", txtMime)
    }

    @Test
    fun liquidGlassNavDragMathAndLightThemeContrastVerify() {
        // 4 tabs across 400px -> each slot is 100px wide, centers at 50, 150, 250, 350
        assertEquals(0f, com.example.ui.components.computeLiquidNavDragSlot(50f, 400f, 4), 0.001f)
        assertEquals(1f, com.example.ui.components.computeLiquidNavDragSlot(150f, 400f, 4), 0.001f)
        assertEquals(1.5f, com.example.ui.components.computeLiquidNavDragSlot(200f, 400f, 4), 0.001f)
        assertEquals(3f, com.example.ui.components.computeLiquidNavDragSlot(350f, 400f, 4), 0.001f)

        // Elastic rubber-band clamping past left & right edges
        val leftOverscroll = com.example.ui.components.computeLiquidNavDragSlot(-100f, 400f, 4)
        assertTrue(leftOverscroll in -0.16f..0f)
        val rightOverscroll = com.example.ui.components.computeLiquidNavDragSlot(600f, 400f, 4)
        assertTrue(rightOverscroll in 3.0f..3.16f)

        // Discrete target tab mapping
        assertEquals(0, com.example.ui.components.computeLiquidNavTargetIndex(-20f, 400f, 4))
        assertEquals(0, com.example.ui.components.computeLiquidNavTargetIndex(99f, 400f, 4))
        assertEquals(1, com.example.ui.components.computeLiquidNavTargetIndex(100f, 400f, 4))
        assertEquals(2, com.example.ui.components.computeLiquidNavTargetIndex(250f, 400f, 4))
        assertEquals(3, com.example.ui.components.computeLiquidNavTargetIndex(450f, 400f, 4))

        // Liquid Glass is the default nav bar & v1.1.2 is active
        assertEquals(com.example.model.NavBarStyle.FLOATING_GLASS, com.example.model.NavBarStyle.entries.first())
        assertEquals("1.1.2", com.example.model.AppVersionInfo.CURRENT_VERSION)
        assertEquals("1.1.2", com.example.model.AppVersionInfo.RELEASE_NOTES.first().version)

        // Light-mode deep amber-gold must be substantially darker (higher contrast on light canvas) than dark-mode ChampagneGold
        val darkGoldLum = com.example.ui.theme.ChampagneGold.red * 0.299f +
            com.example.ui.theme.ChampagneGold.green * 0.587f +
            com.example.ui.theme.ChampagneGold.blue * 0.114f
        val lightGoldLum = com.example.ui.theme.ChampagneGoldLight.red * 0.299f +
            com.example.ui.theme.ChampagneGoldLight.green * 0.587f +
            com.example.ui.theme.ChampagneGoldLight.blue * 0.114f
        assertTrue("Light gold luminance ($lightGoldLum) should be well below dark gold ($darkGoldLum)", lightGoldLum < 0.50f && lightGoldLum < darkGoldLum - 0.25f)
    }

    @Test
    fun settingsBackupCodecRoundTripsAndRedactsApiKeyByDefault() {
        val original = com.example.data.local.SettingsBackupSnapshot(
            darkTheme = false,
            hapticProfile = com.example.model.HapticProfile.SUBTLE,
            navBarStyle = com.example.model.NavBarStyle.CLASSIC,
            visualEffectsEnhanced = true,
            showLibraryHero = false,
            showGeneralAudioNotice = false,
            enableGeneralAudioMode = true,
            deletionGuardMode = com.example.model.DeletionGuardMode.TOP_UNDO_BANNER,
            scanFilter = com.example.model.ScanFilterConfig(
                minDurationSec = 45,
                maxDurationSec = 900,
                minSizeKb = 750,
                excludedFolders = setOf("WeChat", "Recordings")
            ),
            lyricSettings = LyricSettings(
                fontScale = 1.20f,
                fontWeight = 800,
                activeOnlineSource = LyricSource.QQ_MUSIC,
                enableLyricBlur = true,
                enableImmersiveLyrics = true
            ),
            eqState = com.example.model.EqState(
                enabled = true,
                presetId = "custom_1",
                bandLevelsDb = listOf(3f, 2f, 1f, 0f, -1f, 0f, 1f, 2f, 3f, 4f),
                bassBoostPercent = 35,
                virtualizerPercent = 20
            ),
            customEqPresets = listOf(
                com.example.model.EqPreset(
                    id = "custom_1",
                    name = "深夜爵士",
                    bandLevelsDb = listOf(3f, 2f, 1f, 0f, -1f, 0f, 1f, 2f, 3f, 4f),
                    bassBoostPercent = 35,
                    virtualizerPercent = 20,
                    isCustom = true
                )
            ),
            aiConfig = AiConfig(
                deepSeekApiKey = "sk-secret-test-key-123",
                deepSeekModelId = "deepseek-flash",
                reasoningEffort = ReasoningEffortLevel.HIGH
            ),
            playlistCoverConfigs = mapOf(
                "artist:星瞳" to com.example.model.PlaylistCoverConfig(
                    mode = com.example.model.PlaylistCoverMode.SINGLE_TRACK,
                    trackIds = listOf("track_1")
                )
            ),
            audioBookmarks = mapOf(
                "audio_1" to listOf(
                    com.example.model.AudioBookmark("bm1", 65_000L, "重点片段", 1_700_000_000L)
                )
            )
        )

        // 1. Default export strips API key for privacy
        val sanitizedJson = com.example.data.local.SettingsBackupCodec.encode(
            snapshot = original,
            includeApiKey = false,
            exportedAtMs = 1_760_000_000_000L
        )
        assertFalse(sanitizedJson.contains("sk-secret-test-key-123"))
        val decodedSanitized = com.example.data.local.SettingsBackupCodec.decode(sanitizedJson).getOrThrow()
        assertFalse(decodedSanitized.preview.includesApiKey)
        assertEquals("", decodedSanitized.snapshot.aiConfig.deepSeekApiKey)
        assertFalse(decodedSanitized.snapshot.darkTheme)
        assertEquals(com.example.model.NavBarStyle.CLASSIC, decodedSanitized.snapshot.navBarStyle)
        assertEquals(com.example.model.DeletionGuardMode.TOP_UNDO_BANNER, decodedSanitized.snapshot.deletionGuardMode)
        assertEquals(45, decodedSanitized.snapshot.scanFilter.minDurationSec)
        assertEquals(900, decodedSanitized.snapshot.scanFilter.maxDurationSec)
        assertEquals(800, decodedSanitized.snapshot.lyricSettings.fontWeight)
        assertEquals(1, decodedSanitized.preview.customEqPresetCount)
        assertEquals(1, decodedSanitized.preview.playlistCoverCount)
        assertEquals(1, decodedSanitized.preview.bookmarkCount)

        // 2. Opt-in export retains API key
        val fullJson = com.example.data.local.SettingsBackupCodec.encode(
            snapshot = original,
            includeApiKey = true,
            exportedAtMs = 1_760_000_000_000L
        )
        val decodedFull = com.example.data.local.SettingsBackupCodec.decode(fullJson).getOrThrow()
        assertTrue(decodedFull.preview.includesApiKey)
        assertEquals("sk-secret-test-key-123", decodedFull.snapshot.aiConfig.deepSeekApiKey)

        // 3. Invalid / unrelated JSON fails cleanly
        assertTrue(com.example.data.local.SettingsBackupCodec.decode("""{"hello":"world"}""").isFailure)
        assertTrue(com.example.data.local.SettingsBackupCodec.decode("not json").isFailure)
    }

    @Test
    fun lyricInterludeDetectorHandlesIntroExplicitMarkersAndLongLrcGapsDynamically() {
        val rawLrcWithBlankMarker = """
            [00:12.00]把星子放入眸
            [00:16.00]
            [00:30.00]我是只化身孤岛的蓝鲸
            [00:34.00]有着最巨大的身影
        """.trimIndent()

        val doc = com.example.data.lyrics.LyricParser.parse(
            rawInput = rawLrcWithBlankMarker,
            enableSimulatedWordByWord = false
        )
        assertEquals(3, doc.lines.size)
        assertEquals(16_000L, doc.lines[0].endMs)

        // 1. Intro (0ms..12000ms) -> active intro slot (-1)
        val intro = com.example.ui.components.detectActiveLyricInterlude(doc.lines, 6_000L, true)
        assertEquals(-1, intro?.afterLineIndex)
        assertEquals(0.5f, intro!!.progressAt(6_000L), 0.01f)

        // 2. While singing line 0 (12000ms..16000ms) -> NO interlude dots
        assertNull(com.example.ui.components.detectActiveLyricInterlude(doc.lines, 14_000L, true))

        // 3. During instrumental interlude (16000ms..30000ms) -> active interlude after line 0
        val interlude = com.example.ui.components.detectActiveLyricInterlude(doc.lines, 23_000L, true)
        assertEquals(0, interlude?.afterLineIndex)
        assertEquals(0.5f, interlude!!.progressAt(23_000L), 0.01f)

        // 4. Short normal vocal gap between line 1 (30s) and line 2 (34s) -> NO interlude dots
        assertNull(com.example.ui.components.detectActiveLyricInterlude(doc.lines, 32_500L, true))
    }

    @Test
    fun breathingDotVisualsSweepByOpacityAndLockTargetSizeOnceCompleted() {
        // At 50% interlude progress (matching user reference):
        // - Dot 0 (0..33%): fully swept -> full opacity 1.0, locked at target scale 1.0 across different breath phases
        val dot0PhaseA = com.example.ui.components.computeBreathingDotVisuals(0.50f, 0f, 0)
        val dot0PhaseB = com.example.ui.components.computeBreathingDotVisuals(0.50f, 2.1f, 0)
        assertTrue(dot0PhaseA.isLocked)
        assertEquals(1.0f, dot0PhaseA.alpha, 0.001f)
        assertEquals(1.0f, dot0PhaseA.scale, 0.001f)
        assertEquals(1.0f, dot0PhaseB.scale, 0.001f)

        // - Dot 1 (33..66%): mid-transition -> intermediate uniform alpha (between dim 0.28 and bright 1.0), still alive
        val dot1Mid = com.example.ui.components.computeBreathingDotVisuals(0.50f, 0f, 1)
        assertFalse(dot1Mid.isLocked)
        assertTrue("Mid dot alpha (${dot1Mid.alpha}) should be smoothly transitioning", dot1Mid.alpha in 0.50f..0.78f)

        // - Dot 2 (66..100%): unswept -> base dim translucent alpha (~0.28), actively breathing in size as phase advances
        val dot2Trough = com.example.ui.components.computeBreathingDotVisuals(0.50f, 0.0f, 2)
        val dot2Peak = com.example.ui.components.computeBreathingDotVisuals(0.50f, 3.14159f, 2)
        assertFalse(dot2Trough.isLocked)
        assertEquals(0.28f, dot2Trough.alpha, 0.001f)
        assertEquals(0.28f, dot2Peak.alpha, 0.001f)
        assertTrue(
            "Unswept dot must visibly breathe in size across phases (${dot2Trough.scale} vs ${dot2Peak.scale})",
            kotlin.math.abs(dot2Peak.scale - dot2Trough.scale) > 0.12f
        )
    }

    @Test
    fun playbackSpeedAllowsUpTo3xAndFormatsGeneralAudioSpeedPillsCleanly() {
        assertEquals(0.5f, com.example.playback.clampPlaybackSpeed(0.2f), 0.001f)
        assertEquals(2.5f, com.example.playback.clampPlaybackSpeed(2.5f), 0.001f)
        assertEquals(3.0f, com.example.playback.clampPlaybackSpeed(3.0f), 0.001f)
        assertEquals(3.0f, com.example.playback.clampPlaybackSpeed(4.0f), 0.001f)

        assertEquals("1.0x", com.example.playback.formatPlaybackSpeedLabel(1.0f))
        assertEquals("1.25x", com.example.playback.formatPlaybackSpeedLabel(1.25f))
        assertEquals("2.5x", com.example.playback.formatPlaybackSpeedLabel(2.5f))
        assertEquals("3.0x", com.example.playback.formatPlaybackSpeedLabel(3.0f))
    }

    @Test
    fun smartAudioTransitionMathHandlesEqualPowerCrossfadeAutoMixAndSpokenAudioSafety() {
        fun sampleTrack(id: String, album: String, artist: String, general: Boolean = false) = Track(
            id = id,
            contentUri = "content://media/$id",
            title = "Track $id",
            artist = artist,
            album = album,
            durationMs = 240_000L,
            sizeBytes = 15_000_000L,
            folderPath = "Music",
            fileName = "$id.flac",
            mimeType = "audio/flac",
            codecLabel = "FLAC",
            isGeneralAudio = general
        )

        val albumA1 = sampleTrack("a1", "Midnight Studio", "Auralis")
        val albumA2 = sampleTrack("a2", "Midnight Studio", "Auralis")
        val albumB1 = sampleTrack("b1", "Neon Horizon", "Starlight")
        val podcast = sampleTrack("p1", "Tech Talk", "Host", general = true)

        // 1. AutoMix shortens transition for consecutive same-album tracks, uses full blend across albums
        val autoMixCfg = com.example.model.AudioTransitionConfig(
            mode = com.example.model.AudioTransitionMode.AUTOMIX,
            durationMs = 6000,
            fadeOnManualSkip = true
        )
        val sameAlbumRes = com.example.playback.resolveEffectiveTransition(autoMixCfg, albumA1, albumA2, isManualSkip = false)
        assertEquals(com.example.model.AudioTransitionMode.AUTOMIX, sameAlbumRes.mode)
        assertEquals(1600L, sameAlbumRes.durationMs)

        val crossAlbumRes = com.example.playback.resolveEffectiveTransition(autoMixCfg, albumA1, albumB1, isManualSkip = false)
        assertEquals(com.example.model.AudioTransitionMode.AUTOMIX, crossAlbumRes.mode)
        assertEquals(6000L, crossAlbumRes.durationMs)

        // 2. Spoken General Audio automatically degrades overlap to Smooth Fade (no voice overlap)
        val spokenRes = com.example.playback.resolveEffectiveTransition(autoMixCfg, podcast, albumB1, isManualSkip = false)
        assertEquals(com.example.model.AudioTransitionMode.SMOOTH_FADE, spokenRes.mode)
        assertTrue(spokenRes.durationMs <= 900L)

        // 3. Equal-power Crossfade maintains constant acoustic energy (out^2 + in^2 ~= 1.0)
        for (p in listOf(0.0f, 0.25f, 0.5f, 0.75f, 1.0f)) {
            val g = com.example.playback.computeTransitionGains(com.example.model.AudioTransitionMode.CROSSFADE, p)
            val energy = g.outgoingGain * g.outgoingGain + g.incomingGain * g.incomingGain
            assertEquals(1.0f, energy, 0.005f)
        }
    }

    @Test
    fun archivedTrackHistoryPreservesAndAutoRestoresPlayStatsAfterClearingLibrary() {
        val playedTrack = Track(
            id = "ms_101",
            contentUri = "content://media/101",
            title = "流明 (Lumen)",
            artist = "星瞳",
            album = "星·征途",
            durationMs = 215_000L,
            sizeBytes = 25_000_000L,
            folderPath = "Music",
            fileName = "lumen.flac",
            mimeType = "audio/flac",
            codecLabel = "FLAC",
            isFavorite = true,
            playCount = 19,
            lastPlayedAt = 1_760_123_456L
        )
        val merged = com.example.data.local.PreferencesRepository.mergeArchivedTrackRecords(emptyList(), listOf(playedTrack))
        val encoded = com.example.data.local.PreferencesRepository.serializeArchivedTrackRecords(merged)
        val decoded = com.example.data.local.PreferencesRepository.parseArchivedTrackRecords(encoded)
        assertEquals(1, decoded.size)

        // Re-import the same audio file later (even with a brand new SAF content ID!)
        val reimportedFresh = playedTrack.copy(
            id = "saf_new_999",
            contentUri = "content://document/999",
            isFavorite = false,
            playCount = 0,
            lastPlayedAt = 0L
        )
        val restored = com.example.data.local.PreferencesRepository.applyArchivedRecordsToTracks(
            listOf(reimportedFresh),
            decoded
        ).single()

        assertTrue(restored.isFavorite)
        assertEquals(19, restored.playCount)
        assertEquals(1_760_123_456L, restored.lastPlayedAt)
    }

    @Test
    fun elasticLyricWaveAmplifiesCascadeImpulseStretchAndBounce() {
        val standard = com.example.ui.components.resolveLyricWavePhysics(
            enableElasticWave = false,
            isActive = true,
            lineIndex = 4,
            activeIndex = 4,
            distanceFromActive = 0
        )
        val elastic = com.example.ui.components.resolveLyricWavePhysics(
            enableElasticWave = true,
            isActive = true,
            lineIndex = 4,
            activeIndex = 4,
            distanceFromActive = 0
        )
        assertTrue(elastic.impulseDp > standard.impulseDp * 2f)
        assertTrue(elastic.stretchImpulseY > 1.10f)
        assertEquals(1.0f, standard.stretchImpulseY, 0.001f)
        assertTrue(elastic.dampingRatio < standard.dampingRatio)
        assertTrue(elastic.maxDistance > standard.maxDistance)
        assertTrue(elastic.activeScale > standard.activeScale)

        // Safe unscaled width fraction guarantees 1.08x Elastic Wave scaling never exceeds right margin
        val safeFraction = com.example.ui.components.resolveSafeLyricRowWidthFraction(elastic.activeScale)
        assertTrue(safeFraction * elastic.activeScale < 1.0f)
        assertTrue(safeFraction >= 0.88f)
    }

    @Test
    fun crossfadePreArmWindowActivatesBeforeTriggerForCrossfadeAndAutoMixOnly() {
        val triggerMs = 4_000L
        val trackDurMs = 210_000L
        // 1.5s before trigger window -> should pre-arm
        assertTrue(
            com.example.playback.shouldPreArmCrossfadeTail(
                mode = com.example.model.AudioTransitionMode.CROSSFADE,
                remainingMs = 5_500L,
                triggerWindowMs = triggerMs,
                trackDurationMs = trackDurMs
            )
        )
        assertTrue(
            com.example.playback.shouldPreArmCrossfadeTail(
                mode = com.example.model.AudioTransitionMode.AUTOMIX,
                remainingMs = 5_000L,
                triggerWindowMs = triggerMs,
                trackDurationMs = trackDurMs
            )
        )
        // Too early (10s remaining) -> do not pre-arm yet
        assertFalse(
            com.example.playback.shouldPreArmCrossfadeTail(
                mode = com.example.model.AudioTransitionMode.CROSSFADE,
                remainingMs = 10_000L,
                triggerWindowMs = triggerMs,
                trackDurationMs = trackDurMs
            )
        )
        // Non-overlapping modes never pre-arm a dual-stream tail player
        assertFalse(
            com.example.playback.shouldPreArmCrossfadeTail(
                mode = com.example.model.AudioTransitionMode.SMOOTH_FADE,
                remainingMs = 5_000L,
                triggerWindowMs = triggerMs,
                trackDurationMs = trackDurMs
            )
        )
        assertFalse(
            com.example.playback.shouldPreArmCrossfadeTail(
                mode = com.example.model.AudioTransitionMode.GAPLESS,
                remainingMs = 5_000L,
                triggerWindowMs = triggerMs,
                trackDurationMs = trackDurMs
            )
        )

        // Dual-Deck fade duration clamps cleanly before outgoing EOF without ever dropping below floor
        assertEquals(4_000L, com.example.playback.computeDualDeckFadeDurationMs(4_000L, 6_000L))
        assertEquals(2_940L, com.example.playback.computeDualDeckFadeDurationMs(4_000L, 3_000L))
        assertEquals(4_000L, com.example.playback.computeDualDeckFadeDurationMs(4_000L, null))
        assertEquals(280L, com.example.playback.computeDualDeckFadeDurationMs(4_000L, 200L))
    }

    @Test
    fun lyricBridgeExtractsVocalBoundariesSkipsIntroOutroAndDefaultsManualSkipOff() {
        // 1. fadeOnManualSkip defaults to false so manual Next/Prev clicks are instant by default
        val defaultCfg = com.example.model.AudioTransitionConfig()
        assertFalse(defaultCfg.fadeOnManualSkip)
        val bridgeDefault = com.example.model.AudioTransitionConfig(
            mode = com.example.model.AudioTransitionMode.LYRIC_BRIDGE,
            durationMs = 3_500
        )
        assertFalse(bridgeDefault.fadeOnManualSkip)
        val manualSkipResolved = com.example.playback.resolveEffectiveTransition(
            config = bridgeDefault,
            outgoing = null,
            incoming = null,
            isManualSkip = true
        )
        assertEquals(com.example.model.AudioTransitionMode.GAPLESS, manualSkipResolved.mode)

        // 2. Credit/header filtering + globalOffsetMs adjustment
        val songALrc = """
            [00:00.00]光年之外 - G.E.M.邓紫棋
            [00:01.00]作词：G.E.M.邓紫棋
            [00:02.00]作曲：G.E.M.邓紫棋
            [00:18.50]感受停在我发端的指尖
            [02:10.00]缘分让我们相遇乱世以外
            [03:18.00]命运却要我们危难中相爱
            [03:23.00]
        """.trimIndent()
        val songBLrc = """
            [00:00.50]制作人：张亚东
            [00:25.00]第一句真正唱出的歌词
            [01:40.00]副歌继续推进
            [03:10.00]最后一句余音绕梁
        """.trimIndent()

        val docA = LyricParser.parse(songALrc, sourceLabel = "LRC", enableSimulatedWordByWord = false)
        val docB = LyricParser.parse(songBLrc, sourceLabel = "LRC", enableSimulatedWordByWord = false)
        val winA = com.example.playback.extractVocalLyricWindow(docA, trackDurationMs = 240_000L)
        val winB = com.example.playback.extractVocalLyricWindow(docB, trackDurationMs = 230_000L)

        assertNotNull(winA)
        assertNotNull(winB)
        assertEquals(18_500L, winA!!.firstVocalStartMs)
        assertEquals(203_000L, winA.lastVocalEndMs)
        assertEquals(25_000L, winB!!.firstVocalStartMs)

        // 3. Bridge plan triggers right after Song A's last vocal line and cues Song B just before its first vocal line
        val plan = com.example.playback.computeLyricBridgePlan(
            outgoingWindow = winA,
            incomingWindow = winB,
            outgoingDurationMs = 240_000L,
            incomingDurationMs = 230_000L,
            configuredDurationMs = 3_500L
        )
        assertNotNull(plan)
        assertEquals(203_350L, plan!!.triggerPosMs)
        assertEquals(3_500L, plan.fadeDurationMs)
        // Incoming cue lands ~2.73s before the 25.0s first vocal line
        assertTrue(plan.incomingStartPosMs in 21_500L..23_500L)

        // 4. Plain unsynced lyrics or missing lyrics return null so engine degrades cleanly to AutoMix
        val plainDoc = LyricParser.parse("第一行纯文本\n第二行纯文本", sourceLabel = "PLAIN", enableSimulatedWordByWord = false)
        assertNull(com.example.playback.extractVocalLyricWindow(plainDoc, trackDurationMs = 200_000L))
        assertNull(
            com.example.playback.computeLyricBridgePlan(
                outgoingWindow = winA,
                incomingWindow = null,
                outgoingDurationMs = 240_000L,
                incomingDurationMs = 230_000L,
                configuredDurationMs = 3_500L
            )
        )

        // 5. Lyric Bridge gain curve maintains constant equal-power acoustic energy
        for (p in listOf(0.0f, 0.25f, 0.5f, 0.75f, 1.0f)) {
            val g = com.example.playback.computeTransitionGains(com.example.model.AudioTransitionMode.LYRIC_BRIDGE, p)
            val energy = g.outgoingGain * g.outgoingGain + g.incomingGain * g.incomingGain
            assertEquals(1.0f, energy, 0.005f)
        }
        assertTrue(
            com.example.playback.shouldPreArmCrossfadeTail(
                mode = com.example.model.AudioTransitionMode.LYRIC_BRIDGE,
                remainingMs = 5_000L,
                triggerWindowMs = 3_500L,
                trackDurationMs = 210_000L
            )
        )
    }

    @Test
    fun transitionModesExposeReorderedPrimaryAndCollapsedSecondaryLists() {
        assertEquals(
            listOf(
                com.example.model.AudioTransitionMode.GAPLESS,
                com.example.model.AudioTransitionMode.CROSSFADE,
                com.example.model.AudioTransitionMode.AUTOMIX,
                com.example.model.AudioTransitionMode.LYRIC_BRIDGE
            ),
            com.example.model.AudioTransitionMode.primaryModes
        )
        assertEquals(
            listOf(
                com.example.model.AudioTransitionMode.SMOOTH_FADE,
                com.example.model.AudioTransitionMode.VINYL_BRAKE
            ),
            com.example.model.AudioTransitionMode.secondaryModes
        )
        assertTrue(com.example.model.AudioTransitionMode.SMOOTH_FADE.isSecondary)
        assertTrue(com.example.model.AudioTransitionMode.VINYL_BRAKE.isSecondary)
        assertFalse(com.example.model.AudioTransitionMode.CROSSFADE.isSecondary)
    }

    @Test
    fun smartLibrarySorterBalancesAffinityAntiFatigueDiversityAndDynamicRefresh() {
        val now = 1_770_000_000_000L
        fun makeTrack(
            id: String,
            artist: String,
            favorite: Boolean = false,
            playCount: Int = 0,
            lastPlayedAt: Long = 0L,
            dateAddedSec: Long = (now / 1000L) - 30 * 86_400L,
            isHiRes: Boolean = false
        ) = Track(
            id = id,
            contentUri = "content://media/$id",
            title = "Track $id",
            artist = artist,
            album = "Album $id",
            durationMs = 210_000L,
            sizeBytes = 12_000_000L,
            folderPath = "Music",
            fileName = "$id.flac",
            mimeType = "audio/flac",
            codecLabel = "FLAC",
            isFavorite = favorite,
            playCount = playCount,
            lastPlayedAt = lastPlayedAt,
            dateAddedSec = dateAddedSec,
            isLossless = true,
            isHiRes = isHiRes
        )

        val tracks = listOf(
            makeTrack("fav_rediscover", "Artist A", favorite = true, playCount = 12, lastPlayedAt = now - 5L * 86_400_000L, isHiRes = true),
            makeTrack("fav_just_played", "Artist B", favorite = true, playCount = 12, lastPlayedAt = now - 5L * 60_000L),
            makeTrack("a2", "Artist A", favorite = true, playCount = 10, lastPlayedAt = now - 4L * 86_400_000L),
            makeTrack("c1", "Artist C", favorite = false, playCount = 3, lastPlayedAt = now - 6L * 86_400_000L),
            makeTrack("d1", "Artist D", favorite = false, playCount = 1, lastPlayedAt = 0L, dateAddedSec = (now / 1000L) - 86_400L),
            makeTrack("e1", "Artist E", favorite = false, playCount = 0, lastPlayedAt = 0L)
        )

        val sortedSeed1 = com.example.model.SmartLibrarySorter.sort(tracks, sessionSeed = 101L, nowMs = now)
        val sortedSeed1Repeat = com.example.model.SmartLibrarySorter.sort(tracks, sessionSeed = 101L, nowMs = now)
        assertEquals(sortedSeed1.map { it.id }, sortedSeed1Repeat.map { it.id })
        assertEquals(tracks.size, sortedSeed1.size)

        // Favorite rediscovered track should outrank the track played 5 minutes ago (anti-fatigue cooldown)
        val idxRediscover = sortedSeed1.indexOfFirst { it.id == "fav_rediscover" }
        val idxJustPlayed = sortedSeed1.indexOfFirst { it.id == "fav_just_played" }
        assertTrue("Expected rediscovered favorite ($idxRediscover) ahead of just-played ($idxJustPlayed)", idxRediscover < idxJustPlayed)

        // Different session seeds produce dynamic re-orderings across a larger homogeneous pool
        val pool = (1..12).map { i -> makeTrack("p$i", "Artist $i", favorite = i % 3 == 0, playCount = i % 4) }
        val orderA = com.example.model.SmartLibrarySorter.sort(pool, sessionSeed = 11L, nowMs = now).map { it.id }
        val orderB = com.example.model.SmartLibrarySorter.sort(pool, sessionSeed = 999_999L, nowMs = now).map { it.id }
        assertTrue("Smart sort should refresh dynamically when sessionSeed changes", orderA != orderB)
    }

    @Test
    fun trackMetadataOverrideRoundTripsAndAppliesCleanly() {
        val originalTrack = Track(
            id = "t_meta_1",
            contentUri = "content://media/meta1",
            title = "01_raw_filename",
            artist = "未知艺术家",
            album = "未知专辑",
            durationMs = 200_000L,
            sizeBytes = 10_000_000L,
            folderPath = "Music",
            fileName = "01_raw_filename.flac",
            mimeType = "audio/flac",
            codecLabel = "FLAC",
            artworkPath = "/cache/orig.jpg",
            albumArtUri = "content://orig/art"
        )
        val overrides = mapOf(
            "t_meta_1" to com.example.model.TrackMetadataOverride(
                trackId = "t_meta_1",
                title = "流明 (Lumen)",
                artist = "星瞳",
                album = "星·征途",
                customArtworkPath = "/files/custom_covers/custom_t_meta_1.jpg",
                originalTitle = originalTrack.title,
                originalArtist = originalTrack.artist,
                originalAlbum = originalTrack.album,
                originalArtworkPath = originalTrack.artworkPath,
                originalAlbumArtUri = originalTrack.albumArtUri
            )
        )
        val encoded = com.example.data.local.PreferencesRepository.serializeTrackMetadataOverridesJson(overrides)
        val decoded = com.example.data.local.PreferencesRepository.parseTrackMetadataOverridesJson(encoded)
        assertEquals(1, decoded.size)
        val restoredOverride = decoded["t_meta_1"]!!
        assertEquals("流明 (Lumen)", restoredOverride.title)
        assertEquals("星瞳", restoredOverride.artist)
        assertEquals("/files/custom_covers/custom_t_meta_1.jpg", restoredOverride.customArtworkPath)
        assertEquals("01_raw_filename", restoredOverride.originalTitle)

        val applied = com.example.data.local.PreferencesRepository.applyMetadataOverridesToTracks(
            listOf(originalTrack),
            decoded
        ).single()
        assertEquals("流明 (Lumen)", applied.title)
        assertEquals("星瞳", applied.artist)
        assertEquals("星·征途", applied.album)
        assertEquals("/files/custom_covers/custom_t_meta_1.jpg", applied.artworkPath)
        assertNull(applied.albumArtUri)

        // Artwork cache key stays deterministic for the same model and decode bucket
        val k1 = com.example.ui.components.buildTrackArtworkCacheKey("/cache/cover.jpg", null, 256)
        val k2 = com.example.ui.components.buildTrackArtworkCacheKey("/cache/cover.jpg", null, 256)
        val kHi = com.example.ui.components.buildTrackArtworkCacheKey("/cache/cover.jpg", null, 768)
        assertEquals(k1, k2)
        assertTrue(k1 != kHi)
    }

    @Test
    fun scanFilterSupportsLowerAndUpperDurationBoundsAndRomGuidesMatchChineseVendors() {
        val bounded = com.example.model.ScanFilterConfig(
            minDurationSec = 30,
            maxDurationSec = 600
        )
        assertFalse(bounded.matchesDurationMs(25_000L))
        assertTrue(bounded.matchesDurationMs(30_000L))
        assertTrue(bounded.matchesDurationMs(240_000L))
        assertTrue(bounded.matchesDurationMs(600_000L))
        assertFalse(bounded.matchesDurationMs(605_000L))
        assertTrue(bounded.matchesDurationMs(0L))
        assertEquals("30秒 – 10分钟", bounded.formatDurationRangeLabel())
        assertEquals("30秒~10分钟", bounded.formatDurationSummaryShort())

        // Unlimited upper bound (0) accepts long tracks
        val openUpper = com.example.model.ScanFilterConfig(minDurationSec = 45, maxDurationSec = 0)
        assertFalse(openUpper.matchesDurationMs(40_000L))
        assertTrue(openUpper.matchesDurationMs(3_600_000L))
        assertEquals("≥45秒", openUpper.formatDurationSummaryShort())

        // Normalization enforces maxDurationSec >= minDurationSec + 15 when enabled
        val inverted = com.example.model.ScanFilterConfig(minDurationSec = 120, maxDurationSec = 90).normalized()
        assertTrue(inverted.maxDurationSec >= inverted.minDurationSec + 15)

        // Chinese ROM default audio player guides accurately map major OEM brands
        val colorOs = com.example.util.DefaultAudioPlayerHelper.detectDeviceRomGuide("OnePlus", "OnePlus")
        assertTrue(colorOs.romDisplayName.contains("ColorOS"))
        val hyperOs = com.example.util.DefaultAudioPlayerHelper.detectDeviceRomGuide("Xiaomi", "Redmi")
        assertTrue(hyperOs.romDisplayName.contains("澎湃OS"))
        val harmony = com.example.util.DefaultAudioPlayerHelper.detectDeviceRomGuide("HUAWEI", "HUAWEI")
        assertTrue(harmony.romDisplayName.contains("鸿蒙"))
        val originOs = com.example.util.DefaultAudioPlayerHelper.detectDeviceRomGuide("vivo", "iQOO")
        assertTrue(originOs.romDisplayName.contains("OriginOS"))
    }

    @Test
    fun strictScanFilterUsesAndLogicForEmbeddedCoverAndValidatesArtworkBytesAndDemotion() {
        // 1. Strict AND: checking requireAlbumOrArt strictly requires real artwork (album/artist alone NEVER pass)
        val requireCoverOnly = com.example.model.ScanFilterConfig(requireAlbumOrArt = true)
        assertFalse(
            "Coverless track with valid artist & folder-derived album MUST fail when requireAlbumOrArt is true",
            requireCoverOnly.passesStrictCriteria(hasAnyMeta = true, hasArtist = true, hasRealArtwork = false)
        )
        assertTrue(
            requireCoverOnly.passesStrictCriteria(hasAnyMeta = true, hasArtist = false, hasRealArtwork = true)
        )

        // 2. Strict AND across all three switches: every checked condition must hold simultaneously
        val requireAll = com.example.model.ScanFilterConfig(
            requireMetadata = true,
            requireArtist = true,
            requireAlbumOrArt = true
        )
        assertFalse(requireAll.passesStrictCriteria(hasAnyMeta = true, hasArtist = true, hasRealArtwork = false))
        assertFalse(requireAll.passesStrictCriteria(hasAnyMeta = true, hasArtist = false, hasRealArtwork = true))
        assertFalse(requireAll.passesStrictCriteria(hasAnyMeta = false, hasArtist = true, hasRealArtwork = true))
        assertTrue(requireAll.passesStrictCriteria(hasAnyMeta = true, hasArtist = true, hasRealArtwork = true))

        // 3. Artwork byte validation accepts genuine JPEG/PNG headers and rejects empty/corrupt APIC garbage
        val validJpeg = ByteArray(128).also {
            it[0] = 0xFF.toByte(); it[1] = 0xD8.toByte(); it[2] = 0xFF.toByte()
        }
        val validPng = ByteArray(128).also {
            it[0] = 0x89.toByte(); it[1] = 0x50; it[2] = 0x4E; it[3] = 0x47
        }
        val corruptBytes = ByteArray(128) { 0x00 }
        val tinyJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
        assertTrue(MetadataExtractor.isValidArtworkBytes(validJpeg))
        assertTrue(MetadataExtractor.isValidArtworkBytes(validPng))
        assertFalse(MetadataExtractor.isValidArtworkBytes(corruptBytes))
        assertFalse(MetadataExtractor.isValidArtworkBytes(tinyJpeg))
        assertFalse(MetadataExtractor.isValidArtworkBytes(null))

        // 4. TrackDeduplicator with syncGeneralAudioZone = true demotes existing coverless music track to general audio
        val existingCoverlessMusic = Track(
            id = "ms_42",
            contentUri = "content://media/42",
            title = "No Cover Song",
            artist = "Artist",
            album = "Download",
            durationMs = 190_000L,
            sizeBytes = 4_000_000L,
            folderPath = "Download",
            fileName = "nocover.mp3",
            mimeType = "audio/mpeg",
            codecLabel = "MP3",
            artworkPath = null,
            isGeneralAudio = false
        )
        val rescannedDemoted = existingCoverlessMusic.copy(isGeneralAudio = true)
        val syncedAnalysis = com.example.data.scanner.TrackDeduplicator.analyzeImportCandidates(
            incoming = listOf(rescannedDemoted),
            existing = listOf(existingCoverlessMusic),
            syncGeneralAudioZone = true
        )
        assertEquals(1, syncedAnalysis.updatedExistingTracks.size)
        assertTrue(syncedAnalysis.updatedExistingTracks.first().isGeneralAudio)
    }

    @Test
    fun v103DefaultsAndAutoPreampHeadroomPreventClipping() {
        // 1. Visual effects & crossfade defaults (elastic lyric bounce changed to default OFF in v1.1.0)
        assertTrue(com.example.data.local.SettingsBackupSnapshot().visualEffectsEnhanced)
        assertFalse(LyricSettings().enableElasticLyricWave)
        val defaultTransition = com.example.model.AudioTransitionConfig()
        assertEquals(com.example.model.AudioTransitionMode.CROSSFADE, defaultTransition.mode)
        assertEquals(5000, defaultTransition.durationMs)
        assertEquals(
            com.example.model.AudioTransitionMode.CROSSFADE,
            com.example.model.AudioTransitionMode.fromStored(null)
        )

        // 2. Auto preamp headroom stays 0 dB for flat EQ and attenuates safely for boosted bands
        assertEquals(
            0f,
            com.example.playback.computeAutoPreampHeadroomDb(List(EQ_BAND_COUNT) { 0f }, 0),
            0.001f
        )
        val boostedHeadroom = com.example.playback.computeAutoPreampHeadroomDb(
            listOf(6.5f, 5.5f, 4.0f, 2.0f, 0f, -0.5f, 0.5f, 1.5f, 2.0f, 2.0f),
            bassBoostPercent = 55
        )
        assertTrue("Boosted EQ must apply negative headroom ($boostedHeadroom)", boostedHeadroom in -7.5f..-4.0f)

        val extremeHeadroom = com.example.playback.computeAutoPreampHeadroomDb(
            List(EQ_BAND_COUNT) { 12f },
            bassBoostPercent = 100
        )
        assertEquals(-9.8f, extremeHeadroom, 0.01f)
    }

    @Test
    fun v110DuplicateZoneSplitClearsActiveConflicts() {
        fun sample(id: String, codec: String, lossless: Boolean, bitrate: Int, isGeneral: Boolean) = Track(
            id = id,
            contentUri = "content://media/$id",
            title = "雪中的心愿",
            artist = "星瞳",
            album = "冬日辑",
            durationMs = 215_000L,
            sizeBytes = if (lossless) 54_000_000L else 4_800_000L,
            folderPath = "Music",
            fileName = "wish.$codec",
            mimeType = if (lossless) "audio/flac" else "audio/mpeg",
            codecLabel = codec,
            bitrateKbps = bitrate,
            sampleRateHz = if (lossless) 96000 else 44100,
            bitDepth = if (lossless) 24 else 16,
            isLossless = lossless,
            isHiRes = lossless,
            isGeneralAudio = isGeneral
        )

        val flacMusic = sample("f1", "FLAC", true, 2100, isGeneral = false)
        val mp3Music = sample("m1", "MP3", false, 320, isGeneral = false)
        val mp3Demoted = mp3Music.copy(isGeneralAudio = true)

        // Before split: both in Music Zone -> active conflict
        val beforeSplit = com.example.data.scanner.TrackDeduplicator.detectLibraryDuplicates(listOf(flacMusic, mp3Music))
        assertEquals(1, beforeSplit.size)
        assertTrue(com.example.data.scanner.TrackDeduplicator.detectZoneSplitGroups(listOf(flacMusic, mp3Music)).isEmpty())

        // After "高质留音乐区，其余转普通音频区": 0 active conflicts, 1 resolved split group
        val afterSplit = com.example.data.scanner.TrackDeduplicator.detectLibraryDuplicates(listOf(flacMusic, mp3Demoted))
        assertTrue("Split group must NOT remain as an active conflict", afterSplit.isEmpty())
        val splitGroups = com.example.data.scanner.TrackDeduplicator.detectZoneSplitGroups(listOf(flacMusic, mp3Demoted))
        assertEquals(1, splitGroups.size)
        assertTrue(splitGroups.first().isResolvedByZoneSplit)
        assertEquals("f1", splitGroups.first().bestTrack.id)

        // Three copies (2 in Music + 1 in General) -> STILL an active conflict until only 1 remains in Music
        val flacSecond = sample("f2", "FLAC", true, 1411, isGeneral = false)
        val partialSplit = com.example.data.scanner.TrackDeduplicator.detectLibraryDuplicates(listOf(flacMusic, flacSecond, mp3Demoted))
        assertEquals(1, partialSplit.size)
    }

    @Test
    fun v110LyricsBurnVerificationSucceedsEvenWithLargeFlacArtworkPadding() {
        val lyrics = "[00:01.00]第一句歌词\n[00:05.00]第二句歌词"
        // Construct a minimal FLAC with a 600KB PICTURE block (type 6) BEFORE audio stream
        val picPayload = ByteArray(600 * 1024) { 0x11 }
        val streamInfoPayload = ByteArray(34)
        val baos = java.io.ByteArrayOutputStream()
        baos.write("fLaC".toByteArray(Charsets.ISO_8859_1))
        // STREAMINFO (type 0, not last)
        baos.write(0x00)
        baos.write(byteArrayOf(0, 0, 34))
        baos.write(streamInfoPayload)
        // PICTURE (type 6, last)
        val pLen = picPayload.size
        baos.write(0x80 or 6)
        baos.write(byteArrayOf(((pLen ushr 16) and 0xFF).toByte(), ((pLen ushr 8) and 0xFF).toByte(), (pLen and 0xFF).toByte()))
        baos.write(picPayload)
        // Dummy audio frames
        baos.write(ByteArray(64) { 0x55 })

        val outcome = com.example.data.lyrics.AudioLyricsTagWriter.embedLyrics(
            originalBytes = baos.toByteArray(),
            lyricsText = lyrics,
            fileName = "big_art.flac",
            mimeType = "audio/flac"
        ).getOrThrow()
        assertTrue(com.example.data.lyrics.AudioLyricsTagWriter.verifyEmbeddedLyrics(outcome.patchedBytes, lyrics))
        assertFalse(com.example.data.lyrics.AudioLyricsTagWriter.verifyEmbeddedLyrics(outcome.patchedBytes, "wrong lyrics"))

        // Bare MP3 round-trip check
        val bareMp3 = ByteArray(128).also {
            it[0] = 0xFF.toByte(); it[1] = 0xFB.toByte()
        }
        val mp3Out = com.example.data.lyrics.AudioLyricsTagWriter.embedLyrics(
            originalBytes = bareMp3,
            lyricsText = lyrics,
            fileName = "track.mp3",
            mimeType = "audio/mpeg"
        ).getOrThrow()
        assertTrue(com.example.data.lyrics.AudioLyricsTagWriter.verifyEmbeddedLyrics(mp3Out.patchedBytes, lyrics))
    }

    @Test
    fun v110FontCatalogUiPresetsAndBackupRoundTripAreConsistent() {
        assertEquals("1.1.2", com.example.model.AppVersionInfo.CURRENT_VERSION)
        assertTrue(com.example.data.fonts.FontCatalog.isValidFontHeader(byteArrayOf(0x00, 0x01, 0x00, 0x00)))
        assertTrue(com.example.data.fonts.FontCatalog.isValidFontHeader("OTTO".toByteArray()))
        assertFalse(com.example.data.fonts.FontCatalog.isValidFontHeader("<!DO".toByteArray()))

        val css = """
            @font-face {
              font-family: 'Noto Sans SC';
              src: url(https://fonts.gstatic.com/s/notosanssc/v41/test.ttf) format('truetype');
            }
        """.trimIndent()
        assertEquals(
            "https://fonts.gstatic.com/s/notosanssc/v41/test.ttf",
            com.example.data.fonts.FontCatalog.extractFontUrlFromGoogleCss(css)
        )

        val lxgw = com.example.data.fonts.FontCatalog.DOWNLOADABLE_FONTS.first { it.id == "lxgw_wenkai" }
        assertTrue(lxgw.resolveUrl(com.example.model.FontDownloadChannel.GH_PROXY_ORG).startsWith("https://gh-proxy.org/https://raw.githubusercontent.com/"))
        assertTrue(lxgw.resolveUrl(com.example.model.FontDownloadChannel.GH_PROXY_CDN).startsWith("https://cdn.gh-proxy.com/https://raw.githubusercontent.com/"))
        assertTrue(lxgw.resolveUrl(com.example.model.FontDownloadChannel.GH_PROXY_HK).startsWith("https://hk.gh-proxy.com/https://raw.githubusercontent.com/"))
        assertTrue(lxgw.resolveUrl(com.example.model.FontDownloadChannel.FASTLY).contains("fastly.jsdelivr.net"))
        assertTrue(lxgw.resolveUrl(com.example.model.FontDownloadChannel.GITHUB_RAW).contains("raw.githubusercontent.com"))
        assertEquals(
            com.example.model.FontDownloadChannel.GH_PROXY_ORG,
            com.example.model.FontDownloadChannel.fromStored("GCORE")
        )
        assertEquals(
            com.example.model.FontDownloadChannel.GH_PROXY_ORG,
            com.example.model.FontDownloadChannel.fromStored("JSDELIVR")
        )

        val noAi = com.example.model.UiCustomizationConfig.presetNoAi()
        assertTrue(noAi.hideAllAiFeatures)
        assertFalse(noAi.effectiveShowNpTopAi)
        assertFalse(noAi.effectiveShowNpDeckAi)
        assertEquals(com.example.model.UiPreset.NO_AI, noAi.matchingPreset())
        assertEquals(com.example.model.UiPreset.MINIMAL, com.example.model.UiCustomizationConfig.presetMinimal().matchingPreset())
        assertEquals(com.example.model.UiPreset.HIFI, com.example.model.UiCustomizationConfig.presetHiFi().matchingPreset())

        val snapshot = com.example.data.local.SettingsBackupSnapshot(
            fontConfig = com.example.model.FontConfig(
                appFont = com.example.model.FontSelection(
                    sourceType = com.example.model.AppFontSourceType.GOOGLE_ONLINE,
                    fontId = "Noto Sans SC",
                    displayName = "Noto Sans SC"
                ),
                lyricFollowsAppFont = false,
                lyricFont = com.example.model.FontSelection(
                    sourceType = com.example.model.AppFontSourceType.BUILT_IN,
                    fontId = "serif",
                    displayName = "经典衬线体"
                ),
                offlineFallbackFont = com.example.model.FontSelection(
                    sourceType = com.example.model.AppFontSourceType.BUILT_IN,
                    fontId = "system",
                    displayName = "系统默认字体"
                ),
                downloadChannel = com.example.model.FontDownloadChannel.GH_PROXY_HK
            ),
            lyricSettings = LyricSettings(enableSystemMediaLyrics = true),
            uiCustomization = noAi.copy(
                coverTapAction = com.example.model.CoverTapAction.TOGGLE_PLAY_PAUSE,
                showNpSleepTimerPill = false,
                showSettingsEqCard = false
            )
        )
        val encoded = com.example.data.local.SettingsBackupCodec.encode(snapshot)
        val decoded = com.example.data.local.SettingsBackupCodec.decode(encoded).getOrThrow().snapshot
        assertEquals("Noto Sans SC", decoded.fontConfig.appFont.fontId)
        assertFalse(decoded.fontConfig.lyricFollowsAppFont)
        assertEquals("serif", decoded.fontConfig.lyricFont.fontId)
        assertEquals("system", decoded.fontConfig.offlineFallbackFont.fontId)
        assertEquals(com.example.model.FontDownloadChannel.GH_PROXY_HK, decoded.fontConfig.downloadChannel)
        assertEquals(com.example.model.FontDownloadChannel.GH_PROXY_ORG, com.example.model.FontConfig().downloadChannel)
        assertEquals(
            0f,
            com.example.ui.components.resolveOpticalBoldStrokePx(400, 72f, isStaticFont = true),
            0.001f
        )
        assertTrue(
            com.example.ui.components.resolveOpticalBoldStrokePx(800, 72f, isStaticFont = true) >
                com.example.ui.components.resolveOpticalBoldStrokePx(600, 72f, isStaticFont = true)
        )
        assertTrue(decoded.uiCustomization.hideAllAiFeatures)
        assertEquals(com.example.model.CoverTapAction.TOGGLE_PLAY_PAUSE, decoded.uiCustomization.coverTapAction)
        assertFalse(decoded.uiCustomization.showNpSleepTimerPill)
        assertFalse(decoded.uiCustomization.showSettingsEqCard)
        assertTrue(decoded.lyricSettings.enableSystemMediaLyrics)
    }

    @Test
    fun v110AppUpdateManagerParsesReleaseResolvesChannelsAndComparesSemVer() {
        assertTrue(com.example.data.update.AppUpdateManager.compareSemVer("1.1.1", "1.1.0") > 0)
        assertTrue(com.example.data.update.AppUpdateManager.compareSemVer("v1.2.0", "1.1.9") > 0)
        assertEquals(0, com.example.data.update.AppUpdateManager.compareSemVer("v1.1.0", "1.1.0"))
        assertTrue(com.example.data.update.AppUpdateManager.compareSemVer("1.0.3", "1.1.0") < 0)

        val rawUrl = "https://github.com/muge-heng/auralis-player/releases/download/v1.0.3/Auralis-v1.0.3.apk"
        assertEquals(
            "https://gh-proxy.org/$rawUrl",
            com.example.data.update.AppUpdateManager.resolveDownloadUrl(
                rawUrl,
                com.example.data.update.UpdateDownloadChannel.GH_PROXY_ORG
            )
        )
        assertEquals(
            "https://cdn.gh-proxy.com/$rawUrl",
            com.example.data.update.AppUpdateManager.resolveDownloadUrl(
                rawUrl,
                com.example.data.update.UpdateDownloadChannel.GH_PROXY_CDN
            )
        )
        assertEquals(
            "https://hk.gh-proxy.com/$rawUrl",
            com.example.data.update.AppUpdateManager.resolveDownloadUrl(
                rawUrl,
                com.example.data.update.UpdateDownloadChannel.GH_PROXY_HK
            )
        )
        assertEquals(
            rawUrl,
            com.example.data.update.AppUpdateManager.resolveDownloadUrl(
                rawUrl,
                com.example.data.update.UpdateDownloadChannel.GITHUB_DIRECT
            )
        )

        val jsonPayload = """
            [
              {
                "tag_name": "v1.2.0",
                "name": "Auralis v1.2.0",
                "body": "\uFEFF## 更新内容\n- 新增检查更新功能",
                "published_at": "2026-12-23T08:00:00Z",
                "html_url": "https://github.com/muge-heng/auralis-player/releases/tag/v1.2.0",
                "assets": [
                  {
                    "name": "Auralis-v1.2.0.apk",
                    "browser_download_url": "https://github.com/muge-heng/auralis-player/releases/download/v1.2.0/Auralis-v1.2.0.apk",
                    "size": 19500000
                  }
                ]
              }
            ]
        """.trimIndent()
        val parsed = com.example.data.update.AppUpdateManager.parseReleaseJson(jsonPayload)
        assertEquals("v1.2.0", parsed.tagName)
        assertEquals("1.2.0", parsed.versionName)
        assertEquals("Auralis v1.2.0", parsed.title)
        assertFalse(parsed.bodyMarkdown.startsWith("\uFEFF"))
        assertTrue(parsed.bodyMarkdown.contains("新增检查更新功能"))
        assertEquals("Auralis-v1.2.0.apk", parsed.apkAssetName)
        assertEquals(19500000L, parsed.apkSizeBytes)
    }

    @Test
    fun v111SystemMediaLyricDisplayResolvesAfterIdleDelay() {
        val track = Track(
            id = "t1",
            contentUri = "content://media/t1",
            title = "荣耀",
            artist = "余枫",
            album = "荣耀",
            durationMs = 238_000L,
            sizeBytes = 10_000_000L,
            folderPath = "Music",
            fileName = "glory.flac",
            mimeType = "audio/flac",
            codecLabel = "FLAC"
        )
        val doc = LyricParser.parse(
            rawInput = "[00:01.00]黑暗之中等待微光\n[00:05.00]此刻我们并肩奔跑",
            sourceLabel = "test"
        )

        assertNull(
            com.example.playback.resolveSystemMediaLyricDisplay(
                enabled = false,
                isPlaying = true,
                track = track,
                lyrics = doc,
                positionMs = 3_500L,
                continuousPlayElapsedMs = 5_000L
            )
        )
        assertNull(
            com.example.playback.resolveSystemMediaLyricDisplay(
                enabled = true,
                isPlaying = false,
                track = track,
                lyrics = doc,
                positionMs = 3_500L,
                continuousPlayElapsedMs = 5_000L
            )
        )
        assertNull(
            com.example.playback.resolveSystemMediaLyricDisplay(
                enabled = true,
                isPlaying = true,
                track = track,
                lyrics = doc,
                positionMs = 2_500L,
                continuousPlayElapsedMs = 2_900L
            )
        )
        val line1 = com.example.playback.resolveSystemMediaLyricDisplay(
            enabled = true,
            isPlaying = true,
            track = track,
            lyrics = doc,
            positionMs = 3_200L,
            continuousPlayElapsedMs = 3_100L
        )
        assertNotNull(line1)
        assertEquals("黑暗之中等待微光", line1?.title)
        assertEquals("荣耀 - 余枫", line1?.artist)

        val line2 = com.example.playback.resolveSystemMediaLyricDisplay(
            enabled = true,
            isPlaying = true,
            track = track,
            lyrics = doc,
            positionMs = 5_400L,
            continuousPlayElapsedMs = 5_400L
        )
        assertEquals("此刻我们并肩奔跑", line2?.title)
        assertEquals("荣耀 - 余枫", line2?.artist)
    }

    @Test
    fun v111LyricBridgeFiltersDiverseIntroAndOutroCredits() {
        val trickyLrc = """
            [00:00.00]荣耀（Live 版）
            [00:00.50]荣耀 - 余枫
            [00:01.00]词曲 周杰伦
            [00:01.50]编曲 郑楠
            [00:02.00]【制作人】张亚东
            [00:02.40]大提琴独奏：李四
            [00:02.90]Mixed by John Doe
            [00:03.40]吉他 老王
            [00:03.80]星光工作室出品
            [00:19.20]当微风吹过安静的夜晚
            [01:25.00]我们沿着星河的方向奔跑
            [03:05.00]把所有星辰收进眼眸
            [03:11.00]出品：星光唱片
            [03:13.00]未经许可不得翻唱
            [03:14.00]— END —
        """.trimIndent()
        val doc = LyricParser.parse(trickyLrc, sourceLabel = "LRC", enableSimulatedWordByWord = false)
        val win = com.example.playback.extractVocalLyricWindow(
            doc = doc,
            trackDurationMs = 210_000L,
            trackTitle = "荣耀",
            trackArtist = "余枫"
        )
        assertNotNull(win)
        assertEquals(19_200L, win!!.firstVocalStartMs)
        // Last vocal line is at 03:05.00 (185_000ms); bounded by next line (03:11.00 = 191_000ms) -> 191_000ms
        assertEquals(191_000L, win.lastVocalEndMs)
    }

    @Test
    fun v112LyricAnchorFractionWebHtmlMarkdownAndExpandedAssetsWork() {
        assertEquals(0.15f, com.example.ui.components.resolveLyricFocalAnchorFraction(false), 0.001f)
        assertEquals(0.15f, com.example.ui.components.resolveLyricFocalAnchorFraction(true), 0.001f)

        val releaseHtml = """
            <div class="markdown-body my-3">
              <h2>Auralis v1.1.2 (Build 6)</h2>
              <p>更新概览</p>
              <ul>
                <li><strong>核心特性</strong>：支持 <code>HTTP/1.1</code> 与 <a href="https://example.com">详情链接</a>。</li>
              </ul>
            </div></div>
        """.trimIndent()
        val md = com.example.data.update.AppUpdateManager.convertGitHubReleaseHtmlToMarkdown(releaseHtml)
        assertTrue(md.contains("## Auralis v1.1.2 (Build 6)"))
        assertTrue(md.contains("- **核心特性**：支持 `HTTP/1.1` 与 [详情链接](https://example.com)。"))

        val expandedHtml = """
            <li class="Box-row">
              <a href="/muge-heng/auralis-player/releases/download/v1.1.2/Auralis-v1.1.2.apk">Auralis-v1.1.2.apk</a>
              <span>18.8 MB</span>
            </li>
        """.trimIndent()
        val asset = com.example.data.update.AppUpdateManager.parseExpandedAssetsHtml(expandedHtml)
        assertNotNull(asset)
        assertEquals("Auralis-v1.1.2.apk", asset!!.name)
        assertEquals(
            "https://github.com/muge-heng/auralis-player/releases/download/v1.1.2/Auralis-v1.1.2.apk",
            asset.downloadUrl
        )
        assertTrue(asset.sizeBytes in 19_000_000L..20_500_000L)
    }
}




