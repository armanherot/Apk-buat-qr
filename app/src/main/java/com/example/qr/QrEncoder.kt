package com.example.qr

import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class QrMatrix(
  val size: Int,
  val modules: BooleanArray,
  val errorCorrectionUsed: ErrorCorrectionLevel,
) {
  operator fun get(x: Int, y: Int): Boolean {
    if (x !in 0 until size || y !in 0 until size) return false
    return modules[y * size + x]
  }

  fun isFinderZone(x: Int, y: Int): Boolean {
    val inTopLeft = x in 0..6 && y in 0..6
    val inTopRight = x in (size - 7) until size && y in 0..6
    val inBottomLeft = x in 0..6 && y in (size - 7) until size
    return inTopLeft || inTopRight || inBottomLeft
  }

  fun isFinderSeparator(x: Int, y: Int): Boolean {
    val topLeftSep = (x == 7 && y in 0..7) || (y == 7 && x in 0..7)
    val topRightSep = (x == size - 8 && y in 0..7) || (y == 7 && x in (size - 8) until size)
    val bottomLeftSep = (x == 7 && y in (size - 8) until size) || (y == size - 8 && x in 0..7)
    return topLeftSep || topRightSep || bottomLeftSep
  }

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is QrMatrix) return false
    return size == other.size &&
      errorCorrectionUsed == other.errorCorrectionUsed &&
      modules.contentEquals(other.modules)
  }

  override fun hashCode(): Int {
    var result = size
    result = 31 * result + modules.contentHashCode()
    result = 31 * result + errorCorrectionUsed.hashCode()
    return result
  }
}

object QrEncoder {
  fun effectiveErrorCorrection(config: QrDesignConfig): ErrorCorrectionLevel {
    return if (config.centerCutoutEnabled && config.errorCorrection.recoveryPercent < 25) {
      ErrorCorrectionLevel.H
    } else {
      config.errorCorrection.level
    }
  }

  fun encode(content: String, config: QrDesignConfig): Result<QrMatrix> {
    val safeContent = content.trim()
    if (safeContent.isEmpty()) {
      return Result.failure(IllegalArgumentException("Konten QR tidak boleh kosong"))
    }
    return runCatching {
      val ecc = effectiveErrorCorrection(config)
      val hints = mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")
      val qrCode = Encoder.encode(safeContent, ecc, hints)
      val byteMatrix = qrCode.matrix ?: error("Matriks QR tidak tersedia")
      val size = byteMatrix.width
      val modules = BooleanArray(size * size)
      for (y in 0 until size) {
        for (x in 0 until size) {
          modules[y * size + x] = byteMatrix.get(x, y).toInt() == 1
        }
      }
      QrMatrix(size = size, modules = modules, errorCorrectionUsed = ecc)
    }
  }

  fun isInsideCenterCutout(x: Int, y: Int, matrixSize: Int, config: QrDesignConfig): Boolean {
    if (!config.centerCutoutEnabled) return false
    val center = matrixSize / 2f
    val halfSpan = (matrixSize * config.centerCutoutSizeRatio.coerceIn(0.14f, 0.30f)) / 2f
    val dx = abs((x + 0.5f) - center)
    val dy = abs((y + 0.5f) - center)
    return when (config.centerCutoutShape) {
      CenterCutoutShape.SQUARE -> dx <= halfSpan && dy <= halfSpan
      CenterCutoutShape.CIRCLE -> (dx * dx + dy * dy) <= (halfSpan * halfSpan)
      CenterCutoutShape.SQUIRCLE -> {
        val normX = (dx / halfSpan).toDouble()
        val normY = (dy / halfSpan).toDouble()
        (normX.pow(3.6) + normY.pow(3.6)) <= 1.0
      }
    }
  }

  fun analyzeScannability(matrix: QrMatrix?, config: QrDesignConfig): ScannabilityReport {
    val fg1 = contrastRatio(config.foregroundColor, config.backgroundColor)
    val fg2 =
      if (config.useGradient) contrastRatio(config.foregroundEndColor, config.backgroundColor) else fg1
    val eyeContrast =
      config.eyeColor?.let { contrastRatio(it, config.backgroundColor) } ?: fg1
    val minContrast = min(fg1, min(fg2, eyeContrast))

    val effectiveEcc = matrix?.errorCorrectionUsed ?: effectiveErrorCorrection(config)
    val occlusionPercent =
      if (matrix == null || !config.centerCutoutEnabled) {
        0
      } else {
        var cleared = 0
        val total = matrix.size * matrix.size
        for (y in 0 until matrix.size) {
          for (x in 0 until matrix.size) {
            if (!matrix.isFinderZone(x, y) && isInsideCenterCutout(x, y, matrix.size, config)) {
              cleared++
            }
          }
        }
        ((cleared.toFloat() / total.toFloat()) * 100f).toInt()
      }

    val eccCapacity =
      when (effectiveEcc) {
        ErrorCorrectionLevel.L -> 7
        ErrorCorrectionLevel.M -> 15
        ErrorCorrectionLevel.Q -> 25
        ErrorCorrectionLevel.H -> 30
      }

    val lowContrast = minContrast < 3.0f
    val borderContrast = minContrast < 4.5f
    val cutoutTooLarge = config.centerCutoutEnabled && occlusionPercent > (eccCapacity - 6)
    val quietZoneTight = config.quietZoneModules < 2

    val status =
      when {
        lowContrast || cutoutTooLarge -> ScannabilityStatus.CAUTION
        borderContrast || quietZoneTight || (config.centerCutoutEnabled && occlusionPercent > 15) ->
          ScannabilityStatus.GOOD
        else -> ScannabilityStatus.OPTIMAL
      }

    val contrastFormatted = String.format("%.1f:1", minContrast)
    val headline =
      when (status) {
        ScannabilityStatus.OPTIMAL -> "Sangat Mudah Dipindai"
        ScannabilityStatus.GOOD -> "Mudah Dipindai"
        ScannabilityStatus.CAUTION -> "Perhatikan Keterbacaan"
      }

    val detail =
      when {
        lowContrast ->
          "Kontras warna rendah ($contrastFormatted). Pilih warna QR lebih gelap atau latar lebih terang."
        cutoutTooLarge ->
          "Ruang tengah terlalu besar ($occlusionPercent% area). Kecilkan ukuran ruang logo atau naikkan koreksi error."
        quietZoneTight ->
          "Margin tepi terlalu sempit. Tambah ruang tepi minimal 2 modul agar kamera cepat mengunci QR."
        config.centerCutoutEnabled ->
          "Kontras $contrastFormatted • Koreksi Error ${effectiveEcc.name} (${eccCapacity}%) • Area logo $occlusionPercent%"
        else -> "Kontras $contrastFormatted • Koreksi Error ${effectiveEcc.name} (${eccCapacity}%)"
      }

    return ScannabilityReport(
      status = status,
      contrastRatio = minContrast,
      occlusionPercent = occlusionPercent,
      effectiveEcc = effectiveEcc,
      headline = headline,
      detail = detail,
    )
  }

  fun contrastRatio(argb1: Long, argb2: Long): Float {
    val l1 = relativeLuminance(argb1)
    val l2 = relativeLuminance(argb2)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return ((lighter + 0.05) / (darker + 0.05)).toFloat()
  }

  private fun relativeLuminance(argb: Long): Double {
    val r = linearize(((argb shr 16) and 0xFF) / 255.0)
    val g = linearize(((argb shr 8) and 0xFF) / 255.0)
    val b = linearize((argb and 0xFF) / 255.0)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
  }

  private fun linearize(channel: Double): Double {
    return if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
  }
}
