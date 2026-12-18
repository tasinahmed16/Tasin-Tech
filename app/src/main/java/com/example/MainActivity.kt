package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AddNewsFrameDialog
import com.example.ui.components.BatchExportDialog
import com.example.ui.screens.ChannelsSetupScreen
import com.example.ui.screens.ExportsGalleryScreen
import com.example.ui.screens.StudioEditorScreen
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.NewsFrameTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      NewsFrameTheme {
        NewsFrameApp()
      }
    }
  }
}

private enum class StudioTab(
  val title: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  STUDIO("স্টুডিও", Icons.Filled.Movie, Icons.Outlined.Movie, "nav_studio"),
  CHANNELS("৫টি চ্যানেল", Icons.Filled.Layers, Icons.Outlined.Layers, "nav_channels"),
  EXPORTS("এক্সপোর্ট", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_exports"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsFrameApp(viewModel: StudioViewModel = viewModel()) {
  val channels by viewModel.channels.collectAsStateWithLifecycle()
  val activePreviewChannelId by viewModel.activePreviewChannelId.collectAsStateWithLifecycle()
  val videoConfig by viewModel.videoConfig.collectAsStateWithLifecycle()
  val exportProgressList by viewModel.exportProgressList.collectAsStateWithLifecycle()
  val isBatchExporting by viewModel.isBatchExporting.collectAsStateWithLifecycle()
  val isGeneratingDemo by viewModel.isGeneratingDemo.collectAsStateWithLifecycle()
  val exportHistory by viewModel.exportHistory.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  var currentTab by remember { mutableStateOf(StudioTab.STUDIO) }
  var pendingChannelSlotForImage by remember { mutableIntStateOf(1) }
  var addFrameDialogChannelId by remember { mutableStateOf<Int?>(null) }
  val snackbarHostState = remember { SnackbarHostState() }

  BackHandler(enabled = currentTab != StudioTab.STUDIO) {
    currentTab = StudioTab.STUDIO
  }

  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  // Zero-permission Photo Picker for selecting input news video
  val videoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri -> uri?.let { viewModel.onVideoPicked(it) } },
    )

  // Zero-permission Photo Picker for selecting a channel's PNG frame/logo
  val frameImagePickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        uri?.let { viewModel.uploadChannelFrame(pendingChannelSlotForImage, it) }
      },
    )

  val launchVideoPicker = {
    videoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
    )
  }

  val launchFramePicker: (Int) -> Unit = { channelId ->
    pendingChannelSlotForImage = channelId
    frameImagePickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    )
  }

  BatchExportDialog(
    progressList = exportProgressList,
    isExporting = isBatchExporting,
    onCancel = { viewModel.cancelBatchExport() },
    onDismiss = { viewModel.dismissExportOverlay() },
    onGoToExports = { currentTab = StudioTab.EXPORTS },
  )

  addFrameDialogChannelId?.let { targetChannelId ->
    AddNewsFrameDialog(
      channels = channels,
      initialChannelId = targetChannelId,
      onDismiss = { addFrameDialogChannelId = null },
      onUploadPngFromGallery = { chId -> launchFramePicker(chId) },
      onCreateCustomFrame = { chId, chName, badge, ticker, colorHex, logoUri ->
        viewModel.createCustomFrameForChannel(
          channelId = chId,
          channelName = chName,
          badgeText = badge,
          tickerText = ticker,
          colorHex = colorHex,
          logoUri = logoUri,
        )
      },
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = ObsidianBg,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastCrimson),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Layers,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
              }
              Column {
                Text(
                  text = stringResource(R.string.app_name),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text = stringResource(R.string.studio_subtitle),
                  style = MaterialTheme.typography.labelMedium,
                  color = StudioCyan,
                )
              }
            }
          },
          actions = {
            val readyFrames = channels.count { it.hasFrame }
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = StudioSurfaceHighlight,
              modifier = Modifier.padding(end = 12.dp),
            ) {
              Text(
                text = "$readyFrames/৫ ফ্রেইম",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = StudioSurface),
        )
      },
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(containerColor = StudioSurface) {
            StudioTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                  TabIconWithBadge(
                    tab = tab,
                    selected = selected,
                    exportCount = exportHistory.size,
                  )
                },
                label = { Text(tab.title) },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = BroadcastCrimson,
                    selectedTextColor = Color.White,
                    indicatorColor = BroadcastCrimson.copy(alpha = 0.18f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavRail) {
          NavigationRail(
            containerColor = StudioSurface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            StudioTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                  TabIconWithBadge(
                    tab = tab,
                    selected = selected,
                    exportCount = exportHistory.size,
                  )
                },
                label = { Text(tab.title) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = BroadcastCrimson,
                    selectedTextColor = Color.White,
                    indicatorColor = BroadcastCrimson.copy(alpha = 0.18f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          when (currentTab) {
            StudioTab.STUDIO ->
              StudioEditorScreen(
                channels = channels,
                activePreviewChannelId = activePreviewChannelId,
                videoConfig = videoConfig,
                isGeneratingDemo = isGeneratingDemo,
                isBatchExporting = isBatchExporting,
                onPickVideoClick = launchVideoPicker,
                onLoadDemoClick = { viewModel.loadDemoAssets() },
                onSelectPreviewChannel = { viewModel.setActivePreviewChannel(it) },
                onUpdateAspectRatio = { viewModel.updateAspectRatio(it) },
                onUpdateVideoScale = { viewModel.updateVideoScale(it) },
                onUpdateVideoOffsetY = { viewModel.updateVideoOffsetY(it) },
                onResetTransform = { viewModel.resetVideoTransform() },
                onToggleMute = { viewModel.toggleMuteAudio() },
                onUpdateBreakingText = { viewModel.updateBreakingNewsText(it) },
                onUpdateTrimRange = { s, e -> viewModel.updateTrimRange(s, e) },
                onToggleChannelExport = { viewModel.toggleChannelSelectedForExport(it) },
                onSelectAllReady = { viewModel.setAllReadyChannelsSelected(it) },
                onNavigateToChannels = { currentTab = StudioTab.CHANNELS },
                onOpenAddFrameDialog = { chId -> addFrameDialogChannelId = chId },
                onStartBatchExport = { viewModel.startBatchExport() },
              )

            StudioTab.CHANNELS ->
              ChannelsSetupScreen(
                channels = channels,
                isGeneratingDemo = isGeneratingDemo,
                onPickChannelFrame = launchFramePicker,
                onOpenCustomFrameDialog = { chId -> addFrameDialogChannelId = chId },
                onClearChannelFrame = { viewModel.clearChannelFrame(it) },
                onRenameChannel = { id, name -> viewModel.updateChannelName(id, name) },
                onUpdatePlacement = { id, mode -> viewModel.updateChannelPlacement(id, mode) },
                onUpdateLogoScale = { id, scale -> viewModel.updateChannelLogoScale(id, scale) },
                onUpdateOpacity = { id, alpha -> viewModel.updateChannelOpacity(id, alpha) },
                onToggleSelectedForExport = { viewModel.toggleChannelSelectedForExport(it) },
                onLoadDemoAssets = { viewModel.loadDemoAssets() },
              )

            StudioTab.EXPORTS ->
              ExportsGalleryScreen(
                exports = exportHistory,
                onDeleteExport = { viewModel.deleteExportRecord(it) },
                onGoToStudio = { currentTab = StudioTab.STUDIO },
              )
          }
        }
      }
    }
  }
}

@Composable
private fun TabIconWithBadge(
  tab: StudioTab,
  selected: Boolean,
  exportCount: Int,
) {
  val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
  if (tab == StudioTab.EXPORTS && exportCount > 0) {
    BadgedBox(
      badge = {
        Badge(containerColor = BroadcastCrimson, contentColor = Color.White) {
          Text("$exportCount")
        }
      }
    ) {
      Icon(imageVector = icon, contentDescription = tab.title)
    }
  } else {
    Icon(imageVector = icon, contentDescription = tab.title)
  }
}
