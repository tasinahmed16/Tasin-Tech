package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NewsFrameGenerator {

  suspend fun generateCustomFramePng(
    context: Context,
    channelId: Int,
    channelName: String,
    badgeText: String,
    tickerText: String,
    primaryColorInt: Int,
    logoImageUri: Uri? = null,
  ): String? =
    withContext(Dispatchers.IO) {
      try {
        val framesDir = File(context.filesDir, "channel_frames").apply { mkdirs() }
        framesDir.listFiles()?.forEach { file ->
          if (file.name.startsWith("channel_${channelId}_")) file.delete()
        }
        val outFile = File(framesDir, "channel_${channelId}_${System.currentTimeMillis()}.png")

        val width = 1280
        val height = 720
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val darkSecondary = darkenColor(primaryColorInt, 0.28f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Outer broadcast frame border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 10f
        paint.color = primaryColorInt
        canvas.drawRect(5f, 5f, width - 5f, height - 5f, paint)

        // Top-left LIVE pill
        paint.style = Paint.Style.FILL
        paint.color = 0xFFE11D48.toInt()
        canvas.drawRoundRect(RectF(36f, 28f, 168f, 74f), 10f, 10f, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(60f, 51f, 7f, paint)
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("LIVE", 78f, 59f, paint)

        // Top-right Logo or Badge
        val optionalLogoBmp =
          logoImageUri?.let { uri ->
            try {
              context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            } catch (_: Exception) {
              null
            }
          }

        if (optionalLogoBmp != null) {
          val maxW = 200f
          val aspect = optionalLogoBmp.height.toFloat() / optionalLogoBmp.width.toFloat().coerceAtLeast(1f)
          val drawH = (maxW * aspect).coerceAtMost(96f)
          val drawW = drawH / aspect.coerceAtLeast(0.1f)
          val logoRect = RectF(width - drawW - 34f, 24f, width - 34f, 24f + drawH)
          canvas.drawBitmap(
            optionalLogoBmp,
            null,
            logoRect,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
          )
          optionalLogoBmp.recycle()
        } else {
          val safeBadge = badgeText.trim().ifBlank { channelName.take(8) }
          val logoRect = RectF(width - 270f, 26f, width - 34f, 88f)
          paint.shader =
            LinearGradient(
              logoRect.left,
              logoRect.top,
              logoRect.right,
              logoRect.bottom,
              primaryColorInt,
              darkSecondary,
              Shader.TileMode.CLAMP,
            )
          canvas.drawRoundRect(logoRect, 14f, 14f, paint)
          paint.shader = null
          paint.style = Paint.Style.STROKE
          paint.strokeWidth = 3f
          paint.color = 0x99FFFFFF.toInt()
          canvas.drawRoundRect(logoRect, 14f, 14f, paint)

          paint.style = Paint.Style.FILL
          paint.color = Color.WHITE
          paint.textSize = 25f
          paint.textAlign = Paint.Align.CENTER
          canvas.drawText(safeBadge, logoRect.centerX(), logoRect.centerY() + 9f, paint)
        }

        // Bottom broadcast lower-third bar
        val barTop = height - 96f
        paint.style = Paint.Style.FILL
        paint.color = darkSecondary
        paint.alpha = 238
        canvas.drawRect(0f, barTop, width.toFloat(), height.toFloat(), paint)
        paint.alpha = 255

        val slashPath =
          Path().apply {
            moveTo(0f, barTop)
            lineTo(310f, barTop)
            lineTo(280f, height.toFloat())
            lineTo(0f, height.toFloat())
            close()
          }
        paint.color = primaryColorInt
        canvas.drawPath(slashPath, paint)

        paint.color = primaryColorInt
        canvas.drawRect(0f, barTop - 4f, width.toFloat(), barTop, paint)

        paint.color = Color.WHITE
        paint.textSize = 25f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(channelName.trim().ifBlank { "চ্যানেল $channelId" }, 26f, barTop + 58f, paint)

        val safeTicker = tickerText.trim().ifBlank { "ব্রেকিং নিউজ • সরাসরি সম্প্রচার" }
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(safeTicker, 330f, barTop + 58f, paint)

        // Keep center video viewport completely transparent
        val clearPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
        canvas.drawRect(22f, 102f, width - 22f, barTop - 8f, clearPaint)

        FileOutputStream(outFile).use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        outFile.absolutePath
      } catch (_: Exception) {
        null
      }
    }

  private fun darkenColor(color: Int, factor: Float): Int {
    val r = ((Color.red(color) * factor).toInt()).coerceIn(0, 255)
    val g = ((Color.green(color) * factor).toInt()).coerceIn(0, 255)
    val b = ((Color.blue(color) * factor).toInt()).coerceIn(0, 255)
    return Color.rgb(r, g, b)
  }
}
