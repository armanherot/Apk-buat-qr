package com.example.qr

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StudioTab(val label: String) {
  CONTENT("Konten"),
  TEMPLATES("Template"),
  SHAPES("Bentuk"),
  COLORS("Warna"),
  LOGO("Logo"),
}

data class QrStudioUiState(
  val inputMode: QrInputMode = QrInputMode.TEXT_OR_LINK,
  val rawText: String = "https://qrstudio.app",
  val urlText: String = "https://",
  val wifiSsid: String = "",
  val wifiPassword: String = "",
  val wifiSecurity: String = "WPA",
  val waPhone: String = "",
  val waMessage: String = "",
  val emailTo: String = "",
  val emailSubject: String = "",
  val activePresetId: String? = "soft_lengkung",
  val design: QrDesignConfig = QrPresets.templates[1].config,
  val selectedTab: StudioTab = StudioTab.TEMPLATES,
  val matrix: QrMatrix? = null,
  val encodeError: String? = null,
  val scannability: ScannabilityReport =
    QrEncoder.analyzeScannability(null, QrPresets.templates[1].config),
  val editingItemId: String? = null,
  val savedItems: List<QrSessionItem> = emptyList(),
  val isExporting: Boolean = false,
  val snackbarMessage: String? = null,
  val showSavedSheet: Boolean = false,
  val showScannabilityDialog: Boolean = false,
) {
  val effectivePayload: String
    get() =
      when (inputMode) {
        QrInputMode.TEXT_OR_LINK -> rawText.trim()
        QrInputMode.URL -> {
          val trimmed = urlText.trim()
          if (trimmed.isEmpty()) ""
          else if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
          } else {
            "https://$trimmed"
          }
        }
        QrInputMode.WIFI -> {
          val ssid = wifiSsid.trim()
          if (ssid.isEmpty()) ""
          else "WIFI:T:$wifiSecurity;S:${escapeWifi(ssid)};P:${escapeWifi(wifiPassword)};;"
        }
        QrInputMode.WHATSAPP -> {
          val digits = waPhone.filter { it.isDigit() }
          if (digits.isEmpty()) ""
          else {
            val base = "https://wa.me/$digits"
            val msg = waMessage.trim()
            if (msg.isEmpty()) base else "$base?text=${Uri.encode(msg)}"
          }
        }
        QrInputMode.EMAIL -> {
          val to = emailTo.trim()
          if (to.isEmpty()) ""
          else {
            val subj = emailSubject.trim()
            if (subj.isEmpty()) "mailto:$to" else "mailto:$to?subject=${Uri.encode(subj)}"
          }
        }
      }
}

private fun escapeWifi(value: String): String {
  return value.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(":", "\\:")
}

class QrStudioViewModel : ViewModel() {

  private val _uiState = MutableStateFlow(QrStudioUiState())
  val uiState: StateFlow<QrStudioUiState> = _uiState.asStateFlow()

  init {
    recomputeQr()
  }

  fun selectTab(tab: StudioTab) {
    _uiState.update { it.copy(selectedTab = tab) }
  }

  fun setInputMode(mode: QrInputMode) {
    _uiState.update { it.copy(inputMode = mode) }
    recomputeQr()
  }

  fun updateRawText(text: String) {
    _uiState.update { it.copy(rawText = text) }
    recomputeQr()
  }

  fun updateUrlText(text: String) {
    _uiState.update { it.copy(urlText = text) }
    recomputeQr()
  }

  fun updateWifi(ssid: String? = null, password: String? = null, security: String? = null) {
    _uiState.update {
      it.copy(
        wifiSsid = ssid ?: it.wifiSsid,
        wifiPassword = password ?: it.wifiPassword,
        wifiSecurity = security ?: it.wifiSecurity,
      )
    }
    recomputeQr()
  }

  fun updateWhatsApp(phone: String? = null, message: String? = null) {
    _uiState.update {
      it.copy(
        waPhone = phone ?: it.waPhone,
        waMessage = message ?: it.waMessage,
      )
    }
    recomputeQr()
  }

  fun updateEmail(to: String? = null, subject: String? = null) {
    _uiState.update {
      it.copy(
        emailTo = to ?: it.emailTo,
        emailSubject = subject ?: it.emailSubject,
      )
    }
    recomputeQr()
  }

  fun applyPreset(preset: QrTemplatePreset) {
    _uiState.update { state ->
      val currentLogoUri = state.design.customLogoUri
      val mergedDesign =
        if (preset.config.centerCutoutEnabled && currentLogoUri != null && state.design.logoSource == CenterLogoSource.CUSTOM_IMAGE) {
          preset.config.copy(
            logoSource = CenterLogoSource.CUSTOM_IMAGE,
            customLogoUri = currentLogoUri,
          )
        } else if (currentLogoUri != null) {
          preset.config.copy(customLogoUri = currentLogoUri)
        } else {
          preset.config
        }
      state.copy(
        activePresetId = preset.id,
        design = mergedDesign,
      )
    }
    recomputeQr()
  }

  fun updateDesign(transform: (QrDesignConfig) -> QrDesignConfig) {
    _uiState.update { state ->
      val next = transform(state.design)
      val adjusted =
        if (next.centerCutoutEnabled && next.errorCorrection.recoveryPercent < 25) {
          next.copy(errorCorrection = ErrorCorrectionOption.H)
        } else {
          next
        }
      state.copy(
        activePresetId = null,
        design = adjusted,
      )
    }
    recomputeQr()
  }

  fun setCustomLogoUri(uri: Uri?) {
    if (uri == null) return
    updateDesign {
      it.copy(
        centerCutoutEnabled = true,
        logoSource = CenterLogoSource.CUSTOM_IMAGE,
        customLogoUri = uri.toString(),
        errorCorrection = ErrorCorrectionOption.H,
      )
    }
  }

  fun clearLogoToBlankSpace() {
    updateDesign {
      it.copy(
        centerCutoutEnabled = true,
        logoSource = CenterLogoSource.NONE,
        errorCorrection = ErrorCorrectionOption.H,
      )
    }
  }

  fun selectPresetIconLogo(iconId: String) {
    updateDesign {
      it.copy(
        centerCutoutEnabled = true,
        logoSource = CenterLogoSource.PRESET_ICON,
        presetLogoId = iconId,
        errorCorrection = ErrorCorrectionOption.H,
      )
    }
  }

  fun saveCurrentToSessionList() {
    val state = _uiState.value
    val payload = state.effectivePayload
    if (payload.isEmpty()) {
      showMessage("Isi teks atau link terlebih dahulu sebelum menyimpan.")
      return
    }
    val existingId = state.editingItemId
    val itemId = existingId ?: UUID.randomUUID().toString()
    val titlePreview =
      state.design.captionText.ifBlank {
        payload.removePrefix("https://").removePrefix("http://").take(36)
      }
    val item =
      QrSessionItem(
        id = itemId,
        content =
          when (state.inputMode) {
            QrInputMode.TEXT_OR_LINK -> state.rawText
            QrInputMode.URL -> state.urlText
            else -> payload
          },
        inputMode =
          if (state.inputMode == QrInputMode.URL) QrInputMode.URL else QrInputMode.TEXT_OR_LINK,
        title = titlePreview,
        design = state.design,
        updatedAtMillis = System.currentTimeMillis(),
      )
    _uiState.update { current ->
      val updatedList =
        listOf(item) + current.savedItems.filterNot { it.id == itemId }
      current.copy(
        editingItemId = itemId,
        savedItems = updatedList,
        snackbarMessage =
          if (existingId != null) "Perubahan QR diperbarui di daftar." else "QR disimpan ke daftar edit.",
      )
    }
  }

  fun loadItemForEditing(item: QrSessionItem) {
    _uiState.update { current ->
      current.copy(
        editingItemId = item.id,
        inputMode = item.inputMode,
        rawText = if (item.inputMode == QrInputMode.TEXT_OR_LINK) item.content else current.rawText,
        urlText = if (item.inputMode == QrInputMode.URL) item.content else current.urlText,
        design = item.design,
        activePresetId = null,
        showSavedSheet = false,
        snackbarMessage = "QR dimuat — silakan edit teks, desain, atau logonya.",
      )
    }
    recomputeQr()
  }

  fun deleteSavedItem(id: String) {
    _uiState.update { current ->
      current.copy(
        savedItems = current.savedItems.filterNot { it.id == id },
        editingItemId = if (current.editingItemId == id) null else current.editingItemId,
      )
    }
  }

  fun startNewQrDraft() {
    _uiState.update { current ->
      current.copy(
        editingItemId = null,
        inputMode = QrInputMode.TEXT_OR_LINK,
        rawText = "",
        selectedTab = StudioTab.CONTENT,
        showSavedSheet = false,
      )
    }
    recomputeQr()
  }

  fun setSavedSheetVisible(visible: Boolean) {
    _uiState.update { it.copy(showSavedSheet = visible) }
  }

  fun setScannabilityDialogVisible(visible: Boolean) {
    _uiState.update { it.copy(showScannabilityDialog = visible) }
  }

  fun clearSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  fun showMessage(msg: String) {
    _uiState.update { it.copy(snackbarMessage = msg) }
  }

  fun exportToGalleryOrRequestSaf(
    context: Context,
    onLaunchLegacySaf: (suggestedName: String) -> Unit,
  ) {
    val state = _uiState.value
    val matrix = state.matrix
    if (matrix == null) {
      showMessage("Masukkan teks atau tautan yang valid terlebih dahulu.")
      return
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
      onLaunchLegacySaf("QR_Studio_${System.currentTimeMillis()}.png")
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isExporting = true) }
      val bitmap = QrExporter.renderQrBitmap(context, matrix, state.design)
      val result = QrExporter.saveToGallery(context, bitmap)
      _uiState.update {
        it.copy(
          isExporting = false,
          snackbarMessage =
            if (result.isSuccess) "QR code tersimpan ke Galeri (Pictures/QR Studio)."
            else "Gagal menyimpan gambar: ${result.exceptionOrNull()?.localizedMessage ?: "error"}",
        )
      }
    }
  }

  fun saveToSafUri(context: Context, uri: Uri) {
    val state = _uiState.value
    val matrix = state.matrix ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isExporting = true) }
      val bitmap = QrExporter.renderQrBitmap(context, matrix, state.design)
      val result = QrExporter.saveToUri(context, uri, bitmap)
      _uiState.update {
        it.copy(
          isExporting = false,
          snackbarMessage =
            if (result.isSuccess) "QR code berhasil disimpan."
            else "Gagal menyimpan: ${result.exceptionOrNull()?.localizedMessage ?: "error"}",
        )
      }
    }
  }

  fun shareQrImage(context: Context, onReadyIntent: (Intent) -> Unit) {
    val state = _uiState.value
    val matrix = state.matrix
    if (matrix == null) {
      showMessage("Masukkan teks atau tautan yang valid terlebih dahulu.")
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isExporting = true) }
      val bitmap = QrExporter.renderQrBitmap(context, matrix, state.design)
      val intentResult = QrExporter.createShareIntent(context, bitmap)
      _uiState.update { it.copy(isExporting = false) }
      intentResult
        .onSuccess { onReadyIntent(it) }
        .onFailure { showMessage("Gagal menyiapkan gambar untuk dibagikan.") }
    }
  }

  private fun recomputeQr() {
    val state = _uiState.value
    val payload = state.effectivePayload
    if (payload.isEmpty()) {
      _uiState.update {
        it.copy(
          matrix = null,
          encodeError = "Masukkan teks atau tautan untuk membuat QR code.",
          scannability = QrEncoder.analyzeScannability(null, it.design),
        )
      }
      return
    }

    val result = QrEncoder.encode(payload, state.design)
    result
      .onSuccess { mat ->
        _uiState.update {
          it.copy(
            matrix = mat,
            encodeError = null,
            scannability = QrEncoder.analyzeScannability(mat, it.design),
          )
        }
      }
      .onFailure { err ->
        _uiState.update {
          it.copy(
            matrix = null,
            encodeError = err.localizedMessage ?: "Teks terlalu panjang untuk QR code.",
            scannability = QrEncoder.analyzeScannability(null, it.design),
          )
        }
      }
  }
}
