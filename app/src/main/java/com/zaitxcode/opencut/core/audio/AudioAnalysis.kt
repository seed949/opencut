package com.zaitxcode.opencut.core.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Offline audio analysis used by the auto-caption and waveform features
 * (Fase 2, 8 Des 2026).
 *
 * Everything runs on the device with MediaExtractor + MediaCodec — no
 * network, no transcription model. Speech detection is RMS-based pause
 * detection only: it finds *when* somebody is speaking, never *what* they
 * say. Auto captions built from it are placeholders the user fills in.
 */
object AudioAnalysis {

    /** Never decode more than this much audio for one analysis pass. */
    const val MAX_ANALYSIS_US = 180_000_000L

    /** Number of waveform buckets drawn on the timeline. */
    const val WAVEFORM_BUCKETS = 240

    /** RMS above this (0..1 of full scale) counts as speech, per 20 ms window. */
    private const val SPEECH_RMS_THRESHOLD = 0.02

    /** A silence shorter than this does not split a speech segment. */
    private const val MIN_SILENCE_GAP_US = 400_000L

    /** Speech shorter than this is dropped as noise. */
    private const val MIN_SPEECH_US = 250_000L

    /** Window size used for RMS detection. */
    private const val WINDOW_US = 20_000L

    /** One detected speech part, in project microseconds. */
    data class SpeechSegment(val startUs: Long, val durationUs: Long)

    /** Mono PCM samples plus their sample rate. */
    data class DecodedAudio(val samples: ShortArray, val sampleRate: Int)

    /**
     * Decodes the audio of [uri] between [startUs] and [endUs] to mono PCM.
     * The window is clamped to [MAX_ANALYSIS_US]. Returns null when the
     * file has no audio track or cannot be decoded.
     */
    fun decodeRange(context: Context, uri: String, startUs: Long, endUs: Long): DecodedAudio? {
        val clampedEnd = minOf(endUs, startUs + MAX_ANALYSIS_US)
        if (clampedEnd <= startUs) return null
        val extractor = MediaExtractor()
        try {
            runCatching { extractor.setDataSource(context, Uri.parse(uri), null) }.getOrNull()
                ?: return null
        } catch (_: Exception) {
            extractor.release()
            return null
        }
        var trackIndex = -1
        var mime: String? = null
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val type = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (type.startsWith("audio/")) {
                trackIndex = i
                mime = type
                break
            }
        }
        if (trackIndex < 0 || mime == null) {
            extractor.release()
            return null
        }
        extractor.selectTrack(trackIndex)
        extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
        val codec = runCatching { MediaCodec.createDecoderByType(mime) }.getOrNull()
            ?: run { extractor.release(); return null }
        val samples = ArrayList<Short>(1 shl 16)
        var sampleRate = 44100
        var channelCount = 1
        try {
            codec.configure(extractor.getTrackFormat(trackIndex), null, null, 0)
            codec.start()
            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false
            var iterations = 0
            while (!sawOutputEos && iterations++ < 200_000) {
                if (!sawInputEos) {
                    val inputIndex = codec.dequeueInputBuffer(10_000)
                    if (inputIndex >= 0) {
                        val input = codec.getInputBuffer(inputIndex) ?: continue
                        val sampleTime = extractor.sampleTime
                        if (sampleTime < 0 || sampleTime > clampedEnd) {
                            codec.queueInputBuffer(
                                inputIndex, 0, 0, 0,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                            )
                            sawInputEos = true
                        } else {
                            val size = extractor.readSampleData(input, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(
                                    inputIndex, 0, 0, 0,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )
                                sawInputEos = true
                            } else {
                                codec.queueInputBuffer(inputIndex, 0, size, sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }
                val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                when {
                    outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val format = codec.outputFormat
                        sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                    outputIndex >= 0 -> {
                        val output = codec.getOutputBuffer(outputIndex)
                        if (output != null && bufferInfo.size > 0) {
                            val bytes = ByteArray(bufferInfo.size)
                            output.get(bytes)
                            val shorts = bytes.size / 2
                            var s = 0
                            while (s < shorts) {
                                // Take the first channel; downmixing by
                                // averaging is unnecessary for pause detection.
                                val value = ((bytes[s * 2 + 1].toInt() shl 8) or
                                    (bytes[s * 2].toInt() and 0xFF)).toShort()
                                samples.add(value)
                                s += channelCount.coerceAtLeast(1)
                            }
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            sawOutputEos = true
                        }
                        if (bufferInfo.presentationTimeUs > clampedEnd) sawOutputEos = true
                    }
                }
            }
        } catch (_: Exception) {
            return null
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { extractor.release() }
        }
        if (samples.isEmpty()) return null
        return DecodedAudio(samples.toShortArray(), sampleRate)
    }

    /**
     * Finds speech parts in decoded audio. Returns ranges in project
     * microseconds starting at [baseUs] (the source start of the clip).
     */
    fun speechSegments(audio: DecodedAudio, baseUs: Long): List<SpeechSegment> {
        val rate = audio.sampleRate
        val windowSamples = (rate * WINDOW_US / 1_000_000L).toInt().coerceAtLeast(1)
        val samples = audio.samples
        val windows = (samples.size + windowSamples - 1) / windowSamples
        if (windows == 0) return emptyList()
        val isSpeech = BooleanArray(windows)
        for (w in 0 until windows) {
            val start = w * windowSamples
            val end = minOf(start + windowSamples, samples.size)
            var sum = 0.0
            for (i in start until end) {
                val v = samples[i] / 32768.0
                sum += v * v
            }
            isSpeech[w] = sqrt(sum / (end - start)) > SPEECH_RMS_THRESHOLD
        }
        val gapWindows = (MIN_SILENCE_GAP_US / WINDOW_US).toInt().coerceAtLeast(1)
        val result = mutableListOf<SpeechSegment>()
        var segmentStart = -1
        var silenceRun = 0
        var lastSpeech = -1
        for (w in 0 until windows) {
            if (isSpeech[w]) {
                if (segmentStart < 0) segmentStart = w
                lastSpeech = w
                silenceRun = 0
            } else if (segmentStart >= 0) {
                silenceRun++
                if (silenceRun >= gapWindows) {
                    val durationUs = (lastSpeech - segmentStart + 1) * WINDOW_US
                    if (durationUs >= MIN_SPEECH_US) {
                        result += SpeechSegment(
                            startUs = baseUs + segmentStart * WINDOW_US,
                            durationUs = durationUs,
                        )
                    }
                    segmentStart = -1
                    silenceRun = 0
                }
            }
        }
        if (segmentStart >= 0) {
            val durationUs = (lastSpeech - segmentStart + 1) * WINDOW_US
            if (durationUs >= MIN_SPEECH_US) {
                result += SpeechSegment(
                    startUs = baseUs + segmentStart * WINDOW_US,
                    durationUs = durationUs,
                )
            }
        }
        return result
    }

    /** Peak amplitude per bucket (0..1), for the timeline waveform. */
    fun waveformPeaks(audio: DecodedAudio, buckets: Int = WAVEFORM_BUCKETS): List<Float> {
        val samples = audio.samples
        if (samples.isEmpty()) return List(buckets) { 0f }
        val perBucket = samples.size / buckets
        return List(buckets) { b ->
            val start = b * perBucket
            val end = if (b == buckets - 1) samples.size else minOf(start + perBucket, samples.size)
            var peak = 0
            for (i in start until end) {
                val v = abs(samples[i].toInt())
                if (v > peak) peak = v
            }
            (peak / 32768f).coerceIn(0f, 1f)
        }
    }
}
