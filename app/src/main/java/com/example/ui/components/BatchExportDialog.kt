package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ChannelExportProgress
import com.example.model.ChannelExportStatus
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated

@Composable
fun BatchExportDialog(
  progressList: List<ChannelExportProgress>,
  isExporting: Boolean,
  onCancel: () -> Unit,
  onDismiss: () -> Unit,
  onGoToExports: () -> Unit,
) {
  if (progressList.isEmpty()) return

  val completedCount = progressList.count { it.status == ChannelExportStatus.COMPLETED }
  val totalCount = progressList.size

  Dialog(
    onDismissRequest = { if (!isExporting) onDismiss() },
    properties =
      DialogProperties(
        dismissOnBackPress = !isExporting,
        dismissOnClickOutside = !isExporting,
      ),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = StudioSurface,
      modifier =
        Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(24.dp)),
    ) {
      Column(
        modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Movie,
            contentDescription = null,
            tint = if (isExporting) BroadcastCrimson else StudioEmerald,
            modifier = Modifier.size(26.dp),
          )
          Column {
            Text(
              text =
                if (isExporting) "অটো ব্যাচ এক্সপোর্ট চলছে..."
                else "ব্যাচ এক্সপোর্ট সম্পন্ন",
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
            )
            Text(
              text = "$completedCount / $totalCount টি চ্যানেলের ভিডিও প্রস্তুত",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          progressList.forEach { item ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = StudioSurfaceElevated,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    when (item.status) {
                      ChannelExportStatus.COMPLETED ->
                        Icon(
                          imageVector = Icons.Default.CheckCircle,
                          contentDescription = "সম্পন্ন",
                          tint = StudioEmerald,
                          modifier = Modifier.size(18.dp),
                        )
                      ChannelExportStatus.EXPORTING ->
                        CircularProgressIndicator(
                          modifier = Modifier.size(18.dp),
                          strokeWidth = 2.dp,
                          color = StudioCyan,
                        )
                      ChannelExportStatus.FAILED ->
                        Icon(
                          imageVector = Icons.Default.Error,
                          contentDescription = "ব্যর্থ",
                          tint = BroadcastCrimson,
                          modifier = Modifier.size(18.dp),
                        )
                      else ->
                        Icon(
                          imageVector = Icons.Default.Schedule,
                          contentDescription = "অপেক্ষমান",
                          tint = StudioAmber,
                          modifier = Modifier.size(18.dp),
                        )
                    }

                    Text(
                      text = item.channelName,
                      style = MaterialTheme.typography.titleMedium,
                      color = Color.White,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }

                  Text(
                    text =
                      if (item.status == ChannelExportStatus.EXPORTING)
                        "${item.progressPercent}%"
                      else item.status.labelBn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color =
                      when (item.status) {
                        ChannelExportStatus.COMPLETED -> StudioEmerald
                        ChannelExportStatus.EXPORTING -> StudioCyan
                        ChannelExportStatus.FAILED -> BroadcastCrimson
                        else -> StudioAmber
                      },
                  )
                }

                if (item.status == ChannelExportStatus.EXPORTING ||
                  item.status == ChannelExportStatus.COMPLETED
                ) {
                  LinearProgressIndicator(
                    progress = { (item.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                    color =
                      if (item.status == ChannelExportStatus.COMPLETED) StudioEmerald
                      else StudioCyan,
                    trackColor = Color(0xFF0F172A),
                  )
                }

                item.errorMessage?.let { err ->
                  Text(
                    text = err,
                    style = MaterialTheme.typography.labelMedium,
                    color = BroadcastCrimson,
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(2.dp))

        if (isExporting) {
          OutlinedButton(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth().testTag("cancel_batch_export_button"),
          ) {
            Text("এক্সপোর্ট বাতিল করুন", color = BroadcastCrimson)
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onDismiss,
              modifier = Modifier.weight(1f).testTag("close_batch_dialog_button"),
            ) {
              Text("বন্ধ করুন")
            }
            Button(
              onClick = {
                onDismiss()
                onGoToExports()
              },
              modifier = Modifier.weight(1f).testTag("view_exports_after_batch_button"),
              colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald),
            ) {
              Text("ভিডিও দেখুন")
            }
          }
        }
      }
    }
  }
}
