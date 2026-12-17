package com.hamza.reelcraft.data

import android.content.Context
import android.util.Log
import com.hamza.reelcraft.model.SceneGenerator
import com.hamza.reelcraft.model.SlideData
import com.hamza.reelcraft.model.SlideStoryboard
import com.hamza.reelcraft.model.StyleBible
import com.hamza.reelcraft.render.SceneBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

data class GenerationResult(
    val slides: List<SlideData>,
    val usedOffline: Boolean,
    val errorMessage: String? = null,
    val modelUsed: String? = null,
    val httpCode: Int = 200,
    val latencyMs: Long = 0L,
    val pass1Ms: Long = 0L,
    val pass2Ms: Long = 0L,
    val pass2Used: Boolean = false,
    val finishReason: String? = null
)

data class ModelTestDetail(
    val modelName: String,
    val isRecommended: Boolean,
    val httpCode: Int,
    val latencyMs: Long,
    val statusOrError: String
)

data class ModelProbeResult(
    val recommendedModel: String?,
    val testedModels: List<ModelTestDetail>
)

data class QuickTestResult(
    val success: Boolean,
    val responseText: String?,
    val modelUsed: String?,
    val latencyMs: Long,
    val error: String?
)

object AiGenerator {
    private const val TAG = "AiGenerator"

    fun detectNicheForTopic(topic: String): String {
        val t = topic.lowercase()
        return when {
            t.contains("bhoot") || t.contains("haveli") || t.contains("horror") || t.contains("dar") -> "Horror"
            t.contains("rickshaw") || t.contains("doctor") || t.contains("motivation") || t.contains("kamyabi") -> "Motivation"
            t.contains("dhoyo") || t.contains("cheez") || t.contains("riddle") || t.contains("paheli") -> "Riddle"
            t.contains("dil") || t.contains("facts") || t.contains("haqiqat") -> "Facts"
            t.contains("barish") || t.contains("intezar") || t.contains("shayari") -> "Shayari"
            t.contains("hazrat ali") || t.contains("islamic") || t.contains("insaaf") -> "Islamic"
            else -> "Story"
        }
    }

    fun checkForBannedPhrases(text: String): Boolean {
        val banned = listOf("aaj hum", "dosto", "sabaq", "zid karo", "mehnat karo", "haar mat maano", "kaisa laga", "sab se bada ceo", "is kahani se")
        val lower = text.lowercase()
        return banned.any { lower.contains(it) }
    }

    suspend fun generateSlidesForTopic(
        context: Context,
        nicheInput: String,
        topic: String,
        apiKey: String,
        language: String = "Roman Urdu",
        allowOfflineFallback: Boolean = true,
        onProgress: (String) -> Unit = {}
    ): GenerationResult {
        val startTime = System.currentTimeMillis()
        val niche = if (nicheInput.isNotBlank()) nicheInput else detectNicheForTopic(topic)

        if (apiKey.isBlank()) {
            if (allowOfflineFallback) {
                val slides = getOfflineFallbackSlides(niche, topic)
                return GenerationResult(slides, true, "API key missing. Used offline fallback.", null, 400, System.currentTimeMillis() - startTime)
            } else {
                throw IllegalArgumentException("API key sahi nahi ya missing hai. Settings mein valid Gemini API key enter karein.")
            }
        }

        val securePrefs = SecurePreferences(context)
        val recentPresets = securePrefs.getRecentPresetIds()
        val projectSeed = System.currentTimeMillis()

        return withContext(Dispatchers.IO) {
            val cleanTopic = if (topic.isBlank()) niche else topic
            val defaultStyle = SlideData.getDefaultVoiceStyle(niche)
            val targetSlideCount = when (niche.lowercase()) {
                "riddle", "quiz", "facts" -> 5
                "motivation" -> 6
                "shayari", "quotes" -> 4
                else -> 6
            }

            onProgress("Model resolve ho raha hai...")
            val modelsToTry = ModelResolver.getCandidateModels(context, apiKey)

            val prompt = """
                You are an award-winning cinematic storyboard director and visual storyteller for Instagram Reels writing in $language.
                Create a high-tension, fascinating script and visual storyboard about '$cleanTopic' in niche '$niche'.
                Every single scene must visually represent the exact topic with topic-specific subjects, environments, lighting, and camera instructions. Avoid generic slides.
                Return ONLY a valid JSON object matching this exact structure:
                {
                 "styleBible": {"palette":["#hex1","#hex2","#hex3","#hex4","#hex5"], "artStyle":"CINEMATIC", "mood":"...", "timeArc":"..."},
                 "characters":[{"id":"c1","name":"Hero","role":"hero","colors":["#hex"]}],
                 "slides":[{
                   "voiceText":"short 8 to 15 words spoken voiceover text in $language",
                   "emphasisWords":["word1"],
                   "location":"ROOM_INTERIOR|STREET|ROAD|VILLAGE|SCHOOL|HOSPITAL|MOSQUE|MARKET|FOREST|DESERT|MOUNTAIN|SEA|SKYLINE|SPACE|ABSTRACT",
                   "timeOfDay":"DAWN|DAY|GOLDEN_HOUR|DUSK|NIGHT",
                   "weather":"CLEAR|CLOUDY|RAIN|STORM|FOG|SNOW|DUST",
                   "mood":"FEAR|JOY|SADNESS|SUSPENSE|ENERGY|CALM",
                   "visualSubject":"exact topic-relevant subject",
                   "imagePrompt":"ENGLISH, 25-45 words: photorealistic vertical 9:16 cinematic shot of the exact subject of THIS slide, its setting, lighting and mood. No text, letters, logos or watermarks in the image.",
                   "searchKeywords":"ENGLISH, 2 to 4 words naming the main real-world subject of this slide, for a stock photo search",
                   "accentColorHex":"#hex bright color for highlighted caption words",
                   "supportingObjects":["obj1","obj2"],
                   "subjectAppearance":"detailed description of subject appearance",
                   "environment":"background and atmosphere description",
                   "action":"specific action occurring in scene",
                   "objectMovement":"how objects move",
                   "cameraAngle":"EYE_LEVEL|LOW_ANGLE|HIGH_ANGLE|CLOSE_UP",
                   "cameraMovement":"PUSH_IN|PAN_LEFT|PAN_RIGHT|ZOOM_OUT|NONE",
                   "depth":"FOREGROUND_BACKGROUND",
                   "lighting":"CINEMATIC|DRAMATIC|SOFT|NEON",
                   "paletteHex":["#hex1","#hex2"],
                   "composition":"CENTERED|RULE_OF_THIRDS",
                   "captionPlacement":"LOWER_THIRD|TOP",
                   "durationSec":3.0,
                   "objectTag":"BRAIN_NEURON|ENGINE_PISTON|EIFFEL_TOWER|COSMIC_BODY|HISTORICAL_MONUMENT|GENERIC_PROP",
                   "actionType":"PULSE|ROTATE|SCALE|FLOAT|BOUNCE|NONE",
                   "focusProp":"door|car|chair|phone|clock|mirror|bed|boat|bike|book|lamp|none",
                   "characterId":"c1", "characterPose":"IDLE|WALK|RUN|SCARED|SURPRISED|HAPPY|SAD|POINT",
                   "characterPos":"LEFT|CENTER|RIGHT",
                   "camera":{"zoom":1.0, "pan":"NONE", "panDirection":"NONE", "targetZoom":1.0},
                   "transition":"CUT|ZOOM_PUNCH|WIPE|FLASH",
                   "fx":["LIGHTNING","FLICKER","DUST","SPARKS","SNOW"]
                 }]
                }
                Make sure there are exactly $targetSlideCount slides with strong hook, progression, and satisfying ending. No markdown, pure JSON object only.
            """.trimIndent()

            val jsonBody = JSONObject().apply {
                put("contents", JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(
                        JSONObject().put("text", prompt)
                    ))
                ))
                put("generationConfig", JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("temperature", 0.9)
                    put("topP", 0.95)
                    put("maxOutputTokens", 4096)
                })
            }

            var responseStr: String? = null
            var usedModel: String? = null
            var lastErrorMsg = ""
            var httpCode = 200

            for (modelName in modelsToTry) {
                var attempt = 0
                val maxAttempts = 3
                var success = false

                while (attempt < maxAttempts && !success) {
                    try {
                        onProgress("Model $modelName koshish ${attempt + 1}/$maxAttempts...")
                        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey")
                        val connection = (url.openConnection() as HttpURLConnection).apply {
                            requestMethod = "POST"
                            setRequestProperty("Content-Type", "application/json; charset=utf-8")
                            doOutput = true
                            connectTimeout = 15000
                            readTimeout = 45000
                        }

                        connection.outputStream.use { os ->
                            val input = jsonBody.toString().toByteArray(Charsets.UTF_8)
                            os.write(input, 0, input.size)
                        }

                        httpCode = connection.responseCode
                        if (httpCode == HttpURLConnection.HTTP_OK) {
                            val reader = BufferedReader(InputStreamReader(connection.inputStream))
                            responseStr = reader.readText()
                            reader.close()
                            usedModel = modelName
                            success = true
                            ModelResolver.saveWorkingModel(context, modelName)
                            break
                        } else {
                            val err = connection.errorStr() ?: "No error"
                            lastErrorMsg = "Model $modelName HTTP $httpCode: $err"
                            if (httpCode == 400 || httpCode == 404) {
                                ModelResolver.blacklistModel(context, modelName, 24 * 3600 * 1000L)
                                break
                            }
                            if (httpCode == 503 || httpCode == 429) {
                                delay(2000L * (attempt + 1))
                                attempt++
                                continue
                            }
                            break
                        }
                    } catch (e: SocketTimeoutException) {
                        if (attempt == 0) {
                            attempt++
                            continue
                        } else {
                            break
                        }
                    } catch (e: Exception) {
                        lastErrorMsg = "Exception on $modelName: ${e.message}"
                        break
                    }
                }
                if (!responseStr.isNullOrBlank()) break
            }

            val latency = System.currentTimeMillis() - startTime

            if (responseStr.isNullOrBlank()) {
                if (allowOfflineFallback) {
                    Log.w(TAG, "Gemini failed ($lastErrorMsg). Using offline varied fallback slides.")
                    val slides = getOfflineFallbackSlides(niche, topic)
                    return@withContext GenerationResult(slides, true, lastErrorMsg, usedModel, httpCode, latency)
                } else {
                    throw RuntimeException("Gemini failed: $lastErrorMsg")
                }
            }

            val slides = mutableListOf<SlideData>()
            try {
                val textOut = extractValidTextOutput(responseStr)
                val rootObj = repairAndParseJson(textOut)

                val styleBibleObj = rootObj.optJSONObject("styleBible")
                val paletteList = mutableListOf<String>()
                val jsonPalette = styleBibleObj?.optJSONArray("palette")
                if (jsonPalette != null) {
                    for (p in 0 until jsonPalette.length()) {
                        paletteList.add(jsonPalette.optString(p, "#1E1B4B"))
                    }
                }
                val styleBible = StyleBible(palette = paletteList)

                val jsonSlides = rootObj.optJSONArray("slides")
                if (jsonSlides != null) {
                    for (i in 0 until jsonSlides.length()) {
                        val sObj = jsonSlides.optJSONObject(i) ?: continue
                        val vText = sObj.optString("voiceText", "Story detail")
                        val location = sObj.optString("location", "ABSTRACT")
                        val timeOfDay = sObj.optString("timeOfDay", "NIGHT")
                        val weather = sObj.optString("weather", "CLEAR")
                        val mood = sObj.optString("mood", "CALM")

                        val visualSubject = sObj.optString("visualSubject", "")
                        val imagePrompt = sObj.optString("imagePrompt", "")
                        val searchKeywords = sObj.optString("searchKeywords", "")
                        val subjectAppearance = sObj.optString("subjectAppearance", "")
                        val environment = sObj.optString("environment", "")
                        val action = sObj.optString("action", "")
                        val objectMovement = sObj.optString("objectMovement", "")
                        val cameraAngle = sObj.optString("cameraAngle", "EYE_LEVEL")
                        val cameraMovement = sObj.optString("cameraMovement", "PUSH_IN")
                        val depth = sObj.optString("depth", "FOREGROUND_BACKGROUND")
                        val lighting = sObj.optString("lighting", "CINEMATIC")
                        val composition = sObj.optString("composition", "CENTERED")
                        val captionPlacement = sObj.optString("captionPlacement", "LOWER_THIRD")
                        val durationSec = sObj.optDouble("durationSec", 3.0).toFloat()
                        val objectTag = sObj.optString("objectTag", "NONE")
                        val actionType = sObj.optString("actionType", "NONE")

                        val suppArr = sObj.optJSONArray("supportingObjects")
                        val suppList = mutableListOf<String>()
                        if (suppArr != null) {
                            for (s in 0 until suppArr.length()) {
                                suppList.add(suppArr.optString(s))
                            }
                        }

                        val palArr = sObj.optJSONArray("paletteHex")
                        val palList = mutableListOf<String>()
                        if (palArr != null) {
                            for (p in 0 until palArr.length()) {
                                palList.add(palArr.optString(p))
                            }
                        }

                        val slideStoryboard = SlideStoryboard(
                            voiceText = vText,
                            emphasisWords = emptyList(),
                            location = location,
                            timeOfDay = timeOfDay,
                            weather = weather,
                            mood = mood,
                            visualSubject = visualSubject,
                            supportingObjects = suppList,
                            subjectAppearance = subjectAppearance,
                            environment = environment,
                            action = action,
                            objectMovement = objectMovement,
                            cameraAngle = cameraAngle,
                            cameraMovement = cameraMovement,
                            depth = depth,
                            lighting = lighting,
                            paletteHex = palList,
                            composition = composition,
                            captionPlacement = captionPlacement,
                            durationSec = durationSec,
                            objectTag = objectTag,
                            actionType = actionType
                        )

                        val sceneSpec = SceneBuilder.build(slideStoryboard, styleBible)
                        val uniqueScene = sceneSpec.name

                        val empArr = sObj.optJSONArray("emphasisWords")
                        val empList = mutableListOf<String>()
                        if (empArr != null) {
                            for (e in 0 until empArr.length()) {
                                empList.add(empArr.optString(e))
                            }
                        }

                        val accentColorHex = sObj.optString("accentColorHex", paletteList.firstOrNull() ?: "#22D3EE")

                        securePrefs.addRecentPresetId(uniqueScene)

                        slides.add(
                            SlideData(
                                templateType = "story",
                                headline = vText.take(30),
                                body = vText,
                                voiceText = vText,
                                voiceStyle = defaultStyle,
                                bgScene = uniqueScene,
                                emphasisWords = empList,
                                accentColor = accentColorHex,
                                actionType = actionType,
                                objectTag = objectTag,
                                imagePrompt = imagePrompt,
                                searchQuery = searchKeywords,
                                seed = projectSeed + i
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing Storyboard JSON", e)
            }

            if (slides.isNotEmpty()) {
                GenerationResult(slides, false, null, usedModel, 200, latency, pass1Ms = latency, pass2Ms = 0L, pass2Used = false, finishReason = "STOP")
            } else {
                if (allowOfflineFallback) {
                    val slides = getOfflineFallbackSlides(niche, topic)
                    GenerationResult(slides, true, "Empty slides parsed. Used offline fallback.", usedModel, 200, latency)
                } else {
                    throw RuntimeException("Gemini returned empty slides array.")
                }
            }
        }
    }

    suspend fun runModelProbe(context: Context, apiKey: String): ModelProbeResult {
        return withContext(Dispatchers.IO) {
            val listInfo = ModelResolver.fetchModelsFromApi(apiKey)
            val tested = mutableListOf<ModelTestDetail>()
            val modelsToTest = listOfNotNull(listInfo.selectedModel) + ModelResolver.FALLBACK_MODELS.take(3)

            for (m in modelsToTest.distinct()) {
                val t0 = System.currentTimeMillis()
                try {
                    val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$m:generateContent?key=$apiKey")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        setRequestProperty("Content-Type", "application/json")
                        doOutput = true
                        connectTimeout = 8000
                        readTimeout = 8000
                    }
                    val body = "{\"contents\":[{\"parts\":[{\"text\":\"ping\"}]}]}"
                    conn.outputStream.use { it.write(body.toByteArray()) }
                    val code = conn.responseCode
                    val latency = System.currentTimeMillis() - t0
                    tested.add(ModelTestDetail(m, m == listInfo.selectedModel, code, latency, if (code == 200) "OK" else "HTTP $code"))
                } catch (e: Exception) {
                    tested.add(ModelTestDetail(m, m == listInfo.selectedModel, 0, System.currentTimeMillis() - t0, e.message ?: "Error"))
                }
            }
            ModelProbeResult(listInfo.selectedModel ?: ModelResolver.FALLBACK_MODELS.first(), tested)
        }
    }

    suspend fun runQuickTest(context: Context, apiKey: String): QuickTestResult {
        return withContext(Dispatchers.IO) {
            val t0 = System.currentTimeMillis()
            val model = ModelResolver.getCandidateModels(context, apiKey).firstOrNull() ?: "gemini-3.8-flash"
            try {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    connectTimeout = 10000
                    readTimeout = 10000
                }
                val body = "{\"contents\":[{\"parts\":[{\"text\":\"Say hello in one short sentence.\"}]}]}"
                conn.outputStream.use { it.write(body.toByteArray()) }
                val code = conn.responseCode
                val latency = System.currentTimeMillis() - t0
                if (code == 200) {
                    val resp = conn.inputStream.bufferedReader().use { it.readText() }
                    val root = JSONObject(resp)
                    val text = root.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                    QuickTestResult(true, text, model, latency, null)
                } else {
                    QuickTestResult(false, null, model, latency, "HTTP $code")
                }
            } catch (e: Exception) {
                QuickTestResult(false, null, model, System.currentTimeMillis() - t0, e.message)
            }
        }
    }

    private fun repairAndParseJson(text: String): JSONObject {
        try {
            return JSONObject(text)
        } catch (e: Exception) {
            Log.w(TAG, "JSON parsing failed, attempting repair: ${e.message}")
            var repaired = text.trim()
            val lastQuote = repaired.lastIndexOf('"')
            if (lastQuote != -1 && lastQuote > repaired.lastIndexOf('}')) {
                repaired = repaired.substring(0, lastQuote) + "\""
            }
            val lastBrace = repaired.lastIndexOf('}')
            if (lastBrace != -1) {
                repaired = repaired.substring(0, lastBrace + 1)
                if (!repaired.endsWith("]}")) {
                    repaired += "]}"
                }
            } else {
                repaired += "\"}]}"
            }
            return JSONObject(repaired)
        }
    }

    private fun HttpURLConnection.errorStr(): String? {
        return try {
            errorStream?.bufferedReader()?.use { it.readText() }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractValidTextOutput(responseStr: String): String {
        val root = JSONObject(responseStr)
        val candidates = root.getJSONArray("candidates")
        val content = candidates.getJSONObject(0).getJSONObject("content")
        val parts = content.getJSONArray("parts")
        
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.getJSONObject(i)
            val isThought = part.optBoolean("thought", false)
            if (!isThought && part.has("text")) {
                sb.append(part.getString("text"))
            }
        }

        var textOutput = sb.toString().trim()
        if (textOutput.isEmpty() && parts.length() > 0) {
            textOutput = parts.getJSONObject(0).optString("text", "").trim()
        }

        if (textOutput.startsWith("```json")) {
            textOutput = textOutput.removePrefix("```json").removeSuffix("```").trim()
        } else if (textOutput.startsWith("```")) {
            textOutput = textOutput.removePrefix("```").removeSuffix("```").trim()
        }

        return textOutput
    }

    private fun getOfflineFallbackSlides(niche: String, topic: String): List<SlideData> {
        val cleanTopic = if (topic.isBlank()) niche else topic
        val defaultStyle = SlideData.getDefaultVoiceStyle(niche)
        val projectSeed = System.currentTimeMillis()

        val rawSlides = when (cleanTopic.lowercase()) {
            "bhoot wali purani haveli", "horror" -> listOf(
                SlideData("story", "Haveli ka darwaza", "Karachi ke cantonment area mein haveli par 1947 se tala laga tha.", voiceText = "Karachi ki is haveli par 1947 se tala tha.", voiceStyle = "WHISPER_SLOW", accentColor = "#FF4D8D"),
                SlideData("story", "Awaaz", "Raat 1:30 baje andar se piano bajne ki awaaz aane lagi.", voiceText = "Raat dedh baje andar se piano bajne laga.", voiceStyle = "WHISPER_SLOW", accentColor = "#FF4D8D"),
                SlideData("story", "Chaukidar", "Chaukidar ne jhaank kar dekha toh piano khud ba khud chal raha tha.", voiceText = "Chaukidar ne dekha piano khud chal raha tha.", voiceStyle = "WHISPER_SLOW", accentColor = "#FF4D8D"),
                SlideData("story", "Pehchan", "Jaise hi us ne torch maari, piano par kisi ki kati hui ungliyan rakhi theen.", voiceText = "Torch ki roshni mein piano par kati ungliyan theen.", voiceStyle = "SUSPENSE", accentColor = "#FF4D8D"),
                SlideData("story", "Twist", "Aur tab chaukidar ke kandhe par kisi ne thandi ungliyon se touch kiya.", voiceText = "Tab chaukidar ke kandhe par kisi ne touch kiya.", voiceStyle = "WHISPER_SLOW", accentColor = "#FF4D8D"),
                SlideData("story", "Anjaam", "Subah chaukidar ki laash usi piano ke andar milti hui payi gayi.", voiceText = "Subah chaukidar ki laash piano ke andar mili.", voiceStyle = "WHISPER_SLOW", accentColor = "#FF4D8D")
            )
            "rickshaw chalane wala jo doctor bana", "motivation" -> listOf(
                SlideData("story", "Safar", "Lahore ki sard raat mein 45 saal ka Aslam rickshaw chala raha tha.", voiceText = "Lahore ki sard raat mein Aslam rickshaw chala raha tha.", voiceStyle = "ENERGETIC", accentColor = "#F59E0B"),
                SlideData("story", "Kitab", "Sari raat sawari ka intezar karte waqt wo seat ke niche se biology ki kitab nikalta.", voiceText = "Sawari ke intezar mein wo biology ki kitab padhta.", voiceStyle = "CALM_NARRATOR", accentColor = "#F59E0B"),
                SlideData("story", "Mehnat", "Din mein 10 ghante pedling, raat ko hospital ki emergency mein duty aur padhai.", voiceText = "Din mein pedal aur raat ko hospital duty.", voiceStyle = "ENERGETIC", accentColor = "#F59E0B"),
                SlideData("story", "Nateeja", "Saal 2023 mein Aslam ne MBBS ka imtihaan 3.8 GPA se pass kar liya.", voiceText = "Saal 2023 mein Aslam ne MBBS pass kar liya.", voiceStyle = "ENERGETIC", accentColor = "#F59E0B"),
                SlideData("story", "Asli Jeet", "Aaj wo Jinnah hospital ke surgical ward mein junior doctor hai.", voiceText = "Aaj wo Jinnah hospital mein junior doctor hai.", voiceStyle = "ENERGETIC", accentColor = "#F59E0B")
            )
            "aisi cheez jo jitni dhoyo utni gandi hoti hai", "riddle" -> listOf(
                SlideData("riddle", "Paheli", "Aisi kaun si cheez hai jo jitni zyada dhoyi jaye utni hi gandi hoti hai?", voiceText = "Jitni zyada dhoyi jaye utni hi gandi hoti hai.", voiceStyle = "SUSPENSE", accentColor = "#22D3EE"),
                SlideData("riddle", "Hint", "Iska taluq paani aur sabun se hai, lekin yeh kapda nahi hai.", voiceText = "Iska taluq paani aur sabun se hai.", voiceStyle = "SUSPENSE", accentColor = "#22D3EE"),
                SlideData("riddle", "Countdown", "Sochiye, 3 seconds hain aapke paas. 3, 2, 1.", voiceText = "Sochiye, teen seconds hain aapke paas.", voiceStyle = "SUSPENSE", accentColor = "#22D3EE"),
                SlideData("riddle", "Jawab", "Sahi jawab hai... paani! Kyunki paani khud dusri cheezon ko saaf karta hai.", voiceText = "Sahi jawab hai paani, kyunki yeh saaf karta hai.", voiceStyle = "SUSPENSE", accentColor = "#22D3EE"),
                SlideData("riddle", "Fact", "Paani hi dunya ka sab se bara universal solvent hai.", voiceText = "Paani dunya ka sab se bara universal solvent hai.", voiceStyle = "SUSPENSE", accentColor = "#22D3EE")
            )
            "insaan ke dil ke baare mein hairan kar dene wali haqiqat", "facts" -> listOf(
                SlideData("facts", "Dil ki taqat", "Aapka dil ek din mein itni energy paida karta hai jo truck ko 32 kilometer chala de.", voiceText = "Aapka dil ek din mein truck chala sakta hai.", voiceStyle = "SERENE_MALE", accentColor = "#38BDF8"),
                SlideData("facts", "Dhadkan", "Jab aap kisi se pyaar karte hain, toh aap dono ke dil ki dhadkan sync ho jati hai.", voiceText = "Pyaar karne par dil ki dhadkan sync ho jati hai.", voiceStyle = "SERENE_MALE", accentColor = "#38BDF8"),
                SlideData("facts", "Pump", "Zindagi ke 70 saal mein dil 2.5 billion baar dhadakta hai bina ek second ruke.", voiceText = "Zindagi mein dil 2.5 billion baar dhadakta hai.", voiceStyle = "SERENE_MALE", accentColor = "#38BDF8"),
                SlideData("facts", "Cells", "Dil ke cells kabhi divide nahi hote, isliye dil ke cancer ke mamle na-ke-barabar hain.", voiceText = "Dil ke cells kabhi divide nahi hote hain.", voiceStyle = "SERENE_MALE", accentColor = "#38BDF8"),
                SlideData("facts", "Conclusion", "Jism ka yeh chhota sa pump poori kainaat chala raha hai.", voiceText = "Jism ka yeh chhota sa pump kainaat chala raha hai.", voiceStyle = "SERENE_MALE", accentColor = "#38BDF8")
            )
            "barish ki raat ka intezar", "shayari" -> listOf(
                SlideData("quote", "Bheegi raat", "Khidki ke paas baith kar tumhara intezar kar raha hoon.", voiceText = "Khidki ke paas baith kar intezar hai.", voiceStyle = "SOFT_EMOTIONAL", accentColor = "#E879F9"),
                SlideData("quote", "Boonda baandi", "Barish ki har boond par bas tumhara hi naam likha hai.", voiceText = "Barish ki har boond par tumhara naam hai.", voiceStyle = "SOFT_EMOTIONAL", accentColor = "#E879F9"),
                SlideData("quote", "Hawao", "Hawayen bhi keh rahi hain ke tum jaldi laut kar aaoge.", voiceText = "Hawayen keh rahi hain tum laut kar aaoge.", voiceStyle = "SOFT_EMOTIONAL", accentColor = "#E879F9"),
                SlideData("quote", "Aakhri umeed", "Yeh raat lambi sahi, magar subah tumhare sath hogi.", voiceText = "Yeh raat lambi sahi, subah tumhare sath hogi.", voiceStyle = "SOFT_EMOTIONAL", accentColor = "#E879F9")
            )
            "hazrat ali (ra) ka ek waqia", "islamic" -> listOf(
                SlideData("quote", "Insaaf", "Hazrat Ali (RA) ke paas ek yahudi aur ek musalman insaaf ke liye aaye.", voiceText = "Hazrat Ali ke paas insaaf ke liye do log aaye.", voiceStyle = "CALM_NARRATOR", accentColor = "#34D399"),
                SlideData("quote", "Faisla", "Aap (RA) ne bina kisi farq ke sach ka sath diya aur haqdar ko uska haq diya.", voiceText = "Aap ne bina kisi farq ke sach ka sath diya.", voiceStyle = "CALM_NARRATOR", accentColor = "#34D399"),
                SlideData("quote", "Sabaq", "Insaaf sirf apnon ke liye nahi, har insaan ke liye lazmi hai.", voiceText = "Insaaf har ek insaan ke liye lazmi hai.", voiceStyle = "CALM_NARRATOR", accentColor = "#34D399")
            )
            else -> listOf(
                SlideData("story", "Kahani $cleanTopic ki", "Ek aisi gehari aur dilchasp dastan jo aapko shuru se aakhir tak baandh kar rakhegi.", voiceText = "Ek aisi dilchasp dastan.", voiceStyle = defaultStyle, accentColor = "#7C4DFF"),
                SlideData("story", "Mod aur Haqeeqat", "Har kahani ka aik pehlu hota hai jo samne aata hai.", voiceText = "Har kahani ka aik pehlu hota hai.", voiceStyle = defaultStyle, accentColor = "#7C4DFF"),
                SlideData("listicle", "Safar", "Is safar mein chhupe hain bade raaz.", voiceText = "Is safar mein chhupe hain bade raaz.", voiceStyle = defaultStyle, accentColor = "#7C4DFF")
            )
        }

        return rawSlides.mapIndexed { index, slide ->
            val styleBible = StyleBible(palette = listOf("#1E1B4B", "#3B82F6", "#F59E0B", "#10B981", "#EF4444"))
            val storyboard = SlideStoryboard(voiceText = slide.voiceText, emphasisWords = slide.emphasisWords, location = "ABSTRACT", timeOfDay = "NIGHT", weather = "CLEAR", mood = "CALM")
            val sceneSpec = SceneBuilder.build(storyboard, styleBible)

            slide.copy(
                bgScene = sceneSpec.name,
                seed = projectSeed + index
            )
        }
    }
}
