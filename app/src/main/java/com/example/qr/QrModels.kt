package com.example.qr

import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

enum class QrInputMode(val label: String, val hint: String) {
  TEXT_OR_LINK("Teks / Link", "Masukkan teks, link website, atau catatan apa pun..."),
  URL("Website", "contoh.com atau https://contoh.com"),
  WIFI("Wi-Fi", "Nama jaringan (SSID)"),
  WHATSAPP("WhatsApp", "6281234567890"),
  EMAIL("Email", "nama@domain.com"),
}

enum class ModuleShape(val label: String, val subtitle: String) {
  SQUARE("Klasik", "Kotak tajam minimalis"),
  ROUNDED("Lengkung", "Sudut membulat halus"),
  CIRCLE("Titik Bulat", "Dot geometris rapi"),
  LIQUID("Cairan", "Menyatu organik"),
  DIAMOND("Berlian", "Sudut 45 derajat"),
  VERTICAL_BAR("Kapsul", "Batang vertikal modern"),
  STAR_SOFT("Bintang", "Bentuk kreatif unik"),
}

enum class FinderEyeStyle(val label: String) {
  SQUARE("Persegi"),
  ROUNDED("Membulat"),
  CIRCLE("Lingkaran"),
  LEAF("Daun"),
  DOT_FRAME("Bingkai Tebal"),
}

enum class CenterCutoutShape(val label: String) {
  CIRCLE("Lingkaran"),
  SQUIRCLE("Membulat"),
  SQUARE("Persegi"),
}

enum class CenterLogoSource(val label: String) {
  NONE("Ruang Kosong"),
  PRESET_ICON("Ikon Bawaan"),
  CUSTOM_IMAGE("Galeri Foto"),
}

enum class ErrorCorrectionOption(
  val shortLabel: String,
  val fullLabel: String,
  val level: ErrorCorrectionLevel,
  val recoveryPercent: Int,
) {
  L("L", "Rendah (7%)", ErrorCorrectionLevel.L, 7),
  M("M", "Sedang (15%)", ErrorCorrectionLevel.M, 15),
  Q("Q", "Tinggi (25%)", ErrorCorrectionLevel.Q, 25),
  H("H", "Maksimal (30%)", ErrorCorrectionLevel.H, 30),
}

enum class FrameStyle(val label: String) {
  NONE("Polos"),
  MINIMAL_CARD("Kartu Halus"),
  BADGE_BOTTOM("Label Bawah"),
  BOLD_BORDER("Bingkai Tegas"),
}

data class QrDesignConfig(
  val moduleShape: ModuleShape = ModuleShape.ROUNDED,
  val eyeStyle: FinderEyeStyle = FinderEyeStyle.ROUNDED,
  val foregroundColor: Long = 0xFF141824,
  val foregroundEndColor: Long = 0xFF0F766E,
  val useGradient: Boolean = false,
  val eyeColor: Long? = null,
  val backgroundColor: Long = 0xFFFFFFFF,
  val quietZoneModules: Int = 3,
  val errorCorrection: ErrorCorrectionOption = ErrorCorrectionOption.H,
  val centerCutoutEnabled: Boolean = false,
  val centerCutoutShape: CenterCutoutShape = CenterCutoutShape.SQUIRCLE,
  val centerCutoutSizeRatio: Float = 0.22f,
  val showCenterGuideOutline: Boolean = true,
  val logoSource: CenterLogoSource = CenterLogoSource.NONE,
  val presetLogoId: String = "link",
  val customLogoUri: String? = null,
  val logoPaddingRatio: Float = 0.16f,
  val logoTintWithQrColor: Boolean = true,
  val logoBackgroundColor: Long? = null,
  val frameStyle: FrameStyle = FrameStyle.MINIMAL_CARD,
  val captionText: String = "",
)

data class QrTemplatePreset(
  val id: String,
  val name: String,
  val tag: String,
  val description: String,
  val config: QrDesignConfig,
)

data class PresetLogoOption(
  val id: String,
  val label: String,
)

data class ColorSwatch(
  val name: String,
  val primary: Long,
  val gradientEnd: Long,
  val eyeAccent: Long? = null,
)

enum class ScannabilityStatus {
  OPTIMAL,
  GOOD,
  CAUTION,
}

data class ScannabilityReport(
  val status: ScannabilityStatus,
  val contrastRatio: Float,
  val occlusionPercent: Int,
  val effectiveEcc: ErrorCorrectionLevel,
  val headline: String,
  val detail: String,
)

data class QrSessionItem(
  val id: String,
  val content: String,
  val inputMode: QrInputMode,
  val title: String,
  val design: QrDesignConfig,
  val updatedAtMillis: Long,
)
