package com.example.qr

object QrPresets {
  val templates: List<QrTemplatePreset> =
    listOf(
      QrTemplatePreset(
        id = "minimal_swiss",
        name = "Minimalis Swiss",
        tag = "Minimalis",
        description = "Garis tegas, kontras maksimal, siap cetak.",
        config =
          QrDesignConfig(
            moduleShape = ModuleShape.SQUARE,
            eyeStyle = FinderEyeStyle.SQUARE,
            foregroundColor = 0xFF111827,
            useGradient = false,
            backgroundColor = 0xFFFFFFFF,
            quietZoneModules = 4,
            errorCorrection = ErrorCorrectionOption.M,
            centerCutoutEnabled = false,
            frameStyle = FrameStyle.MINIMAL_CARD,
          ),
      ),
      QrTemplatePreset(
        id = "soft_lengkung",
        name = "Lengkung Halus",
        tag = "Minimalis",
        description = "Sudut membulat lembut untuk tampilan modern.",
        config =
          QrDesignConfig(
            moduleShape = ModuleShape.ROUNDED,
            eyeStyle = FinderEyeStyle.ROUNDED,
            foregroundColor = 0xFF1E293B,
            useGradient = false,
            backgroundColor = 0xFFFAF9F5,
            quietZoneModules = 3,
            errorCorrection = ErrorCorrectionOption.Q,
            centerCutoutEnabled = false,
            frameStyle = FrameStyle.MINIMAL_CARD,
          ),
      ),
      QrTemplatePreset(
        id = "liquid_teal",
        name = "Cairan Organik",
        tag = "Unik",
        description = "Titik menyatu halus dengan gradien teal-indigo.",
        config =
          QrDesignConfig(
            moduleShape = ModuleShape.LIQUID,
            eyeStyle = FinderEyeStyle.LEAF,
            foregroundColor = 0xFF0F766E,
            foregroundEndColor = 0xFF4338CA,
            useGradient = true,
            backgroundColor = 0xFFFFFFFF,
            quietZoneModules = 3,
            errorCorrection = ErrorCorrectionOption.Q,
            centerCutoutEnabled = false,
            frameStyle = FrameStyle.MINIMAL_CARD,
          ),
      ),
      QrTemplatePreset(
        id = "dots_cobalt",
        name = "Titik Geometris",
        tag = "Unik",
        description = "Matriks titik simetris yang tetap cepat dipindai.",
        config =
          QrDesignConfig(
            moduleShape = ModuleShape.CIRCLE,
            eyeStyle = FinderEyeStyle.CIRCLE,
            foregroundColor = 0xFF1D4ED8,
            foregroundEndColor = 0xFF0284C7,
            useGradient = true,
            eyeColor = 0xFF0F172A,
            backgroundColor = 0xFFF8FAFC,
            quietZoneModules = 3,
            errorCorrection = ErrorCorrectionOption.Q,
            centerCutoutEnabled = false,
            frameStyle = FrameStyle.MINIMAL_CARD,
          ),
      ),
      QrTemplatePreset(
        id = "center_blank_logo",
        name = "Ruang Logo Bersih",
        tag = "Siap Logo",
        description = "Bagian tengah dikosongkan rapi untuk logo Anda.",
        config =
          QrDesignConfig(
            moduleShape = ModuleShape.ROUNDED,
            eyeStyle = FinderEyeStyle.ROUNDED,
            foregroundColor = 0xFF141824,
            useGradient = false,
            eyeColor = 0xFF0F766E,
            backgroundColor = 0xFFFFFFFF,
            quietZoneModules = 3,
            errorCorrection = ErrorCorrectionOption.H,
            centerCutoutEnabled = true,
            centerCutoutShape = CenterCutoutShape.SQUIRCLE,
            centerCutoutSizeRatio = 0.24f,
            showCenterGuideOutline = true,
            logoSource = CenterLogoSource.NONE,
            frameStyle = FrameStyle.MINIMAL_CARD,
          ),
      ),
      QrTemplatePreset(
        id = "editorial_capsule",
        name = "Kapsul Editorial",
        tag = "Kreatif",
        description = "Batang vertikal elegan dengan label pindai.",
        config =
          QrDesignConfig(
            moduleShape = ModuleShape.VERTICAL_BAR,
            eyeStyle = FinderEyeStyle.DOT_FRAME,
            foregroundColor = 0xFF18181B,
            useGradient = false,
            eyeColor = 0xFFC2410C,
            backgroundColor = 0xFFFFFBEB,
            quietZoneModules = 3,
            errorCorrection = ErrorCorrectionOption.Q,
            centerCutoutEnabled = false,
            frameStyle = FrameStyle.BADGE_BOTTOM,
            captionText = "PINDAI DI SINI",
          ),
      ),
      QrTemplatePreset(
        id = "diamond_emerald",
        name = "Berlian Zamrud",
        tag = "Kreatif",
        description = "Modul berlian tajam dengan ikon pusat berkilau.",
        config =
          QrDesignConfig(
            moduleShape = ModuleShape.DIAMOND,
            eyeStyle = FinderEyeStyle.LEAF,
            foregroundColor = 0xFF065F46,
            foregroundEndColor = 0xFF0D9488,
            useGradient = true,
            backgroundColor = 0xFFFFFFFF,
            quietZoneModules = 3,
            errorCorrection = ErrorCorrectionOption.H,
            centerCutoutEnabled = true,
            centerCutoutShape = CenterCutoutShape.CIRCLE,
            centerCutoutSizeRatio = 0.22f,
            logoSource = CenterLogoSource.PRESET_ICON,
            presetLogoId = "sparkle",
            frameStyle = FrameStyle.BOLD_BORDER,
            captionText = "SCAN QR",
          ),
      ),
      QrTemplatePreset(
        id = "star_plum",
        name = "Bintang Kreatif",
        tag = "Unik",
        description = "Pola bintang halus untuk brand & event kreatif.",
        config =
          QrDesignConfig(
            moduleShape = ModuleShape.STAR_SOFT,
            eyeStyle = FinderEyeStyle.CIRCLE,
            foregroundColor = 0xFF581C87,
            foregroundEndColor = 0xFFBE185D,
            useGradient = true,
            backgroundColor = 0xFFFFF5F7,
            quietZoneModules = 3,
            errorCorrection = ErrorCorrectionOption.H,
            centerCutoutEnabled = true,
            centerCutoutShape = CenterCutoutShape.CIRCLE,
            centerCutoutSizeRatio = 0.22f,
            logoSource = CenterLogoSource.PRESET_ICON,
            presetLogoId = "heart",
            frameStyle = FrameStyle.MINIMAL_CARD,
          ),
      ),
    )

  val foregroundSwatches: List<ColorSwatch> =
    listOf(
      ColorSwatch("Obsidian", 0xFF141824, 0xFF334155),
      ColorSwatch("Teal Studio", 0xFF0F766E, 0xFF0284C7, 0xFF141824),
      ColorSwatch("Indigo", 0xFF3730A3, 0xFF7C3AED),
      ColorSwatch("Kobalt", 0xFF1D4ED8, 0xFF06B6D4),
      ColorSwatch("Zamrud", 0xFF065F46, 0xFF10B981),
      ColorSwatch("Terakota", 0xFFB45309, 0xFFDC2626),
      ColorSwatch("Plum", 0xFF6B21A8, 0xFFDB2777),
      ColorSwatch("Espresso", 0xFF451A03, 0xFF92400E),
    )

  val backgroundSwatches: List<Pair<String, Long>> =
    listOf(
      "Putih Murni" to 0xFFFFFFFF,
      "Krem Hangat" to 0xFFFAF9F5,
      "Mint Lembut" to 0xFFF0FDFA,
      "Langit Pucat" to 0xFFF0F9FF,
      "Mawar Pucat" to 0xFFFFF5F7,
      "Kuning Mentega" to 0xFFFFFBEB,
      "Arang Gelap" to 0xFF111827,
    )

  val presetLogos: List<PresetLogoOption> =
    listOf(
      PresetLogoOption("link", "Tautan"),
      PresetLogoOption("store", "Toko"),
      PresetLogoOption("coffee", "Kafe"),
      PresetLogoOption("wifi", "Wi-Fi"),
      PresetLogoOption("heart", "Favorit"),
      PresetLogoOption("sparkle", "Kilau"),
      PresetLogoOption("bag", "Belanja"),
      PresetLogoOption("chat", "Pesan"),
      PresetLogoOption("camera", "Foto"),
      PresetLogoOption("music", "Musik"),
      PresetLogoOption("location", "Lokasi"),
      PresetLogoOption("star", "Bintang"),
    )
}
