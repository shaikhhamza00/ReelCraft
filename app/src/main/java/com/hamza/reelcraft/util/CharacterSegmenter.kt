package com.hamza.reelcraft.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.google.mlkit.vision.segmentation.Segmentation
import kotlinx.coroutines.tasks.await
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

            val options = SelfieSegmenterOptions.Builder().build()
            val segmenter = Segmentation.getClient(options)
            val inputImage = InputImage.fromBitmap(bmp, 0)
            
            val mask = segmenter.process(inputImage).await()
            val buffer = mask.buffer
            val width = bmp.width
            val height = bmp.height
            val outputBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

            buffer.rewind()
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val confidence = buffer.float
                    if (confidence > 0.5f) {
                        outputBitmap.setPixel(x, y, bmp.getPixel(x, y))
                    } else {
                        outputBitmap.setPixel(x, y, android.graphics.Color.TRANSPARENT)
                    }
                }
            }

            val outlinedBitmap = applyStickerOutlineAndShadow(outputBitmap)

            val file = File(context.filesDir, "mascot_${charName.ifBlank { "hero" }}.png")
            FileOutputStream(file).use { out ->
                outlinedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            file
        } catch (e: Exception) {
            Log.e(TAG, "Failed to segment character", e)
            null
        }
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
