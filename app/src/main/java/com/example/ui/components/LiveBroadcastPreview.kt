package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.model.NewsChannelSlot
import com.example.model.OverlayPlacementMode
import com.example.model.VideoEditConfig
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import java.io.File
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun LiveBroadcastPreview(
  videoConfig: VideoEditConfig,
  activeChannel: NewsChannelSlot,
  isGeneratingDemo: Boolean,
  onPickVideoClick: () -> Unit,
  onLoadDemoClick: () -> Unit,
  onToggleMute: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isPlaying by remember { mutableStateOf(false) }
  var currentPositionMs by remember { mutableLongStateOf(0L) }
  var totalDurationMs by remember { mutableLongStateOf(0L) }

  val exoPlayer = remember(context) {
    ExoPlayer.Builder(context).build().apply {
      repeatMode = Player.REPEAT_MODE_ALL
    }
  }

  DisposableEffect(exoPlayer) {
    val listener =
      object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
          isPlaying = playing
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
          if (exoPlayer.duration > 0) {
            totalDurationMs = exoPlayer.duration
          }
        }
      }
    exoPlayer.addListener(listener)
    onDispose {
      exoPlayer.removeListener(listener)
      exoPlayer.release()
    }
  }

  LaunchedEffect(videoConfig.videoUri) {
    val uriStr = videoConfig.videoUri
    if (!uriStr.isNullOrBlank()) {
      exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(uriStr)))
      exoPlayer.prepare()
      exoPlayer.playWhenReady = true
    } else {
      exoPlayer.stop()
      exoPlayer.clearMediaItems()
      isPlaying = false
      currentPositionMs = 0L
      totalDurationMs = 0L
    }
  }

  LaunchedEffect(videoConfig.muteAudio) {
    exoPlayer.volume = if (videoConfig.muteAudio) 0f else 1f
  }

  LaunchedEffect(isPlaying, videoConfig.videoUri) {
    while (isPlaying) {
      currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
      if (exoPlayer.duration > 0) totalDurationMs = exoPlayer.duration
      delay(150L)
    }
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = StudioSurface,
    tonalElevation = 4.dp,
  ) {
    Column(
      modifier =
        Modifier.border(1.dp, StudioBorder, RoundedCornerShape(20.dp)).padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Top Broadcast Monitor Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.size(10.dp)
                .clip(CircleShape)
                .background(if (videoConfig.hasVideo) BroadcastCrimson else StudioCyan)
          )
          Text(
            text = "লাইভ ফ্রেইম প্রিভিউ • ${activeChannel.name}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Surface(
          shape = RoundedCornerShape(999.dp),
          color = StudioSurfaceElevated,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Layers,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = StudioCyan,
            )
            Text(
              text = "ফ্রেইম উপরে",
              style = MaterialTheme.typography.labelMedium,
              color = StudioCyan,
            )
          }
        }
      }

      // Main Video + Top Frame Composite Viewport
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF05070B))
            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        if (!videoConfig.hasVideo) {
          // Empty Studio Monitor State
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(
                  Brush.radialGradient(
                    colors = listOf(Color(0xFF172033), Color(0xFF090D16)),
                  )
                )
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Default.VideoLibrary,
              contentDescription = null,
              modifier = Modifier.size(38.dp),
              tint = StudioCyan,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "নিউজ ভিডিও ইনপুট করুন",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
            Text(
              text = "ভিডিও দিলে চ্যানেল ফ্রেইম অটো উপরে বসে যাবে",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Button(
                onClick = onPickVideoClick,
                modifier = Modifier.testTag("pick_video_empty_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastCrimson),
              ) {
                Icon(
                  imageVector = Icons.Default.VideoLibrary,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("ভিডিও নিন", style = MaterialTheme.typography.labelLarge)
              }

              OutlinedButton(
                onClick = onLoadDemoClick,
                enabled = !isGeneratingDemo,
                modifier = Modifier.testTag("load_demo_empty_button"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              ) {
                if (isGeneratingDemo) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                  Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = StudioCyan,
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isGeneratingDemo) "তৈরি হচ্ছে..." else "ডেমো টেস্ট",
                  style = MaterialTheme.typography.labelLarge,
                  color = StudioCyan,
                )
              }
            }
          }
        } else {
          // Real Video + Automatic Top Channel Frame Layering
          BoxWithConstraints(
            modifier =
              Modifier.fillMaxWidth()
                .aspectRatio(videoConfig.aspectRatio.ratio)
                .clipToBounds()
                .clickable {
                  if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
          ) {
            val containerHeightPx = constraints.maxHeight.toFloat()

            // LAYER 1 (UNDERNEATH): News Video with scale & Y-offset alignment
            AndroidView(
              factory = { ctx ->
                PlayerView(ctx).apply {
                  player = exoPlayer
                  useController = false
                  resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                  layoutParams =
                    FrameLayout.LayoutParams(
                      ViewGroup.LayoutParams.MATCH_PARENT,
                      ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
              },
              modifier =
                Modifier.fillMaxSize()
                  .graphicsLayer {
                    scaleX = videoConfig.videoScale
                    scaleY = videoConfig.videoScale
                  }
                  .offset {
                    IntOffset(0, (videoConfig.videoOffsetY * containerHeightPx).toInt())
                  },
            )

            // LAYER 2 (ALWAYS ON TOP): Channel PNG Frame / Logo
            activeChannel.frameImagePath?.let { path ->
              val file = File(path)
              if (file.exists()) {
                when (activeChannel.placementMode) {
                  OverlayPlacementMode.FULL_FRAME -> {
                    AsyncImage(
                      model = file,
                      contentDescription = "${activeChannel.name} ফ্রেইম",
                      contentScale = ContentScale.FillBounds,
                      modifier =
                        Modifier.fillMaxSize().alpha(activeChannel.opacity),
                    )
                  }
                  OverlayPlacementMode.TOP_RIGHT,
                  OverlayPlacementMode.TOP_LEFT,
                  OverlayPlacementMode.BOTTOM_RIGHT,
                  OverlayPlacementMode.BOTTOM_LEFT -> {
                    val alignment =
                      when (activeChannel.placementMode) {
                        OverlayPlacementMode.TOP_LEFT -> Alignment.TopStart
                        OverlayPlacementMode.TOP_RIGHT -> Alignment.TopEnd
                        OverlayPlacementMode.BOTTOM_LEFT -> Alignment.BottomStart
                        OverlayPlacementMode.BOTTOM_RIGHT -> Alignment.BottomEnd
                        else -> Alignment.TopEnd
                      }
                    Box(
                      modifier = Modifier.fillMaxSize().padding(12.dp),
                      contentAlignment = alignment,
                    ) {
                      AsyncImage(
                        model = file,
                        contentDescription = "${activeChannel.name} লোগো",
                        contentScale = ContentScale.Fit,
                        modifier =
                          Modifier.fillMaxWidth(activeChannel.logoScale.coerceIn(0.12f, 0.45f))
                            .alpha(activeChannel.opacity),
                      )
                    }
                  }
                }
              }
            }

            // Optional Breaking News Ticker Preview on Top
            androidx.compose.animation.AnimatedVisibility(
              visible = videoConfig.breakingNewsText.isNotBlank(),
              modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .background(Color(0xE60F172A))
                    .height(30.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.background(BroadcastCrimsonDarkColor)
                      .padding(horizontal = 10.dp)
                      .height(30.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "ব্রেকিং",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Text(
                  text = videoConfig.breakingNewsText,
                  color = Color.White,
                  fontSize = 11.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 10.dp),
                )
              }
            }
          }
        }
      }

      // Playback Scrubber Bar when video is loaded
      if (videoConfig.hasVideo) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
            modifier = Modifier.testTag("preview_play_pause_button"),
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
              contentDescription = if (isPlaying) "বিরতি" else "চালান",
              tint = Color.White,
            )
          }

          val maxDur = totalDurationMs.coerceAtLeast(1L).toFloat()
          Slider(
            value = currentPositionMs.toFloat().coerceIn(0f, maxDur),
            onValueChange = { pos ->
              currentPositionMs = pos.toLong()
              exoPlayer.seekTo(currentPositionMs)
            },
            valueRange = 0f..maxDur,
            modifier = Modifier.weight(1f),
            colors =
              SliderDefaults.colors(
                thumbColor = BroadcastCrimson,
                activeTrackColor = BroadcastCrimson,
                inactiveTrackColor = StudioSurfaceHighlightColor,
              ),
          )

          Text(
            text = formatTimeMs(currentPositionMs),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          IconButton(
            onClick = onToggleMute,
            modifier = Modifier.testTag("preview_mute_button"),
          ) {
            Icon(
              imageVector =
                if (videoConfig.muteAudio) Icons.AutoMirrored.Filled.VolumeOff
                else Icons.AutoMirrored.Filled.VolumeUp,
              contentDescription = if (videoConfig.muteAudio) "শব্দ চালু করুন" else "শব্দ বন্ধ করুন",
              tint = if (videoConfig.muteAudio) BroadcastCrimson else StudioCyan,
            )
          }
        }
      }
    }
  }
}

private val BroadcastCrimsonDarkColor = Color(0xFFDC2626)
private val StudioSurfaceHighlightColor = Color(0xFF243047)

fun formatTimeMs(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val min = totalSec / 60L
  val sec = totalSec % 60L
  return String.format("%02d:%02d", min, sec)
}
