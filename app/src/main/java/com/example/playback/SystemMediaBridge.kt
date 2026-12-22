package com.example.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import com.example.model.LyricDocument
import com.example.model.Track
import java.io.ByteArrayOutputStream
import java.io.File

data class SystemMediaLyricDisplay(
    val title: String,
    val artist: String
)

/**
 * Pure helper deciding when and what to display on system media / live-alert capsules
 * (ColorOS Fluid Cloud, Xiaomi Super Island, HarmonyOS Live Window, Android Media Notification,
 * Bluetooth car head units) after playback remains active and idle for [idleDelayMs].
 *
 * Returns `null` whenever standard (song title / artist) metadata should be displayed.
 */
fun resolveSystemMediaLyricDisplay(
    enabled: Boolean,
    isPlaying: Boolean,
    track: Track?,
    lyrics: LyricDocument,
    positionMs: Long,
    continuousPlayElapsedMs: Long,
    idleDelayMs: Long = 3_000L
): SystemMediaLyricDisplay? {
    if (!enabled || !isPlaying || track == null || track.isGeneralAudio) return null
    if (continuousPlayElapsedMs < idleDelayMs) return null
    if (!lyrics.hasSyncedTimestamps || lyrics.lines.isEmpty()) return null

    val effectivePosMs = (positionMs + lyrics.globalOffsetMs).coerceAtLeast(0L)
    var activeIndex = -1
    for (i in lyrics.lines.indices) {
        if (lyrics.lines[i].startMs <= effectivePosMs) {
            activeIndex = i
        } else {
            break
        }
    }
    if (activeIndex < 0) return null

    val lineText = lyrics.lines[activeIndex].text.trim()
    if (lineText.isBlank()) return null

    val mergedArtist = if (
        track.artist.isNotBlank() &&
        !track.artist.equals("未知艺术家", ignoreCase = true)
    ) {
        "${track.title} - ${track.artist}"
    } else {
        track.title
    }
    return SystemMediaLyricDisplay(
        title = lineText,
        artist = mergedArtist
    )
}

/**
 * Loads, downscales (<= 512px) and compresses track cover artwork into Binder-safe JPEG bytes
 * so system MediaSession consumers (Fluid Cloud, SystemUI notification, lockscreen, car/watch)
 * receive a real Bitmap even when the source artwork lives in private app cache (`file://`)
 * or inside audio file embedded tags.
 */
object ArtworkBytesCache {
    private const val MAX_DIMENSION_PX = 512
    private const val MAX_BYTES = 180 * 1024

    private val lru = object : LruCache<String, ByteArray>(24) {}

    fun getCached(trackId: String): ByteArray? = lru.get(trackId)

    fun loadOrDecodeArtworkBytes(context: Context, track: Track): ByteArray? {
        lru.get(track.id)?.let { return it }

        val rawBytes = readRawArtworkBytes(context, track) ?: return null
        val jpegBytes = transcodeToCompactJpeg(rawBytes) ?: return null
        lru.put(track.id, jpegBytes)
        return jpegBytes
    }

    private fun readRawArtworkBytes(context: Context, track: Track): ByteArray? {
        if (!track.artworkPath.isNullOrBlank()) {
            val f = File(track.artworkPath)
            if (f.exists() && f.isFile && f.length() > 0L) {
                runCatching { return f.readBytes() }
            }
        }
        if (!track.albumArtUri.isNullOrBlank()) {
            val uri = Uri.parse(track.albumArtUri)
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bytes = stream.readBytes()
                    if (bytes.isNotEmpty()) return bytes
                }
            }
        }
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, Uri.parse(track.contentUri))
            mmr.embeddedPicture?.takeIf { it.isNotEmpty() }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { mmr.release() }
        }
    }

    private fun transcodeToCompactJpeg(raw: ByteArray): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        val w = bounds.outWidth
        val h = bounds.outHeight
        if (w <= 0 || h <= 0) return null

        var sampleSize = 1
        while ((w / sampleSize) > MAX_DIMENSION_PX * 2 || (h / sampleSize) > MAX_DIMENSION_PX * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size, decodeOpts) ?: return null
        val scaled = scaleDownIfNeeded(decoded)
        if (scaled !== decoded) {
            decoded.recycle()
        }

        return try {
            var quality = 86
            var encoded = compressJpeg(scaled, quality)
            while (encoded.size > MAX_BYTES && quality > 52) {
                quality -= 12
                encoded = compressJpeg(scaled, quality)
            }
            encoded.takeIf { it.isNotEmpty() }
        } finally {
            scaled.recycle()
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= MAX_DIMENSION_PX) return bitmap
        val ratio = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun compressJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }
}
