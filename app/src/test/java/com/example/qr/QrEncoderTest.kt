package com.example.qr

import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrEncoderTest {

  @Test
  fun encodeTextAndUrlProducesValidSquareMatrix() {
    val config = QrDesignConfig()
    val result = QrEncoder.encode("https://contoh.id/menu-digital", config)
    assertTrue(result.isSuccess)
    val matrix = result.getOrThrow()
    assertTrue(matrix.size >= 21)
    assertEquals(matrix.size * matrix.size, matrix.modules.size)
  }

  @Test
  fun centerCutoutNeverClearsFinderPatternsAndElevatesEcc() {
    val config =
      QrDesignConfig(
        errorCorrection = ErrorCorrectionOption.L,
        centerCutoutEnabled = true,
        centerCutoutShape = CenterCutoutShape.CIRCLE,
        centerCutoutSizeRatio = 0.25f,
      )
    val matrix = QrEncoder.encode("QR Studio Indonesia 2026", config).getOrThrow()
    assertEquals(ErrorCorrectionLevel.H, matrix.errorCorrectionUsed)

    // Top-left finder corner (0, 0) must never be inside center cutout
    assertFalse(QrEncoder.isInsideCenterCutout(0, 0, matrix.size, config))
    // Exact center module must be inside center cutout
    val mid = matrix.size / 2
    assertTrue(QrEncoder.isInsideCenterCutout(mid, mid, matrix.size, config))
  }

  @Test
  fun scannabilityReportFlagsLowContrastAsCaution() {
    val lowContrastConfig =
      QrDesignConfig(
        foregroundColor = 0xFFCBD5E1,
        backgroundColor = 0xFFFFFFFF,
      )
    val matrix = QrEncoder.encode("https://qrstudio.app", lowContrastConfig).getOrThrow()
    val report = QrEncoder.analyzeScannability(matrix, lowContrastConfig)
    assertEquals(ScannabilityStatus.CAUTION, report.status)
  }

  @Test
  fun scannabilityReportMarksHighContrastAsOptimal() {
    val optimalConfig =
      QrDesignConfig(
        foregroundColor = 0xFF111827,
        backgroundColor = 0xFFFFFFFF,
        quietZoneModules = 4,
      )
    val matrix = QrEncoder.encode("https://qrstudio.app", optimalConfig).getOrThrow()
    val report = QrEncoder.analyzeScannability(matrix, optimalConfig)
    assertEquals(ScannabilityStatus.OPTIMAL, report.status)
    assertTrue(report.contrastRatio > 10f)
  }

  @Test
  fun viewModelAllowsEditingAndReloadingSavedQrDesigns() {
    val vm = QrStudioViewModel()
    vm.updateRawText("https://toko-kopi.id")
    val liquidPreset = QrPresets.templates.first { it.id == "liquid_teal" }
    vm.applyPreset(liquidPreset)
    vm.updateDesign { it.copy(moduleShape = ModuleShape.DIAMOND, captionText = "KOPI") }
    vm.saveCurrentToSessionList()

    val saved = vm.uiState.value.savedItems
    assertEquals(1, saved.size)
    assertNotNull(vm.uiState.value.matrix)

    vm.startNewQrDraft()
    assertEquals("", vm.uiState.value.rawText)

    vm.loadItemForEditing(saved.first())
    assertEquals("https://toko-kopi.id", vm.uiState.value.rawText)
    assertEquals(ModuleShape.DIAMOND, vm.uiState.value.design.moduleShape)
    assertEquals("KOPI", vm.uiState.value.design.captionText)
  }
}
