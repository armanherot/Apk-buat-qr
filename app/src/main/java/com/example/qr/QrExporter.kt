package com.example.qr

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object QrExporter {

  suspend fun renderQrBitmap(
    context: Context,
    matrix: QrMatrix,
    config: QrDesignConfig,
    widthPx: Int = 1440,
  ): Bitmap =
    withContext(Dispatchers.Default) {
      val hasCaption =
        config.captionText.isNotBlank() || config.frameStyle == FrameStyle.BADGE_BOTTOM
      val captionExtraHeight = if (hasCaption) (widthPx * 0.14f).toInt() else 0
      val heightPx = widthPx + captionExtraHeight

      val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)

      val bgInt = config.backgroundColor.toInt()
      val fgInt = config.foregroundColor.toInt()
      val fgEndInt = config.foregroundEndColor.toInt()
      val eyeInt = config.eyeColor?.toInt()

      val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bgInt
        style = Paint.Style.FILL
      }

      val cardCorner =
        when (config.frameStyle) {
          FrameStyle.NONE -> 0f
          FrameStyle.MINIMAL_CARD, FrameStyle.BADGE_BOTTOM -> widthPx * 0.055f
          FrameStyle.BOLD_BORDER -> widthPx * 0.05f
        }

      if (config.frameStyle == FrameStyle.NONE) {
        canvas.drawColor(bgInt)
      } else {
        canvas.drawColor(bgInt)
        val frameRect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
        canvas.drawRoundRect(frameRect, cardCorner, cardCorner, bgPaint)
      }

      val frameInset = widthPx * 0.045f
      val qrRegionSize = widthPx - frameInset * 2f
      val totalModules = matrix.size + config.quietZoneModules * 2
      val cell = qrRegionSize / totalModules.toFloat()
      val offsetX = frameInset + config.quietZoneModules * cell
      val offsetY = frameInset + config.quietZoneModules * cell

      val modulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        if (config.useGradient) {
          shader =
            LinearGradient(
              offsetX,
              offsetY,
              offsetX + matrix.size * cell,
              offsetY + matrix.size * cell,
              fgInt,
              fgEndInt,
              Shader.TileMode.CLAMP,
            )
        } else {
          color = fgInt
        }
      }

      val eyeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        if (eyeInt != null) {
          color = eyeInt
        } else if (config.useGradient) {
          shader = modulePaint.shader
        } else {
          color = fgInt
        }
      }

      val eyeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        if (eyeInt != null) {
          color = eyeInt
        } else if (config.useGradient) {
          shader = modulePaint.shader
        } else {
          color = fgInt
        }
      }

      fun isDrawableData(x: Int, y: Int): Boolean {
        if (x !in 0 until matrix.size || y !in 0 until matrix.size) return false
        if (!matrix[x, y]) return false
        if (matrix.isFinderZone(x, y) || matrix.isFinderSeparator(x, y)) return false
        if (QrEncoder.isInsideCenterCutout(x, y, matrix.size, config)) return false
        return true
      }

      for (y in 0 until matrix.size) {
        for (x in 0 until matrix.size) {
          if (!isDrawableData(x, y)) continue
          val left = offsetX + x * cell
          val top = offsetY + y * cell
          drawModuleAndroid(
            canvas = canvas,
            x = x,
            y = y,
            left = left,
            top = top,
            cell = cell,
            shape = config.moduleShape,
            paint = modulePaint,
            isNeighborActive = { nx, ny -> isDrawableData(nx, ny) },
          )
        }
      }

      val eyeOrigins =
        listOf(
          0 to 0,
          (matrix.size - 7) to 0,
          0 to (matrix.size - 7),
        )
      for ((ex, ey) in eyeOrigins) {
        drawFinderEyeAndroid(
          canvas = canvas,
          left = offsetX + ex * cell,
          top = offsetY + ey * cell,
          cell = cell,
          style = config.eyeStyle,
          fillPaint = eyeFillPaint,
          strokePaint = eyeStrokePaint,
        )
      }

      // Draw center logo if enabled
      if (config.centerCutoutEnabled && config.logoSource != CenterLogoSource.NONE) {
        val qrWidth = matrix.size * cell
        val cutoutPx = qrWidth * config.centerCutoutSizeRatio.coerceIn(0.14f, 0.30f)
        val logoScale = (1f - config.logoPaddingRatio).coerceIn(0.55f, 0.92f)
        val boxSize = cutoutPx * logoScale
        val cx = offsetX + qrWidth / 2f
        val cy = offsetY + qrWidth / 2f
        val boxRect = RectF(cx - boxSize / 2f, cy - boxSize / 2f, cx + boxSize / 2f, cy + boxSize / 2f)
        val logoBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = config.logoBackgroundColor?.toInt() ?: bgInt
          style = Paint.Style.FILL
        }
        val boxRadius =
          when (config.centerCutoutShape) {
            CenterCutoutShape.CIRCLE -> boxSize / 2f
            CenterCutoutShape.SQUIRCLE -> boxSize * 0.22f
            CenterCutoutShape.SQUARE -> boxSize * 0.08f
          }
        canvas.drawRoundRect(boxRect, boxRadius, boxRadius, logoBgPaint)

        when (config.logoSource) {
          CenterLogoSource.CUSTOM_IMAGE -> {
            val uriStr = config.customLogoUri
            if (!uriStr.isNullOrBlank()) {
              val decoded = loadBitmapFromUri(context, Uri.parse(uriStr), boxSize.toInt().coerceAtLeast(128))
              if (decoded != null) {
                val inset = boxSize * 0.06f
                val imgRect =
                  RectF(
                    boxRect.left + inset,
                    boxRect.top + inset,
                    boxRect.right - inset,
                    boxRect.bottom - inset,
                  )
                drawCenterCroppedRoundedBitmap(
                  canvas = canvas,
                  bitmap = decoded,
                  target = imgRect,
                  radius = (boxRadius - inset).coerceAtLeast(0f),
                )
              }
            }
          }
          CenterLogoSource.PRESET_ICON -> {
            val iconColor = if (config.logoTintWithQrColor) fgInt else fgEndInt
            val logoBgInt = config.logoBackgroundColor?.toInt() ?: bgInt
            drawPresetIconVector(
              canvas = canvas,
              presetId = config.presetLogoId,
              cx = cx,
              cy = cy,
              size = boxSize * 0.62f,
              color = iconColor,
              bgColor = logoBgInt,
            )
          }
          CenterLogoSource.NONE -> Unit
        }
      }

      // Draw bold border if configured
      if (config.frameStyle == FrameStyle.BOLD_BORDER) {
        val borderWidth = widthPx * 0.012f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = fgInt
          style = Paint.Style.STROKE
          strokeWidth = borderWidth
        }
        val bHalf = borderWidth / 2f
        canvas.drawRoundRect(
          RectF(bHalf, bHalf, widthPx - bHalf, heightPx - bHalf),
          cardCorner,
          cardCorner,
          borderPaint,
        )
      }

      // Draw caption if present
      if (hasCaption) {
        val label = config.captionText.ifBlank { "PINDAI QR" }
        val textCenterY = widthPx - frameInset * 0.35f + captionExtraHeight / 2f
        if (config.frameStyle == FrameStyle.BADGE_BOTTOM) {
          val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgInt
            textSize = widthPx * 0.036f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
          }
          val textUpper = label.uppercase()
          val textWidth = textPaint.measureText(textUpper)
          val pillW = (textWidth + widthPx * 0.11f).coerceAtMost(widthPx * 0.84f)
          val pillH = widthPx * 0.085f
          val pillRect =
            RectF(
              widthPx / 2f - pillW / 2f,
              textCenterY - pillH / 2f,
              widthPx / 2f + pillW / 2f,
              textCenterY + pillH / 2f,
            )
          val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgInt
            style = Paint.Style.FILL
          }
          canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillPaint)
          val baseline = textCenterY - (textPaint.descent() + textPaint.ascent()) / 2f
          canvas.drawText(textUpper, widthPx / 2f, baseline, textPaint)
        } else {
          val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgInt
            textSize = widthPx * 0.042f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
          }
          val baseline = textCenterY - (textPaint.descent() + textPaint.ascent()) / 2f
          canvas.drawText(label, widthPx / 2f, baseline, textPaint)
        }
      }

      bitmap
    }

  suspend fun saveToGallery(context: Context, bitmap: Bitmap): Result<Uri> =
    withContext(Dispatchers.IO) {
      runCatching {
        val fileName = "QR_Studio_${System.currentTimeMillis()}.png"
        val values =
          ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/QR Studio",
              )
              put(MediaStore.Images.Media.IS_PENDING, 1)
            }
          }
        val resolver = context.contentResolver
        val uri =
          resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Gagal membuat file gambar di galeri")
        resolver.openOutputStream(uri)?.use { stream ->
          if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
            error("Gagal menyimpan PNG")
          }
        } ?: error("Tidak dapat membuka aliran penulisan galeri")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          values.clear()
          values.put(MediaStore.Images.Media.IS_PENDING, 0)
          resolver.update(uri, values, null, null)
        }
        uri
      }
    }

  suspend fun saveToUri(context: Context, uri: Uri, bitmap: Bitmap): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
          if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
            error("Gagal menulis PNG")
          }
        } ?: error("Tidak dapat menulis ke lokasi terpilih")
        Unit
      }
    }

  suspend fun createShareIntent(context: Context, bitmap: Bitmap): Result<Intent> =
    withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(context.cacheDir, "qr_exports").apply { mkdirs() }
        val file = File(dir, "qr_studio_share_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        Intent(Intent.ACTION_SEND).apply {
          type = "image/png"
          putExtra(Intent.EXTRA_STREAM, uri)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      }
    }

  private fun loadBitmapFromUri(context: Context, uri: Uri, targetPx: Int): Bitmap? {
    return runCatching {
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOpts)
      }
      var sample = 1
      val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
      while (maxDim / sample > targetPx * 2 && sample < 32) {
        sample *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      }
    }.getOrNull()
  }

  private fun drawCenterCroppedRoundedBitmap(
    canvas: Canvas,
    bitmap: Bitmap,
    target: RectF,
    radius: Float,
  ) {
    val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    val scale = maxOf(target.width() / bitmap.width, target.height() / bitmap.height)
    val dx = target.left + (target.width() - bitmap.width * scale) / 2f
    val dy = target.top + (target.height() - bitmap.height * scale) / 2f
    val matrix = Matrix().apply {
      setScale(scale, scale)
      postTranslate(dx, dy)
    }
    shader.setLocalMatrix(matrix)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
    canvas.drawRoundRect(target, radius, radius, paint)
  }

  private fun drawModuleAndroid(
    canvas: Canvas,
    x: Int,
    y: Int,
    left: Float,
    top: Float,
    cell: Float,
    shape: ModuleShape,
    paint: Paint,
    isNeighborActive: (Int, Int) -> Boolean,
  ) {
    when (shape) {
      ModuleShape.SQUARE -> {
        canvas.drawRect(left, top, left + cell + 0.5f, top + cell + 0.5f, paint)
      }
      ModuleShape.ROUNDED -> {
        val inset = cell * 0.05f
        val s = cell - inset * 2f
        val r = s * 0.30f
        canvas.drawRoundRect(
          RectF(left + inset, top + inset, left + inset + s, top + inset + s),
          r,
          r,
          paint,
        )
      }
      ModuleShape.CIRCLE -> {
        canvas.drawCircle(left + cell / 2f, top + cell / 2f, cell * 0.43f, paint)
      }
      ModuleShape.LIQUID -> {
        val hasTop = isNeighborActive(x, y - 1)
        val hasBottom = isNeighborActive(x, y + 1)
        val hasLeft = isNeighborActive(x - 1, y)
        val hasRight = isNeighborActive(x + 1, y)
        val r = cell * 0.44f
        val tl = if (!hasTop && !hasLeft) r else 0f
        val tr = if (!hasTop && !hasRight) r else 0f
        val br = if (!hasBottom && !hasRight) r else 0f
        val bl = if (!hasBottom && !hasLeft) r else 0f
        val radii = floatArrayOf(tl, tl, tr, tr, br, br, bl, bl)
        val path = Path().apply {
          addRoundRect(
            RectF(left, top, left + cell + 0.4f, top + cell + 0.4f),
            radii,
            Path.Direction.CW,
          )
        }
        canvas.drawPath(path, paint)
      }
      ModuleShape.DIAMOND -> {
        val cx = left + cell / 2f
        val cy = top + cell / 2f
        val half = cell * 0.49f
        val path = Path().apply {
          moveTo(cx, cy - half)
          lineTo(cx + half, cy)
          lineTo(cx, cy + half)
          lineTo(cx - half, cy)
          close()
        }
        canvas.drawPath(path, paint)
      }
      ModuleShape.VERTICAL_BAR -> {
        val w = cell * 0.72f
        val h = cell * 0.96f
        val dx = (cell - w) / 2f
        val dy = (cell - h) / 2f
        canvas.drawRoundRect(
          RectF(left + dx, top + dy, left + dx + w, top + dy + h),
          w / 2f,
          w / 2f,
          paint,
        )
      }
      ModuleShape.STAR_SOFT -> {
        val cx = left + cell / 2f
        val cy = top + cell / 2f
        val outer = cell * 0.50f
        val inner = cell * 0.29f
        val path = Path()
        for (i in 0 until 8) {
          val angle = (i * Math.PI / 4.0) - Math.PI / 2.0
          val rad = if (i % 2 == 0) outer else inner
          val px = cx + (rad * cos(angle)).toFloat()
          val py = cy + (rad * sin(angle)).toFloat()
          if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        canvas.drawPath(path, paint)
      }
    }
  }

  private fun drawFinderEyeAndroid(
    canvas: Canvas,
    left: Float,
    top: Float,
    cell: Float,
    style: FinderEyeStyle,
    fillPaint: Paint,
    strokePaint: Paint,
  ) {
    val strokeW = if (style == FinderEyeStyle.DOT_FRAME) cell * 1.15f else cell
    strokePaint.strokeWidth = strokeW
    val halfStroke = strokeW / 2f
    val outerRect =
      RectF(
        left + halfStroke,
        top + halfStroke,
        left + 7f * cell - halfStroke,
        top + 7f * cell - halfStroke,
      )
    val innerRect =
      RectF(
        left + 2f * cell,
        top + 2f * cell,
        left + 5f * cell,
        top + 5f * cell,
      )

    when (style) {
      FinderEyeStyle.SQUARE -> {
        canvas.drawRect(outerRect, strokePaint)
        canvas.drawRect(innerRect, fillPaint)
      }
      FinderEyeStyle.ROUNDED -> {
        canvas.drawRoundRect(outerRect, cell * 1.6f, cell * 1.6f, strokePaint)
        canvas.drawRoundRect(innerRect, cell * 0.75f, cell * 0.75f, fillPaint)
      }
      FinderEyeStyle.CIRCLE -> {
        val cx = left + 3.5f * cell
        val cy = top + 3.5f * cell
        canvas.drawCircle(cx, cy, 3f * cell, strokePaint)
        canvas.drawCircle(cx, cy, 1.5f * cell, fillPaint)
      }
      FinderEyeStyle.LEAF -> {
        val s = cell * 0.3f
        val rO = cell * 2.1f
        val outerPath = Path().apply {
          addRoundRect(
            outerRect,
            floatArrayOf(s, s, rO, rO, s, s, rO, rO),
            Path.Direction.CW,
          )
        }
        canvas.drawPath(outerPath, strokePaint)

        val rI = cell * 1.0f
        val innerPath = Path().apply {
          addRoundRect(
            innerRect,
            floatArrayOf(s, s, rI, rI, s, s, rI, rI),
            Path.Direction.CW,
          )
        }
        canvas.drawPath(innerPath, fillPaint)
      }
      FinderEyeStyle.DOT_FRAME -> {
        canvas.drawRoundRect(outerRect, cell * 1.8f, cell * 1.8f, strokePaint)
        canvas.drawCircle(left + 3.5f * cell, top + 3.5f * cell, 1.5f * cell, fillPaint)
      }
    }
  }

  private fun drawPresetIconVector(
    canvas: Canvas,
    presetId: String,
    cx: Float,
    cy: Float,
    size: Float,
    color: Int,
    bgColor: Int,
  ) {
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      this.color = color
      style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      this.color = color
      style = Paint.Style.STROKE
      strokeWidth = size * 0.12f
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
    }
    val cutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      this.color = bgColor
      style = Paint.Style.FILL
    }
    val r = size / 2f

    when (presetId) {
      "heart" -> {
        val path = Path().apply {
          moveTo(cx, cy + r * 0.72f)
          cubicTo(cx - r * 1.1f, cy + r * 0.05f, cx - r * 0.95f, cy - r * 0.85f, cx, cy - r * 0.28f)
          cubicTo(cx + r * 0.95f, cy - r * 0.85f, cx + r * 1.1f, cy + r * 0.05f, cx, cy + r * 0.72f)
          close()
        }
        canvas.drawPath(path, fillPaint)
      }
      "star" -> {
        val path = Path()
        for (i in 0 until 10) {
          val angle = (i * Math.PI / 5.0) - Math.PI / 2.0
          val rad = if (i % 2 == 0) r * 0.95f else r * 0.42f
          val px = cx + (rad * cos(angle)).toFloat()
          val py = cy + (rad * sin(angle)).toFloat()
          if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        canvas.drawPath(path, fillPaint)
      }
      "sparkle" -> {
        val path = Path().apply {
          moveTo(cx, cy - r * 0.95f)
          quadTo(cx + r * 0.14f, cy - r * 0.14f, cx + r * 0.95f, cy)
          quadTo(cx + r * 0.14f, cy + r * 0.14f, cx, cy + r * 0.95f)
          quadTo(cx - r * 0.14f, cy + r * 0.14f, cx - r * 0.95f, cy)
          quadTo(cx - r * 0.14f, cy - r * 0.14f, cx, cy - r * 0.95f)
          close()
        }
        canvas.drawPath(path, fillPaint)
      }
      "wifi" -> {
        canvas.drawCircle(cx, cy + r * 0.55f, r * 0.14f, fillPaint)
        canvas.drawArc(
          RectF(cx - r * 0.50f, cy - r * 0.05f, cx + r * 0.50f, cy + r * 0.95f),
          225f,
          90f,
          false,
          strokePaint,
        )
        canvas.drawArc(
          RectF(cx - r * 0.85f, cy - r * 0.45f, cx + r * 0.85f, cy + r * 1.25f),
          225f,
          90f,
          false,
          strokePaint,
        )
      }
      "location" -> {
        val path = Path().apply {
          moveTo(cx, cy + r * 0.88f)
          cubicTo(cx - r * 0.85f, cy + r * 0.10f, cx - r * 0.72f, cy - r * 0.85f, cx, cy - r * 0.85f)
          cubicTo(cx + r * 0.72f, cy - r * 0.85f, cx + r * 0.85f, cy + r * 0.10f, cx, cy + r * 0.88f)
          close()
        }
        canvas.drawPath(path, fillPaint)
        canvas.drawCircle(cx, cy - r * 0.22f, r * 0.25f, cutoutPaint)
      }
      "store" -> {
        canvas.drawRoundRect(
          RectF(cx - r * 0.78f, cy - r * 0.78f, cx + r * 0.78f, cy - r * 0.22f),
          r * 0.18f,
          r * 0.18f,
          fillPaint,
        )
        canvas.drawRoundRect(
          RectF(cx - r * 0.66f, cy - r * 0.12f, cx + r * 0.66f, cy + r * 0.76f),
          r * 0.14f,
          r * 0.14f,
          fillPaint,
        )
        canvas.drawRoundRect(
          RectF(cx - r * 0.22f, cy + r * 0.18f, cx + r * 0.22f, cy + r * 0.76f),
          r * 0.08f,
          r * 0.08f,
          cutoutPaint,
        )
      }
      "coffee" -> {
        canvas.drawRoundRect(
          RectF(cx - r * 0.62f, cy - r * 0.35f, cx + r * 0.44f, cy + r * 0.60f),
          r * 0.22f,
          r * 0.22f,
          fillPaint,
        )
        canvas.drawArc(
          RectF(cx + r * 0.22f, cy - r * 0.22f, cx + r * 0.78f, cy + r * 0.34f),
          -90f,
          180f,
          false,
          strokePaint,
        )
        canvas.drawRoundRect(
          RectF(cx - r * 0.75f, cy + r * 0.68f, cx + r * 0.58f, cy + r * 0.84f),
          r * 0.08f,
          r * 0.08f,
          fillPaint,
        )
      }
      "bag" -> {
        canvas.drawArc(
          RectF(cx - r * 0.34f, cy - r * 0.86f, cx + r * 0.34f, cy - r * 0.18f),
          180f,
          180f,
          false,
          strokePaint,
        )
        canvas.drawRoundRect(
          RectF(cx - r * 0.66f, cy - r * 0.42f, cx + r * 0.66f, cy + r * 0.82f),
          r * 0.20f,
          r * 0.20f,
          fillPaint,
        )
      }
      "chat" -> {
        val path = Path().apply {
          addRoundRect(
            RectF(cx - r * 0.78f, cy - r * 0.68f, cx + r * 0.78f, cy + r * 0.44f),
            r * 0.28f,
            r * 0.28f,
            Path.Direction.CW,
          )
          moveTo(cx - r * 0.45f, cy + r * 0.38f)
          lineTo(cx - r * 0.65f, cy + r * 0.82f)
          lineTo(cx - r * 0.08f, cy + r * 0.40f)
          close()
        }
        canvas.drawPath(path, fillPaint)
      }
      "camera" -> {
        canvas.drawRoundRect(
          RectF(cx - r * 0.32f, cy - r * 0.76f, cx + r * 0.32f, cy - r * 0.44f),
          r * 0.12f,
          r * 0.12f,
          fillPaint,
        )
        canvas.drawRoundRect(
          RectF(cx - r * 0.80f, cy - r * 0.52f, cx + r * 0.80f, cy + r * 0.66f),
          r * 0.22f,
          r * 0.22f,
          fillPaint,
        )
        canvas.drawCircle(cx, cy + r * 0.07f, r * 0.32f, cutoutPaint)
        canvas.drawCircle(cx, cy + r * 0.07f, r * 0.17f, fillPaint)
      }
      "music" -> {
        canvas.drawCircle(cx - r * 0.36f, cy + r * 0.54f, r * 0.25f, fillPaint)
        canvas.drawCircle(cx + r * 0.44f, cy + r * 0.38f, r * 0.25f, fillPaint)
        val stemW = size * 0.11f
        canvas.drawRect(cx - r * 0.22f, cy - r * 0.66f, cx - r * 0.22f + stemW, cy + r * 0.54f, fillPaint)
        canvas.drawRect(cx + r * 0.58f, cy - r * 0.82f, cx + r * 0.58f + stemW, cy + r * 0.38f, fillPaint)
        val beam = Path().apply {
          moveTo(cx - r * 0.22f, cy - r * 0.66f)
          lineTo(cx + r * 0.58f + stemW, cy - r * 0.84f)
          lineTo(cx + r * 0.58f + stemW, cy - r * 0.56f)
          lineTo(cx - r * 0.22f, cy - r * 0.38f)
          close()
        }
        canvas.drawPath(beam, fillPaint)
      }
      else -> {
        canvas.save()
        canvas.rotate(-45f, cx, cy)
        val linkLeft = RectF(cx - r * 0.78f, cy - r * 0.30f, cx + r * 0.10f, cy + r * 0.30f)
        val linkRight = RectF(cx - r * 0.10f, cy - r * 0.30f, cx + r * 0.78f, cy + r * 0.30f)
        canvas.drawRoundRect(linkLeft, r * 0.30f, r * 0.30f, strokePaint)
        canvas.drawRoundRect(linkRight, r * 0.30f, r * 0.30f, strokePaint)
        canvas.restore()
      }
    }
  }
}
