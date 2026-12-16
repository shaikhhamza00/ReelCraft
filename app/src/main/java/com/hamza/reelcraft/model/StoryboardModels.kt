package com.hamza.reelcraft.model

data class StyleBible(
    val palette: List<String> = listOf("#1E1B4B", "#3B82F6", "#F59E0B", "#10B981", "#EF4444"),
    val artStyle: String = "FLAT_SILHOUETTE",
    val mood: String = "NEUTRAL",
    val timeArc: String = "STANDARD"
)

data class CharacterInfo(
    val id: String,
    val name: String,
    val role: String,
    val colors: List<String>
)

data class CameraConfig(
    val zoom: Float = 1.0f,
    val pan: String = "NONE",
    val panDirection: String = "NONE",
    val targetZoom: Float = 1.0f
)

data class SlideStoryboard(
    val voiceText: String,
    val emphasisWords: List<String>,
    val location: String = "ABSTRACT",
    val timeOfDay: String = "NIGHT",
    val weather: String = "CLEAR",
    val mood: String = "CALM",
    val focusProp: String = "none",
    val visualSubject: String = "",
    val supportingObjects: List<String> = emptyList(),
    val subjectAppearance: String = "",
    val environment: String = "",
    val action: String = "",
    val objectMovement: String = "",
    val cameraAngle: String = "EYE_LEVEL",
    val cameraMovement: String = "PUSH_IN",
    val depth: String = "FOREGROUND_BACKGROUND",
    val lighting: String = "CINEMATIC",
    val paletteHex: List<String> = emptyList(),
    val composition: String = "CENTERED",
    val captionPlacement: String = "LOWER_THIRD",
    val durationSec: Float = 3.0f,
    val objectTag: String = "NONE",
    val actionType: String = "NONE",
    val characterId: String? = null,
    val characterPose: String = "IDLE",
    val characterPos: String = "CENTER",
    val camera: CameraConfig = CameraConfig(),
    val transition: String = "CUT",
    val fx: List<String> = emptyList()
)

data class StoryboardResponse(
    val styleBible: StyleBible,
    val characters: List<CharacterInfo>,
    val slides: List<SlideStoryboard>
)
