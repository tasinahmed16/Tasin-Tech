package com.example.video

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.model.ExportAspectRatio
import com.example.model.ExportedVideoRecord
import com.example.model.NewsChannelSlot
import com.example.model.OverlayPlacementMode
import com.example.model.VideoEditConfig
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class NewsVideoExporter(private val context: Context) {

  private var activeTransformer: Transformer? = null

  fun cancelActiveExport() {
    Handler(Looper.getMainLooper()).post {
      activeTransformer?.cancel()
      activeTransformer = null
    }
  }

  @OptIn(UnstableApi::class)
  suspend fun exportChannelVideo(
    channel: NewsChannelSlot,
    videoConfig: VideoEditConfig,
    onProgress: (Int) -> Unit,
  ): ExportedVideoRecord {
    val videoUriStr =
      videoConfig.videoUri ?: throw IllegalStateException("কোনো ভিডিও নির্বাচন করা হয়নি")
    val framePath =
      channel.frameImagePath
        ?: throw IllegalStateException("${channel.name}-এর জন্য ফ্রেইম বা লোগো নেই")

    val targetW = videoConfig.aspectRatio.width
    val targetH = videoConfig.aspectRatio.height

    val overlayBitmap =
      withContext(Dispatchers.IO) {
        buildCompositeOverlayBitmap(
          framePath = framePath,
          placementMode = channel.placementMode,
          logoScale = channel.logoScale,
          breakingText = videoConfig.breakingNewsText,
          targetWidth = targetW,
          targetHeight = targetH,
        )
      }

    val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val safeName =
      channel.name.replace(Regex("[^a-zA-Z0-9\\u0980-\\u09FF_-]"), "_").take(24).ifBlank {
        "Channel_${channel.id}"
      }
    val outputFile = File(exportsDir, "NewsFrame_Ch${channel.id}_${timestamp}.mp4")
    if (outputFile.exists()) outputFile.delete()

    try {
      withContext(Dispatchers.Main) {
        runTransformerExport(
          videoUri = Uri.parse(videoUriStr),
          videoConfig = videoConfig,
          overlayBitmap = overlayBitmap,
          overlayOpacity = channel.opacity,
          outputFile = outputFile,
          onProgress = onProgress,
        )
      }
    } finally {
      if (!overlayBitmap.isRecycled) {
        overlayBitmap.recycle()
      }
    }

    val mediaStoreUri =
      withContext(Dispatchers.IO) {
        saveToDeviceMoviesGallery(
          sourceFile = outputFile,
          displayName = "NewsFrame_${safeName}_${timestamp}.mp4",
        )
      }

    return ExportedVideoRecord(
      id = UUID.randomUUID().toString(),
      channelId = channel.id,
      channelName = channel.name,
      filePath = outputFile.absolutePath,
      mediaStoreUri = mediaStoreUri?.toString(),
      createdAtMs = System.currentTimeMillis(),
      fileSizeBytes = outputFile.length(),
      aspectRatioLabel = videoConfig.aspectRatio.labelBn,
    )
  }

  @OptIn(UnstableApi::class)
  private suspend fun runTransformerExport(
    videoUri: Uri,
    videoConfig: VideoEditConfig,
    overlayBitmap: Bitmap,
    overlayOpacity: Float,
    outputFile: File,
    onProgress: (Int) -> Unit,
  ) =
    suspendCancellableCoroutine { continuation ->
      val mediaItemBuilder = MediaItem.Builder().setUri(videoUri)
      val hasCustomTrim =
        videoConfig.trimStartMs > 0L ||
          (videoConfig.durationMs > 0L && videoConfig.trimEndMs in 1L until videoConfig.durationMs)
      if (hasCustomTrim && videoConfig.trimEndMs > videoConfig.trimStartMs) {
        mediaItemBuilder.setClippingConfiguration(
          MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(videoConfig.trimStartMs)
            .setEndPositionMs(videoConfig.trimEndMs)
            .build()
        )
      }
      val mediaItem = mediaItemBuilder.build()

      val videoEffects = mutableListOf<Effect>()

      // 1. Fit into target broadcast resolution first
      val targetW = videoConfig.aspectRatio.width
      val targetH = videoConfig.aspectRatio.height
      videoEffects.add(
        Presentation.createForWidthAndHeight(
          targetW,
          targetH,
          Presentation.LAYOUT_SCALE_TO_FIT,
        )
      )

      // 2. Scale / shift the news video cleanly underneath the channel frame
      if (videoConfig.videoScale != 1.0f || videoConfig.videoOffsetY != 0.0f) {
        val scale = videoConfig.videoScale.coerceIn(0.5f, 1.8f)
        val translateY = -videoConfig.videoOffsetY.coerceIn(-0.45f, 0.45f) * 2f
        val matrixTransform = MatrixTransformation { _ ->
          Matrix().apply {
            postScale(scale, scale)
            postTranslate(0f, translateY)
          }
        }
        videoEffects.add(matrixTransform)
      }

      // 3. Always place the Channel Frame / Logo ON TOP of the video
      val overlaySettings =
        StaticOverlaySettings.Builder()
          .setAlphaScale(overlayOpacity.coerceIn(0.1f, 1f))
          .build()
      val bitmapOverlay = BitmapOverlay.createStaticBitmapOverlay(overlayBitmap, overlaySettings)
      videoEffects.add(OverlayEffect(listOf(bitmapOverlay)))

      val effects = Effects(emptyList(), videoEffects)
      val editedMediaItem =
        EditedMediaItem.Builder(mediaItem)
          .setRemoveAudio(videoConfig.muteAudio)
          .setEffects(effects)
          .build()

      val mainHandler = Handler(Looper.getMainLooper())
      val progressHolder = ProgressHolder()
      var isFinished = false

      lateinit var progressRunnable: Runnable

      val listener =
        object : Transformer.Listener {
          override fun onCompleted(composition: Composition, exportResult: ExportResult) {
            isFinished = true
            mainHandler.removeCallbacks(progressRunnable)
            activeTransformer = null
            onProgress(100)
            if (continuation.isActive) {
              continuation.resume(Unit)
            }
          }

          override fun onError(
            composition: Composition,
            exportResult: ExportResult,
            exportException: ExportException,
          ) {
            isFinished = true
            mainHandler.removeCallbacks(progressRunnable)
            activeTransformer = null
            if (continuation.isActive) {
              continuation.resumeWithException(exportException)
            }
          }
        }

      val transformer =
        Transformer.Builder(context)
          .setVideoMimeType(MimeTypes.VIDEO_H264)
          .setAudioMimeType(MimeTypes.AUDIO_AAC)
          .addListener(listener)
          .build()

      activeTransformer = transformer

      progressRunnable =
        object : Runnable {
          override fun run() {
            if (isFinished) return
            val state = transformer.getProgress(progressHolder)
            if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
              onProgress(progressHolder.progress.coerceIn(0, 99))
            }
            if (state != Transformer.PROGRESS_STATE_NOT_STARTED && !isFinished) {
              mainHandler.postDelayed(this, 250L)
            }
          }
        }

      continuation.invokeOnCancellation {
        isFinished = true
        mainHandler.removeCallbacks(progressRunnable)
        mainHandler.post {
          transformer.cancel()
          if (activeTransformer === transformer) activeTransformer = null
        }
      }

      transformer.start(editedMediaItem, outputFile.absolutePath)
      mainHandler.postDelayed(progressRunnable, 250L)
    }

  private fun buildCompositeOverlayBitmap(
    framePath: String,
    placementMode: OverlayPlacementMode,
    logoScale: Float,
    breakingText: String,
    targetWidth: Int,
    targetHeight: Int,
  ): Bitmap {
    val canvasBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(canvasBitmap)
    canvas.drawColor(Color.TRANSPARENT)

    val srcBitmap = BitmapFactory.decodeFile(framePath)
    if (srcBitmap != null) {
      val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
      when (placementMode) {
        OverlayPlacementMode.FULL_FRAME -> {
          val dstRect = RectF(0f, 0f, targetWidth.toFloat(), targetHeight.toFloat())
          canvas.drawBitmap(srcBitmap, null, dstRect, paint)
        }
        OverlayPlacementMode.TOP_RIGHT,
        OverlayPlacementMode.TOP_LEFT,
        OverlayPlacementMode.BOTTOM_RIGHT,
        OverlayPlacementMode.BOTTOM_LEFT -> {
          val maxLogoWidth = targetWidth * logoScale.coerceIn(0.10f, 0.45f)
          val aspect = srcBitmap.height.toFloat() / srcBitmap.width.toFloat().coerceAtLeast(1f)
          val drawW = maxLogoWidth
          val drawH = drawW * aspect
          val margin = targetWidth * 0.035f
          val left =
            when (placementMode) {
              OverlayPlacementMode.TOP_LEFT,
              OverlayPlacementMode.BOTTOM_LEFT -> margin
              else -> targetWidth - drawW - margin
            }
          val top =
            when (placementMode) {
              OverlayPlacementMode.TOP_LEFT,
              OverlayPlacementMode.TOP_RIGHT -> margin
              else -> targetHeight - drawH - margin
            }
          val dstRect = RectF(left, top, left + drawW, top + drawH)
          canvas.drawBitmap(srcBitmap, null, dstRect, paint)
        }
      }
      srcBitmap.recycle()
    }

    // Optional live breaking-news ticker strip rendered onto the top overlay layer
    if (breakingText.isNotBlank()) {
      val barH = (targetHeight * 0.085f).coerceAtLeast(52f)
      val barTop = targetHeight - barH
      val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE60F172A.toInt() }
      canvas.drawRect(0f, barTop, targetWidth.toFloat(), targetHeight.toFloat(), bgPaint)

      val tagW = (targetWidth * 0.19f).coerceAtLeast(150f)
      val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFDC2626.toInt() }
      canvas.drawRect(0f, barTop, tagW, targetHeight.toFloat(), tagPaint)

      val labelPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = barH * 0.42f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textAlign = Paint.Align.CENTER
        }
      canvas.drawText("ব্রেকিং", tagW / 2f, barTop + barH * 0.64f, labelPaint)

      val tickerPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = barH * 0.40f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
          textAlign = Paint.Align.LEFT
        }
      canvas.drawText(breakingText.trim(), tagW + 24f, barTop + barH * 0.64f, tickerPaint)
    }

    return canvasBitmap
  }

  private fun saveToDeviceMoviesGallery(sourceFile: File, displayName: String): Uri? {
    if (!sourceFile.exists() || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    return try {
      val values =
        ContentValues().apply {
          put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
          put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
          put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/NewsFrame")
          put(MediaStore.Video.Media.IS_PENDING, 1)
        }
      val resolver = context.contentResolver
      val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
      resolver.openOutputStream(uri)?.use { out ->
        FileInputStream(sourceFile).use { input -> input.copyTo(out) }
      }
      values.clear()
      values.put(MediaStore.Video.Media.IS_PENDING, 0)
      resolver.update(uri, values, null, null)
      uri
    } catch (_: Exception) {
      null
    }
  }
}
