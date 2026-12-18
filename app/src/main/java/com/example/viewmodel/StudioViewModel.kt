package com.example.viewmodel

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChannelRepository
import com.example.data.DemoAssetGenerator
import com.example.model.ChannelExportProgress
import com.example.model.ChannelExportStatus
import com.example.model.ExportAspectRatio
import com.example.model.ExportedVideoRecord
import com.example.model.NewsChannelSlot
import com.example.model.OverlayPlacementMode
import com.example.model.VideoEditConfig
import com.example.video.NewsVideoExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StudioViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = ChannelRepository(application)
  private val exporter = NewsVideoExporter(application)

  val channels: StateFlow<List<NewsChannelSlot>> =
    repository.channelsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = ChannelRepository.defaultChannels(),
    )

  val exportHistory: StateFlow<List<ExportedVideoRecord>> =
    repository.exportsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  private val _activePreviewChannelId = MutableStateFlow(1)
  val activePreviewChannelId: StateFlow<Int> = _activePreviewChannelId.asStateFlow()

  private val _videoConfig = MutableStateFlow(VideoEditConfig())
  val videoConfig: StateFlow<VideoEditConfig> = _videoConfig.asStateFlow()

  private val _exportProgressList = MutableStateFlow<List<ChannelExportProgress>>(emptyList())
  val exportProgressList: StateFlow<List<ChannelExportProgress>> = _exportProgressList.asStateFlow()

  private val _isBatchExporting = MutableStateFlow(false)
  val isBatchExporting: StateFlow<Boolean> = _isBatchExporting.asStateFlow()

  private val _isGeneratingDemo = MutableStateFlow(false)
  val isGeneratingDemo: StateFlow<Boolean> = _isGeneratingDemo.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private var batchExportJob: Job? = null

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun setActivePreviewChannel(channelId: Int) {
    _activePreviewChannelId.value = channelId
  }

  fun onVideoPicked(uri: Uri) {
    viewModelScope.launch {
      val displayName = withContext(Dispatchers.IO) { repository.queryDisplayName(uri) }
      val durationMs = extractVideoDurationMs(uri)
      _videoConfig.update {
        it.copy(
          videoUri = uri.toString(),
          videoDisplayName = displayName,
          durationMs = durationMs,
          trimStartMs = 0L,
          trimEndMs = durationMs,
        )
      }
      _snackbarMessage.value = "নিউজ ভিডিও লোড হয়েছে: $displayName"
    }
  }

  private suspend fun extractVideoDurationMs(uri: Uri): Long =
    withContext(Dispatchers.IO) {
      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(getApplication(), uri)
        retriever
          .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
          ?.toLongOrNull()
          ?: 0L
      } catch (_: Exception) {
        0L
      } finally {
        try {
          retriever.release()
        } catch (_: Exception) {}
      }
    }

  fun updateVideoScale(scale: Float) {
    _videoConfig.update { it.copy(videoScale = scale.coerceIn(0.65f, 1.45f)) }
  }

  fun updateVideoOffsetY(offsetY: Float) {
    _videoConfig.update { it.copy(videoOffsetY = offsetY.coerceIn(-0.35f, 0.35f)) }
  }

  fun resetVideoTransform() {
    _videoConfig.update { it.copy(videoScale = 1.0f, videoOffsetY = 0.0f) }
  }

  fun updateAspectRatio(aspectRatio: ExportAspectRatio) {
    _videoConfig.update { it.copy(aspectRatio = aspectRatio) }
  }

  fun toggleMuteAudio() {
    _videoConfig.update { it.copy(muteAudio = !it.muteAudio) }
  }

  fun updateBreakingNewsText(text: String) {
    _videoConfig.update { it.copy(breakingNewsText = text) }
  }

  fun updateTrimRange(startMs: Long, endMs: Long) {
    _videoConfig.update { it.copy(trimStartMs = startMs.coerceAtLeast(0L), trimEndMs = endMs) }
  }

  fun uploadChannelFrame(channelId: Int, imageUri: Uri) {
    viewModelScope.launch {
      val savedPath = repository.copyFrameImageToAppStorage(channelId, imageUri)
      if (savedPath == null) {
        _snackbarMessage.value = "ফ্রেইম ছবি লোড করা যায়নি। PNG বা ইমেজ ফাইল দিন।"
        return@launch
      }
      val currentList = channels.first()
      val updated =
        currentList.map { ch ->
          if (ch.id == channelId) {
            ch.copy(frameImagePath = savedPath, selectedForExport = true)
          } else ch
        }
      repository.saveChannels(updated)
      _activePreviewChannelId.value = channelId
      _snackbarMessage.value = "চ্যানেল $channelId-এর ফ্রেইম সেট হয়েছে"
    }
  }

  fun createCustomFrameForChannel(
    channelId: Int,
    channelName: String,
    badgeText: String,
    tickerText: String,
    colorHex: Long,
    logoUri: Uri?,
  ) {
    viewModelScope.launch {
      val generatedPath =
        com.example.data.NewsFrameGenerator.generateCustomFramePng(
          context = getApplication(),
          channelId = channelId,
          channelName = channelName,
          badgeText = badgeText,
          tickerText = tickerText,
          primaryColorInt = colorHex.toInt(),
          logoImageUri = logoUri,
        )
      if (generatedPath == null) {
        _snackbarMessage.value = "কাস্টম নিউজ ফ্রেইম তৈরি করা যায়নি"
        return@launch
      }
      val cleanName = channelName.trim()
      val currentList = channels.first()
      val updated =
        currentList.map { ch ->
          if (ch.id == channelId) {
            ch.copy(
              name = if (cleanName.isNotBlank()) cleanName else ch.name,
              frameImagePath = generatedPath,
              placementMode = OverlayPlacementMode.FULL_FRAME,
              accentColorHex = colorHex,
              selectedForExport = true,
            )
          } else ch
        }
      repository.saveChannels(updated)
      _activePreviewChannelId.value = channelId
      _snackbarMessage.value = "চ্যানেল ${channelId}-এর নিউজ ফ্রেইম যুক্ত হয়েছে!"
    }
  }

  fun clearChannelFrame(channelId: Int) {
    viewModelScope.launch {
      val currentList = channels.first()
      val target = currentList.firstOrNull { it.id == channelId }
      repository.removeFrameFile(target?.frameImagePath)
      val updated =
        currentList.map { ch ->
          if (ch.id == channelId) ch.copy(frameImagePath = null) else ch
        }
      repository.saveChannels(updated)
    }
  }

  fun updateChannelName(channelId: Int, newName: String) {
    viewModelScope.launch {
      val trimmed = newName.trim()
      if (trimmed.isEmpty()) return@launch
      val currentList = channels.first()
      val updated =
        currentList.map { ch -> if (ch.id == channelId) ch.copy(name = trimmed) else ch }
      repository.saveChannels(updated)
    }
  }

  fun updateChannelPlacement(channelId: Int, mode: OverlayPlacementMode) {
    viewModelScope.launch {
      val currentList = channels.first()
      val updated =
        currentList.map { ch -> if (ch.id == channelId) ch.copy(placementMode = mode) else ch }
      repository.saveChannels(updated)
    }
  }

  fun updateChannelLogoScale(channelId: Int, scale: Float) {
    viewModelScope.launch {
      val currentList = channels.first()
      val updated =
        currentList.map { ch ->
          if (ch.id == channelId) ch.copy(logoScale = scale.coerceIn(0.12f, 0.45f)) else ch
        }
      repository.saveChannels(updated)
    }
  }

  fun updateChannelOpacity(channelId: Int, opacity: Float) {
    viewModelScope.launch {
      val currentList = channels.first()
      val updated =
        currentList.map { ch ->
          if (ch.id == channelId) ch.copy(opacity = opacity.coerceIn(0.2f, 1.0f)) else ch
        }
      repository.saveChannels(updated)
    }
  }

  fun toggleChannelSelectedForExport(channelId: Int) {
    viewModelScope.launch {
      val currentList = channels.first()
      val updated =
        currentList.map { ch ->
          if (ch.id == channelId) ch.copy(selectedForExport = !ch.selectedForExport) else ch
        }
      repository.saveChannels(updated)
    }
  }

  fun setAllReadyChannelsSelected(selected: Boolean) {
    viewModelScope.launch {
      val currentList = channels.first()
      val updated =
        currentList.map { ch ->
          if (ch.hasFrame) ch.copy(selectedForExport = selected) else ch.copy(selectedForExport = false)
        }
      repository.saveChannels(updated)
    }
  }

  fun loadDemoAssets() {
    if (_isGeneratingDemo.value) return
    viewModelScope.launch {
      _isGeneratingDemo.value = true
      try {
        val demoChannels = DemoAssetGenerator.generateDemoChannelFrames(getApplication())
        repository.saveChannels(demoChannels)
        val demoVideo = DemoAssetGenerator.generateDemoNewsVideo(getApplication())
        if (demoVideo != null) {
          val (uri, name) = demoVideo
          val durationMs = extractVideoDurationMs(uri)
          _videoConfig.update {
            it.copy(
              videoUri = uri.toString(),
              videoDisplayName = name,
              durationMs = durationMs,
              trimStartMs = 0L,
              trimEndMs = durationMs,
            )
          }
        }
        _activePreviewChannelId.value = 1
        _snackbarMessage.value = "৫টি ডেমো চ্যানেল ফ্রেইম ও নমুনা নিউজ ভিডিও লোড হয়েছে!"
      } catch (_: Exception) {
        _snackbarMessage.value = "ডেমো অ্যাসেট তৈরি করতে সমস্যা হয়েছে"
      } finally {
        _isGeneratingDemo.value = false
      }
    }
  }

  fun startBatchExport() {
    if (_isBatchExporting.value) return
    val currentConfig = _videoConfig.value
    if (!currentConfig.hasVideo) {
      _snackbarMessage.value = "প্রথমে একটি নিউজ ভিডিও ইনপুট করুন"
      return
    }

    val currentChannels = channels.value
    val targetChannels = currentChannels.filter { it.selectedForExport && it.hasFrame }
    if (targetChannels.isEmpty()) {
      _snackbarMessage.value = "এক্সপোর্ট করার জন্য ফ্রেইমযুক্ত অন্তত ১টি চ্যানেল টিক মার্ক করুন"
      return
    }

    _isBatchExporting.value = true
    _exportProgressList.value =
      targetChannels.map { ch ->
        ChannelExportProgress(
          channelId = ch.id,
          channelName = ch.name,
          status = ChannelExportStatus.QUEUED,
          progressPercent = 0,
        )
      }

    batchExportJob =
      viewModelScope.launch {
        var successCount = 0
        try {
          for (channel in targetChannels) {
            updateChannelProgress(
              channelId = channel.id,
              status = ChannelExportStatus.EXPORTING,
              progress = 2,
            )
            try {
              val record =
                exporter.exportChannelVideo(
                  channel = channel,
                  videoConfig = currentConfig,
                ) { pct ->
                  updateChannelProgress(
                    channelId = channel.id,
                    status = ChannelExportStatus.EXPORTING,
                    progress = pct,
                  )
                }
              repository.addExportRecord(record)
              successCount++
              updateChannelProgress(
                channelId = channel.id,
                status = ChannelExportStatus.COMPLETED,
                progress = 100,
                outputPath = record.filePath,
                galleryUri = record.mediaStoreUri,
              )
            } catch (e: Exception) {
              updateChannelProgress(
                channelId = channel.id,
                status = ChannelExportStatus.FAILED,
                progress = 0,
                errorMessage = e.localizedMessage ?: "রেন্ডার ত্রুটি",
              )
            }
          }
          _snackbarMessage.value =
            if (successCount > 0) {
              "${successCount}টি চ্যানেলের ভিডিও সফলভাবে গ্যালারিতে (Movies/NewsFrame) সেভ হয়েছে!"
            } else {
              "ভিডিও এক্সপোর্ট ব্যর্থ হয়েছে"
            }
        } finally {
          _isBatchExporting.value = false
        }
      }
  }

  fun cancelBatchExport() {
    batchExportJob?.cancel()
    batchExportJob = null
    exporter.cancelActiveExport()
    _isBatchExporting.value = false
    _exportProgressList.update { list ->
      list.map { item ->
        if (item.status == ChannelExportStatus.EXPORTING ||
          item.status == ChannelExportStatus.QUEUED
        ) {
          item.copy(status = ChannelExportStatus.FAILED, errorMessage = "বাতিল করা হয়েছে")
        } else item
      }
    }
    _snackbarMessage.value = "অটো এক্সপোর্ট বাতিল করা হয়েছে"
  }

  fun dismissExportOverlay() {
    if (!_isBatchExporting.value) {
      _exportProgressList.value = emptyList()
    }
  }

  fun deleteExportRecord(record: ExportedVideoRecord) {
    viewModelScope.launch {
      repository.deleteExportRecord(record)
      _snackbarMessage.value = "এক্সপোর্ট করা ভিডিও মুছে ফেলা হয়েছে"
    }
  }

  private fun updateChannelProgress(
    channelId: Int,
    status: ChannelExportStatus,
    progress: Int,
    outputPath: String? = null,
    galleryUri: String? = null,
    errorMessage: String? = null,
  ) {
    _exportProgressList.update { list ->
      list.map { item ->
        if (item.channelId == channelId) {
          item.copy(
            status = status,
            progressPercent = progress,
            outputPath = outputPath ?: item.outputPath,
            galleryUri = galleryUri ?: item.galleryUri,
            errorMessage = errorMessage,
          )
        } else item
      }
    }
  }
}
