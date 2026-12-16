package com.hamza.reelcraft.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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

                // Chroma Key: Remove green background (if green is higher than red and blue)
                val isGreen = green > 50 && green > red && green > blue

                if (isGreen) {
                    output.setPixel(x, y, android.graphics.Color.TRANSPARENT)
                } else {
                    output.setPixel(x, y, pixel)
                }
            }
        }
        return output
    }
}
