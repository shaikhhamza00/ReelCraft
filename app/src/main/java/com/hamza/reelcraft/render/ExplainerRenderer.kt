package com.hamza.reelcraft.render

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.Color as AndroidColor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.hamza.reelcraft.model.ObjectTag
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object ExplainerRenderer {
    private const val WIDTH = 1080
    private const val HEIGHT = 1920

    private val bgPaint = Paint().apply { isAntiAlias = true }
    private val propPaint = Paint().apply { isAntiAlias = true }
    private val textPaint = TextPaint().apply { isAntiAlias = true }
    private val shadowPaint = Paint().apply { isAntiAlias = true }

    fun renderObjectTag(canvas: Canvas, objectTag: ObjectTag, actionType: String, progress: Float) {
        canvas.save()
        val scale = when (actionType.uppercase()) {
            "PULSE" -> 1.0f + (sin(progress * 12f) * 0.15f)
            "SCALE" -> 0.8f + (progress * 0.4f)
            "BOUNCE" -> 1.0f + abs(sin(progress * 10f)) * 0.2f
            else -> 1.0f
        }
        val rotation = when (actionType.uppercase()) {
            "ROTATE" -> progress * 360f
            else -> 0f
        }
        canvas.scale(scale, scale)
        canvas.rotate(rotation)

        when (objectTag) {
            ObjectTag.BRAIN_NEURON -> drawBrainNeurons(canvas, progress)
            ObjectTag.ENGINE_PISTON -> drawEnginePiston(canvas, progress)
            ObjectTag.EIFFEL_TOWER -> drawEiffelTower(canvas, progress)
            ObjectTag.COSMIC_BODY -> drawCosmicBody(canvas, progress)
            ObjectTag.HISTORICAL_MONUMENT -> drawEiffelTower(canvas, progress)
            else -> {}
        }
        canvas.restore()
    }

    private fun drawBrainNeurons(canvas: Canvas, progress: Float) {
        val paint = Paint().apply { isAntiAlias = true }
        val nodes = listOf(
            0f to -120f, -90f to -40f, 90f to -40f,
            -140f to 40f, 0f to 20f, 140f to 40f,
            -70f to 120f, 70f to 120f
        )

        paint.color = AndroidColor.parseColor("#38BDF8")
        paint.strokeWidth = 4f
        for (i in nodes.indices) {
            for (j in i + 1 until nodes.size) {
                val (x1, y1) = nodes[i]
                val (x2, y2) = nodes[j]
                if (Math.hypot((x1 - x2).toDouble(), (y1 - y2).toDouble()) < 160.0) {
                    paint.alpha = ((sin(progress * 8f + i + j) * 100 + 155).toInt()).coerceIn(40, 200)
                    canvas.drawLine(x1, y1, x2, y2, paint)
                }
            }
        }

        for (i in nodes.indices) {
            val (x, y) = nodes[i]
            paint.color = AndroidColor.parseColor("#22D3EE")
            paint.alpha = 255
            val pulse = 12f + sin(progress * 10f + i) * 4f
            canvas.drawCircle(x, y, pulse, paint)
            paint.color = AndroidColor.WHITE
            canvas.drawCircle(x, y, 4f, paint)
        }

        textPaint.color = AndroidColor.WHITE
        textPaint.textSize = 32f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Neural Synapse Activity", 0f, 200f, textPaint)
    }

    private fun drawEnginePiston(canvas: Canvas, progress: Float) {
        val paint = Paint().apply { isAntiAlias = true }
        paint.color = AndroidColor.parseColor("#475569")
        canvas.drawRect(-100f, -180f, 100f, 180f, paint)
        paint.color = AndroidColor.parseColor("#1E293B")
        canvas.drawRect(-80f, -160f, 80f, 160f, paint)

        val pistonY = -60f + sin(progress * 12f) * 70f
        paint.color = AndroidColor.parseColor("#94A3B8")
        canvas.drawRect(-70f, pistonY, 70f, pistonY + 80f, paint)

        paint.color = AndroidColor.parseColor("#CBD5E1")
        paint.strokeWidth = 16f
        canvas.drawLine(0f, pistonY + 80f, 0f, 160f, paint)

        if (pistonY < -30f) {
            paint.color = AndroidColor.parseColor("#FDE047")
            canvas.drawCircle(0f, pistonY - 20f, 30f + (progress * 10f) % 15f, paint)
        }

        textPaint.color = AndroidColor.WHITE
        textPaint.textSize = 32f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Piston & Combustion Cycle", 0f, 240f, textPaint)
    }

    private fun drawEiffelTower(canvas: Canvas, progress: Float) {
        val paint = Paint().apply { isAntiAlias = true }
        paint.color = AndroidColor.parseColor("#94A3B8")
        paint.strokeWidth = 8f

        canvas.drawLine(-120f, 200f, -30f, -80f, paint)
        canvas.drawLine(120f, 200f, 30f, -80f, paint)

        canvas.drawLine(-30f, -80f, 0f, -220f, paint)
        canvas.drawLine(30f, -80f, 0f, -220f, paint)

        canvas.drawRect(-60f, 40f, 60f, 52f, paint)
        canvas.drawRect(-40f, -40f, 40f, -28f, paint)

        paint.color = AndroidColor.parseColor("#FDE047")
        val alpha = ((sin(progress * 10f) * 100 + 155).toInt()).coerceIn(50, 255)
        paint.alpha = alpha
        canvas.drawCircle(0f, -220f, 15f, paint)

        textPaint.color = AndroidColor.WHITE
        textPaint.textSize = 32f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Historical Landmark", 0f, 280f, textPaint)
    }

    private fun drawCosmicBody(canvas: Canvas, progress: Float) {
        val paint = Paint().apply { isAntiAlias = true }
        paint.color = AndroidColor.parseColor("#3B82F6")
        canvas.drawCircle(0f, 0f, 90f, paint)

        paint.color = AndroidColor.parseColor("#60A5FA")
        paint.alpha = 100
        canvas.drawCircle(0f, 0f, 105f, paint)

        canvas.save()
        canvas.rotate(25f)
        paint.color = AndroidColor.parseColor("#F59E0B")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 14f
        paint.alpha = 200
        canvas.drawOval(-150f, -40f, 150f, 40f, paint)
        canvas.restore()

        textPaint.color = AndroidColor.WHITE
        textPaint.textSize = 32f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Cosmic Orbit & Celestial Bodies", 0f, 180f, textPaint)
    }

    fun renderExplainerScene(
        canvas: Canvas,
        captionText: String,
        highlightWords: List<String>,
        propType: String,
        propParamValue: Float,
        progress: Float
    ) {
        bgPaint.color = AndroidColor.parseColor("#1E1B4B")
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        canvas.save()
        canvas.translate(WIDTH / 2f, HEIGHT * 0.4f)
        when (propType.uppercase()) {
            "CLOCK" -> drawClock(canvas, propParamValue)
            "CALENDAR" -> drawCalendar(canvas, propParamValue)
            "DIGITAL_PHONE" -> drawDigitalPhone(canvas, propParamValue)
            "MAP_SLICES" -> drawMapSlices(canvas, progress)
            "COUNTER_NUMBER" -> drawCounter(canvas, propParamValue)
            "BAR_COMPARISON" -> drawBarComparison(canvas, progress)
            else -> drawClock(canvas, propParamValue)
        }
        canvas.restore()

        drawCaptions(canvas, captionText, highlightWords, progress)
    }

    private fun drawClock(canvas: Canvas, progress: Float) {
        val radius = 220f
        propPaint.color = AndroidColor.parseColor("#334155")
        canvas.drawCircle(0f, 0f, radius + 15f, propPaint)
        propPaint.color = AndroidColor.parseColor("#F8FAFC")
        canvas.drawCircle(0f, 0f, radius, propPaint)

        propPaint.color = AndroidColor.parseColor("#64748B")
        propPaint.strokeWidth = 6f
        for (i in 0 until 12) {
            val angle = i * 30f * (Math.PI / 180f).toFloat()
            val startX = sin(angle) * (radius - 25f)
            val startY = -cos(angle) * (radius - 25f)
            val endX = sin(angle) * (radius - 10f)
            val endY = -cos(angle) * (radius - 10f)
            canvas.drawLine(startX, startY, endX, endY, propPaint)
        }

        val hourAngle = (progress * 360f) * (Math.PI / 180f).toFloat()
        val minuteAngle = (progress * 12f * 360f) * (Math.PI / 180f).toFloat()

        propPaint.color = AndroidColor.parseColor("#0F172A")
        propPaint.strokeWidth = 12f
        canvas.drawLine(0f, 0f, sin(hourAngle) * (radius * 0.5f), -cos(hourAngle) * (radius * 0.5f), propPaint)

        propPaint.color = AndroidColor.parseColor("#3B82F6")
        propPaint.strokeWidth = 8f
        canvas.drawLine(0f, 0f, sin(minuteAngle) * (radius * 0.75f), -cos(minuteAngle) * (radius * 0.75f), propPaint)

        propPaint.color = AndroidColor.parseColor("#EF4444")
        canvas.drawCircle(0f, 0f, 14f, propPaint)
    }

    private fun drawCalendar(canvas: Canvas, progress: Float) {
        val w = 380f
        val h = 440f
        val rect = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)

        propPaint.color = AndroidColor.parseColor("#FFFFFF")
        canvas.drawRoundRect(rect, 24f, 24f, propPaint)

        propPaint.color = AndroidColor.parseColor("#EF4444")
        val headerRect = RectF(rect.left, rect.top, rect.right, rect.top + 100f)
        canvas.drawRoundRect(headerRect, 24f, 24f, propPaint)

        textPaint.color = AndroidColor.WHITE
        textPaint.textSize = 42f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("OCTOBER 2024", 0f, rect.top + 65f, textPaint)

        val activeDate = (progress * 30f).toInt().coerceIn(1, 31)
        val gridStartX = rect.left + 40f
        val gridStartY = rect.top + 150f

        for (row in 0 until 5) {
            for (col in 0 until 7) {
                val dateNum = row * 7 + col + 1
                if (dateNum > 31) break
                val cx = gridStartX + col * 44f + 15f
                val cy = gridStartY + row * 52f + 15f

                if (dateNum == activeDate) {
                    propPaint.color = AndroidColor.parseColor("#FFD21F")
                    canvas.drawCircle(cx, cy - 10f, 22f, propPaint)
                    textPaint.color = AndroidColor.parseColor("#0F172A")
                } else {
                    textPaint.color = AndroidColor.parseColor("#334155")
                }
                textPaint.textSize = 28f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText(dateNum.toString(), cx, cy, textPaint)
            }
        }
    }

    private fun drawDigitalPhone(canvas: Canvas, progress: Float) {
        val w = 300f
        val h = 560f
        val rect = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)

        propPaint.color = AndroidColor.parseColor("#0F172A")
        canvas.drawRoundRect(rect, 36f, 36f, propPaint)

        val screenRect = RectF(rect.left + 12f, rect.top + 12f, rect.right - 12f, rect.bottom - 12f)
        propPaint.color = AndroidColor.parseColor("#38BDF8")
        canvas.drawRoundRect(screenRect, 28f, 28f, propPaint)

        textPaint.color = AndroidColor.WHITE
        textPaint.textSize = 56f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("12:45", 0f, screenRect.top + 140f, textPaint)

        textPaint.textSize = 26f
        textPaint.color = AndroidColor.parseColor("#E0F2FE")
        canvas.drawText("TimeZone Sync Active", 0f, screenRect.top + 200f, textPaint)
    }

    private fun drawMapSlices(canvas: Canvas, progress: Float) {
        val colors = listOf("#3B82F6", "#10B981", "#F59E0B", "#EF4444", "#8B5CF6")
        val count = 5

        for (i in 0 until count) {
            val angle = i * (360f / count) * (Math.PI / 180f).toFloat()
            val offset = sin(progress * 6f + i) * 20f
            val cx = sin(angle) * (100f + offset)
            val cy = -cos(angle) * (100f + offset)

            propPaint.color = AndroidColor.parseColor(colors[i % colors.size])
            canvas.drawCircle(cx, cy, 65f, propPaint)

            textPaint.color = AndroidColor.WHITE
            textPaint.textSize = 36f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("#${i + 1}", cx, cy + 12f, textPaint)
        }
    }

    private fun drawCounter(canvas: Canvas, progress: Float) {
        val currentVal = (progress * 1984f).toInt()
        textPaint.color = AndroidColor.parseColor("#FFD21F")
        textPaint.textSize = 110f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(currentVal.toString(), 0f, 0f, textPaint)

        textPaint.textSize = 32f
        textPaint.color = AndroidColor.parseColor("#94A3B8")
        canvas.drawText("GLOBAL TIME ZONES", 0f, 70f, textPaint)
    }

    private fun drawBarComparison(canvas: Canvas, progress: Float) {
        val barWidth = 90f
        val maxH = 360f
        val h1 = maxH * (0.4f + progress * 0.3f)
        val h2 = maxH * (0.8f - progress * 0.2f)

        propPaint.color = AndroidColor.parseColor("#3B82F6")
        canvas.drawRect(-110f, maxH - h1, -110f + barWidth, maxH, propPaint)

        propPaint.color = AndroidColor.parseColor("#10B981")
        canvas.drawRect(20f, maxH - h2, 20f + barWidth, maxH, propPaint)

        textPaint.color = AndroidColor.WHITE
        textPaint.textSize = 28f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("GMT+0", -65f, maxH + 45f, textPaint)
        canvas.drawText("GMT+5", 65f, maxH + 45f, textPaint)
    }

    private fun drawCaptions(canvas: Canvas, captionText: String, highlightWords: List<String>, progress: Float) {
        val marginX = 80
        val contentWidth = WIDTH - (2 * marginX)
        val bottomY = HEIGHT - 300f

        shadowPaint.color = AndroidColor.parseColor("#DD0F172A")
        canvas.drawRoundRect(RectF(marginX.toFloat() - 20f, bottomY - 30f, (WIDTH - marginX + 20).toFloat(), bottomY + 180f), 32f, 32f, shadowPaint)

        val words = captionText.split(" ")
        val visibleCount = ((progress * words.size * 1.5f).toInt()).coerceIn(1, words.size)
        val visibleText = words.take(visibleCount).joinToString(" ")

        val captionPaint = TextPaint().apply {
            color = AndroidColor.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
            setShadowLayer(10f, 0f, 2f, AndroidColor.BLACK)
        }

        val layout = StaticLayout.Builder.obtain(visibleText, 0, visibleText.length, captionPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()

        canvas.save()
        canvas.translate(marginX.toFloat(), bottomY)
        layout.draw(canvas)
        canvas.restore()
    }
}
