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
        
        val bob = sin(timeSec * 4f) * 6f
        canvas.translate(0f, bob)

        // Draw full image as-is (size 240x240px)
        val size = 240f
        val bmpX = posX - (size / 2f)
        val bmpY = posY - (size / 2f)

        val scaled = Bitmap.createScaledBitmap(bitmap, size.toInt(), size.toInt(), true)
        canvas.drawBitmap(scaled, bmpX, bmpY, paint)

        if (!reaction.isNullOrBlank()) {
            drawReactionBubble(canvas, posX + (size / 2f), bmpY - 20f, reaction)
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
