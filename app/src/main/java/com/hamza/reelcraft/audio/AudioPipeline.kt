package com.hamza.reelcraft.audio

import android.content.Context
import android.util.Log
import com.hamza.reelcraft.model.SlideData
import java.io.File

/** Slides with durations fitted to their voiceover, and each slide's clip (null = silent). */
class PreparedAudio(val slides: List<SlideData>, val clips: List<WavFile?>)

class AudioPipeline(private val context: Context) {
    companion object {
        private const val TAG = "AudioPipeline"
        private const val MIN_SLIDE_MS = 2500L
        private const val TAIL_PAD_MS = 300L
        private const val SILENT_SLIDE_MS = 3000L
    }

    private val ttsProvider = AndroidTtsProvider(context)

    suspend fun prepareAudioForSlides(slides: List<SlideData>, language: String): PreparedAudio {
        Log.i(TAG, "prepareAudioForSlides starting with ${slides.size} slides, language: $language")
        val outSlides = mutableListOf<SlideData>()
        val clips = mutableListOf<WavFile?>()

        for ((index, slide) in slides.withIndex()) {
            val textToSpeech = slide.voiceText.ifBlank { slide.headline }
            val audioFile = File(context.cacheDir, "slide_voice_${index}_${System.currentTimeMillis()}.wav")

            val startTime = System.currentTimeMillis()
            val success = textToSpeech.isNotBlank() &&
                ttsProvider.synthesize(textToSpeech, slide.voiceStyle, language, audioFile)
            Log.i(TAG, "PERFORMANCE: TTS synthesis for slide $index success=$success took ${System.currentTimeMillis() - startTime} ms")

            val clip = if (success) WavFile.read(audioFile) else null
            audioFile.delete()
            if (clip == null) Log.w(TAG, "No usable voice audio for slide $index")

            val durationMs = if (clip != null) {
                clip.durationMs.coerceAtLeast(MIN_SLIDE_MS) + TAIL_PAD_MS
            } else {
                SILENT_SLIDE_MS
            }
            outSlides.add(slide.copy(durationMs = durationMs))
            clips.add(clip)
        }

        Log.i(TAG, "prepareAudioForSlides completed for ${outSlides.size} slides")
        return PreparedAudio(outSlides, clips)
    }

    fun shutdown() {
        Log.i(TAG, "AudioPipeline shutting down")
        ttsProvider.shutdown()
    }
}
