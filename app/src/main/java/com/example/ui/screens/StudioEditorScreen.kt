package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.ExportAspectRatio
import com.example.model.NewsChannelSlot
import com.example.model.VideoEditConfig
import com.example.ui.components.LiveBroadcastPreview
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighlight
import java.io.File
import kotlin.math.roundToInt

@Composable
fun StudioEditorScreen(
  channels: List<NewsChannelSlot>,
  activePreviewChannelId: Int,
  videoConfig: VideoEditConfig,
  isGeneratingDemo: Boolean,
  isBatchExporting: Boolean,
  onPickVideoClick: () -> Unit,
  onLoadDemoClick: () -> Unit,
  onSelectPreviewChannel: (Int) -> Unit,
  onUpdateAspectRatio: (ExportAspectRatio) -> Unit,
  onUpdateVideoScale: (Float) -> Unit,
  onUpdateVideoOffsetY: (Float) -> Unit,
  onResetTransform: () -> Unit,
  onToggleMute: () -> Unit,
  onUpdateBreakingText: (String) -> Unit,
  onUpdateTrimRange: (Long, Long) -> Unit,
  onToggleChannelExport: (Int) -> Unit,
  onSelectAllReady: (Boolean) -> Unit,
  onNavigateToChannels: () -> Unit,
  onOpenAddFrameDialog: (Int) -> Unit,
  onStartBatchExport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeChannel =
    channels.firstOrNull { it.id == activePreviewChannelId } ?: channels.first()
  val readySelectedCount = channels.count { it.selectedForExport && it.hasFrame }
  val readyCount = channels.count { it.hasFrame }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 760.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // 1. Live Broadcast Composite Preview (Video underneath + Channel Frame on top)
      LiveBroadcastPreview(
        videoConfig = videoConfig,
        activeChannel = activeChannel,
        isGeneratingDemo = isGeneratingDemo,
        onPickVideoClick = onPickVideoClick,
        onLoadDemoClick = onLoadDemoClick,
        onToggleMute = onToggleMute,
      )

      // 2. Instant 5-Channel Preview Switcher Strip
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "চ্যানেল প্রিভিউ পরিবর্তন",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
            Text(
              text = "${readyCount}/৫ ফ্রেইম যুক্ত",
              style = MaterialTheme.typography.labelLarge,
              color = if (readyCount > 0) StudioCyan else StudioAmber,
            )
          }

          OutlinedButton(
            onClick = { onOpenAddFrameDialog(activeChannel.id) },
            modifier = Modifier.testTag("studio_add_news_frame_button"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.AddPhotoAlternate,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = StudioCyan,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "নিউজ ফ্রেইম যুক্ত",
              style = MaterialTheme.typography.labelLarge,
              color = StudioCyan,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          channels.forEach { channel ->
            val isActive = channel.id == activeChannel.id
            Surface(
              onClick = { onSelectPreviewChannel(channel.id) },
              shape = RoundedCornerShape(12.dp),
              color = if (isActive) StudioSurfaceHighlight else StudioSurface,
              modifier =
                Modifier.testTag("preview_channel_chip_${channel.id}")
                  .border(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color =
                      if (isActive) Color(channel.accentColorHex)
                      else StudioBorder,
                    shape = RoundedCornerShape(12.dp),
                  ),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(9.dp)
                      .clip(CircleShape)
                      .background(
                        if (channel.hasFrame) Color(channel.accentColorHex)
                        else Color(0xFF475569)
                      )
                )
                Text(
                  text = channel.name,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // 3. Video Source & Auto-Overlay Controls Card
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        modifier =
          Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(18.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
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
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = StudioCyan,
                modifier = Modifier.size(20.dp),
              )
              Column {
                Text(
                  text = "নিউজ ভিডিও এবং অভারলে সেটিংস",
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                )
                Text(
                  text =
                    videoConfig.videoDisplayName ?: "ভিডিও বাছাই করলে ফ্রেইম অটো উপরে বসবে",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            OutlinedButton(
              onClick = onPickVideoClick,
              modifier = Modifier.testTag("pick_or_change_video_button"),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.VideoLibrary,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = StudioCyan,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (videoConfig.hasVideo) "বদলান" else "ভিডিও নিন",
                style = MaterialTheme.typography.labelLarge,
                color = StudioCyan,
              )
            }
          }

          // Aspect ratio selector
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Default.AspectRatio,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "আউটপুট ফরম্যাট (Resolution)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ExportAspectRatio.entries.forEach { ratio ->
                val selected = videoConfig.aspectRatio == ratio
                FilterChip(
                  selected = selected,
                  onClick = { onUpdateAspectRatio(ratio) },
                  modifier = Modifier.testTag("aspect_ratio_${ratio.name}"),
                  label = { Text(ratio.labelBn) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = StudioCyan.copy(alpha = 0.2f),
                      selectedLabelColor = StudioCyan,
                    ),
                )
              }
            }
          }

          // Video scale & vertical offset sliders (to position video nicely underneath frame!)
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text =
                  "ফ্রেইমের ভেতর ভিডিও জুম: ${(videoConfig.videoScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
              )
              TextButton(
                onClick = onResetTransform,
                modifier = Modifier.testTag("reset_transform_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("রিসেট")
              }
            }
            Slider(
              value = videoConfig.videoScale,
              onValueChange = onUpdateVideoScale,
              valueRange = 0.65f..1.45f,
              colors =
                SliderDefaults.colors(
                  thumbColor = StudioCyan,
                  activeTrackColor = StudioCyan,
                  inactiveTrackColor = StudioSurfaceHighlight,
                ),
            )

            Text(
              text =
                "উপর-নিচ পজিশন (Y): ${(videoConfig.videoOffsetY * 100).roundToInt()}%",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White,
            )
            Slider(
              value = videoConfig.videoOffsetY,
              onValueChange = onUpdateVideoOffsetY,
              valueRange = -0.35f..0.35f,
              colors =
                SliderDefaults.colors(
                  thumbColor = StudioCyan,
                  activeTrackColor = StudioCyan,
                  inactiveTrackColor = StudioSurfaceHighlight,
                ),
            )
          }

          // Trim range if video has duration > 1s
          if (videoConfig.durationMs > 1000L) {
            val dur = videoConfig.durationMs.toFloat()
            val start = videoConfig.trimStartMs.toFloat().coerceIn(0f, dur)
            val end =
              videoConfig.trimEndMs
                .let { if (it <= 0L) videoConfig.durationMs else it }
                .toFloat()
                .coerceIn(start, dur)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "ভিডিও ট্রিম (কাট)",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White,
                )
                Text(
                  text = "${formatTimeMs(start.toLong())} - ${formatTimeMs(end.toLong())}",
                  style = MaterialTheme.typography.labelLarge,
                  color = StudioCyan,
                )
              }
              RangeSlider(
                value = start..end,
                onValueChange = { range ->
                  val s = range.start.toLong()
                  val e = range.endInclusive.toLong().coerceAtLeast(s + 500L)
                  onUpdateTrimRange(s, e.coerceAtMost(videoConfig.durationMs))
                },
                valueRange = 0f..dur,
                colors =
                  SliderDefaults.colors(
                    thumbColor = BroadcastCrimson,
                    activeTrackColor = BroadcastCrimson,
                    inactiveTrackColor = StudioSurfaceHighlight,
                  ),
              )
            }
          }

          // Optional Breaking News Headline Ticker
          OutlinedTextField(
            value = videoConfig.breakingNewsText,
            onValueChange = onUpdateBreakingText,
            modifier = Modifier.fillMaxWidth().testTag("breaking_news_input"),
            label = { Text("ঐচ্ছিক ব্রেকিং নিউজ হেডলাইন (সব ভিডিওতে বসবে)") },
            placeholder = { Text("যেমন: রাজধানীতে আজ বিশেষ সংবাদ সম্মেলন...") },
            singleLine = true,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BroadcastCrimson,
                unfocusedBorderColor = StudioBorder,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
              ),
          )
        }
      }

      // 4. Export Tick-Mark Checklist Card (5 Channels)
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        modifier =
          Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(18.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "এক্সপোর্ট চ্যানেল টিক মার্ক করুন",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
              Text(
                text = "যেসব চ্যানেল টিক থাকবে সেগুলোতে আলাদা আলাদা ভিডিও রেন্ডার হবে",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            TextButton(
              onClick = {
                val allSelected = readyCount > 0 && readySelectedCount == readyCount
                onSelectAllReady(!allSelected)
              },
              modifier = Modifier.testTag("toggle_all_channels_button"),
            ) {
              Text(
                text =
                  if (readyCount > 0 && readySelectedCount == readyCount) "সব বাতিল"
                  else "সব টিক",
                color = StudioCyan,
              )
            }
          }

          channels.forEach { channel ->
            val canExport = channel.hasFrame
            Surface(
              onClick = {
                if (canExport) onToggleChannelExport(channel.id) else onNavigateToChannels()
              },
              shape = RoundedCornerShape(14.dp),
              color =
                if (channel.selectedForExport && canExport) StudioSurfaceElevated
                else Color(0xFF0E1420),
              modifier =
                Modifier.fillMaxWidth()
                  .testTag("export_channel_row_${channel.id}")
                  .border(
                    1.dp,
                    if (channel.selectedForExport && canExport)
                      Color(channel.accentColorHex).copy(alpha = 0.65f)
                    else StudioBorder,
                    RoundedCornerShape(14.dp),
                  ),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Checkbox(
                  checked = channel.selectedForExport && canExport,
                  onCheckedChange = {
                    if (canExport) onToggleChannelExport(channel.id)
                    else onNavigateToChannels()
                  },
                  modifier = Modifier.testTag("export_channel_checkbox_${channel.id}"),
                  colors =
                    CheckboxDefaults.colors(
                      checkedColor = Color(channel.accentColorHex),
                      uncheckedColor = StudioBorder,
                      checkmarkColor = Color.White,
                    ),
                )

                // Thumbnail of the channel's frame/logo
                Box(
                  modifier =
                    Modifier.size(width = 60.dp, height = 38.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(Color(0xFF070B12))
                      .border(1.dp, StudioBorder, RoundedCornerShape(8.dp)),
                  contentAlignment = Alignment.Center,
                ) {
                  val path = channel.frameImagePath
                  if (!path.isNullOrBlank() && File(path).exists()) {
                    AsyncImage(
                      model = File(path),
                      contentDescription = channel.name,
                      contentScale = ContentScale.Fit,
                      modifier = Modifier.fillMaxSize().padding(2.dp),
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Default.Image,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text =
                      if (canExport) "${channel.placementMode.labelBn} • প্রস্তুত"
                      else "ফ্রেইম নেই — সেটআপ করতে ট্যাপ করুন",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (canExport) StudioEmerald else StudioAmber,
                  )
                }

                if (canExport && channel.selectedForExport) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "নির্বাচিত",
                    tint = StudioEmerald,
                    modifier = Modifier.size(18.dp),
                  )
                }

                TextButton(
                  onClick = { onOpenAddFrameDialog(channel.id) },
                  modifier = Modifier.testTag("studio_row_add_frame_${channel.id}"),
                ) {
                  Text(
                    text = if (canExport) "বদলান" else "ফ্রেইম দিন",
                    color = StudioCyan,
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              }
            }
          }

          if (readyCount == 0) {
            OutlinedButton(
              onClick = onLoadDemoClick,
              enabled = !isGeneratingDemo,
              modifier = Modifier.fillMaxWidth().testTag("load_demo_checklist_button"),
            ) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = StudioCyan,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "দ্রুত টেস্ট করতে ৫টি ডেমো ফ্রেইম ও ভিডিও লোড করুন",
                color = StudioCyan,
              )
            }
          }

          Spacer(modifier = Modifier.height(4.dp))

          // Primary Batch Export CTA
          Button(
            onClick = onStartBatchExport,
            enabled = !isBatchExporting && videoConfig.hasVideo && readySelectedCount > 0,
            modifier =
              Modifier.fillMaxWidth().height(54.dp).testTag("start_batch_export_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = BroadcastCrimson,
                disabledContainerColor = StudioSurfaceHighlight,
              ),
          ) {
            Icon(
              imageVector =
                if (readySelectedCount > 0) Icons.Default.RocketLaunch
                else Icons.Default.MovieCreation,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text =
                when {
                  !videoConfig.hasVideo -> "আগে নিউজ ভিডিও ইনপুট করুন"
                  readySelectedCount == 0 -> "অন্তত ১টি ফ্রেইমযুক্ত চ্যানেল টিক দিন"
                  else -> "অটো এক্সপোর্ট শুরু করুন (${readySelectedCount}টি চ্যানেল)"
                },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}
