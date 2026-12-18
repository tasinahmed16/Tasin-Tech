package com.example.data

import android.content.Context
import android.graphics.Bitmap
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
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.example.model.NewsChannelSlot
import com.example.model.OverlayPlacementMode
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DemoAssetGenerator {

  private data class DemoChannelPreset(
    val id: Int,
    val name: String,
    val shortBadge: String,
    val primaryColor: Int,
    val secondaryColor: Int,
    val tickerLabel: String,
  )

  private val presets =
    listOf(
      DemoChannelPreset(
        id = 1,
        name = "বাংলা ভিশন টিভি",
        shortBadge = "BV TV",
        primaryColor = 0xFFDC2626.toInt(),
        secondaryColor = 0xFF0F172A.toInt(),
        tickerLabel = "ব্রেকিং নিউজ • সরাসরি সম্প্রচার",
      ),
      DemoChannelPreset(
        id = 2,
        name = "দেশ নিউজ ২৪",
        shortBadge = "DESH 24",
        primaryColor = 0xFF0284C7.toInt(),
        secondaryColor = 0xFF082F49.toInt(),
        tickerLabel = "তাৎক্ষণিক সংবাদ • ২৪ ঘণ্টা",
      ),
      DemoChannelPreset(
        id = 3,
        name = "মেট্রো লাইভ",
        shortBadge = "METRO",
        primaryColor = 0xFFD97706.toInt(),
        secondaryColor = 0xFF1C1917.toInt(),
        tickerLabel = "মেট্রো আপডেট • সরাসরি রিপোর্ট",
      ),
      DemoChannelPreset(
        id = 4,
        name = "প্রভাত টাইমস",
        shortBadge = "PROVAT",
        primaryColor = 0xFF059669.toInt(),
        secondaryColor = 0xFF022C22.toInt(),
        tickerLabel = "সকালের শিরোনাম • বিশেষ বুলেটিন",
      ),
      DemoChannelPreset(
        id = 5,
        name = "সময় এক্সপ্রেস",
        shortBadge = "SOMOY X",
        primaryColor = 0xFF7C3AED.toInt(),
        secondaryColor = 0xFF1E1B4B.toInt(),
        tickerLabel = "এক্সপ্রেস ডেস্ক • লাইভ আপডেট",
      ),
    )

  suspend fun generateDemoChannelFrames(context: Context): List<NewsChannelSlot> =
    withContext(Dispatchers.IO) {
      val framesDir = File(context.filesDir, "channel_frames").apply { mkdirs() }
      presets.map { preset ->
        framesDir.listFiles()?.forEach { file ->
          if (file.name.startsWith("channel_${preset.id}_")) file.delete()
        }
        val file = File(framesDir, "channel_${preset.id}_${System.currentTimeMillis()}.png")
        val bmp = createBroadcastFrameBitmap(preset, 1280, 720)
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
        bmp.recycle()
        NewsChannelSlot(
          id = preset.id,
          name = preset.name,
          frameImagePath = file.absolutePath,
          placementMode = OverlayPlacementMode.FULL_FRAME,
          logoScale = 0.24f,
          opacity = 1.0f,
          selectedForExport = true,
          accentColorHex = preset.primaryColor.toLong() and 0xFFFFFFFFL,
        )
      }
    }

  private fun createBroadcastFrameBitmap(
    preset: DemoChannelPreset,
    width: Int,
    height: Int,
  ): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.TRANSPARENT)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Subtle sleek top & side frame border so the news video sits cleanly inside
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 10f
    paint.color = preset.primaryColor
    canvas.drawRect(5f, 5f, width - 5f, height - 5f, paint)

    // Top-left LIVE pill
    paint.style = Paint.Style.FILL
    paint.color = 0xFFE11D48.toInt()
    val liveRect = RectF(36f, 28f, 168f, 74f)
    canvas.drawRoundRect(liveRect, 10f, 10f, paint)

    paint.color = Color.WHITE
    canvas.drawCircle(60f, 51f, 7f, paint)
    paint.textSize = 24f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    paint.textAlign = Paint.Align.LEFT
    canvas.drawText("LIVE", 78f, 59f, paint)

    // Top-right Channel Logo Badge
    val logoRect = RectF(width - 260f, 26f, width - 34f, 88f)
    paint.shader =
      LinearGradient(
        logoRect.left,
        logoRect.top,
        logoRect.right,
        logoRect.bottom,
        preset.primaryColor,
        preset.secondaryColor,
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
    paint.textSize = 26f
    paint.textAlign = Paint.Align.CENTER
    canvas.drawText(preset.shortBadge, logoRect.centerX(), logoRect.centerY() + 9f, paint)

    // Bottom broadcast news bar (lower-third)
    val barTop = height - 96f
    paint.color = preset.secondaryColor
    paint.alpha = 235
    canvas.drawRect(0f, barTop, width.toFloat(), height.toFloat(), paint)
    paint.alpha = 255

    // Accent diagonal slash on left of lower-third
    val slashPath =
      Path().apply {
        moveTo(0f, barTop)
        lineTo(310f, barTop)
        lineTo(280f, height.toFloat())
        lineTo(0f, height.toFloat())
        close()
      }
    paint.color = preset.primaryColor
    canvas.drawPath(slashPath, paint)

    // Top accent divider line above lower-third
    paint.color = preset.primaryColor
    canvas.drawRect(0f, barTop - 4f, width.toFloat(), barTop, paint)

    paint.color = Color.WHITE
    paint.textSize = 26f
    paint.textAlign = Paint.Align.LEFT
    canvas.drawText(preset.name, 28f, barTop + 58f, paint)

    paint.textSize = 24f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    canvas.drawText(preset.tickerLabel, 330f, barTop + 58f, paint)

    // Ensure center video viewport stays 100% transparent
    val clearPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    canvas.drawRect(24f, 100f, width - 24f, barTop - 8f, clearPaint)

    return bitmap
  }

  /**
   * Generates a real, valid 4-second 720p H.264 MP4 video clip locally so users can test
   * live preview and 5-channel Media3 batch export immediately even on a fresh device.
   */
  suspend fun generateDemoNewsVideo(context: Context): Pair<Uri, String>? =
    withContext(Dispatchers.IO) {
      val demoDir = File(context.cacheDir, "demo_media").apply { mkdirs() }
      val outputFile = File(demoDir, "sample_news_footage.mp4")
      if (outputFile.exists() && outputFile.length() > 10_000L) {
        return@withContext Uri.fromFile(outputFile) to "sample_news_footage.mp4"
      }

      val width = 1280
      val height = 720
      val fps = 24
      val totalFrames = fps * 3 // 3 seconds
      val bitRate = 2_000_000

      var encoder: MediaCodec? = null
      var muxer: MediaMuxer? = null
      try {
        val format =
          MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(
              MediaFormat.KEY_COLOR_FORMAT,
              MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface,
            )
            setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
          }

        encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = encoder.createInputSurface()
        encoder.start()

        muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        for (frameIndex in 0 until totalFrames) {
          val canvas = inputSurface.lockCanvas(null)
          try {
            val t = frameIndex.toFloat() / totalFrames.toFloat()
            val bgPaint =
              Paint().apply {
                shader =
                  LinearGradient(
                    0f,
                    0f,
                    width.toFloat(),
                    height.toFloat(),
                    0xFF1E293B.toInt(),
                    0xFF0F172A.toInt(),
                    Shader.TileMode.CLAMP,
                  )
              }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Animated broadcast studio globe / grid lines
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = 0x3338BDF8
            for (x in 0..width step 80) {
              canvas.drawLine(x.toFloat(), 0f, x.toFloat(), height.toFloat(), paint)
            }
            for (y in 0..height step 80) {
              canvas.drawLine(0f, y.toFloat(), width.toFloat(), y.toFloat(), paint)
            }

            // Animated pulse rings representing live satellite feed
            val cx = width * 0.5f + kotlin.math.sin(t * Math.PI * 2).toFloat() * 110f
            val cy = height * 0.45f
            paint.style = Paint.Style.FILL
            paint.color = 0x440EA5E9
            canvas.drawCircle(cx, cy, 135f, paint)
            paint.color = 0x8838BDF8.toInt()
            canvas.drawCircle(cx, cy, 78f, paint)

            // News studio subject silhouette / desk card
            paint.color = 0xFF334155.toInt()
            canvas.drawRoundRect(RectF(260f, 200f, 1020f, 520f), 28f, 28f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            paint.color = 0xFF38BDF8.toInt()
            canvas.drawRoundRect(RectF(260f, 200f, 1020f, 520f), 28f, 28f, paint)

            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 44f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("NEWS STUDIO FOOTAGE", width / 2f, 340f, paint)

            paint.color = 0xFF94A3B8.toInt()
            paint.textSize = 28f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val sec = frameIndex / fps
            val f = frameIndex % fps
            canvas.drawText(
              String.format("CAM-01  •  00:00:%02d:%02d", sec, f),
              width / 2f,
              405f,
              paint,
            )
          } finally {
            inputSurface.unlockCanvasAndPost(canvas)
          }

          Thread.sleep(36L)
          drainEncoder(encoder, muxer, bufferInfo, false, trackIndex, muxerStarted).let {
            (newTrack, started) ->
            trackIndex = newTrack
            muxerStarted = started
          }
        }

        encoder.signalEndOfInputStream()
        drainEncoder(encoder, muxer, bufferInfo, true, trackIndex, muxerStarted)
        outputFile.takeIf { it.exists() && it.length() > 0 }?.let {
          Uri.fromFile(it) to "sample_news_footage.mp4"
        }
      } catch (_: Exception) {
        null
      } finally {
        try {
          encoder?.stop()
        } catch (_: Exception) {}
        try {
          encoder?.release()
        } catch (_: Exception) {}
        try {
          muxer?.stop()
        } catch (_: Exception) {}
        try {
          muxer?.release()
        } catch (_: Exception) {}
      }
    }

  private fun drainEncoder(
    encoder: MediaCodec,
    muxer: MediaMuxer,
    bufferInfo: MediaCodec.BufferInfo,
    endOfStream: Boolean,
    initialTrackIndex: Int,
    initialMuxerStarted: Boolean,
  ): Pair<Int, Boolean> {
    var trackIndex = initialTrackIndex
    var muxerStarted = initialMuxerStarted
    var eosSpin = 0
    while (true) {
      val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, 10_000)
      if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
        if (!endOfStream || ++eosSpin > 150) break
      } else if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
        if (!muxerStarted) {
          trackIndex = muxer.addTrack(encoder.outputFormat)
          muxer.start()
          muxerStarted = true
        }
      } else if (outputIndex >= 0) {
        eosSpin = 0
        val encodedData = encoder.getOutputBuffer(outputIndex) ?: continue
        if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
          bufferInfo.size = 0
        }
        if (bufferInfo.size > 0 && muxerStarted) {
          encodedData.position(bufferInfo.offset)
          encodedData.limit(bufferInfo.offset + bufferInfo.size)
          muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
        }
        encoder.releaseOutputBuffer(outputIndex, false)
        if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
          break
        }
      }
    }
    return trackIndex to muxerStarted
  }
}
