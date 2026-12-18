package com.example.model

enum class OverlayPlacementMode(val labelBn: String) {
  FULL_FRAME("পূর্ণ ফ্রেইম (উপরে)"),
  TOP_RIGHT("ডান কোণ (উপরে)"),
  TOP_LEFT("বাম কোণ (উপরে)"),
  BOTTOM_RIGHT("ডান কোণ (নিচে)"),
  BOTTOM_LEFT("বাম কোণ (নিচে)"),
}

enum class ExportAspectRatio(
  val labelBn: String,
  val width: Int,
  val height: Int,
  val ratio: Float,
) {
  LANDSCAPE_16_9("১৬:৯ নিউজ (HD)", 1280, 720, 16f / 9f),
  PORTRAIT_9_16("৯:১৬ রিলস / শর্টস", 720, 1280, 9f / 16f),
  SQUARE_1_1("১:১ সোশ্যাল ফিড", 1080, 1080, 1f),
}

data class NewsChannelSlot(
  val id: Int,
  val name: String,
  val frameImagePath: String? = null,
  val placementMode: OverlayPlacementMode = OverlayPlacementMode.FULL_FRAME,
  val logoScale: Float = 0.24f,
  val opacity: Float = 1.0f,
  val selectedForExport: Boolean = true,
  val accentColorHex: Long = 0xFFEF4444,
) {
  val hasFrame: Boolean
    get() = !frameImagePath.isNullOrBlank()
}

data class VideoEditConfig(
  val videoUri: String? = null,
  val videoDisplayName: String? = null,
  val durationMs: Long = 0L,
  val trimStartMs: Long = 0L,
  val trimEndMs: Long = 0L,
  val videoScale: Float = 1.0f,
  val videoOffsetY: Float = 0.0f,
  val muteAudio: Boolean = false,
  val aspectRatio: ExportAspectRatio = ExportAspectRatio.LANDSCAPE_16_9,
  val breakingNewsText: String = "",
) {
  val hasVideo: Boolean
    get() = !videoUri.isNullOrBlank()
}

enum class ChannelExportStatus(val labelBn: String) {
  IDLE("প্রস্তুত"),
  QUEUED("অপেক্ষমান"),
  EXPORTING("তৈরি হচ্ছে..."),
  COMPLETED("সম্পন্ন"),
  FAILED("ব্যর্থ"),
}

data class ChannelExportProgress(
  val channelId: Int,
  val channelName: String,
  val status: ChannelExportStatus = ChannelExportStatus.IDLE,
  val progressPercent: Int = 0,
  val outputPath: String? = null,
  val galleryUri: String? = null,
  val errorMessage: String? = null,
)

data class ExportedVideoRecord(
  val id: String,
  val channelId: Int,
  val channelName: String,
  val filePath: String,
  val mediaStoreUri: String? = null,
  val createdAtMs: Long,
  val fileSizeBytes: Long,
  val aspectRatioLabel: String,
)
