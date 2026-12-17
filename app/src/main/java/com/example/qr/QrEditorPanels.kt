package com.example.qr

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ContentEditorPanel(
  state: QrStudioUiState,
  onSelectMode: (QrInputMode) -> Unit,
  onRawTextChange: (String) -> Unit,
  onUrlTextChange: (String) -> Unit,
  onWifiChange: (String?, String?, String?) -> Unit,
  onWhatsAppChange: (String?, String?) -> Unit,
  onEmailChange: (String?, String?) -> Unit,
  onCaptionChange: (String) -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  val scroll = rememberScrollState()

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "Jenis Konten",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      QrInputMode.entries.forEach { mode ->
        val selected = state.inputMode == mode
        val icon =
          when (mode) {
            QrInputMode.TEXT_OR_LINK -> Icons.Rounded.TextFields
            QrInputMode.URL -> Icons.Rounded.Language
            QrInputMode.WIFI -> Icons.Rounded.Wifi
            QrInputMode.WHATSAPP -> Icons.Rounded.Phone
            QrInputMode.EMAIL -> Icons.Rounded.Email
          }
        FilterChip(
          selected = selected,
          onClick = { onSelectMode(mode) },
          modifier = Modifier.testTag("input_mode_${mode.name.lowercase()}"),
          leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
          },
          label = { Text(mode.label) },
        )
      }
    }

    when (state.inputMode) {
      QrInputMode.TEXT_OR_LINK -> {
        OutlinedTextField(
          value = state.rawText,
          onValueChange = onRawTextChange,
          label = { Text("Teks atau Tautan") },
          placeholder = { Text(QrInputMode.TEXT_OR_LINK.hint) },
          minLines = 3,
          maxLines = 5,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("qr_text_input"),
          trailingIcon = {
            Row {
              IconButton(
                onClick = {
                  clipboard.getText()?.text?.let { pasted ->
                    if (pasted.isNotBlank()) onRawTextChange(pasted)
                  }
                },
                modifier = Modifier.testTag("paste_text_button"),
              ) {
                Icon(Icons.Rounded.ContentPaste, contentDescription = "Tempel teks")
              }
              if (state.rawText.isNotEmpty()) {
                IconButton(
                  onClick = { onRawTextChange("") },
                  modifier = Modifier.testTag("clear_text_button"),
                ) {
                  Icon(Icons.Rounded.Clear, contentDescription = "Hapus teks")
                }
              }
            }
          },
        )
      }
      QrInputMode.URL -> {
        OutlinedTextField(
          value = state.urlText,
          onValueChange = onUrlTextChange,
          label = { Text("Alamat Website (URL)") },
          placeholder = { Text("https://tokosaya.id") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("qr_url_input"),
          trailingIcon = {
            if (state.urlText.isNotEmpty()) {
              IconButton(onClick = { onUrlTextChange("") }) {
                Icon(Icons.Rounded.Clear, contentDescription = "Hapus URL")
              }
            }
          },
        )
      }
      QrInputMode.WIFI -> {
        OutlinedTextField(
          value = state.wifiSsid,
          onValueChange = { onWifiChange(it, null, null) },
          label = { Text("Nama Wi-Fi (SSID)") },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("wifi_ssid_input"),
        )
        OutlinedTextField(
          value = state.wifiPassword,
          onValueChange = { onWifiChange(null, it, null) },
          label = { Text("Kata Sandi Wi-Fi") },
          singleLine = true,
          leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("wifi_password_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("WPA" to "WPA/WPA2", "WEP" to "WEP", "nopass" to "Terbuka").forEach { (key, label) ->
            FilterChip(
              selected = state.wifiSecurity == key,
              onClick = { onWifiChange(null, null, key) },
              label = { Text(label) },
            )
          }
        }
      }
      QrInputMode.WHATSAPP -> {
        OutlinedTextField(
          value = state.waPhone,
          onValueChange = { onWhatsAppChange(it, null) },
          label = { Text("Nomor WhatsApp (awalan kode negara)") },
          placeholder = { Text("6281234567890") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("whatsapp_phone_input"),
        )
        OutlinedTextField(
          value = state.waMessage,
          onValueChange = { onWhatsAppChange(null, it) },
          label = { Text("Pesan Pembuka (Opsional)") },
          placeholder = { Text("Halo, saya ingin bertanya...") },
          minLines = 2,
          maxLines = 3,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("whatsapp_msg_input"),
        )
      }
      QrInputMode.EMAIL -> {
        OutlinedTextField(
          value = state.emailTo,
          onValueChange = { onEmailChange(it, null) },
          label = { Text("Alamat Email Tujuan") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("email_to_input"),
        )
        OutlinedTextField(
          value = state.emailSubject,
          onValueChange = { onEmailChange(null, it) },
          label = { Text("Subjek Email (Opsional)") },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("email_subject_input"),
        )
      }
    }

    OutlinedTextField(
      value = state.design.captionText,
      onValueChange = onCaptionChange,
      label = { Text("Label Teks di Bawah QR (Opsional)") },
      placeholder = { Text("Contoh: MENU DIGITAL, SCAN ME, WI-FI TAMU") },
      singleLine = true,
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier.fillMaxWidth().testTag("qr_caption_input"),
    )

    if (state.effectivePayload.isNotEmpty()) {
      Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
          Text(
            text = "Data Terkode (${state.effectivePayload.length} karakter)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = state.effectivePayload,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
fun TemplatesPanel(
  activePresetId: String?,
  sampleContent: String,
  onSelectPreset: (QrTemplatePreset) -> Unit,
) {
  val scroll = rememberScrollState()
  val previewMatrices = remember(sampleContent) {
    val payload = sampleContent.ifBlank { "https://qrstudio.app" }.take(80)
    QrPresets.templates.associate { preset ->
      preset.id to QrEncoder.encode(payload, preset.config).getOrNull()
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = "Pilih Gaya Desain",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = "Mulai dari gaya minimalis, titik unik yang tetap mudah dipindai, hingga desain dengan ruang tengah kosong untuk logo.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    val rows = QrPresets.templates.chunked(2)
    rows.forEach { pair ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        pair.forEach { preset ->
          val isSelected = activePresetId == preset.id
          TemplateCard(
            preset = preset,
            matrix = previewMatrices[preset.id],
            selected = isSelected,
            onClick = { onSelectPreset(preset) },
            modifier = Modifier.weight(1f),
          )
        }
        if (pair.size == 1) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
private fun TemplateCard(
  preset: QrTemplatePreset,
  matrix: QrMatrix?,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.testTag("template_${preset.id}").clickable(onClick = onClick),
    shape = MaterialTheme.shapes.medium,
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color =
          if (selected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outlineVariant,
      ),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = preset.tag,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
        if (selected) {
          Icon(
            Icons.Rounded.Check,
            contentDescription = "Template aktif",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Box(
        modifier = Modifier.fillMaxWidth().height(92.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (matrix != null) {
          QrCodePreviewCard(
            matrix = matrix,
            config = preset.config.copy(captionText = "", frameStyle = FrameStyle.MINIMAL_CARD),
            modifier = Modifier.size(88.dp),
          )
        }
      }

      Text(
        text = preset.name,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = preset.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShapesEditorPanel(
  design: QrDesignConfig,
  onUpdateDesign: ((QrDesignConfig) -> QrDesignConfig) -> Unit,
) {
  val scroll = rememberScrollState()

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(
      text = "Bentuk Titik / Modul QR",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      items(ModuleShape.entries) { shape ->
        val selected = design.moduleShape == shape
        Surface(
          modifier =
            Modifier.width(106.dp)
              .testTag("module_shape_${shape.name.lowercase()}")
              .clickable { onUpdateDesign { it.copy(moduleShape = shape) } },
          shape = MaterialTheme.shapes.medium,
          color =
            if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface,
          border =
            BorderStroke(
              if (selected) 2.dp else 1.dp,
              if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outlineVariant,
            ),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ModuleShapeGlyph(
              shape = shape,
              color =
                if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(34.dp),
            )
            Text(
              text = shape.label,
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = shape.subtitle,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    Text(
      text = "Gaya Sudut (Mata QR)",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FinderEyeStyle.entries.forEach { eye ->
        FilterChip(
          selected = design.eyeStyle == eye,
          onClick = { onUpdateDesign { it.copy(eyeStyle = eye) } },
          modifier = Modifier.testTag("eye_style_${eye.name.lowercase()}"),
          label = { Text(eye.label) },
        )
      }
    }

    Text(
      text = "Bingkai Kartu",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FrameStyle.entries.forEach { frame ->
        FilterChip(
          selected = design.frameStyle == frame,
          onClick = { onUpdateDesign { it.copy(frameStyle = frame) } },
          modifier = Modifier.testTag("frame_style_${frame.name.lowercase()}"),
          label = { Text(frame.label) },
        )
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Ruang Tepi (Quiet Zone)",
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          text = "${design.quietZoneModules} modul",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Slider(
        value = design.quietZoneModules.toFloat(),
        onValueChange = { v -> onUpdateDesign { it.copy(quietZoneModules = v.roundToInt()) } },
        valueRange = 1f..5f,
        steps = 3,
        modifier = Modifier.testTag("quiet_zone_slider"),
      )
    }

    Text(
      text = "Koreksi Error (Ketahanan Scan)",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ErrorCorrectionOption.entries.forEach { ecc ->
        val selected = design.errorCorrection == ecc
        FilterChip(
          selected = selected,
          onClick = { onUpdateDesign { it.copy(errorCorrection = ecc) } },
          modifier = Modifier.weight(1f).testTag("ecc_${ecc.shortLabel.lowercase()}"),
          label = { Text("${ecc.shortLabel} (${ecc.recoveryPercent}%)", maxLines = 1) },
        )
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
private fun ModuleShapeGlyph(
  shape: ModuleShape,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val gap = size.minDimension * 0.12f
    val cell = (size.minDimension - gap) / 2f
    val coords = listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1)
    coords.forEach { (gx, gy) ->
      if (gx == 1 && gy == 1 && shape == ModuleShape.LIQUID) return@forEach
      val left = gx * (cell + gap)
      val top = gy * (cell + gap)
      when (shape) {
        ModuleShape.SQUARE -> drawRect(color, Offset(left, top), Size(cell, cell))
        ModuleShape.ROUNDED ->
          drawRoundRect(color, Offset(left, top), Size(cell, cell), CornerRadius(cell * 0.32f))
        ModuleShape.CIRCLE ->
          drawCircle(color, radius = cell * 0.46f, center = Offset(left + cell / 2f, top + cell / 2f))
        ModuleShape.LIQUID -> {
          val w = if (gx == 0 && gy == 0) cell * 2f + gap else cell
          if (gy == 0 && gx == 1) return@forEach
          drawRoundRect(color, Offset(left, top), Size(w, cell), CornerRadius(cell * 0.45f))
        }
        ModuleShape.DIAMOND -> {
          val cx = left + cell / 2f
          val cy = top + cell / 2f
          val h = cell * 0.5f
          val path = Path().apply {
            moveTo(cx, cy - h)
            lineTo(cx + h, cy)
            lineTo(cx, cy + h)
            lineTo(cx - h, cy)
            close()
          }
          drawPath(path, color)
        }
        ModuleShape.VERTICAL_BAR -> {
          val bw = cell * 0.7f
          drawRoundRect(
            color,
            Offset(left + (cell - bw) / 2f, top),
            Size(bw, cell),
            CornerRadius(bw / 2f),
          )
        }
        ModuleShape.STAR_SOFT -> {
          val cx = left + cell / 2f
          val cy = top + cell / 2f
          val outer = cell * 0.52f
          val inner = cell * 0.28f
          val path = Path()
          for (i in 0 until 8) {
            val angle = (i * Math.PI / 4.0) - Math.PI / 2.0
            val rad = if (i % 2 == 0) outer else inner
            val px = cx + (rad * cos(angle)).toFloat()
            val py = cy + (rad * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
          }
          path.close()
          drawPath(path, color)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorsEditorPanel(
  design: QrDesignConfig,
  onUpdateDesign: ((QrDesignConfig) -> QrDesignConfig) -> Unit,
) {
  val scroll = rememberScrollState()

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Efek Gradien Warna", style = MaterialTheme.typography.titleMedium)
        Text(
          "Padukan dua warna di seluruh modul QR",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = design.useGradient,
        onCheckedChange = { enabled -> onUpdateDesign { it.copy(useGradient = enabled) } },
        modifier = Modifier.testTag("gradient_toggle"),
      )
    }

    Text(
      text = "Palet Warna QR",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      QrPresets.foregroundSwatches.forEach { swatch ->
        val selected = design.foregroundColor == swatch.primary
        Box(
          modifier =
            Modifier.size(48.dp)
              .testTag("fg_swatch_${swatch.name.lowercase().replace(" ", "_")}")
              .clip(CircleShape)
              .clickable {
                onUpdateDesign {
                  it.copy(
                    foregroundColor = swatch.primary,
                    foregroundEndColor = swatch.gradientEnd,
                  )
                }
              },
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(CircleShape)
                .background(
                  Brush.linearGradient(
                    listOf(Color(swatch.primary), Color(swatch.gradientEnd)),
                  ),
                )
                .border(
                  width = if (selected) 3.dp else 1.dp,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                  shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
          ) {
            if (selected) {
              Icon(
                Icons.Rounded.Check,
                contentDescription = swatch.name,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }

    if (design.useGradient) {
      Text(
        text = "Warna Akhir Gradien",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        QrPresets.foregroundSwatches.forEach { swatch ->
          val selected = design.foregroundEndColor == swatch.gradientEnd
          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .clickable { onUpdateDesign { it.copy(foregroundEndColor = swatch.gradientEnd) } },
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(Color(swatch.gradientEnd))
                  .border(
                    width = if (selected) 3.dp else 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline,
                    shape = CircleShape,
                  ),
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = swatch.name, tint = Color.White, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Warna Khusus Sudut (Mata QR)", style = MaterialTheme.typography.titleMedium)
        Text(
          "Beri aksen kontras di 3 kotak sudut pemindai",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = design.eyeColor != null,
        onCheckedChange = { customEye ->
          onUpdateDesign {
            it.copy(eyeColor = if (customEye) 0xFF0F766E else null)
          }
        },
        modifier = Modifier.testTag("custom_eye_color_toggle"),
      )
    }

    AnimatedVisibility(visible = design.eyeColor != null) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        QrPresets.foregroundSwatches.forEach { swatch ->
          val selected = design.eyeColor == swatch.primary
          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .clickable { onUpdateDesign { it.copy(eyeColor = swatch.primary) } },
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(Color(swatch.primary))
                  .border(
                    width = if (selected) 3.dp else 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline,
                    shape = CircleShape,
                  ),
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = swatch.name, tint = Color.White, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }
    }

    Text(
      text = "Warna Latar Belakang Kartu",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      QrPresets.backgroundSwatches.forEach { (name, argb) ->
        val selected = design.backgroundColor == argb
        Box(
          modifier =
            Modifier.size(48.dp)
              .testTag("bg_swatch_${name.lowercase().replace(" ", "_")}")
              .clip(CircleShape)
              .clickable { onUpdateDesign { it.copy(backgroundColor = argb) } },
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(CircleShape)
                .background(Color(argb))
                .border(
                  width = if (selected) 3.dp else 1.dp,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                  shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
          ) {
            if (selected) {
              Icon(
                Icons.Rounded.Check,
                contentDescription = name,
                tint = if (argb == 0xFF111827) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogoCenterSpacePanel(
  design: QrDesignConfig,
  onUpdateDesign: ((QrDesignConfig) -> QrDesignConfig) -> Unit,
  onPickGalleryLogo: () -> Unit,
  onSelectPresetIcon: (String) -> Unit,
  onSetBlankCenterSpace: () -> Unit,
) {
  val scroll = rememberScrollState()

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text("Ruang Kosong Tengah (Area Logo)", style = MaterialTheme.typography.titleMedium)
          Text(
            "Mengosongkan modul di bagian tengah dengan aman (Koreksi Error H 30%) agar logo tetap terbaca saat dipindai.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = design.centerCutoutEnabled,
          onCheckedChange = { enabled ->
            onUpdateDesign {
              it.copy(
                centerCutoutEnabled = enabled,
                errorCorrection = if (enabled) ErrorCorrectionOption.H else it.errorCorrection,
              )
            }
          },
          modifier = Modifier.testTag("center_cutout_toggle"),
        )
      }
    }

    AnimatedVisibility(visible = design.centerCutoutEnabled) {
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
          text = "Bentuk Ruang Tengah",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CenterCutoutShape.entries.forEach { shape ->
            FilterChip(
              selected = design.centerCutoutShape == shape,
              onClick = { onUpdateDesign { it.copy(centerCutoutShape = shape) } },
              modifier = Modifier.testTag("cutout_shape_${shape.name.lowercase()}"),
              label = { Text(shape.label) },
            )
          }
        }

        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Ukuran Ruang Tengah", style = MaterialTheme.typography.titleSmall)
            Text(
              text = "${(design.centerCutoutSizeRatio * 100).roundToInt()}%",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Slider(
            value = design.centerCutoutSizeRatio,
            onValueChange = { v -> onUpdateDesign { it.copy(centerCutoutSizeRatio = v) } },
            valueRange = 0.16f..0.28f,
            modifier = Modifier.testTag("cutout_size_slider"),
          )
        }

        Text(
          text = "Isi Ruang Tengah",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onSetBlankCenterSpace,
            modifier = Modifier.weight(1f).testTag("logo_blank_button"),
            colors =
              if (design.logoSource == CenterLogoSource.NONE)
                ButtonDefaults.outlinedButtonColors(
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                )
              else ButtonDefaults.outlinedButtonColors(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
          ) {
            Icon(Icons.Rounded.CropFree, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Kosong Saja", maxLines = 1)
          }

          Button(
            onClick = onPickGalleryLogo,
            modifier = Modifier.weight(1f).testTag("pick_gallery_logo_button"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
          ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Dari Galeri", maxLines = 1)
          }
        }

        if (design.logoSource == CenterLogoSource.NONE) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Garis Panduan Area Logo", style = MaterialTheme.typography.titleSmall)
              Text(
                "Tampilkan garis putus-putus tipis di pratinjau",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = design.showCenterGuideOutline,
              onCheckedChange = { show -> onUpdateDesign { it.copy(showCenterGuideOutline = show) } },
            )
          }
        }

        if (design.logoSource == CenterLogoSource.CUSTOM_IMAGE && !design.customLogoUri.isNullOrBlank()) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              AsyncImage(
                model = design.customLogoUri,
                contentDescription = "Logo terpilih",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text("Logo Galeri Aktif", style = MaterialTheme.typography.titleSmall)
                Text(
                  "Anda dapat mengubah ukuran ruang & padding di bawah",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = onSetBlankCenterSpace) {
                Icon(Icons.Rounded.HideImage, contentDescription = "Lepas logo")
              }
            }
          }
        }

        Text(
          text = "Atau Pilih Ikon Logo Bawaan",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          QrPresets.presetLogos.forEach { presetLogo ->
            val selected =
              design.logoSource == CenterLogoSource.PRESET_ICON && design.presetLogoId == presetLogo.id
            Surface(
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("preset_logo_${presetLogo.id}")
                  .clickable { onSelectPresetIcon(presetLogo.id) },
              shape = MaterialTheme.shapes.small,
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
              border =
                BorderStroke(
                  if (selected) 2.dp else 1.dp,
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = presetIconForId(presetLogo.id),
                  contentDescription = presetLogo.label,
                  tint =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(18.dp),
                )
                Text(presetLogo.label, style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }

        if (design.logoSource != CenterLogoSource.NONE) {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Jarak Padding Logo", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "${(design.logoPaddingRatio * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Slider(
              value = design.logoPaddingRatio,
              onValueChange = { v -> onUpdateDesign { it.copy(logoPaddingRatio = v) } },
              valueRange = 0.08f..0.30f,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}
