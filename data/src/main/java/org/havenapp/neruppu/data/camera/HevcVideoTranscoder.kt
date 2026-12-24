/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu.data.camera

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import java.io.File
import java.nio.ByteBuffer

/**
 * Re-encodes a CameraX (H.264) capture to a compact HEVC/H.265 clip with a
 * low frame rate, falling back to H.264 when no HEVC encoder is available.
 * The source audio track (AAC) is remuxed unchanged.
 */
object HevcVideoTranscoder {
    private const val TAG = "HevcVideoTranscoder"
    private const val TARGET_FPS = 15
    private const val TARGET_BITRATE = 600_000
    private const val MIME_HEVC = MediaFormat.MIMETYPE_VIDEO_HEVC
    private const val MIME_AVC = MediaFormat.MIMETYPE_VIDEO_AVC

    fun transcode(source: File, destination: File, startTimeMs: Long = 0L): Boolean {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        return try {
            extractor.setDataSource(source.absolutePath)
            var videoTrack = -1
            var audioTrack = -1
            var videoFormat: MediaFormat? = null
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") && videoTrack == -1) {
                    videoTrack = i
                    videoFormat = format
                } else if (mime.startsWith("audio/") && audioTrack == -1) {
                    audioTrack = i
                    audioFormat = format
                }
            }
            val sourceVideoFormat = videoFormat ?: return false
            val sourceMime = sourceVideoFormat.getString(MediaFormat.KEY_MIME)
                ?: return false
            val width = sourceVideoFormat.getInteger(MediaFormat.KEY_WIDTH)
            val height = sourceVideoFormat.getInteger(MediaFormat.KEY_HEIGHT)
            val rotation = if (sourceVideoFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                sourceVideoFormat.getInteger(MediaFormat.KEY_ROTATION)
            } else 0

            val exportEncoder = createVideoEncoder(width, height)
            if (exportEncoder == null) {
                Log.w(TAG, "No usable video encoder for transcode")
                return false
            }
            // createVideoEncoder configures and starts the encoder? No, return configured encoder.
            encoder = exportEncoder
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            decoder = MediaCodec.createDecoderByType(sourceMime)
            decoder.configure(sourceVideoFormat, inputSurface, null, 0)
            decoder.start()

            muxer = MediaMuxer(destination.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            if (rotation != 0) muxer.setOrientationHint(rotation)
            var audioTrackIndex = -1
            if (audioTrack >= 0 && audioFormat != null) {
                audioTrackIndex = muxer.addTrack(audioFormat)
            }
            var videoTrackIndex = -1
            var muxerStarted = false
            var decoderInputDone = false
            var decoderOutputDone = false
            var encoderDone = false
            val bufferInfo = MediaCodec.BufferInfo()
            extractor.selectTrack(videoTrack)
            val requestedStartUs = (startTimeMs * 1000L).coerceAtLeast(0L)
            if (requestedStartUs > 0L) {
                extractor.seekTo(requestedStartUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }
            var videoBaseUs: Long? = null

            val deadline = System.currentTimeMillis() + 30_000
            while (!encoderDone && System.currentTimeMillis() < deadline) {
                if (!decoderInputDone) {
                    val inIndex = decoder.dequeueInputBuffer(10_000)
                    if (inIndex >= 0) {
                        val input = decoder.getInputBuffer(inIndex)
                        val sampleSize = if (input != null) extractor.readSampleData(input, 0) else -1
                        if (sampleSize < 0) {
                            decoder.queueInputBuffer(
                                inIndex,
                                0,
                                0,
                                0,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            decoderInputDone = true
                        } else {
                            val sampleTime = extractor.sampleTime
                            val baseUs = videoBaseUs ?: sampleTime.also { videoBaseUs = it }
                            val pts = (sampleTime - baseUs).coerceAtLeast(0L)
                            decoder.queueInputBuffer(inIndex, 0, sampleSize, pts, 0)
                            extractor.advance()
                        }
                    }
                }
                if (!decoderOutputDone) {
                    val outIndex = decoder.dequeueOutputBuffer(bufferInfo, 0)
                    if (outIndex >= 0) {
                        val eos = bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        decoder.releaseOutputBuffer(outIndex, !eos)
                        if (eos) {
                            decoderOutputDone = true
                            encoder.signalEndOfInputStream()
                        }
                    }
                }
                val encIndex = encoder.dequeueOutputBuffer(bufferInfo, 0)
                if (encIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        videoTrackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                } else if (encIndex >= 0) {
                    val outBuffer = encoder.getOutputBuffer(encIndex)
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                        bufferInfo.size = 0
                    }
                    if (bufferInfo.size != 0 && outBuffer != null) {
                        if (!muxerStarted) {
                            videoTrackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outBuffer.position(bufferInfo.offset)
                        outBuffer.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(videoTrackIndex, outBuffer, bufferInfo)
                    }
                    val eos = bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    encoder.releaseOutputBuffer(encIndex, false)
                    if (eos) encoderDone = true
                }
            }
            if (!muxerStarted || !encoderDone) {
                Log.w(TAG, "Transcode did not complete cleanly")
                return false
            }

            if (audioTrack >= 0 && audioTrackIndex >= 0) {
                val audioBaseUs = videoBaseUs ?: 0L
                extractor.unselectTrack(videoTrack)
                extractor.selectTrack(audioTrack)
                extractor.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                val audioInfo = MediaCodec.BufferInfo()
                val audioBuffer: ByteBuffer = ByteBuffer.allocate(256 * 1024)
                while (true) {
                    val size = extractor.readSampleData(audioBuffer, 0)
                    if (size < 0) break
                    val sampleTime = extractor.sampleTime
                    if (sampleTime < audioBaseUs) {
                        extractor.advance()
                        continue
                    }
                    audioInfo.set(
                        0,
                        size,
                        sampleTime - audioBaseUs,
                        if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
                            MediaCodec.BUFFER_FLAG_KEY_FRAME
                        } else 0
                    )
                    muxer.writeSampleData(audioTrackIndex, audioBuffer, audioInfo)
                    extractor.advance()
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Video transcode failed", e)
            destination.delete()
            false
        } finally {
            try { decoder?.stop() } catch (_: Exception) { }
            try { decoder?.release() } catch (_: Exception) { }
            try { encoder?.stop() } catch (_: Exception) { }
            try { encoder?.release() } catch (_: Exception) { }
            try { muxer?.stop() } catch (_: Exception) { }
            try { muxer?.release() } catch (_: Exception) { }
            try { extractor.release() } catch (_: Exception) { }
        }
    }

    private fun createVideoEncoder(
        width: Int,
        height: Int
    ): MediaCodec? {
        val formatsToTry = buildList {
            if (hasEncoder(MIME_HEVC)) add(MIME_HEVC)
            if (hasEncoder(MIME_AVC)) add(MIME_AVC)
        }
        for (mime in formatsToTry) {
            try {
                val codec = MediaCodec.createEncoderByType(mime)
                val format = MediaFormat.createVideoFormat(mime, width, height).apply {
                    setInteger(
                        MediaFormat.KEY_COLOR_FORMAT,
                        MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                    )
                    setInteger(MediaFormat.KEY_BIT_RATE, TARGET_BITRATE)
                    setInteger(MediaFormat.KEY_FRAME_RATE, TARGET_FPS)
                    setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                }
                codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                return codec
            } catch (e: Exception) {
                Log.w(TAG, "Encoder $mime unavailable: ${e.message}")
            }
        }
        return null
    }

    private fun hasEncoder(mime: String): Boolean {
        return try {
            val codec = MediaCodec.createEncoderByType(mime)
            codec.release()
            true
        } catch (_: Exception) {
            false
        }
    }
}
