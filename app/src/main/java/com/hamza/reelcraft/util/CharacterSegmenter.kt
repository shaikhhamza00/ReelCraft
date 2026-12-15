package com.hamza.reelcraft.util

import android.content.Context
import android.graphics.Bitmap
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
            val originalBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            if (originalBitmap == null) return null

            val maxDim = 512
            val scale = maxDim.toFloat() / Math.max(originalBitmap.width, originalBitmap.height)
            val bmp = if (scale < 1f) {
                Bitmap.createScaledBitmap(originalBitmap, (originalBitmap.width * scale).toInt(), (originalBitmap.height * scale).toInt(), true)
            } else {
                originalBitmap
            }

            // Remove green screen / chroma key background automatically
            val transparentBmp = removeGreenBackground(bmp)

            // Apply 6px white sticker outline + soft shadow
            val outlinedBitmap = applyStickerOutlineAndShadow(transparentBmp)

            val file = File(context.filesDir, "mascot_${charName.ifBlank { "hero" }}.png")
            FileOutputStream(file).use { out ->
                outlinedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            file
        } catch (e: Exception) {
            Log.e(TAG, "Failed to process character image", e)
            null
        }
    }

    private fun removeGreenBackground(bmp: Bitmap): Bitmap {
        val width = bmp.width
        val height = bmp.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = bmp.getPixel(x, y)
                val red = android.graphics.Color.red(pixel)
                val green = android.graphics.Color.green(pixel)
                val blue = android.graphics.Color.blue(pixel)

                // Chroma Key: Check if pixel is green screen (Green channel dominant)
                val isGreen = green > 80 && green > (red * 1.25) && green > (blue * 1.25)
                if (isGreen) {
                    output.setPixel(x, y, android.graphics.Color.TRANSPARENT)
                } else {
                    output.setPixel(x, y, pixel)
                }
            }
        }
        return output
    }

    private fun applyStickerOutlineAndShadow(src: Bitmap): Bitmap {
        val pad = 16
        val w = src.width + pad * 2
        val h = src.height + pad * 2
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        canvas.save()
        canvas.translate(pad.toFloat(), pad.toFloat())
        
        val offsets = listOf(-6f to 0f, 6f to 0f, 0f to -6f, 0f to 6f, -4f to -4f, 4f to 4f, -4f to -4f, 4f to -4f)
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
