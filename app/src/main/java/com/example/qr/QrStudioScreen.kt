package com.example.qr

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.ScanOptimalGreen
import com.example.ui.theme.ScanRiskRed
import com.example.ui.theme.ScanWarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrStudioScreen(
  viewModel: QrStudioViewModel = viewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          viewModel.setCustomLogoUri(uri)
        }
      },
    )

  val safCreateLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("image/png"),
      onResult = { uri ->
        if (uri != null) {
          viewModel.saveToSafUri(context, uri)
        }
      },
    )

  LaunchedEffect(state.snackbarMessage) {
    val msg = state.snackbarMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  BackHandler(enabled = state.showSavedSheet || state.showScannabilityDialog) {
    when {
      state.showScannabilityDialog -> viewModel.setScannabilityDialogVisible(false)
      state.showSavedSheet -> viewModel.setSavedSheetVisible(false)
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(34.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Rounded.QrCode2,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Column {
              Text(
                text = "QR Studio",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
              )
              if (state.editingItemId != null) {
                Text(
                  text = "Mode Edit",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        },
        actions = {
          ScannabilityBadge(
            report = state.scannability,
            onClick = { viewModel.setScannabilityDialogVisible(true) },
          )
          IconButton(
            onClick = { viewModel.setSavedSheetVisible(true) },
            modifier = Modifier.testTag("open_saved_list_button"),
          ) {
            BadgedBox(
              badge = {
                if (state.savedItems.isNotEmpty()) {
                  Badge { Text(state.savedItems.size.toString()) }
                }
              },
            ) {
              Icon(
                Icons.Rounded.Bookmarks,
                contentDescription = "Daftar QR tersimpan untuk diedit",
              )
            }
          }
        },
      )
    },
    bottomBar = {
      StudioBottomNav(
        selectedTab = state.selectedTab,
        onSelectTab = viewModel::selectTab,
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
    ) {
      val isWide = maxWidth >= 700.dp

      if (isWide) {
        Row(modifier = Modifier.fillMaxSize()) {
          StudioPreviewStage(
            state = state,
            onSavePng = {
              viewModel.exportToGalleryOrRequestSaf(context) { name ->
                safCreateLauncher.launch(name)
              }
            },
            onShare = {
              viewModel.shareQrImage(context) { shareIntent ->
                context.startActivity(Intent.createChooser(shareIntent, "Bagikan QR Code"))
              }
            },
            onSaveDraft = viewModel::saveCurrentToSessionList,
            onGoToContent = { viewModel.selectTab(StudioTab.CONTENT) },
            modifier = Modifier.weight(0.44f).fillMaxHeight().padding(16.dp),
            qrPreviewMaxSize = 280.dp,
          )
          HorizontalDivider(
            modifier = Modifier.fillMaxHeight().width(1.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
          )
          Surface(
            modifier = Modifier.weight(0.56f).fillMaxHeight(),
            color = MaterialTheme.colorScheme.surface,
          ) {
            StudioEditorBody(
              state = state,
              viewModel = viewModel,
              onLaunchPhotoPicker = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              },
            )
          }
        }
      } else {
        val compactPreviewSize = if (maxHeight < 660.dp) 168.dp else 208.dp
        Column(modifier = Modifier.fillMaxSize()) {
          StudioPreviewStage(
            state = state,
            onSavePng = {
              viewModel.exportToGalleryOrRequestSaf(context) { name ->
                safCreateLauncher.launch(name)
              }
            },
            onShare = {
              viewModel.shareQrImage(context) { shareIntent ->
                context.startActivity(Intent.createChooser(shareIntent, "Bagikan QR Code"))
              }
            },
            onSaveDraft = viewModel::saveCurrentToSessionList,
            onGoToContent = { viewModel.selectTab(StudioTab.CONTENT) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            qrPreviewMaxSize = compactPreviewSize,
          )

          Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            StudioEditorBody(
              state = state,
              viewModel = viewModel,
              onLaunchPhotoPicker = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              },
            )
          }
        }
      }
    }
  }

  if (state.showScannabilityDialog) {
    AlertDialog(
      onDismissRequest = { viewModel.setScannabilityDialogVisible(false) },
      icon = {
        Icon(
          imageVector =
            when (state.scannability.status) {
              ScannabilityStatus.CAUTION -> Icons.Rounded.WarningAmber
              else -> Icons.Rounded.CheckCircle
            },
          contentDescription = null,
          tint =
            when (state.scannability.status) {
              ScannabilityStatus.OPTIMAL -> ScanOptimalGreen
              ScannabilityStatus.GOOD -> MaterialTheme.colorScheme.primary
              ScannabilityStatus.CAUTION -> ScanRiskRed
            },
        )
      },
      title = { Text(state.scannability.headline) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(state.scannability.detail, style = MaterialTheme.typography.bodyLarge)
          Text(
            "Tips: Gunakan kontras tinggi antara warna titik dan latar belakang, serta pertahankan Koreksi Error H (30%) jika memakai ruang logo di tengah.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { viewModel.setScannabilityDialogVisible(false) }) {
          Text("Mengerti")
        }
      },
    )
  }

  if (state.showSavedSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { viewModel.setSavedSheetVisible(false) },
      sheetState = sheetState,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("QR Tersimpan", style = MaterialTheme.typography.headlineMedium)
            Text(
              "Pilih QR untuk mengedit ulang teks, logo, atau desainnya",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          FilledTonalButton(
            onClick = viewModel::startNewQrDraft,
            modifier = Modifier.testTag("new_qr_draft_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Baru")
          }
        }

        if (state.savedItems.isEmpty()) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Rounded.BookmarkAdd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
              )
              Text("Belum ada QR tersimpan", style = MaterialTheme.typography.titleMedium)
              Text(
                "Ketuk tombol Simpan Proyek di bawah pratinjau QR agar bisa dibuka dan diedit ulang kapan saja.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(state.savedItems, key = { it.id }) { item ->
              val itemMatrix = remember(item) { QrEncoder.encode(item.content, item.design).getOrNull() }
              Surface(
                modifier =
                  Modifier.fillMaxWidth()
                    .clickable { viewModel.loadItemForEditing(item) },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.surface,
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  if (itemMatrix != null) {
                    QrCodePreviewCard(
                      matrix = itemMatrix,
                      config = item.design.copy(captionText = "", frameStyle = FrameStyle.MINIMAL_CARD),
                      modifier = Modifier.size(64.dp),
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = item.content,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${item.design.moduleShape.label} • ${item.design.eyeStyle.label}",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  IconButton(onClick = { viewModel.deleteSavedItem(item.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus QR tersimpan")
                  }
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun ScannabilityBadge(
  report: ScannabilityReport,
  onClick: () -> Unit,
) {
  val (bg, fg) =
    when (report.status) {
      ScannabilityStatus.OPTIMAL -> ScanOptimalGreen.copy(alpha = 0.14f) to ScanOptimalGreen
      ScannabilityStatus.GOOD ->
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
      ScannabilityStatus.CAUTION -> ScanWarningAmber.copy(alpha = 0.16f) to ScanWarningAmber
    }
  val shortStatus =
    when (report.status) {
      ScannabilityStatus.OPTIMAL -> "Siap Scan"
      ScannabilityStatus.GOOD -> "Baik"
      ScannabilityStatus.CAUTION -> "Cek Kontras"
    }

  Surface(
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .testTag("scannability_badge")
        .clip(RoundedCornerShape(50))
        .clickable(onClick = onClick),
    shape = RoundedCornerShape(50),
    color = bg,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector =
          if (report.status == ScannabilityStatus.CAUTION) Icons.Rounded.WarningAmber
          else Icons.Rounded.Info,
        contentDescription = report.headline,
        tint = fg,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = shortStatus,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = fg,
      )
    }
  }
}

@Composable
private fun StudioPreviewStage(
  state: QrStudioUiState,
  onSavePng: () -> Unit,
  onShare: () -> Unit,
  onSaveDraft: () -> Unit,
  onGoToContent: () -> Unit,
  modifier: Modifier = Modifier,
  qrPreviewMaxSize: androidx.compose.ui.unit.Dp,
) {
  val dotGridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .drawBehind {
            val step = 18.dp.toPx()
            var x = step
            while (x < size.width) {
              var y = step
              while (y < size.height) {
                drawCircle(color = dotGridColor, radius = 1.2.dp.toPx(), center = Offset(x, y))
                y += step
              }
              x += step
            }
          }
          .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier.widthIn(max = qrPreviewMaxSize),
        contentAlignment = Alignment.Center,
      ) {
        if (state.matrix != null) {
          QrCodePreviewCard(
            matrix = state.matrix,
            config = state.design,
            modifier = Modifier.fillMaxWidth().testTag("qr_preview_card"),
          )
        } else {
          Surface(
            modifier = Modifier.size(qrPreviewMaxSize),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                Icons.Rounded.QrCode2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = state.encodeError ?: "Masukkan teks atau link",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(8.dp))
              TextButton(onClick = onGoToContent) {
                Text("Isi Konten")
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onSavePng,
          enabled = state.matrix != null && !state.isExporting,
          modifier = Modifier.weight(1f).testTag("export_png_button"),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        ) {
          if (state.isExporting) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text("Simpan PNG", maxLines = 1)
        }

        FilledTonalButton(
          onClick = onShare,
          enabled = state.matrix != null && !state.isExporting,
          modifier = Modifier.weight(1f).testTag("share_qr_button"),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Bagikan", maxLines = 1)
        }

        OutlinedButton(
          onClick = onSaveDraft,
          enabled = state.matrix != null,
          modifier = Modifier.testTag("save_draft_button"),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        ) {
          Icon(
            Icons.Rounded.BookmarkAdd,
            contentDescription = "Simpan ke daftar edit",
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun StudioEditorBody(
  state: QrStudioUiState,
  viewModel: QrStudioViewModel,
  onLaunchPhotoPicker: () -> Unit,
) {
  AnimatedContent(
    targetState = state.selectedTab,
    label = "editor_tab_content",
  ) { tab ->
    when (tab) {
      StudioTab.CONTENT ->
        ContentEditorPanel(
          state = state,
          onSelectMode = viewModel::setInputMode,
          onRawTextChange = viewModel::updateRawText,
          onUrlTextChange = viewModel::updateUrlText,
          onWifiChange = viewModel::updateWifi,
          onWhatsAppChange = viewModel::updateWhatsApp,
          onEmailChange = viewModel::updateEmail,
          onCaptionChange = { caption ->
            viewModel.updateDesign { it.copy(captionText = caption) }
          },
        )
      StudioTab.TEMPLATES ->
        TemplatesPanel(
          activePresetId = state.activePresetId,
          sampleContent = state.effectivePayload,
          onSelectPreset = viewModel::applyPreset,
        )
      StudioTab.SHAPES ->
        ShapesEditorPanel(
          design = state.design,
          onUpdateDesign = viewModel::updateDesign,
        )
      StudioTab.COLORS ->
        ColorsEditorPanel(
          design = state.design,
          onUpdateDesign = viewModel::updateDesign,
        )
      StudioTab.LOGO ->
        LogoCenterSpacePanel(
          design = state.design,
          onUpdateDesign = viewModel::updateDesign,
          onPickGalleryLogo = onLaunchPhotoPicker,
          onSelectPresetIcon = viewModel::selectPresetIconLogo,
          onSetBlankCenterSpace = viewModel::clearLogoToBlankSpace,
        )
    }
  }
}

@Composable
private fun StudioBottomNav(
  selectedTab: StudioTab,
  onSelectTab: (StudioTab) -> Unit,
) {
  NavigationBar(
    containerColor = MaterialTheme.colorScheme.surface,
    tonalElevation = 3.dp,
  ) {
    StudioTab.entries.forEach { tab ->
      val icon =
        when (tab) {
          StudioTab.CONTENT -> Icons.Rounded.EditNote
          StudioTab.TEMPLATES -> Icons.Rounded.AutoAwesomeMosaic
          StudioTab.SHAPES -> Icons.Rounded.Category
          StudioTab.COLORS -> Icons.Rounded.Palette
          StudioTab.LOGO -> Icons.Rounded.CenterFocusStrong
        }
      NavigationBarItem(
        selected = selectedTab == tab,
        onClick = { onSelectTab(tab) },
        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
        icon = { Icon(icon, contentDescription = tab.label) },
        label = { Text(tab.label, maxLines = 1) },
      )
    }
  }
}
