package com.zaitxcode.opencut.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri

/**
 * Filmstrip thumbnails for the timeline (Fase 3 — tampilan ala CapCut, 8 Des 2026).
 *
 * One small frame per slice of a clip's source range, so the timeline shows the
 * clip's own pictures instead of a flat colour block — the single biggest visual
 * difference between this editor and CapCut. Everything is best-effort: any
 * failure returns null/empty and the caller falls back to the colour block.
 */
object ClipThumbnails {

    /** Longest side of a thumbnail, in pixels. Small on purpose: timeline only. */
    private const val MAX_SIDE_PX = 160

    /** Frames extracted per clip, evenly spaced across its source range. */
    const val FRAMES_PER_CLIP = 6

    /**
     * Extracts thumbnails for one clip. [isImage] decodes a single still;
     * otherwise frames are sampled from the video across [startUs]..[endUs].
     */
    fun extractFrames(
        context: Context,
        uri: String,
        startUs: Long,
        endUs: Long,
        isImage: Boolean,
    ): List<Bitmap>? {
        if (endUs <= startUs) return null
        return runCatching {
            if (isImage) {
                val bitmap = decodeImage(context, uri) ?: return null
                listOf(scale(bitmap))
            } else {
                extractVideoFrames(context, uri, startUs, endUs)
            }
        }.getOrNull()
    }

    private fun extractVideoFrames(
        context: Context,
        uri: String,
        startUs: Long,
        endUs: Long,
    ): List<Bitmap> {
        val retriever = MediaMetadataRetriever()
        try {
            runCatching { retriever.setDataSource(context, Uri.parse(uri)) }.getOrNull()
                ?: return emptyList()
            val frames = mutableListOf<Bitmap>()
            for (i in 0 until FRAMES_PER_CLIP) {
                val timeUs = startUs + (endUs - startUs) * i / FRAMES_PER_CLIP
                val frame = retriever.getFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                ) ?: continue
                frames.add(scale(frame))
            }
            return frames
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeImage(context: Context, uri: String): Bitmap? {
        val parsed = Uri.parse(uri)
        return if (parsed.scheme == "file") {
            BitmapFactory.decodeFile(parsed.path)
        } else {
            context.contentResolver.openInputStream(parsed)?.use {
                BitmapFactory.decodeStream(it)
            }
        }
    }

    /** Scales a bitmap so its longest side is [MAX_SIDE_PX] (never upscales). */
    private fun scale(bitmap: Bitmap): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= MAX_SIDE_PX) return bitmap
        val factor = MAX_SIDE_PX.toFloat() / longest
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * factor).toInt().coerceAtLeast(1),
            (bitmap.height * factor).toInt().coerceAtLeast(1),
            true,
        )
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }
}
