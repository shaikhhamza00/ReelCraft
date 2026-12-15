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

            val file = File(context.filesDir, "mascot_${charName.ifBlank { "hero" }}.png")
            FileOutputStream(file).use { out ->
                originalBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            file
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save character image", e)
            null
        }
    }

    fun processBitmap(bmp: Bitmap): Bitmap {
        // Return original bitmap as-is without any background removal or cropping
        return bmp
    }
}
