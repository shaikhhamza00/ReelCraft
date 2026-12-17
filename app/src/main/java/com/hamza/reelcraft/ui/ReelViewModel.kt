package com.hamza.reelcraft.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hamza.reelcraft.audio.AacEncoder
import com.hamza.reelcraft.audio.AudioPipeline
import com.hamza.reelcraft.audio.EncodedAudio
import com.hamza.reelcraft.util.CharacterSegmenter
import com.hamza.reelcraft.data.AiGenerator
import com.hamza.reelcraft.data.GenerationResult
import com.hamza.reelcraft.data.ModelProbeResult
import com.hamza.reelcraft.data.QuickTestResult
import com.hamza.reelcraft.data.SecurePreferences
import com.hamza.reelcraft.data.SlideImageFetcher
import com.hamza.reelcraft.model.SlideData
import com.hamza.reelcraft.model.Theme
import com.hamza.reelcraft.render.VideoRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

class ReelViewModel(application: Application) : AndroidViewModel(application) {
    private val securePrefs = SecurePreferences(application)

    var selectedNiche by mutableStateOf("Riddle")
    var topicText by mutableStateOf("")
    
    // Multiple API Keys management with EncryptedSharedPreferences persistence
    val savedApiKeys = mutableStateListOf<String>()
    var selectedApiKey by mutableStateOf("")
    var newKeyInput by mutableStateOf("")

    var selectedLanguage by mutableStateOf("Roman Urdu")
    var selectedThemeName by mutableStateOf("KINETIC")
    
    var slides by mutableStateOf<List<SlideData>>(emptyList())
    var isGenerating by mutableStateOf(false)
    var exportStatus by mutableStateOf("Ready")
    var exportedVideoFile by mutableStateOf<File?>(null)
    var mascotBitmap by mutableStateOf<Bitmap?>(null)
    var mascotName by mutableStateOf("Hero")

    // Gemini failures tracking & test states
    var geminiConsecutiveFailures by mutableStateOf(0)
    var lastGenerationResult by mutableStateOf<GenerationResult?>(null)
    var quickTestResult by mutableStateOf<QuickTestResult?>(null)
    var fullScriptTestResult by mutableStateOf<GenerationResult?>(null)
    var modelProbeResult by mutableStateOf<ModelProbeResult?>(null)
    var isTestingGemini by mutableStateOf(false)
    var isTestingScript by mutableStateOf(false)
    var isRunningProbe by mutableStateOf(false)

    // Multi-style generation storage (Map of Style Name -> Video File)
    var stylePreviews by mutableStateOf<Map<String, File?>>(emptyMap())

    val niches = listOf("Riddle", "Facts", "Motivation", "Story", "Quotes", "Quiz", "Shayari", "Horror")
    val languages = listOf("Roman Urdu", "Urdu", "Hindi", "English")
    val themes = Theme.allThemes.map { it.name }

    init {
        val keys = securePrefs.getApiKeys()
        savedApiKeys.addAll(keys)
        val active = securePrefs.getActiveApiKey()
        if (active.isNotBlank() && savedApiKeys.contains(active)) {
            selectedApiKey = active
        } else if (savedApiKeys.isNotEmpty()) {
            selectedApiKey = savedApiKeys.first()
        }
    }

    fun addApiKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isNotBlank() && !savedApiKeys.contains(trimmed)) {
            savedApiKeys.add(trimmed)
            selectedApiKey = trimmed
            newKeyInput = ""
            securePrefs.saveApiKeys(savedApiKeys.toSet())
            securePrefs.saveActiveApiKey(selectedApiKey)
        }
    }

    fun selectApiKey(key: String) {
        selectedApiKey = key
        securePrefs.saveActiveApiKey(key)
    }

    fun generateSlides(onComplete: () -> Unit = {}, forceOffline: Boolean = false) {
        isGenerating = true
        exportStatus = "Generating script with Gemini..."
        viewModelScope.launch {
            try {
                val allowFallback = forceOffline || geminiConsecutiveFailures >= 1
                val res = AiGenerator.generateSlidesForTopic(
                    context = getApplication(),
                    nicheInput = selectedNiche,
                    topic = topicText,
                    apiKey = selectedApiKey,
                    language = selectedLanguage,
                    allowOfflineFallback = allowFallback,
                    onProgress = { progressText ->
                        exportStatus = progressText
                    }
                )
                lastGenerationResult = res

                if (res.slides.isNotEmpty()) {
                    slides = res.slides
                    if (res.usedOffline) {
                        exportStatus = "Offline script (Gemini fail hua): ${res.errorMessage ?: "Unknown error"}"
                    } else {
                        exportStatus = "Script generated successfully! (${res.modelUsed ?: "Gemini"})"
                        geminiConsecutiveFailures = 0
                    }
                } else {
                    slides = emptyList()
                    geminiConsecutiveFailures++
                    exportStatus = "Gemini generation fail ho gaya: ${res.errorMessage ?: "Unknown error"}"
                }
            } catch (e: Exception) {
                Log.e("ReelViewModel", "Generation failed", e)
                geminiConsecutiveFailures++
                exportStatus = "Error: ${e.message ?: "Generation failed"}"
                slides = emptyList()
            }
            isGenerating = false
            onComplete()
        }
    }

    fun runModelProbe() {
        isRunningProbe = true
        viewModelScope.launch {
            try {
                modelProbeResult = AiGenerator.runModelProbe(getApplication(), selectedApiKey)
            } catch (e: Exception) {
                Log.e("ReelViewModel", "Model probe failed", e)
            } finally {
                isRunningProbe = false
            }
        }
    }

    fun runQuickGeminiTest() {
        isTestingGemini = true
        viewModelScope.launch {
            try {
                quickTestResult = AiGenerator.runQuickTest(getApplication(), selectedApiKey)
            } catch (e: Exception) {
                Log.e("ReelViewModel", "Quick test failed", e)
            } finally {
                isTestingGemini = false
            }
        }
    }

    fun runFullScriptTest() {
        isTestingScript = true
        viewModelScope.launch {
            try {
                val testTopic = if (topicText.isNotBlank()) topicText else "Bhoot wali purani haveli"
                fullScriptTestResult = AiGenerator.generateSlidesForTopic(
                    context = getApplication(),
                    nicheInput = selectedNiche,
                    topic = testTopic,
                    apiKey = selectedApiKey,
                    language = selectedLanguage,
                    allowOfflineFallback = true
                )
            } catch (e: Exception) {
                Log.e("ReelViewModel", "Full script test failed", e)
            } finally {
                isTestingScript = false
            }
        }
    }

    /** Fits slide durations to the voiceover and encodes it to AAC; audio is null if TTS gave nothing. */
    private suspend fun prepareVoiceover(context: Context): Pair<List<SlideData>, EncodedAudio?> {
        val audioPipeline = AudioPipeline(context)
        try {
            val prepared = audioPipeline.prepareAudioForSlides(slides, selectedLanguage)
            val audio = AacEncoder.encodeTimeline(prepared.clips, prepared.slides.map { it.durationMs })
            if (audio == null) Log.w("ReelViewModel", "No voiceover track; exporting silent video")
            return prepared.slides to audio
        } finally {
            audioPipeline.shutdown()
        }
    }

    /** One topic-related background picture per slide (null where none was found). */
    private fun fetchSlidePhotos(forSlides: List<SlideData>): List<Bitmap?> {
        val fetcher = SlideImageFetcher(selectedApiKey, topicText.ifBlank { selectedNiche })
        val photos = fetcher.fetchAll(forSlides) { exportStatus = it }
        Log.i("ReelViewModel", "Background photos found for ${photos.count { it != null }}/${forSlides.size} slides")
        return photos
    }

    /** The user's mascot, else a bundled one with its background removed. */
    private fun loadMascot(context: Context): Bitmap? {
        mascotBitmap?.let { return it }
        for (path in listOf("mascot/robocat/idle.png", "mascot/pigeon/idle.jpeg")) {
            try {
                val raw = context.assets.open(path).use { BitmapFactory.decodeStream(it) } ?: continue
                return CharacterSegmenter.processBitmap(raw)
            } catch (_: Exception) {
                // try the next bundled mascot
            }
        }
        return null
    }

    /**
     * Generates 6 different video style variations for the same topic
     */
    fun generateAllStyles(context: Context, onComplete: () -> Unit) {
        isGenerating = true
        exportStatus = "Rendering 6 cinematic style variations..."
        viewModelScope.launch(Dispatchers.IO) {
            val (updatedSlides, audio) = prepareVoiceover(context)
            val photos = fetchSlidePhotos(updatedSlides)
            exportStatus = "Video render ho rahi hai..."
            val effectiveMascot = loadMascot(context)

            val renderer = VideoRenderer(context)
            val map = mutableMapOf<String, File?>()
            for (theme in Theme.allThemes) {
                map[theme.name] = renderer.renderProjectToMp4(
                    updatedSlides,
                    theme,
                    "preview_${theme.name.lowercase()}_${System.currentTimeMillis()}.mp4",
                    mascotBitmap = effectiveMascot,
                    audio = audio,
                    saveToGallery = false,
                    photos = photos,
                )
            }

            withContext(Dispatchers.Main) {
                isGenerating = false
                slides = updatedSlides
                stylePreviews = map
                onComplete()
            }
        }
    }

    fun exportVideo(context: Context, onComplete: (File?) -> Unit) {
        isGenerating = true
        exportStatus = "Synthesizing voiceover & rendering..."
        viewModelScope.launch(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            val (updatedSlides, audio) = prepareVoiceover(context)
            val photos = fetchSlidePhotos(updatedSlides)
            exportStatus = "Video render ho rahi hai..."
            val effectiveMascot = loadMascot(context)

            val renderer = VideoRenderer(context)
            val theme = Theme.fromName(selectedThemeName)
            val file = renderer.renderProjectToMp4(updatedSlides, theme, mascotBitmap = effectiveMascot, audio = audio, photos = photos)

            val totalTime = System.currentTimeMillis() - startTime
            Log.i("ReelViewModel", "PERFORMANCE: Total audio + video render time = $totalTime ms")

            withContext(Dispatchers.Main) {
                isGenerating = false
                slides = updatedSlides
                exportedVideoFile = file
                exportStatus = when {
                    file == null -> "Export failed."
                    audio == null -> "Exported (voiceover nahi bani — TTS language check karein)"
                    else -> "Exported with Voiceover successfully!"
                }
                onComplete(file)
            }
        }
    }
}
