package com.hamza.reelcraft.render

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.Color as AndroidColor
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import com.hamza.reelcraft.model.SceneGenerator
import com.hamza.reelcraft.model.SceneSpec
import com.hamza.reelcraft.model.SlideData
import com.hamza.reelcraft.model.Theme
import java.io.File
import kotlin.random.Random

class VideoRenderer(private val context: Context) {

    companion object {
        private const val TAG = "VideoRenderer"
        private const val WIDTH = 720
        private const val HEIGHT = 1280
        private const val FPS = 30
        private const val BIT_RATE = 3_000_000

        // Reusable Paints for zero-allocation frame rendering performance
        private val flashPaint = Paint().apply { color = AndroidColor.WHITE; style = Paint.Style.FILL }
        private val scrimPaint = Paint().apply {
            shader = LinearGradient(0f, HEIGHT * 0.60f, 0f, HEIGHT.toFloat(), intArrayOf(AndroidColor.TRANSPARENT, AndroidColor.parseColor("#CC000000")), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        private val shadowCardPaint = Paint().apply {
            color = AndroidColor.parseColor("#DD0F172A")
            isAntiAlias = true
        }
        private val wmPaint = Paint().apply {
            color = AndroidColor.WHITE
            alpha = 128
            textSize = 24f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
            setShadowLayer(4f, 0f, 1f, AndroidColor.BLACK)
        }
    }

    fun drawSlideBitmap(slide: SlideData, theme: Theme, slideIndex: Int, totalSlides: Int, animProgress: Float = 0.0f, mascotBitmap: Bitmap? = null): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Cinematic smooth zoom & zoom-punch
        var currentScale = 1.0f + (0.04f * animProgress)
        if (slideIndex == 0 && animProgress < 0.2f) {
            currentScale += (0.2f - animProgress) * 0.15f
        }

        canvas.save()

        // Hook slide subtle shake + brightness flash
        if (slideIndex == 0 && animProgress < 0.3f) {
            val shakeX = (Random.nextFloat() - 0.5f) * 6f
            val shakeY = (Random.nextFloat() - 0.5f) * 6f
            canvas.translate(shakeX, shakeY)
        }

        canvas.scale(currentScale, currentScale, WIDTH / 2f, HEIGHT / 2f)

        // 1. Draw Background Scene with continuous timeSec
        val timeSec = (slideIndex * 3.0f) + (animProgress * 3.0f)
        val spec = drawBackgroundScene(canvas, slide, timeSec, slideIndex, totalSlides)

        // 2. Draw Topic-Specific Object or Explainer Prop
        val bodyLower = slide.body.lowercase()
        val propType = when {
            bodyLower.contains("time") || bodyLower.contains("baje") || bodyLower.contains("ghanta") -> "CLOCK"
            bodyLower.contains("date") || bodyLower.contains("saal") || bodyLower.contains("1884") -> "CALENDAR"
            bodyLower.contains("phone") || bodyLower.contains("screen") -> "DIGITAL_PHONE"
            bodyLower.contains("map") || bodyLower.contains("dunya") || bodyLower.contains("island") -> "MAP_SLICES"
            bodyLower.contains("log") || bodyLower.contains("percent") -> "COUNTER_NUMBER"
            bodyLower.contains("piano") || bodyLower.contains("haveli") || bodyLower.contains("darwaza") -> "CLOCK"
            else -> "NONE"
        }

        val objectTagLayer = spec.layers.firstOrNull { it.objectTag != com.hamza.reelcraft.model.ObjectTag.NONE }
        if (objectTagLayer != null) {
            canvas.save()
            canvas.translate(WIDTH / 2f, HEIGHT * 0.35f)
            ExplainerRenderer.renderObjectTag(canvas, objectTagLayer.objectTag, slide.actionType, animProgress)
            canvas.restore()
        } else if (propType != "NONE") {
            canvas.save()
            canvas.translate(0f, -140f)
            ExplainerRenderer.renderExplainerScene(canvas, "", emptyList(), propType, animProgress, animProgress)
            canvas.restore()
        }

        // 3. Draw Mascot Character Cutout cleanly in upper-right with safe padding
        if (mascotBitmap != null) {
            val pose = when (slideIndex % 4) {
                0 -> "IDLE"
                1 -> "POINT"
                2 -> "HAPPY"
                else -> "SURPRISED"
            }
            CharacterRenderer.drawCharacter(canvas, mascotBitmap, pose, WIDTH * 0.78f, HEIGHT * 0.28f, timeSec, if (slideIndex == 0) "!" else null)
        }

        // Hook slide brightness flash in first 0.3s
        if (slideIndex == 0 && animProgress < 0.3f) {
            val flashAlpha = ((0.3f - animProgress) / 0.3f * 70f).toInt().coerceIn(0, 70)
            flashPaint.alpha = flashAlpha
            canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), flashPaint)
        }

        val marginX = 64
        val contentWidth = WIDTH - (2 * marginX)

        // 4. Professional Text-First Layout (Captions safely constrained at lower third)
        drawTextFirstLayout(canvas, slide, contentWidth, marginX, animProgress)

        // 5. Clean Watermark in bottom-right corner with safe margin
        canvas.drawText("ReelCraft", (WIDTH - 35).toFloat(), (HEIGHT - 35).toFloat(), wmPaint)

        canvas.restore()
        return bitmap
    }

    private fun drawBackgroundScene(canvas: Canvas, slide: SlideData, timeSec: Float, slideIndex: Int, totalSlides: Int): SceneSpec {
        val spec = SceneGenerator.getContextualSpec(slide.body, slide.headline, slide.bgScene, slide.seed, slideIndex, totalSlides)
        SceneRenderer.render(canvas, spec, timeSec, slideIndex, totalSlides)
        return spec
    }

    private fun drawTextFirstLayout(
        canvas: Canvas,
        slide: SlideData,
        contentWidth: Int,
        marginX: Int,
        progress: Float
    ) {
        val textToDraw = if (slide.voiceText.isNotBlank()) slide.voiceText else slide.body

        // Bottom gradient scrim
        canvas.drawRect(0f, HEIGHT * 0.62f, WIDTH.toFloat(), HEIGHT.toFloat(), scrimPaint)

        val words = textToDraw.split(" ")
        val wordCount = words.size
        val visibleWordCount = ((progress * words.size * 1.5f).toInt()).coerceIn(1, words.size)

        val accentColorInt = try {
            AndroidColor.parseColor(slide.accentColor)
        } catch (_: Exception) {
            AndroidColor.parseColor("#22D3EE")
        }

        val spannable = android.text.SpannableStringBuilder()
        for (i in 0 until visibleWordCount) {
            val w = words[i]
            val isHighlighted = slide.emphasisWords.any { w.contains(it, ignoreCase = true) }

            val start = spannable.length
            spannable.append(w)
            if (i < visibleWordCount - 1) spannable.append(" ")

            if (isHighlighted) {
                spannable.setSpan(
                    android.text.style.ForegroundColorSpan(accentColorInt),
                    start,
                    spannable.length - if (i < visibleWordCount - 1) 1 else 0,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }

        val dynTextSize = if (wordCount > 12) 64f else 78f
        val textPaint = TextPaint().apply {
            color = AndroidColor.WHITE
            textSize = dynTextSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
            setShadowLayer(16f, 0f, 4f, AndroidColor.BLACK)
        }

        val layout = StaticLayout.Builder.obtain(spannable, 0, spannable.length, textPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f, 1.1f)
            .build()

        // Constrain textY safely above watermark and bottom edge
        val textY = (HEIGHT * 0.68f).coerceAtMost(HEIGHT - layout.height - 140f)

        canvas.save()
        canvas.translate(marginX.toFloat(), textY)
        // Frosted shadow card behind text
        canvas.drawRoundRect(RectF(-25f, -25f, contentWidth + 25f, layout.height + 35f), 32f, 32f, shadowCardPaint)
        layout.draw(canvas)
        canvas.restore()
    }

    fun renderProjectToMp4(slides: List<SlideData>, theme: Theme, outputFileName: String = "reel_${System.currentTimeMillis()}.mp4", mascotBitmap: Bitmap? = null): File? {
        if (slides.isEmpty()) return null

        val outputFile = File(context.cacheDir, outputFileName)
        if (outputFile.exists()) outputFile.delete()

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, WIDTH, HEIGHT).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: android.view.Surface? = null
        var muxerStarted = false

        try {
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = codec.createInputSurface()
            codec.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1

            val bufferInfo = MediaCodec.BufferInfo()
            val slideDurationMs = 3000L
            val totalFramesPerSlide = (slideDurationMs * FPS / 1000L).toInt()

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    try {
                        codec?.signalEndOfInputStream()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error signaling end of input stream", e)
                    }
                }

                while (true) {
                    val outputBufferId = codec?.dequeueOutputBuffer(bufferInfo, 10000) ?: -1
                    if (outputBufferId == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!endOfStream) break
                    } else if (outputBufferId == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (muxerStarted) {
                            throw RuntimeException("Format changed twice")
                        }
                        val newFormat = codec?.outputFormat
                        trackIndex = muxer?.addTrack(newFormat!!) ?: -1
                        muxer?.start()
                        muxerStarted = true
                    } else if (outputBufferId < 0) {
                        // ignore
                    } else {
                        val encodedData = codec?.getOutputBuffer(outputBufferId)
                            ?: throw RuntimeException("encoderOutputBuffer $outputBufferId was null")

                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }

                        if (bufferInfo.size != 0) {
                            if (!muxerStarted) {
                                throw RuntimeException("muxer hasn't started")
                            }
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer?.writeSampleData(trackIndex, encodedData, bufferInfo)
                        }

                        codec?.releaseOutputBuffer(outputBufferId, false)

                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            break
                        }
                    }
                }
            }

            var totalFrameTimeMs = 0L
            var frameCount = 0

            for ((index, slide) in slides.withIndex()) {
                for (i in 0 until totalFramesPerSlide) {
                    val startTime = System.currentTimeMillis()
                    val animProgress = i.toFloat() / totalFramesPerSlide.toFloat()
                    val slideBitmap = drawSlideBitmap(slide, theme, index, slides.size, animProgress, mascotBitmap)

                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        canvas.drawBitmap(slideBitmap, 0f, 0f, null)
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    slideBitmap.recycle()

                    val frameTime = System.currentTimeMillis() - startTime
                    totalFrameTimeMs += frameTime
                    frameCount++

                    drainEncoder(false)
                }
            }

            val avgFrameTimeMs = if (frameCount > 0) totalFrameTimeMs.toFloat() / frameCount else 0f
            Log.i(TAG, "PERFORMANCE: Average frame render time = $avgFrameTimeMs ms per frame ($frameCount frames total)")

            drainEncoder(true)
            if (muxerStarted) {
                muxer?.stop()
                muxerStarted = false
            }
            muxer?.release()
            muxer = null

            if (outputFile.exists() && outputFile.length() > 1024) {
                saveVideoToMediaStore(outputFile)
                return outputFile
            } else {
                Log.e(TAG, "Rendered MP4 file is empty or missing")
                return null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error rendering video", e)
            return null
        } finally {
            try {
                inputSurface?.release()
            } catch (_: Exception) {}
            try {
                codec?.stop()
                codec?.release()
            } catch (_: Exception) {}
            try {
                if (muxerStarted) {
                    muxer?.stop()
                }
                muxer?.release()
            } catch (_: Exception) {}
        }
    }

    private fun saveVideoToMediaStore(videoFile: File): Boolean {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "ReelCraft_Pro_${System.currentTimeMillis()}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/ReelCraft")
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return false

        try {
            resolver.openOutputStream(uri)?.use { outputSize ->
                videoFile.inputStream().use { inputStream ->
                    inputStream.copyTo(outputSize)
                }
            }
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save video to MediaStore", e)
            return false
        }
    }
}
