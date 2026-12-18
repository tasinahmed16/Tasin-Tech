package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.model.ExportedVideoRecord
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExportsGalleryScreen(
  exports: List<ExportedVideoRecord>,
  onDeleteExport: (ExportedVideoRecord) -> Unit,
  onGoToStudio: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var playingRecord by remember { mutableStateOf<ExportedVideoRecord?>(null) }

  playingRecord?.let { record ->
    ExportedVideoPlayerDialog(
      record = record,
      onDismiss = { playingRecord = null },
    )
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    if (exports.isEmpty()) {
      Column(
        modifier = Modifier.widthIn(max = 520.dp).fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Default.VideoFile,
          contentDescription = null,
          tint = StudioCyan,
          modifier = Modifier.size(56.dp),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "এখনও কোনো ভিডিও এক্সপোর্ট হয়নি",
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text =
            "স্টুডিও থেকে নিউজ ভিডিও ও চ্যানেল টিক মার্ক দিয়ে এক্সপোর্ট করলে এখানে সব ভিডিও জমা হবে এবং গ্যালারির Movies/NewsFrame ফোল্ডারে সেভ থাকবে।",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(
          onClick = onGoToStudio,
          modifier = Modifier.testTag("empty_exports_go_studio_button"),
          colors = ButtonDefaults.buttonColors(containerColor = BroadcastCrimson),
        ) {
          Text("স্টুডিওতে যান")
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = StudioSurfaceElevated,
            modifier =
              Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(14.dp)),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "এক্সপোর্ট করা নিউজ ভিডিও (${exports.size})",
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                )
                Text(
                  text = "গ্যালারির Movies/NewsFrame-এ অটো সেভ হয়েছে",
                  style = MaterialTheme.typography.bodyMedium,
                  color = StudioEmerald,
                )
              }
            }
          }
        }

        items(exports, key = { it.id }) { record ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioSurface,
            modifier =
              Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(16.dp)),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = record.channelName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val dateStr =
                    SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                      .format(Date(record.createdAtMs))
                  val sizeMb = String.format(Locale.US, "%.2f MB", record.fileSizeBytes / 1_048_576.0)
                  Text(
                    text = "${record.aspectRatioLabel} • $sizeMb • $dateStr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                IconButton(
                  onClick = { onDeleteExport(record) },
                  modifier = Modifier.testTag("delete_export_${record.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "মুছুন",
                    tint = BroadcastCrimson,
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Button(
                  onClick = { playingRecord = record },
                  modifier = Modifier.weight(1f).testTag("play_export_${record.id}"),
                  colors = ButtonDefaults.buttonColors(containerColor = StudioCyan),
                ) {
                  Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF042F2E),
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("প্লে করুন", color = Color(0xFF042F2E))
                }

                OutlinedButton(
                  onClick = { shareExportedVideo(context, record) },
                  modifier = Modifier.weight(1f).testTag("share_export_${record.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("শেয়ার", color = Color.White)
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(UnstableApi::class)
@Composable
private fun ExportedVideoPlayerDialog(
  record: ExportedVideoRecord,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val exoPlayer = remember(record.filePath) {
    ExoPlayer.Builder(context).build().apply {
      setMediaItem(MediaItem.fromUri(Uri.fromFile(File(record.filePath))))
      prepare()
      playWhenReady = true
    }
  }

  DisposableEffect(exoPlayer) {
    onDispose { exoPlayer.release() }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = StudioSurface,
      modifier =
        Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = record.channelName,
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
        )
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .aspectRatio(16f / 9f)
              .clip(RoundedCornerShape(12.dp))
              .background(Color.Black),
        ) {
          AndroidView(
            factory = { ctx ->
              PlayerView(ctx).apply {
                player = exoPlayer
                useController = true
                layoutParams =
                  FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                  )
              }
            },
            modifier = Modifier.fillMaxSize(),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
        }
      }
    }
  }
}

private fun shareExportedVideo(context: Context, record: ExportedVideoRecord) {
  val file = File(record.filePath)
  val shareUri =
    if (file.exists()) {
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } else {
      record.mediaStoreUri?.let { Uri.parse(it) } ?: return
    }
  val intent =
    Intent(Intent.ACTION_SEND).apply {
      type = "video/mp4"
      putExtra(Intent.EXTRA_STREAM, shareUri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  context.startActivity(Intent.createChooser(intent, "${record.channelName} ভিডিও শেয়ার"))
}
