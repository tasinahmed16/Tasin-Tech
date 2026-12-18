package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.NewsChannelSlot
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated

private val framePresetColors =
  listOf(
    0xFFDC2626L, // Broadcast Crimson
    0xFF0284C7L, // News Cyan Blue
    0xFFD97706L, // Amber Gold
    0xFF059669L, // Emerald Green
    0xFF7C3AEDL, // Studio Violet
    0xFFDB2777L, // Magenta Live
  )

@Composable
fun AddNewsFrameDialog(
  channels: List<NewsChannelSlot>,
  initialChannelId: Int,
  onDismiss: () -> Unit,
  onUploadPngFromGallery: (channelId: Int) -> Unit,
  onCreateCustomFrame: (
    channelId: Int,
    channelName: String,
    badgeText: String,
    tickerText: String,
    colorHex: Long,
    logoUri: Uri?,
  ) -> Unit,
) {
  var selectedChannelId by remember(initialChannelId) { mutableIntStateOf(initialChannelId) }
  val selectedChannel =
    channels.firstOrNull { it.id == selectedChannelId } ?: channels.first()

  var channelName by remember(selectedChannelId) { mutableStateOf(selectedChannel.name) }
  var badgeText by remember(selectedChannelId) { mutableStateOf("NEWS ${selectedChannel.id}") }
  var tickerText by remember { mutableStateOf("ব্রেকিং নিউজ • সরাসরি সম্প্রচার") }
  var selectedColorHex by remember(selectedChannelId) {
    mutableStateOf(selectedChannel.accentColorHex)
  }
  var optionalLogoUri by remember { mutableStateOf<Uri?>(null) }

  val optionalLogoLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri -> if (uri != null) optionalLogoUri = uri },
    )

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = StudioSurface,
      modifier =
        Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(22.dp)),
    ) {
      Column(
        modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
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
          ) {
            Icon(
              imageVector = Icons.Default.Layers,
              contentDescription = null,
              tint = StudioCyan,
            )
            Text(
              text = "নিউজ ফ্রেইম যুক্ত করুন",
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "বন্ধ করুন",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Choose Channel Slot (1..5)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "কোন চ্যানেলে ফ্রেইম যুক্ত করবেন?",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            channels.forEach { ch ->
              val isSelected = ch.id == selectedChannelId
              Surface(
                onClick = { selectedChannelId = ch.id },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) BroadcastCrimson else StudioSurfaceElevated,
                modifier = Modifier.testTag("dialog_select_channel_${ch.id}"),
              ) {
                Text(
                  text = ch.name,
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
              }
            }
          }
        }

        // Option 1: Upload PNG/Image Frame directly from Gallery
        Button(
          onClick = {
            onDismiss()
            onUploadPngFromGallery(selectedChannelId)
          },
          modifier =
            Modifier.fillMaxWidth().height(50.dp).testTag("dialog_upload_png_frame_button"),
          colors = ButtonDefaults.buttonColors(containerColor = BroadcastCrimson),
        ) {
          Icon(
            imageVector = Icons.Default.AddPhotoAlternate,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "গ্যালারি থেকে PNG ফ্রেইম / লোগো নিন",
            style = MaterialTheme.typography.titleMedium,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          HorizontalDivider(modifier = Modifier.weight(1f), color = StudioBorder)
          Text(
            text = "অথবা অ্যাপেই তৈরি করুন",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          HorizontalDivider(modifier = Modifier.weight(1f), color = StudioBorder)
        }

        // Option 2: Built-in News Frame Designer
        OutlinedTextField(
          value = channelName,
          onValueChange = { channelName = it },
          label = { Text("চ্যানেলের নাম (নিচের বারে থাকবে)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("custom_frame_channel_name"),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = StudioCyan,
              unfocusedBorderColor = StudioBorder,
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
            ),
        )

        OutlinedTextField(
          value = badgeText,
          onValueChange = { badgeText = it },
          label = { Text("লোগো ব্যাজ টেক্সট (উপরে ডান কোণে)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("custom_frame_badge_text"),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = StudioCyan,
              unfocusedBorderColor = StudioBorder,
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
            ),
        )

        OutlinedTextField(
          value = tickerText,
          onValueChange = { tickerText = it },
          label = { Text("ফ্রেইমের ব্রেকিং বার লেখা") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("custom_frame_ticker_text"),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = StudioCyan,
              unfocusedBorderColor = StudioBorder,
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
            ),
        )

        // Frame Accent Color Picker
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "ফ্রেইমের রঙ",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            framePresetColors.forEach { colorHex ->
              val isSelected = selectedColorHex == colorHex
              Box(
                modifier =
                  Modifier.size(38.dp)
                    .clip(CircleShape)
                    .background(Color(colorHex))
                    .border(
                      width = if (isSelected) 3.dp else 1.dp,
                      color = if (isSelected) Color.White else StudioBorder,
                      shape = CircleShape,
                    )
                    .clickable { selectedColorHex = colorHex },
                contentAlignment = Alignment.Center,
              ) {
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "নির্বাচিত রঙ",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }

        // Optional logo image for top-right corner
        OutlinedButton(
          onClick = {
            optionalLogoLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          modifier = Modifier.fillMaxWidth().testTag("custom_frame_pick_logo_button"),
        ) {
          Icon(
            imageVector = Icons.Default.AddPhotoAlternate,
            contentDescription = null,
            tint = StudioCyan,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              if (optionalLogoUri != null) "চ্যানেল লোগো যুক্ত হয়েছে (বদলান)"
              else "ঐচ্ছিক: ফ্রেইমে লোগো ছবি যুক্ত করুন",
            color = StudioCyan,
          )
        }

        Button(
          onClick = {
            onCreateCustomFrame(
              selectedChannelId,
              channelName,
              badgeText,
              tickerText,
              selectedColorHex,
              optionalLogoUri,
            )
            onDismiss()
          },
          modifier =
            Modifier.fillMaxWidth().height(50.dp).testTag("dialog_create_custom_frame_button"),
          colors = ButtonDefaults.buttonColors(containerColor = StudioCyan),
        ) {
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = Color(0xFF042F2E),
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "কাস্টম নিউজ ফ্রেইম তৈরি ও যুক্ত করুন",
            color = Color(0xFF042F2E),
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }
  }
}
