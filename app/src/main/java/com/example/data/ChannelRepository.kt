package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ExportedVideoRecord
import com.example.model.NewsChannelSlot
import com.example.model.OverlayPlacementMode
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.studioDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "newsframe_studio_prefs")

class ChannelRepository(private val context: Context) {

  companion object {
    private val KEY_CHANNELS_JSON = stringPreferencesKey("channels_json_v1")
    private val KEY_EXPORTS_JSON = stringPreferencesKey("exports_json_v1")

    fun defaultChannels(): List<NewsChannelSlot> =
      listOf(
        NewsChannelSlot(
          id = 1,
          name = "চ্যানেল ১",
          accentColorHex = 0xFFEF4444,
        ),
        NewsChannelSlot(
          id = 2,
          name = "চ্যানেল ২",
          accentColorHex = 0xFF06B6D4,
        ),
        NewsChannelSlot(
          id = 3,
          name = "চ্যানেল ৩",
          accentColorHex = 0xFFF59E0B,
        ),
        NewsChannelSlot(
          id = 4,
          name = "চ্যানেল ৪",
          accentColorHex = 0xFF10B981,
        ),
        NewsChannelSlot(
          id = 5,
          name = "চ্যানেল ৫",
          accentColorHex = 0xFF8B5CF6,
        ),
      )
  }

  val channelsFlow: Flow<List<NewsChannelSlot>> =
    context.studioDataStore.data.map { prefs ->
      val raw = prefs[KEY_CHANNELS_JSON]
      if (raw.isNullOrBlank()) {
        defaultChannels()
      } else {
        parseChannels(raw)
      }
    }

  val exportsFlow: Flow<List<ExportedVideoRecord>> =
    context.studioDataStore.data.map { prefs ->
      val raw = prefs[KEY_EXPORTS_JSON]
      if (raw.isNullOrBlank()) {
        emptyList()
      } else {
        parseExports(raw).filter { File(it.filePath).exists() }
      }
    }

  suspend fun saveChannels(channels: List<NewsChannelSlot>) {
    context.studioDataStore.edit { prefs ->
      prefs[KEY_CHANNELS_JSON] = serializeChannels(channels)
    }
  }

  suspend fun addExportRecord(record: ExportedVideoRecord) {
    context.studioDataStore.edit { prefs ->
      val current =
        prefs[KEY_EXPORTS_JSON]?.let { parseExports(it) }?.toMutableList() ?: mutableListOf()
      current.add(0, record)
      val trimmed = current.take(40)
      prefs[KEY_EXPORTS_JSON] = serializeExports(trimmed)
    }
  }

  suspend fun deleteExportRecord(record: ExportedVideoRecord) {
    withContext(Dispatchers.IO) {
      val file = File(record.filePath)
      if (file.exists()) {
        file.delete()
      }
    }
    context.studioDataStore.edit { prefs ->
      val current = prefs[KEY_EXPORTS_JSON]?.let { parseExports(it) } ?: emptyList()
      val updated = current.filterNot { it.id == record.id }
      prefs[KEY_EXPORTS_JSON] = serializeExports(updated)
    }
  }

  suspend fun copyFrameImageToAppStorage(channelId: Int, sourceUri: Uri): String? =
    withContext(Dispatchers.IO) {
      try {
        val framesDir = File(context.filesDir, "channel_frames").apply { mkdirs() }
        // Remove previous files for this channel slot to avoid stale bloat
        framesDir.listFiles()?.forEach { file ->
          if (file.name.startsWith("channel_${channelId}_")) {
            file.delete()
          }
        }
        val destFile = File(framesDir, "channel_${channelId}_${System.currentTimeMillis()}.png")

        val decodedBitmap =
          context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input)
          } ?: return@withContext null

        // Scale down oversized 4K+ PNGs to max 1920px while preserving alpha transparency
        val maxSide = 1920
        val finalBitmap =
          if (decodedBitmap.width > maxSide || decodedBitmap.height > maxSide) {
            val scale =
              minOf(
                maxSide.toFloat() / decodedBitmap.width,
                maxSide.toFloat() / decodedBitmap.height,
              )
            val targetW = (decodedBitmap.width * scale).toInt().coerceAtLeast(1)
            val targetH = (decodedBitmap.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decodedBitmap, targetW, targetH, true).also {
              if (it !== decodedBitmap) decodedBitmap.recycle()
            }
          } else {
            decodedBitmap
          }

        FileOutputStream(destFile).use { out ->
          finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        finalBitmap.recycle()
        destFile.absolutePath
      } catch (_: Exception) {
        null
      }
    }

  suspend fun removeFrameFile(path: String?) {
    if (path.isNullOrBlank()) return
    withContext(Dispatchers.IO) {
      val file = File(path)
      if (file.exists() && file.parentFile?.name == "channel_frames") {
        file.delete()
      }
    }
  }

  fun queryDisplayName(uri: Uri): String {
    var name = "news_video.mp4"
    try {
      context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameIndex >= 0 && cursor.moveToFirst()) {
          name = cursor.getString(nameIndex) ?: name
        }
      }
    } catch (_: Exception) {}
    return name
  }

  private fun serializeChannels(channels: List<NewsChannelSlot>): String {
    val arr = JSONArray()
    channels.forEach { ch ->
      val obj =
        JSONObject().apply {
          put("id", ch.id)
          put("name", ch.name)
          put("frameImagePath", ch.frameImagePath ?: JSONObject.NULL)
          put("placementMode", ch.placementMode.name)
          put("logoScale", ch.logoScale.toDouble())
          put("opacity", ch.opacity.toDouble())
          put("selectedForExport", ch.selectedForExport)
          put("accentColorHex", ch.accentColorHex)
        }
      arr.put(obj)
    }
    return arr.toString()
  }

  private fun parseChannels(json: String): List<NewsChannelSlot> {
    return try {
      val arr = JSONArray(json)
      val defaults = defaultChannels().associateBy { it.id }
      val result = mutableListOf<NewsChannelSlot>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val id = obj.getInt("id")
        val def = defaults[id] ?: NewsChannelSlot(id = id, name = "চ্যানেল $id")
        val rawPath = if (obj.isNull("frameImagePath")) null else obj.optString("frameImagePath")
        val validPath = rawPath?.takeIf { File(it).exists() }
        val modeName = obj.optString("placementMode", OverlayPlacementMode.FULL_FRAME.name)
        val mode =
          OverlayPlacementMode.entries.firstOrNull { it.name == modeName }
            ?: OverlayPlacementMode.FULL_FRAME
        result.add(
          NewsChannelSlot(
            id = id,
            name = obj.optString("name", def.name),
            frameImagePath = validPath,
            placementMode = mode,
            logoScale = obj.optDouble("logoScale", 0.24).toFloat(),
            opacity = obj.optDouble("opacity", 1.0).toFloat(),
            selectedForExport = obj.optBoolean("selectedForExport", true),
            accentColorHex = obj.optLong("accentColorHex", def.accentColorHex),
          )
        )
      }
      if (result.size == 5) result.sortedBy { it.id } else defaultChannels()
    } catch (_: Exception) {
      defaultChannels()
    }
  }

  private fun serializeExports(records: List<ExportedVideoRecord>): String {
    val arr = JSONArray()
    records.forEach { rec ->
      val obj =
        JSONObject().apply {
          put("id", rec.id)
          put("channelId", rec.channelId)
          put("channelName", rec.channelName)
          put("filePath", rec.filePath)
          put("mediaStoreUri", rec.mediaStoreUri ?: JSONObject.NULL)
          put("createdAtMs", rec.createdAtMs)
          put("fileSizeBytes", rec.fileSizeBytes)
          put("aspectRatioLabel", rec.aspectRatioLabel)
        }
      arr.put(obj)
    }
    return arr.toString()
  }

  private fun parseExports(json: String): List<ExportedVideoRecord> {
    return try {
      val arr = JSONArray(json)
      val result = mutableListOf<ExportedVideoRecord>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        result.add(
          ExportedVideoRecord(
            id = obj.getString("id"),
            channelId = obj.getInt("channelId"),
            channelName = obj.getString("channelName"),
            filePath = obj.getString("filePath"),
            mediaStoreUri =
              if (obj.isNull("mediaStoreUri")) null else obj.optString("mediaStoreUri"),
            createdAtMs = obj.getLong("createdAtMs"),
            fileSizeBytes = obj.getLong("fileSizeBytes"),
            aspectRatioLabel = obj.optString("aspectRatioLabel", "১৬:৯ নিউজ"),
          )
        )
      }
      result
    } catch (_: Exception) {
      emptyList()
    }
  }
}
