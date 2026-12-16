package com.hamza.reelcraft.render

import android.graphics.Color
import com.hamza.reelcraft.model.LayerConfig
import com.hamza.reelcraft.model.LayerType
import com.hamza.reelcraft.model.ObjectTag
import com.hamza.reelcraft.model.SceneSpec
import com.hamza.reelcraft.model.SlideStoryboard
import com.hamza.reelcraft.model.StyleBible

object SceneBuilder {
    fun build(slide: SlideStoryboard, styleBible: StyleBible): SceneSpec {
        val paletteHex = styleBible.palette.ifEmpty { listOf("#1E1B4B", "#3B82F6", "#F59E0B", "#10B981", "#EF4444") }
        val paletteInts = paletteHex.map {
            try { Color.parseColor(it) } catch (_: Exception) { Color.parseColor("#1E1B4B") }
        }

        val layers = mutableListOf<LayerConfig>()
        val loc = slide.location.uppercase()
        val time = slide.timeOfDay.uppercase()
        val weather = slide.weather.uppercase()
        val mood = slide.mood.uppercase()

        // 1. Sky / Background Gradient based on location & timeOfDay & mood
        val skyColors = when {
            loc.contains("HAVELI") || loc.contains("HORROR") || mood.contains("FEAR") -> listOf(Color.parseColor("#180E24"), Color.parseColor("#3B0764"), Color.parseColor("#09090B"))
            time == "DAWN" -> listOf(Color.parseColor("#FED7AA"), Color.parseColor("#F472B6"), Color.parseColor("#1E1B4B"))
            time == "DAY" -> listOf(Color.parseColor("#38BDF8"), Color.parseColor("#BAE6FD"), Color.parseColor("#0284C7"))
            time == "GOLDEN_HOUR" -> listOf(Color.parseColor("#F59E0B"), Color.parseColor("#EA580C"), Color.parseColor("#450A0A"))
            time == "DUSK" -> listOf(Color.parseColor("#7C3AED"), Color.parseColor("#DB2777"), Color.parseColor("#1F1E33"))
            else -> listOf(Color.parseColor("#090D16"), Color.parseColor("#1B2A4A"), Color.parseColor("#0F172A")) // NIGHT
        }
        layers.add(LayerConfig(LayerType.GRADIENT_SKY, parallaxSpeed = 0.1f, colors = skyColors))

        // 2. Celestial object (Moon / Blood Moon / Sun)
        if (time == "NIGHT" || loc.contains("HAVELI") || mood.contains("FEAR")) {
            layers.add(LayerConfig(LayerType.STARS, parallaxSpeed = 0.3f, param1 = 45f))
            val moonColor = if (loc.contains("HAVELI") || mood.contains("FEAR")) Color.parseColor("#FCA5A5") else Color.parseColor("#FEF08A")
            layers.add(LayerConfig(LayerType.MOON_OR_SUN, parallaxSpeed = 0.4f, colors = listOf(moonColor, Color.parseColor("#EF4444")), param1 = 65f))
        } else if (time != "DUSK") {
            layers.add(LayerConfig(LayerType.MOON_OR_SUN, parallaxSpeed = 0.4f, colors = listOf(Color.parseColor("#FDE047"), Color.parseColor("#F97316")), param1 = 70f))
        }

        // 3. Location-specific rich environment layers
        when {
            loc.contains("HAVELI") || loc.contains("ROOM") || loc.contains("HOUSE") -> {
                layers.add(LayerConfig(LayerType.CITY_SILHOUETTE, parallaxSpeed = 0.8f, colors = listOf(Color.parseColor("#09090B"), Color.parseColor("#18181B"))))
                layers.add(LayerConfig(LayerType.FOG, parallaxSpeed = 0.5f))
            }
            loc.contains("STREET") || loc.contains("ROAD") || loc.contains("MARKET") -> {
                layers.add(LayerConfig(LayerType.CITY_SILHOUETTE, parallaxSpeed = 0.8f, colors = paletteInts))
                layers.add(LayerConfig(LayerType.GRID_OR_LINES, parallaxSpeed = 0.6f, colors = listOf(Color.parseColor("#38BDF8"))))
            }
            loc.contains("MOSQUE") -> {
                layers.add(LayerConfig(LayerType.MOSQUE_SILHOUETTE, parallaxSpeed = 0.6f, colors = paletteInts))
            }
            loc.contains("VILLAGE") || loc.contains("FOREST") || loc.contains("DESERT") || loc.contains("MOUNTAIN") -> {
                layers.add(LayerConfig(LayerType.MOUNTAINS_OR_DUNES, parallaxSpeed = 0.7f, colors = paletteInts))
            }
            loc.contains("SEA") -> {
                layers.add(LayerConfig(LayerType.WAVES, parallaxSpeed = 0.9f, colors = paletteInts))
            }
            loc.contains("SPACE") -> {
                layers.add(LayerConfig(LayerType.SPACE_NEBULA, parallaxSpeed = 0.2f, colors = paletteInts))
                layers.add(LayerConfig(LayerType.STARS, parallaxSpeed = 0.4f, param1 = 60f))
            }
            else -> {
                layers.add(LayerConfig(LayerType.CITY_SILHOUETTE, parallaxSpeed = 0.8f, colors = paletteInts))
            }
        }

        // 4. Topic-Specific Object / Subject Layer mapping
        val objectTagEnum = try {
            ObjectTag.valueOf(slide.objectTag.uppercase())
        } catch (_: Exception) {
            ObjectTag.NONE
        }

        val resolvedTag = if (objectTagEnum != ObjectTag.NONE) {
            objectTagEnum
        } else {
            val sub = "${slide.visualSubject} ${slide.voiceText}".lowercase()
            when {
                sub.contains("brain") || sub.contains("neuron") || sub.contains("mind") || sub.contains("dimagh") || sub.contains("cells") -> ObjectTag.BRAIN_NEURON
                sub.contains("engine") || sub.contains("piston") || sub.contains("car") || sub.contains("machine") || sub.contains("gaadi") -> ObjectTag.ENGINE_PISTON
                sub.contains("eiffel") || sub.contains("tower") || sub.contains("paris") -> ObjectTag.EIFFEL_TOWER
                sub.contains("planet") || sub.contains("galaxy") || sub.contains("space") || sub.contains("star") || sub.contains("astronaut") -> ObjectTag.COSMIC_BODY
                sub.contains("history") || sub.contains("monument") || sub.contains("building") -> ObjectTag.HISTORICAL_MONUMENT
                else -> ObjectTag.NONE
            }
        }

        if (resolvedTag != ObjectTag.NONE) {
            layers.add(LayerConfig(LayerType.SHAPES, parallaxSpeed = 0.5f, colors = paletteInts, objectTag = resolvedTag))
        }

        // 5. Weather FX
        when (weather) {
            "RAIN", "STORM" -> {
                layers.add(LayerConfig(LayerType.RAIN_OR_SNOW, parallaxSpeed = 1.2f, param1 = 60f))
                layers.add(LayerConfig(LayerType.GRID_OR_LINES, parallaxSpeed = 0.4f)) // Lightning
            }
            "SNOW" -> layers.add(LayerConfig(LayerType.RAIN_OR_SNOW, parallaxSpeed = 1.0f, param1 = 40f))
            "FOG", "DUST" -> layers.add(LayerConfig(LayerType.FOG, parallaxSpeed = 0.5f))
            "CLOUDS" -> layers.add(LayerConfig(LayerType.CLOUDS, parallaxSpeed = 0.6f))
            else -> {}
        }

        val intensity = when (mood) {
            "FEAR", "SUSPENSE" -> 1.4f
            "ENERGY", "JOY" -> 1.2f
            else -> 1.0f
        }

        return SceneSpec(
            name = "${slide.location}_${slide.timeOfDay}_${slide.mood}",
            palette = paletteInts,
            intensity = intensity,
            layers = layers
        )
    }
}
