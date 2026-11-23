package com.hamza.reelcraft.render

import android.graphics.Color
import com.hamza.reelcraft.model.LayerConfig
import com.hamza.reelcraft.model.LayerType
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

        // 1. Sky / Background Gradient based on timeOfDay & styleBible
        val skyColors = when (slide.timeOfDay.uppercase()) {
            "DAWN" -> listOf(Color.parseColor("#FED7AA"), Color.parseColor("#F472B6"), Color.parseColor("#1E1B4B"))
            "DAY" -> listOf(Color.parseColor("#38BDF8"), Color.parseColor("#bae6fd"), Color.parseColor("#0284c7"))
            "GOLDEN_HOUR" -> listOf(Color.parseColor("#F59E0B"), Color.parseColor("#EA580C"), Color.parseColor("#450A0A"))
            "DUSK" -> listOf(Color.parseColor("#7C3AED"), Color.parseColor("#DB2777"), Color.parseColor("#1F1E33"))
            else -> paletteInts // NIGHT
        }
        layers.add(LayerConfig(LayerType.GRADIENT_SKY, parallaxSpeed = 0.1f, colors = skyColors))

        // 2. Celestial object (Sun or Moon) based on timeOfDay
        if (slide.timeOfDay.uppercase() == "NIGHT") {
            layers.add(LayerConfig(LayerType.STARS, parallaxSpeed = 0.3f, param1 = 30f))
            layers.add(LayerConfig(LayerType.MOON_OR_SUN, parallaxSpeed = 0.4f, colors = listOf(Color.parseColor("#FEF08A"), Color.parseColor("#FACC15")), param1 = 55f))
        } else if (slide.timeOfDay.uppercase() != "DUSK") {
            layers.add(LayerConfig(LayerType.MOON_OR_SUN, parallaxSpeed = 0.4f, colors = listOf(Color.parseColor("#FDE047"), Color.parseColor("#F97316")), param1 = 65f))
        }

        // 3. Location-specific base layers
        when (slide.location.uppercase()) {
            "STREET", "ROAD", "MARKET", "SCHOOL", "HOSPITAL" -> {
                layers.add(LayerConfig(LayerType.CITY_SILHOUETTE, parallaxSpeed = 0.8f, colors = paletteInts))
            }
            "VILLAGE", "FOREST", "DESERT", "MOUNTAIN" -> {
                layers.add(LayerConfig(LayerType.MOUNTAINS_OR_DUNES, parallaxSpeed = 0.7f, colors = paletteInts))
            }
            "SEA", "SKYLINE" -> {
                layers.add(LayerConfig(LayerType.WAVES, parallaxSpeed = 0.9f, colors = paletteInts))
            }
            "MOSQUE" -> {
                layers.add(LayerConfig(LayerType.MOSQUE_SILHOUETTE, parallaxSpeed = 0.6f, colors = paletteInts))
            }
            "SPACE" -> {
                layers.add(LayerConfig(LayerType.SPACE_NEBULA, parallaxSpeed = 0.2f, colors = paletteInts))
                layers.add(LayerConfig(LayerType.STARS, parallaxSpeed = 0.4f, param1 = 50f))
            }
            else -> {
                layers.add(LayerConfig(LayerType.BLOBS_GRADIENT, parallaxSpeed = 0.3f, colors = paletteInts))
            }
        }

        // 4. Weather FX
        when (slide.weather.uppercase()) {
            "RAIN", "STORM" -> layers.add(LayerConfig(LayerType.RAIN_OR_SNOW, parallaxSpeed = 1.2f, param1 = 40f))
            "SNOW" -> layers.add(LayerConfig(LayerType.RAIN_OR_SNOW, parallaxSpeed = 1.0f, param1 = 30f))
            "FOG", "DUST" -> layers.add(LayerConfig(LayerType.FOG, parallaxSpeed = 0.5f))
            "CLOUDS" -> layers.add(LayerConfig(LayerType.CLOUDS, parallaxSpeed = 0.6f))
            else -> {}
        }

        // 5. FX from slide.fx list
        for (fx in slide.fx) {
            when (fx.uppercase()) {
                "SPARKS", "EMBERS" -> layers.add(LayerConfig(LayerType.EMBERS_OR_SPARKS, parallaxSpeed = 1.1f, param1 = 20f))
                "LIGHTNING" -> layers.add(LayerConfig(LayerType.GRID_OR_LINES, parallaxSpeed = 0.5f))
                else -> {}
            }
        }

        val intensity = when (slide.mood.uppercase()) {
            "FEAR", "SUSPENSE" -> 1.3f
            "ENERGY", "JOY" -> 1.2f
            else -> 1.0f
        }

        return SceneSpec(
            name = "${slide.location}_${slide.timeOfDay}",
            palette = paletteInts,
            intensity = intensity,
            layers = layers
        )
    }
}
