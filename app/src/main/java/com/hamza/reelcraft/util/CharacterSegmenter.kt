package com.hamza.reelcraft.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.util.LinkedList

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

            val processed = processBitmap(bmp)

            val file = File(context.filesDir, "mascot_${charName.ifBlank { "hero" }}.png")
            FileOutputStream(file).use { out ->
                processed.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            file
        } catch (e: Exception) {
            Log.e(TAG, "Failed to process character image", e)
            null
        }
    }

    fun processBitmap(bmp: Bitmap): Bitmap {
        val transparentBmp = removeGreenBackgroundFloodFill(bmp)
        return applyStickerOutlineAndShadow(transparentBmp)
    }

    private fun removeGreenBackgroundFloodFill(bmp: Bitmap): Bitmap {
        val width = bmp.width
        val height = bmp.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        for (y in 0 until height) {
            for (x in 0 until width) {
                output.setPixel(x, y, bmp.getPixel(x, y))
            }
        }

        val cornerColor = bmp.getPixel(0, 0)
        val cRed = android.graphics.Color.red(cornerColor)
        val cGreen = android.graphics.Color.green(cornerColor)
        val cBlue = android.graphics.Color.blue(cornerColor)

        val visited = Array(height) { BooleanArray(width) }
        val queue = LinkedList<Pair<Int, Int>>()

        fun addIfBg(x: Int, y: Int) {
            if (x in 0 until width && y in 0 until height && !visited[y][x]) {
                visited[y][x] = true
                val px = output.getPixel(x, y)
                val pr = android.graphics.Color.red(px)
                val pg = android.graphics.Color.green(px)
                val pb = android.graphics.Color.blue(px)

                val diff = Math.abs(pr - cRed) + Math.abs(pg - cGreen) + Math.abs(pb - cBlue)
                val isGreenDominant = pg > 60 && pg > pr * 1.1f && pg > pb * 1.1f

                if (diff < 100 || isGreenDominant) {
                    output.setPixel(x, y, android.graphics.Color.TRANSPARENT)
                    queue.add(x to y)
                }
            }
        }

        for (x in 0 until width) {
            addIfBg(x, 0)
            addIfBg(x, height - 1)
        }
        for (y in 0 until height) {
            addIfBg(0, y)
            addIfBg(width - 1, y)
        }

        while (queue.isNotEmpty()) {
            val (cx, cy) = queue.poll()!!
            addIfBg(cx + 1, cy)
            addIfBg(cx - 1, cy)
            addIfBg(cx, cy + 1)
            addIfBg(cx, cy - 1)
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
