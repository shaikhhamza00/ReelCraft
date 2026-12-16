package com.hamza.reelcraft.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream

object CharacterSegmenter {
    private const val TAG = "CharacterSegmenter"

    suspend fun segmentAndSaveCharacter(context: Context, imageUri: Uri, charName: String): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(imageUri) ?: return null
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            if (originalBitmap == null) return null

            val processed = processBitmap(originalBitmap)

            val file = File(context.filesDir, "mascot_${charName.ifBlank { "hero" }}.png")
            FileOutputStream(file).use { out ->
                processed.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            file
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save character image", e)
            null
        }
    }

    fun processBitmap(bmp: Bitmap): Bitmap {
        val width = bmp.width
        val height = bmp.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = bmp.getPixel(x, y)
                val red = android.graphics.Color.red(pixel)
                val green = android.graphics.Color.green(pixel)
                val blue = android.graphics.Color.blue(pixel)

                // Robust JPEG-artifact-tolerant green screen removal
                val isGreen = (green > 50 && green > (red * 1.15) && green > (blue * 1.15)) ||
                              (green > 70 && red < 130 && blue < 130) ||
                              (green > red + 15 && green > blue + 15 && green > 60)

                if (isGreen) {
                    output.setPixel(x, y, android.graphics.Color.TRANSPARENT)
                } else {
                    output.setPixel(x, y, pixel)
                }
            }
        }
        return applyStickerOutlineAndShadow(output)
    }

    private fun applyStickerOutlineAndShadow(src: Bitmap): Bitmap {
        val pad = 12
        val w = src.width + pad * 2
        val h = src.height + pad * 2
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        canvas.save()
        canvas.translate(pad.toFloat(), pad.toFloat())

        val offsets = listOf(-4f to 0f, 4f to 0f, 0f to -4f, 0f to 4f)
        for (offset in offsets) {
            canvas.save()
            canvas.translate(offset.first, offset.second)
            val p = Paint().apply {
                color = android.graphics.Color.WHITE
                isAntiAlias = true
            }
            canvas.drawBitmap(src, 0f, 0f, p)
            canvas.restore()
        }

        canvas.drawBitmap(src, 0f, 0f, null)
        canvas.restore()
        return result
    }
}
