package com.example.qr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

fun presetIconForId(id: String): ImageVector {
  return when (id) {
    "store" -> Icons.Rounded.Storefront
    "coffee" -> Icons.Rounded.LocalCafe
    "wifi" -> Icons.Rounded.Wifi
    "heart" -> Icons.Rounded.Favorite
    "sparkle" -> Icons.Rounded.AutoAwesome
    "bag" -> Icons.Rounded.ShoppingBag
    "chat" -> Icons.Rounded.ChatBubble
    "camera" -> Icons.Rounded.CameraAlt
    "music" -> Icons.Rounded.MusicNote
    "location" -> Icons.Rounded.LocationOn
    "star" -> Icons.Rounded.Star
    else -> Icons.Rounded.Link
  }
}

@Composable
fun QrCodePreviewCard(
  matrix: QrMatrix?,
  config: QrDesignConfig,
  modifier: Modifier = Modifier,
) {
  val bgColor = Color(config.backgroundColor)
  val fgColor = Color(config.foregroundColor)
  val fgEndColor = Color(config.foregroundEndColor)
  val cardCorner =
    when (config.frameStyle) {
      FrameStyle.NONE -> 12.dp
      FrameStyle.MINIMAL_CARD -> 24.dp
      FrameStyle.BADGE_BOTTOM -> 24.dp
      FrameStyle.BOLD_BORDER -> 22.dp
    }
  val borderStroke =
    when (config.frameStyle) {
      FrameStyle.BOLD_BORDER -> androidx.compose.foundation.BorderStroke(3.dp, fgColor)
      FrameStyle.MINIMAL_CARD, FrameStyle.BADGE_BOTTOM ->
        androidx.compose.foundation.BorderStroke(1.dp, fgColor.copy(alpha = 0.12f))
      FrameStyle.NONE -> null
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(cardCorner),
    color = bgColor,
    border = borderStroke,
    shadowElevation = if (config.frameStyle == FrameStyle.NONE) 0.dp else 6.dp,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(14.dp),
    ) {
      Box(
        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        contentAlignment = Alignment.Center,
      ) {
        if (matrix != null) {
          QrMatrixCanvas(
            matrix = matrix,
            config = config,
            modifier = Modifier.fillMaxSize(),
          )

          if (config.centerCutoutEnabled && config.logoSource != CenterLogoSource.NONE) {
            CenterLogoOverlay(
              matrixSize = matrix.size,
              config = config,
              fgColor = fgColor,
              fgEndColor = fgEndColor,
              bgColor = bgColor,
            )
          }
        }
      }

      val showCaption =
        config.captionText.isNotBlank() || config.frameStyle == FrameStyle.BADGE_BOTTOM
      if (showCaption) {
        val label = config.captionText.ifBlank { "PINDAI QR" }
        if (config.frameStyle == FrameStyle.BADGE_BOTTOM) {
          Box(
            modifier =
              Modifier.padding(top = 10.dp)
                .clip(RoundedCornerShape(50))
                .background(fgColor)
                .padding(horizontal = 18.dp, vertical = 6.dp),
          ) {
            Text(
              text = label.uppercase(),
              color = bgColor,
              style =
                MaterialTheme.typography.labelLarge.copy(
                  letterSpacing = 1.4.sp,
                  fontWeight = FontWeight.Bold,
                ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        } else {
          Text(
            text = label,
            color = fgColor,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun CenterLogoOverlay(
  matrixSize: Int,
  config: QrDesignConfig,
  fgColor: Color,
  fgEndColor: Color,
  bgColor: Color,
) {
  val totalUnits = matrixSize + config.quietZoneModules * 2
  val cutoutFraction =
    ((matrixSize * config.centerCutoutSizeRatio) / totalUnits.toFloat()).coerceIn(0.10f, 0.30f)
  val logoScale = (1f - config.logoPaddingRatio).coerceIn(0.55f, 0.92f)
  val logoBg = config.logoBackgroundColor?.let { Color(it) } ?: bgColor
  val shape =
    when (config.centerCutoutShape) {
      CenterCutoutShape.CIRCLE -> CircleShape
      CenterCutoutShape.SQUIRCLE -> RoundedCornerShape(22)
      CenterCutoutShape.SQUARE -> RoundedCornerShape(8)
    }

  Box(
    modifier =
      Modifier.fillMaxSize(cutoutFraction * logoScale)
        .clip(shape)
        .background(logoBg),
    contentAlignment = Alignment.Center,
  ) {
    when (config.logoSource) {
      CenterLogoSource.PRESET_ICON -> {
        val tint = if (config.logoTintWithQrColor) fgColor else fgEndColor
        Icon(
          imageVector = presetIconForId(config.presetLogoId),
          contentDescription = "Logo tengah QR",
          tint = tint,
          modifier = Modifier.fillMaxSize(0.72f),
        )
      }
      CenterLogoSource.CUSTOM_IMAGE -> {
        if (!config.customLogoUri.isNullOrBlank()) {
          AsyncImage(
            model = config.customLogoUri,
            contentDescription = "Logo galeri",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(0.88f).clip(shape),
          )
        }
      }
      CenterLogoSource.NONE -> Unit
    }
  }
}

@Composable
fun QrMatrixCanvas(
  matrix: QrMatrix,
  config: QrDesignConfig,
  modifier: Modifier = Modifier,
) {
  val fgColor = Color(config.foregroundColor)
  val fgEndColor = Color(config.foregroundEndColor)
  val eyeColor = config.eyeColor?.let { Color(it) }
  val bgColor = Color(config.backgroundColor)

  Canvas(modifier = modifier) {
    val totalModules = matrix.size + config.quietZoneModules * 2
    val canvasMin = min(size.width, size.height)
    val cellSize = canvasMin / totalModules.toFloat()
    val offsetX = (size.width - canvasMin) / 2f + config.quietZoneModules * cellSize
    val offsetY = (size.height - canvasMin) / 2f + config.quietZoneModules * cellSize

    drawRect(color = bgColor)

    val moduleBrush =
      if (config.useGradient) {
        Brush.linearGradient(
          colors = listOf(fgColor, fgEndColor),
          start = Offset(offsetX, offsetY),
          end = Offset(offsetX + matrix.size * cellSize, offsetY + matrix.size * cellSize),
        )
      } else {
        Brush.linearGradient(colors = listOf(fgColor, fgColor))
      }

    val eyeBrush =
      if (eyeColor != null) {
        Brush.linearGradient(colors = listOf(eyeColor, eyeColor))
      } else {
        moduleBrush
      }

    fun isDrawableData(x: Int, y: Int): Boolean {
      if (x !in 0 until matrix.size || y !in 0 until matrix.size) return false
      if (!matrix[x, y]) return false
      if (matrix.isFinderZone(x, y) || matrix.isFinderSeparator(x, y)) return false
      if (QrEncoder.isInsideCenterCutout(x, y, matrix.size, config)) return false
      return true
    }

    // Draw data modules
    for (y in 0 until matrix.size) {
      for (x in 0 until matrix.size) {
        if (!isDrawableData(x, y)) continue
        val left = offsetX + x * cellSize
        val top = offsetY + y * cellSize
        drawModuleCompose(
          x = x,
          y = y,
          left = left,
          top = top,
          cell = cellSize,
          shape = config.moduleShape,
          brush = moduleBrush,
          isNeighborActive = { nx, ny -> isDrawableData(nx, ny) },
        )
      }
    }

    // Draw 3 Finder Eyes cleanly
    val eyeOrigins =
      listOf(
        0 to 0,
        (matrix.size - 7) to 0,
        0 to (matrix.size - 7),
      )
    for ((ex, ey) in eyeOrigins) {
      drawFinderEyeCompose(
        left = offsetX + ex * cellSize,
        top = offsetY + ey * cellSize,
        cell = cellSize,
        style = config.eyeStyle,
        brush = eyeBrush,
      )
    }

    // Optional clean dashed guide when center space is blank
    if (
      config.centerCutoutEnabled &&
        config.logoSource == CenterLogoSource.NONE &&
        config.showCenterGuideOutline
    ) {
      val qrWidth = matrix.size * cellSize
      val cutoutSize = qrWidth * config.centerCutoutSizeRatio.coerceIn(0.14f, 0.30f) * 0.88f
      val cx = offsetX + qrWidth / 2f
      val cy = offsetY + qrWidth / 2f
      val guideLeft = cx - cutoutSize / 2f
      val guideTop = cy - cutoutSize / 2f
      val dashStroke =
        Stroke(
          width = (cellSize * 0.25f).coerceAtLeast(2f),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
      val guideColor = fgColor.copy(alpha = 0.26f)
      when (config.centerCutoutShape) {
        CenterCutoutShape.CIRCLE -> {
          drawCircle(
            color = guideColor,
            radius = cutoutSize / 2f,
            center = Offset(cx, cy),
            style = dashStroke,
          )
        }
        CenterCutoutShape.SQUIRCLE -> {
          drawRoundRect(
            color = guideColor,
            topLeft = Offset(guideLeft, guideTop),
            size = Size(cutoutSize, cutoutSize),
            cornerRadius = CornerRadius(cutoutSize * 0.24f, cutoutSize * 0.24f),
            style = dashStroke,
          )
        }
        CenterCutoutShape.SQUARE -> {
          drawRoundRect(
            color = guideColor,
            topLeft = Offset(guideLeft, guideTop),
            size = Size(cutoutSize, cutoutSize),
            cornerRadius = CornerRadius(cutoutSize * 0.08f, cutoutSize * 0.08f),
            style = dashStroke,
          )
        }
      }
    }
  }
}

private fun DrawScope.drawModuleCompose(
  x: Int,
  y: Int,
  left: Float,
  top: Float,
  cell: Float,
  shape: ModuleShape,
  brush: Brush,
  isNeighborActive: (Int, Int) -> Boolean,
) {
  when (shape) {
    ModuleShape.SQUARE -> {
      drawRect(
        brush = brush,
        topLeft = Offset(left, top),
        size = Size(cell + 0.5f, cell + 0.5f),
      )
    }
    ModuleShape.ROUNDED -> {
      val inset = cell * 0.05f
      val s = cell - inset * 2f
      val r = s * 0.30f
      drawRoundRect(
        brush = brush,
        topLeft = Offset(left + inset, top + inset),
        size = Size(s, s),
        cornerRadius = CornerRadius(r, r),
      )
    }
    ModuleShape.CIRCLE -> {
      drawCircle(
        brush = brush,
        radius = cell * 0.43f,
        center = Offset(left + cell / 2f, top + cell / 2f),
      )
    }
    ModuleShape.LIQUID -> {
      val hasTop = isNeighborActive(x, y - 1)
      val hasBottom = isNeighborActive(x, y + 1)
      val hasLeft = isNeighborActive(x - 1, y)
      val hasRight = isNeighborActive(x + 1, y)
      val r = cell * 0.44f
      val tl = if (!hasTop && !hasLeft) CornerRadius(r, r) else CornerRadius.Zero
      val tr = if (!hasTop && !hasRight) CornerRadius(r, r) else CornerRadius.Zero
      val br = if (!hasBottom && !hasRight) CornerRadius(r, r) else CornerRadius.Zero
      val bl = if (!hasBottom && !hasLeft) CornerRadius(r, r) else CornerRadius.Zero
      val path =
        Path().apply {
          addRoundRect(
            RoundRect(
              rect = Rect(left, top, left + cell + 0.4f, top + cell + 0.4f),
              topLeft = tl,
              topRight = tr,
              bottomRight = br,
              bottomLeft = bl,
            ),
          )
        }
      drawPath(path = path, brush = brush)
    }
    ModuleShape.DIAMOND -> {
      val cx = left + cell / 2f
      val cy = top + cell / 2f
      val half = cell * 0.49f
      val path =
        Path().apply {
          moveTo(cx, cy - half)
          lineTo(cx + half, cy)
          lineTo(cx, cy + half)
          lineTo(cx - half, cy)
          close()
        }
      drawPath(path = path, brush = brush)
    }
    ModuleShape.VERTICAL_BAR -> {
      val w = cell * 0.72f
      val h = cell * 0.96f
      val dx = (cell - w) / 2f
      val dy = (cell - h) / 2f
      drawRoundRect(
        brush = brush,
        topLeft = Offset(left + dx, top + dy),
        size = Size(w, h),
        cornerRadius = CornerRadius(w / 2f, w / 2f),
      )
    }
    ModuleShape.STAR_SOFT -> {
      val cx = left + cell / 2f
      val cy = top + cell / 2f
      val outer = cell * 0.50f
      val inner = cell * 0.29f
      val path = Path()
      val points = 8
      for (i in 0 until points) {
        val angle = (i * Math.PI / 4.0) - Math.PI / 2.0
        val rad = if (i % 2 == 0) outer else inner
        val px = cx + (rad * cos(angle)).toFloat()
        val py = cy + (rad * sin(angle)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
      }
      path.close()
      drawPath(path = path, brush = brush)
    }
  }
}

private fun DrawScope.drawFinderEyeCompose(
  left: Float,
  top: Float,
  cell: Float,
  style: FinderEyeStyle,
  brush: Brush,
) {
  val strokeWidth = if (style == FinderEyeStyle.DOT_FRAME) cell * 1.15f else cell
  val halfStroke = strokeWidth / 2f
  val outerRectLeft = left + halfStroke
  val outerRectTop = top + halfStroke
  val outerSize = 7f * cell - strokeWidth
  val innerLeft = left + 2f * cell
  val innerTop = top + 2f * cell
  val innerSize = 3f * cell

  when (style) {
    FinderEyeStyle.SQUARE -> {
      drawRect(
        brush = brush,
        topLeft = Offset(outerRectLeft, outerRectTop),
        size = Size(outerSize, outerSize),
        style = Stroke(width = strokeWidth),
      )
      drawRect(
        brush = brush,
        topLeft = Offset(innerLeft, innerTop),
        size = Size(innerSize, innerSize),
      )
    }
    FinderEyeStyle.ROUNDED -> {
      val outerR = cell * 1.6f
      val innerR = cell * 0.75f
      drawRoundRect(
        brush = brush,
        topLeft = Offset(outerRectLeft, outerRectTop),
        size = Size(outerSize, outerSize),
        cornerRadius = CornerRadius(outerR, outerR),
        style = Stroke(width = strokeWidth),
      )
      drawRoundRect(
        brush = brush,
        topLeft = Offset(innerLeft, innerTop),
        size = Size(innerSize, innerSize),
        cornerRadius = CornerRadius(innerR, innerR),
      )
    }
    FinderEyeStyle.CIRCLE -> {
      val cx = left + 3.5f * cell
      val cy = top + 3.5f * cell
      drawCircle(
        brush = brush,
        radius = 3f * cell,
        center = Offset(cx, cy),
        style = Stroke(width = strokeWidth),
      )
      drawCircle(
        brush = brush,
        radius = 1.5f * cell,
        center = Offset(cx, cy),
      )
    }
    FinderEyeStyle.LEAF -> {
      val sharp = CornerRadius(cell * 0.3f, cell * 0.3f)
      val roundOuter = CornerRadius(cell * 2.1f, cell * 2.1f)
      val outerPath =
        Path().apply {
          addRoundRect(
            RoundRect(
              rect =
                Rect(
                  outerRectLeft,
                  outerRectTop,
                  outerRectLeft + outerSize,
                  outerRectTop + outerSize,
                ),
              topLeft = sharp,
              topRight = roundOuter,
              bottomRight = sharp,
              bottomLeft = roundOuter,
            ),
          )
        }
      drawPath(path = outerPath, brush = brush, style = Stroke(width = strokeWidth))

      val roundInner = CornerRadius(cell * 1.0f, cell * 1.0f)
      val innerPath =
        Path().apply {
          addRoundRect(
            RoundRect(
              rect = Rect(innerLeft, innerTop, innerLeft + innerSize, innerTop + innerSize),
              topLeft = sharp,
              topRight = roundInner,
              bottomRight = sharp,
              bottomLeft = roundInner,
            ),
          )
        }
      drawPath(path = innerPath, brush = brush)
    }
    FinderEyeStyle.DOT_FRAME -> {
      val outerR = cell * 1.8f
      drawRoundRect(
        brush = brush,
        topLeft = Offset(outerRectLeft, outerRectTop),
        size = Size(outerSize, outerSize),
        cornerRadius = CornerRadius(outerR, outerR),
        style = Stroke(width = strokeWidth),
      )
      drawCircle(
        brush = brush,
        radius = 1.5f * cell,
        center = Offset(left + 3.5f * cell, top + 3.5f * cell),
      )
    }
  }
}
