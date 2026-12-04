package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.domain.model.FishShape
import com.example.domain.model.FishSpecies
import kotlin.math.sin

@Composable
fun FishPreviewCanvas(
  species: FishSpecies,
  modifier: Modifier = Modifier,
  swimPhase: Float = 0.4f,
  silhouetteOnly: Boolean = false,
) {
  Canvas(modifier = modifier) {
    val lengthPx = size.minDimension * 0.78f
    drawStyledFish(
      species = species,
      center = Offset(size.width * 0.52f, size.height * 0.5f),
      lengthPx = lengthPx,
      facingRight = true,
      swimPhase = swimPhase,
      silhouetteOnly = silhouetteOnly,
    )
  }
}

fun DrawScope.drawStyledFish(
  species: FishSpecies,
  center: Offset,
  lengthPx: Float,
  facingRight: Boolean,
  swimPhase: Float,
  alpha: Float = 1f,
  silhouetteOnly: Boolean = false,
) {
  val bodyColor = if (silhouetteOnly) Color(0xFF1F2B42) else species.primaryColor.copy(alpha = alpha)
  val bellyColor = if (silhouetteOnly) Color(0xFF162033) else species.secondaryColor.copy(alpha = alpha)
  val accentColor = if (silhouetteOnly) Color(0xFF2B3A57) else species.accentColor.copy(alpha = alpha)

  val wag = sin(swimPhase) * lengthPx * 0.08f
  val dir = if (facingRight) 1f else -1f

  withTransform({
    translate(center.x, center.y)
    scale(scaleX = dir, scaleY = 1f, pivot = Offset.Zero)
  }) {
    if (!silhouetteOnly && species.isBioluminescent) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(species.accentColor.copy(alpha = 0.28f * alpha), Color.Transparent),
            center = Offset.Zero,
            radius = lengthPx * 0.75f,
          ),
        radius = lengthPx * 0.75f,
        center = Offset.Zero,
      )
    }

    when (species.shape) {
      FishShape.SLIM -> drawSlimFish(lengthPx, wag, bodyColor, bellyColor, accentColor, silhouetteOnly)
      FishShape.TROPICAL -> drawTropicalFish(lengthPx, wag, bodyColor, bellyColor, accentColor, silhouetteOnly)
      FishShape.ROUND -> drawRoundFish(lengthPx, wag, bodyColor, bellyColor, accentColor, silhouetteOnly)
      FishShape.EEL -> drawEelFish(lengthPx, swimPhase, bodyColor, bellyColor, accentColor, silhouetteOnly)
      FishShape.SHARK -> drawSharkFish(lengthPx, wag, bodyColor, bellyColor, accentColor, silhouetteOnly)
      FishShape.LANTERN -> drawLanternFish(lengthPx, wag, bodyColor, bellyColor, accentColor, silhouetteOnly)
      FishShape.RAY -> drawRayFish(lengthPx, swimPhase, bodyColor, bellyColor, accentColor, silhouetteOnly)
      FishShape.WHALE -> drawWhaleFish(lengthPx, wag, bodyColor, bellyColor, accentColor, silhouetteOnly)
    }

    if (!silhouetteOnly) {
      val eyeX =
        when (species.shape) {
          FishShape.EEL -> lengthPx * 0.40f
          FishShape.RAY -> lengthPx * 0.24f
          else -> lengthPx * 0.27f
        }
      val eyeY =
        when (species.shape) {
          FishShape.WHALE -> -lengthPx * 0.04f
          FishShape.RAY -> -lengthPx * 0.05f
          else -> -lengthPx * 0.06f
        }
      val eyeRadius = (lengthPx * 0.045f).coerceIn(1.8f, 6.5f)
      drawCircle(color = Color(0xFF0A0F1A).copy(alpha = alpha), radius = eyeRadius, center = Offset(eyeX, eyeY))
      drawCircle(
        color = Color.White.copy(alpha = 0.85f * alpha),
        radius = eyeRadius * 0.38f,
        center = Offset(eyeX + eyeRadius * 0.2f, eyeY - eyeRadius * 0.2f),
      )
    }
  }
}

private fun DrawScope.drawSlimFish(
  len: Float,
  wag: Float,
  body: Color,
  belly: Color,
  accent: Color,
  silhouette: Boolean,
) {
  val h = len * 0.22f
  val tail =
    Path().apply {
      moveTo(-len * 0.34f, 0f)
      lineTo(-len * 0.56f, -h * 0.95f + wag)
      lineTo(-len * 0.45f, wag * 0.4f)
      lineTo(-len * 0.56f, h * 0.95f + wag)
      close()
    }
  drawPath(tail, belly)

  val bodyPath =
    Path().apply {
      moveTo(len * 0.46f, 0f)
      cubicTo(len * 0.24f, -h * 1.15f, -len * 0.14f, -h * 0.9f, -len * 0.36f, 0f)
      cubicTo(-len * 0.14f, h * 0.9f, len * 0.24f, h * 1.15f, len * 0.46f, 0f)
      close()
    }
  drawPath(bodyPath, Brush.verticalGradient(listOf(body, belly), -h, h))

  if (!silhouette) {
    drawLine(
      color = accent.copy(alpha = 0.55f),
      start = Offset(-len * 0.18f, -h * 0.25f),
      end = Offset(len * 0.22f, -h * 0.25f),
      strokeWidth = (len * 0.04f).coerceAtLeast(1.5f),
      cap = StrokeCap.Round,
    )
  }
}

private fun DrawScope.drawTropicalFish(
  len: Float,
  wag: Float,
  body: Color,
  belly: Color,
  accent: Color,
  silhouette: Boolean,
) {
  val h = len * 0.36f
  val tail =
    Path().apply {
      moveTo(-len * 0.30f, 0f)
      lineTo(-len * 0.55f, -h * 0.72f + wag)
      quadraticTo(-len * 0.46f, wag * 0.3f, -len * 0.55f, h * 0.72f + wag)
      close()
    }
  drawPath(tail, accent)

  val dorsal =
    Path().apply {
      moveTo(len * 0.08f, -h * 0.72f)
      lineTo(-len * 0.26f, -h * 1.12f + wag * 0.3f)
      lineTo(-len * 0.28f, -h * 0.45f)
      close()
    }
  drawPath(dorsal, belly)

  val bodyPath =
    Path().apply {
      moveTo(len * 0.42f, 0f)
      cubicTo(len * 0.18f, -h * 1.15f, -len * 0.16f, -h * 0.85f, -len * 0.34f, 0f)
      cubicTo(-len * 0.16f, h * 0.85f, len * 0.18f, h * 1.15f, len * 0.42f, 0f)
      close()
    }
  drawPath(bodyPath, Brush.verticalGradient(listOf(body, belly), -h, h))

  if (!silhouette) {
    drawLine(
      color = accent.copy(alpha = 0.75f),
      start = Offset(len * 0.04f, -h * 0.6f),
      end = Offset(len * 0.0f, h * 0.6f),
      strokeWidth = (len * 0.06f).coerceAtLeast(2f),
      cap = StrokeCap.Round,
    )
  }
}

private fun DrawScope.drawRoundFish(
  len: Float,
  wag: Float,
  body: Color,
  belly: Color,
  accent: Color,
  silhouette: Boolean,
) {
  val h = len * 0.34f
  val tail =
    Path().apply {
      moveTo(-len * 0.32f, 0f)
      lineTo(-len * 0.54f, -h * 0.68f + wag)
      lineTo(-len * 0.54f, h * 0.68f + wag)
      close()
    }
  drawPath(tail, belly)

  val bodyPath =
    Path().apply {
      moveTo(len * 0.44f, 0f)
      cubicTo(len * 0.28f, -h * 1.25f, -len * 0.2f, -h * 1.05f, -len * 0.36f, 0f)
      cubicTo(-len * 0.2f, h * 1.05f, len * 0.28f, h * 1.25f, len * 0.44f, 0f)
      close()
    }
  drawPath(bodyPath, Brush.verticalGradient(listOf(body, belly), -h, h))

  if (!silhouette) {
    drawCircle(
      color = accent.copy(alpha = 0.65f),
      radius = len * 0.055f,
      center = Offset(len * 0.12f, -h * 0.28f),
    )
  }
}

private fun DrawScope.drawEelFish(
  len: Float,
  swimPhase: Float,
  body: Color,
  belly: Color,
  accent: Color,
  silhouette: Boolean,
) {
  val wave1 = sin(swimPhase) * len * 0.09f
  val wave2 = sin(swimPhase + 1.8f) * len * 0.11f
  val path =
    Path().apply {
      moveTo(len * 0.5f, 0f)
      cubicTo(len * 0.2f, -len * 0.12f + wave1, -len * 0.12f, len * 0.12f + wave2, -len * 0.52f, wave1)
    }
  drawPath(
    path = path,
    color = body,
    style = androidx.compose.ui.graphics.drawscope.Stroke(width = len * 0.14f, cap = StrokeCap.Round),
  )
  if (!silhouette) {
    drawPath(
      path = path,
      color = accent.copy(alpha = 0.45f),
      style = androidx.compose.ui.graphics.drawscope.Stroke(width = len * 0.04f, cap = StrokeCap.Round),
    )
    // Crest fin
    drawCircle(color = belly, radius = len * 0.06f, center = Offset(len * 0.38f, -len * 0.07f))
  }
}

private fun DrawScope.drawSharkFish(
  len: Float,
  wag: Float,
  body: Color,
  belly: Color,
  accent: Color,
  silhouette: Boolean,
) {
  val h = len * 0.26f
  val dorsal =
    Path().apply {
      moveTo(len * 0.06f, -h * 0.65f)
      lineTo(-len * 0.10f, -h * 1.55f)
      lineTo(-len * 0.16f, -h * 0.55f)
      close()
    }
  drawPath(dorsal, body)

  val tail =
    Path().apply {
      moveTo(-len * 0.34f, 0f)
      lineTo(-len * 0.62f, -h * 1.25f + wag)
      lineTo(-len * 0.44f, wag * 0.4f)
      lineTo(-len * 0.56f, h * 0.85f + wag)
      close()
    }
  drawPath(tail, belly)

  val bodyPath =
    Path().apply {
      moveTo(len * 0.52f, len * 0.02f)
      cubicTo(len * 0.24f, -h * 1.15f, -len * 0.18f, -h * 0.78f, -len * 0.38f, 0f)
      cubicTo(-len * 0.16f, h * 0.75f, len * 0.24f, h * 0.92f, len * 0.52f, len * 0.02f)
      close()
    }
  drawPath(bodyPath, Brush.verticalGradient(listOf(body, belly), -h, h))

  if (!silhouette) {
    drawLine(
      color = accent.copy(alpha = 0.65f),
      start = Offset(-len * 0.04f, -h * 0.2f),
      end = Offset(len * 0.2f, -h * 0.2f),
      strokeWidth = (len * 0.03f).coerceAtLeast(1.5f),
      cap = StrokeCap.Round,
    )
  }
}

private fun DrawScope.drawLanternFish(
  len: Float,
  wag: Float,
  body: Color,
  belly: Color,
  accent: Color,
  silhouette: Boolean,
) {
  drawRoundFish(len * 0.92f, wag, body, belly, accent, silhouette)
  if (!silhouette) {
    // Esca / glowing lure filament
    val stalk =
      Path().apply {
        moveTo(len * 0.24f, -len * 0.18f)
        quadraticTo(len * 0.45f, -len * 0.36f, len * 0.54f, -len * 0.12f)
      }
    drawPath(
      path = stalk,
      color = accent.copy(alpha = 0.8f),
      style = androidx.compose.ui.graphics.drawscope.Stroke(width = (len * 0.025f).coerceAtLeast(1.4f)),
    )
    drawCircle(color = accent, radius = (len * 0.055f).coerceAtLeast(2.5f), center = Offset(len * 0.54f, -len * 0.12f))
    // Photophore dots
    for (i in 0..3) {
      drawCircle(
        color = accent.copy(alpha = 0.9f),
        radius = (len * 0.022f).coerceAtLeast(1.3f),
        center = Offset(len * (0.08f - i * 0.1f), len * 0.14f),
      )
    }
  }
}

private fun DrawScope.drawRayFish(
  len: Float,
  swimPhase: Float,
  body: Color,
  belly: Color,
  accent: Color,
  silhouette: Boolean,
) {
  val flap = sin(swimPhase) * len * 0.08f
  val wingPath =
    Path().apply {
      moveTo(len * 0.40f, 0f)
      quadraticTo(len * 0.05f, -len * 0.42f + flap, -len * 0.22f, 0f)
      quadraticTo(len * 0.05f, len * 0.42f - flap, len * 0.40f, 0f)
      close()
    }
  drawPath(wingPath, Brush.verticalGradient(listOf(body, belly), -len * 0.35f, len * 0.35f))

  // Slender whip tail
  drawLine(
    color = belly,
    start = Offset(-len * 0.20f, 0f),
    end = Offset(-len * 0.62f, flap * 0.5f),
    strokeWidth = (len * 0.045f).coerceAtLeast(1.8f),
    cap = StrokeCap.Round,
  )

  if (!silhouette) {
    drawCircle(color = accent.copy(alpha = 0.6f), radius = len * 0.03f, center = Offset(len * 0.05f, -len * 0.11f))
    drawCircle(color = accent.copy(alpha = 0.6f), radius = len * 0.025f, center = Offset(-len * 0.04f, len * 0.09f))
  }
}

private fun DrawScope.drawWhaleFish(
  len: Float,
  wag: Float,
  body: Color,
  belly: Color,
  accent: Color,
  silhouette: Boolean,
) {
  val h = len * 0.28f
  val tail =
    Path().apply {
      moveTo(-len * 0.36f, 0f)
      lineTo(-len * 0.62f, -h * 0.95f + wag)
      quadraticTo(-len * 0.50f, wag * 0.4f, -len * 0.62f, h * 0.95f + wag)
      close()
    }
  drawPath(tail, belly)

  val bodyPath =
    Path().apply {
      moveTo(len * 0.48f, h * 0.12f)
      cubicTo(len * 0.35f, -h * 1.15f, -len * 0.12f, -h * 0.9f, -len * 0.40f, 0f)
      cubicTo(-len * 0.14f, h * 0.85f, len * 0.32f, h * 1.05f, len * 0.48f, h * 0.12f)
      close()
    }
  drawPath(bodyPath, Brush.verticalGradient(listOf(body, belly), -h, h))

  if (!silhouette) {
    // Starlight spots on gentle whale back
    for (i in 0..4) {
      drawCircle(
        color = accent.copy(alpha = 0.78f),
        radius = (len * 0.022f).coerceAtLeast(1.4f),
        center = Offset(len * (0.20f - i * 0.11f), -h * (0.35f - i * 0.05f)),
      )
    }
  }
}
