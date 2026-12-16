package com.hamza.reelcraft.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color as AndroidColor
import android.graphics.Path
import android.util.Log

object MascotPresets {
    private const val TAG = "MascotPresets"

    fun loadAssetMascot(context: Context, path: String): Bitmap? {
        return try {
            val stream = context.assets.open(path)
            val bmp = BitmapFactory.decodeStream(stream)
            stream.close()
            bmp
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load asset mascot $path", e)
            null
        }
    }

    fun createRoboCatBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply { isAntiAlias = true }

        // Cat head (Metallic blue)
        paint.color = AndroidColor.parseColor("#3B82F6")
        canvas.drawCircle(100f, 100f, 70f, paint)

        // Ears
        val path = Path().apply {
            moveTo(45f, 50f)
            lineTo(30f, 10f)
            lineTo(80f, 40f)
            close()
        }
        canvas.drawPath(path, paint)
        val path2 = Path().apply {
            moveTo(155f, 50f)
            lineTo(170f, 10f)
            lineTo(120f, 40f)
            close()
        }
        canvas.drawPath(path2, paint)

        // Glowing Blue Eyes
        paint.color = AndroidColor.parseColor("#22D3EE")
        canvas.drawCircle(75f, 90f, 15f, paint)
        canvas.drawCircle(125f, 90f, 15f, paint)

        // White outline / sticker border effect
        val border = Paint().apply {
            color = AndroidColor.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 6f
            isAntiAlias = true
        }
        canvas.drawCircle(100f, 100f, 70f, border)

        return bmp
    }

    fun createCyberPigeonBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply { isAntiAlias = true }

        // Pigeon body (Steel gray)
        paint.color = AndroidColor.parseColor("#64748B")
        canvas.drawOval(40f, 50f, 160f, 170f, paint)

        // Head
        canvas.drawCircle(100f, 65f, 35f, paint)

        // Glowing Red Eye (Mutant cyborg)
        paint.color = AndroidColor.parseColor("#EF4444")
        canvas.drawCircle(110f, 60f, 8f, paint)

        // Beak
        paint.color = AndroidColor.parseColor("#F59E0B")
        val beak = Path().apply {
            moveTo(130f, 65f)
            lineTo(150f, 70f)
            lineTo(130f, 75f)
            close()
        }
        canvas.drawPath(beak, paint)

        // White outline
        val border = Paint().apply {
            color = AndroidColor.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 6f
            isAntiAlias = true
        }
        canvas.drawOval(40f, 50f, 160f, 170f, border)

        return bmp
    }
}
