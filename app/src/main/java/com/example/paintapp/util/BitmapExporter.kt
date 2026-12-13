package com.example.paintapp.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.paintapp.model.DrawingElement
import com.example.paintapp.model.DrawingTool
import java.io.File
import java.io.FileOutputStream
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

object BitmapExporter {

    fun renderToBitmap(
        width: Int,
        height: Int,
        backgroundColorArgb: Int,
        elements: List<DrawingElement>
    ): Bitmap {
        val safeWidth = max(1, width)
        val safeHeight = max(1, height)
        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColorArgb)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        for (element in elements) {
            if (element.points.isEmpty()) continue
            paint.color = element.colorArgb
            paint.alpha = (element.alpha * 255).toInt().coerceIn(0, 255)
            paint.strokeWidth = element.strokeWidth

            when (element.tool) {
                DrawingTool.BRUSH, DrawingTool.ERASER -> {
                    if (element.points.size == 1) {
                        val p = element.points.first()
                        val dotPaint = Paint(paint).apply { style = Paint.Style.FILL }
                        canvas.drawCircle(p.x, p.y, element.strokeWidth / 2f, dotPaint)
                    } else {
                        val path = Path()
                        val first = element.points.first()
                        path.moveTo(first.x, first.y)
                        for (i in 1 until element.points.size) {
                            val prev = element.points[i - 1]
                            val curr = element.points[i]
                            val midX = (prev.x + curr.x) / 2f
                            val midY = (prev.y + curr.y) / 2f
                            path.quadTo(prev.x, prev.y, midX, midY)
                        }
                        val last = element.points.last()
                        path.lineTo(last.x, last.y)
                        canvas.drawPath(path, paint)
                    }
                }
                DrawingTool.LINE -> {
                    if (element.points.size >= 2) {
                        val start = element.points.first()
                        val end = element.points.last()
                        canvas.drawLine(start.x, start.y, end.x, end.y, paint)
                    }
                }
                DrawingTool.RECTANGLE -> {
                    if (element.points.size >= 2) {
                        val start = element.points.first()
                        val end = element.points.last()
                        canvas.drawRect(
                            min(start.x, end.x),
                            min(start.y, end.y),
                            max(start.x, end.x),
                            max(start.y, end.y),
                            paint
                        )
                    }
                }
                DrawingTool.CIRCLE -> {
                    if (element.points.size >= 2) {
                        val start = element.points.first()
                        val end = element.points.last()
                        val radius = hypot(end.x - start.x, end.y - start.y)
                        canvas.drawCircle(start.x, start.y, radius, paint)
                    }
                }
            }
        }
        return bitmap
    }

    fun saveToGallery(context: Context, bitmap: Bitmap): Result<Uri> = runCatching {
        val fileName = "Paint_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PaintApp")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Failed to create MediaStore entry")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: error("Failed to open output stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            @Suppress("DEPRECATION")
            val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val appDir = File(picturesDir, "PaintApp").apply { mkdirs() }
            val imageFile = File(appDir, fileName)
            FileOutputStream(imageFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Uri.fromFile(imageFile)
        }
    }

    fun saveToShareCache(context: Context, bitmap: Bitmap): Result<Uri> = runCatching {
        val cacheDir = File(context.cacheDir, "paintings").apply { mkdirs() }
        val file = File(cacheDir, "share_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
