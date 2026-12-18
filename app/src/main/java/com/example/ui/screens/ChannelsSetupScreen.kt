package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.NewsChannelSlot
import com.example.model.OverlayPlacementMode
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighlight
import java.io.File
import kotlin.math.roundToInt

@Composable
fun ChannelsSetupScreen(
  channels: List<NewsChannelSlot>,
  isGeneratingDemo: Boolean,
  onPickChannelFrame: (Int) -> Unit,
  onOpenCustomFrameDialog: (Int) -> Unit,
  onClearChannelFrame: (Int) -> Unit,
  onRenameChannel: (Int, String) -> Unit,
  onUpdatePlacement: (Int, OverlayPlacementMode) -> Unit,
  onUpdateLogoScale: (Int, Float) -> Unit,
  onUpdateOpacity: (Int, Float) -> Unit,
  onToggleSelectedForExport: (Int) -> Unit,
  onLoadDemoAssets: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var editingChannel by remember { mutableStateOf<NewsChannelSlot?>(null) }
  var renameText by remember { mutableStateOf("") }

  editingChannel?.let { target ->
    AlertDialog(
      onDismissRequest = { editingChannel = null },
      title = { Text("চ্যানেলের নাম পরিবর্তন") },
      text = {
        OutlinedTextField(
          value = renameText,
          onValueChange = { renameText = it },
          label = { Text("নিউজ চ্যানেলের নাম") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("rename_channel_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onRenameChannel(target.id, renameText)
            editingChannel = null
          },
          modifier = Modifier.testTag("confirm_rename_channel_button"),
        ) {
          Text("সংরক্ষণ")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingChannel = null }) { Text("বাতিল") }
      },
    )
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 760.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header Guidance Banner
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurfaceElevated,
        modifier =
          Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(18.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Layers,
              contentDescription = null,
              tint = StudioCyan,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "৫টি নিউজ চ্যানেলের ফ্রেইম ও লোগো",
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
            )
          }
          Text(
            text =
              "প্রতিটি চ্যানেলের জন্য ট্রান্সপারেন্ট PNG ফ্রেইম অথবা লোগো আপলোড করুন। ভিডিও ইনপুট করলে ফ্রেইম অটোমেটিক নিউজ ভিডিওর উপরে বসে যাবে।",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(
            onClick = onLoadDemoAssets,
            enabled = !isGeneratingDemo,
            modifier = Modifier.testTag("load_demo_frames_button"),
          ) {
            if (isGeneratingDemo) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = StudioCyan,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isGeneratingDemo) "তৈরি হচ্ছে..." else "৫টি ডেমো ব্রডকাস্ট ফ্রেইম তৈরি করুন",
              color = StudioCyan,
            )
          }
        }
      }

      // 5 Channel Cards
      channels.forEach { channel ->
        val accent = Color(channel.accentColorHex)
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = StudioSurface,
          modifier =
            Modifier.fillMaxWidth()
              .border(
                1.dp,
                if (channel.hasFrame) accent.copy(alpha = 0.45f) else StudioBorder,
                RoundedCornerShape(18.dp),
              ),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // Card Header: Slot number + Name + Edit + Export Toggle
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Box(
                  modifier =
                    Modifier.size(30.dp).clip(CircleShape).background(accent),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "${channel.id}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                  )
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
                      if (channel.hasFrame) "ফ্রেইম সেট আছে"
                      else "ফ্রেইম / লোগো আপলোড করা হয়নি",
                    style = MaterialTheme.typography.labelMedium,
                    color =
                      if (channel.hasFrame) StudioEmerald
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                IconButton(
                  onClick = {
                    renameText = channel.name
                    editingChannel = channel
                  },
                  modifier = Modifier.testTag("edit_channel_name_${channel.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "নাম পরিবর্তন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              Switch(
                checked = channel.selectedForExport,
                onCheckedChange = { onToggleSelectedForExport(channel.id) },
                modifier = Modifier.testTag("channel_switch_${channel.id}"),
              )
            }

            // Frame / Logo Preview Box + Pick/Clear Buttons
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(width = 128.dp, height = 76.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF070B12))
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
              ) {
                val path = channel.frameImagePath
                if (!path.isNullOrBlank() && File(path).exists()) {
                  AsyncImage(
                    model = File(path),
                    contentDescription = "${channel.name} ফ্রেইম প্রিভিউ",
                    contentScale = ContentScale.Fit,
                    modifier =
                      Modifier.fillMaxSize()
                        .padding(4.dp)
                        .alpha(channel.opacity),
                  )
                } else {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                      imageVector = Icons.Default.AddPhotoAlternate,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(22.dp),
                    )
                    Text(
                      text = "PNG ফ্রেইম",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = { onPickChannelFrame(channel.id) },
                  modifier =
                    Modifier.fillMaxWidth().testTag("pick_channel_frame_${channel.id}"),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor =
                        if (channel.hasFrame) StudioSurfaceHighlight else BroadcastCrimson
                    ),
                ) {
                  Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (channel.hasFrame) "ফ্রেইম বদলান" else "গ্যালারি থেকে ফ্রেইম",
                    style = MaterialTheme.typography.labelLarge,
                  )
                }

                OutlinedButton(
                  onClick = { onOpenCustomFrameDialog(channel.id) },
                  modifier =
                    Modifier.fillMaxWidth().testTag("create_custom_channel_frame_${channel.id}"),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = StudioCyan,
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("নতুন ফ্রেইম তৈরি", color = StudioCyan)
                }

                if (channel.hasFrame) {
                  OutlinedButton(
                    onClick = { onClearChannelFrame(channel.id) },
                    modifier =
                      Modifier.fillMaxWidth().testTag("clear_channel_frame_${channel.id}"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.DeleteOutline,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                      tint = BroadcastCrimson,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("মুছে ফেলুন", color = BroadcastCrimson)
                  }
                }
              }
            }

            // Placement Mode Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "বসানোর ধরন (ভিডিওর উপরে)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OverlayPlacementMode.entries.forEach { mode ->
                  FilterChip(
                    selected = channel.placementMode == mode,
                    onClick = { onUpdatePlacement(channel.id, mode) },
                    label = { Text(mode.labelBn) },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioCyan.copy(alpha = 0.2f),
                        selectedLabelColor = StudioCyan,
                      ),
                  )
                }
              }
            }

            if (channel.placementMode != OverlayPlacementMode.FULL_FRAME) {
              Column {
                Text(
                  text = "লোগোর আকার: ${(channel.logoScale * 100).roundToInt()}%",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White,
                )
                Slider(
                  value = channel.logoScale,
                  onValueChange = { onUpdateLogoScale(channel.id, it) },
                  valueRange = 0.12f..0.45f,
                  colors =
                    SliderDefaults.colors(
                      thumbColor = StudioCyan,
                      activeTrackColor = StudioCyan,
                    ),
                )
              }
            }

            Column {
              Text(
                text = "ফ্রেইম স্বচ্ছতা (Opacity): ${(channel.opacity * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
              )
              Slider(
                value = channel.opacity,
                onValueChange = { onUpdateOpacity(channel.id, it) },
                valueRange = 0.25f..1.0f,
                colors =
                  SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                  ),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}
