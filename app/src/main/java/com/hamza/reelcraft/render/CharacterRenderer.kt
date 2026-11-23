package com.hamza.reelcraft.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color as AndroidColor
import kotlin.math.sin

object CharacterRenderer {
    private val paint = Paint().apply { isAntiAlias = true }
    private val bubblePaint = Paint().apply { color = AndroidColor.WHITE; style = Paint.Style.FILL; isAntiAlias = true }
    private val textPaint = Paint().apply { color = AndroidColor.BLACK; textSize = 32f; isAntiAlias = true }

    fun drawCharacter(
        canvas: Canvas,
        bitmap: Bitmap?,
        pose: String,
        posX: Float,
        posY: Float,
        timeSec: Float,
        reaction: String? = null
    ) {
        if (bitmap == null || bitmap.isRecycled) return

        canvas.save()
        
        val bob = sin(timeSec * 4f) * 8f
        var scale = 1.0f
        var rotation = 0f

        when (pose.uppercase()) {
            "WALK" -> {
                rotation = sin(timeSec * 8f) * 5f
            }
            "RUN" -> {
                rotation = sin(timeSec * 12f) * 10f
                scale = 1.05f
            }
            "SCARED" -> {
                val shake = (sin(timeSec.toDouble() * 30.0) * 4.0).toFloat()
                canvas.translate(shake, 0f)
            }
            "SURPRISED", "HAPPY" -> {
                scale = 1.15f + (sin(timeSec * 6f) * 0.05f)
            }
            "POINT" -> {
                rotation = 10f
            }
            else -> { // IDLE
                canvas.translate(0f, bob)
            }
        }

        canvas.scale(scale, scale, posX, posY)
        canvas.rotate(rotation, posX, posY)

        val bmpX = posX - (bitmap.width / 2f)
        val bmpY = posY - (bitmap.height / 2f)
        canvas.drawBitmap(bitmap, bmpX, bmpY, paint)

        if (!reaction.isNullOrBlank()) {
            drawReactionBubble(canvas, posX + 60f, bmpY - 30f, reaction)
        }

        canvas.restore()
    }

    private fun drawReactionBubble(canvas: Canvas, cx: Float, cy: Float, reaction: String) {
        canvas.drawCircle(cx, cy, 35f, bubblePaint)
        val bubbleBorder = Paint().apply { color = AndroidColor.BLACK; style = Paint.Style.STROKE; strokeWidth = 3f; isAntiAlias = true }
        canvas.drawCircle(cx, cy, 35f, bubbleBorder)

        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(reaction, cx, cy + 11f, textPaint)
    }
}
