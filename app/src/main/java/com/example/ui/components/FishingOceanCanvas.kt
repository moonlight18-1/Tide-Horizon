package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.domain.model.PlayerProgress
import com.example.domain.model.SeaZone
import com.example.ui.simulation.DayNightInterpolator
import com.example.ui.simulation.FishingPhase
import com.example.ui.simulation.SkyPalette
import com.example.ui.simulation.waveOffsetAt
import com.example.ui.viewmodel.FishingSimState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FishingOceanCanvas(
  sim: FishingSimState,
  progress: PlayerProgress,
  zone: SeaZone,
  onBoatDrag: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val sky = DayNightInterpolator.paletteFor(progress.dayTimeProgress)

  Canvas(
    modifier =
      modifier.pointerInput(Unit) {
        detectHorizontalDragGestures { change, dragAmount ->
          change.consume()
          if (size.width > 0) {
            onBoatDrag(dragAmount / size.width.toFloat())
          }
        }
      }
  ) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.34f

    // 1. Sky Gradient
    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(sky.topColor, sky.midColor, sky.horizonColor),
          startY = 0f,
          endY = horizonY,
        ),
      size = Size(w, horizonY + 8f),
    )

    // 2. Twinkling Stars (visible dusk & night)
    if (sky.isNightStarsVisible > 0.02f) {
      drawStars(w, horizonY, sky.isNightStarsVisible, sim.waveTime)
    }

    // 3. Sun or Moon
    val celestialX = w * 0.72f
    val celestialY = horizonY * sky.celestialProgressY
    val celestialRadius = w * 0.09f
    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              sky.celestialColor.copy(alpha = 0.5f),
              sky.celestialColor.copy(alpha = 0.14f),
              Color.Transparent,
            ),
          center = Offset(celestialX, celestialY),
          radius = celestialRadius * 2.5f,
        ),
      radius = celestialRadius * 2.5f,
      center = Offset(celestialX, celestialY),
    )
    drawCircle(
      color = sky.celestialColor,
      radius = celestialRadius,
      center = Offset(celestialX, celestialY),
    )

    // 4. Distant Parallax Island Silhouettes
    drawDistantIslands(w, horizonY, sim.worldOffset, zone.islandSilhouetteColor)

    // 5. Underwater Gradient
    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(zone.waterSurfaceColor, zone.waterDeepColor),
          startY = horizonY,
          endY = h,
        ),
      topLeft = Offset(0f, horizonY),
      size = Size(w, h - horizonY),
    )

    // Subtle day/night tint overlay on water
    drawRect(
      color = sky.waterTintOverlay,
      topLeft = Offset(0f, horizonY),
      size = Size(w, h - horizonY),
    )

    // Soft sun/moon shimmer on surface
    for (i in 0..7) {
      val shimmerY = horizonY + 12f + i * 16f
      val shimmerW = w * (0.20f - i * 0.018f)
      val sway = sin(sim.waveTime * 2f + i) * 10f
      drawLine(
        color = sky.celestialColor.copy(alpha = (0.28f - i * 0.03f).coerceAtLeast(0.04f)),
        start = Offset(celestialX - shimmerW * 0.5f + sway, shimmerY),
        end = Offset(celestialX + shimmerW * 0.5f + sway, shimmerY),
        strokeWidth = 3f,
        cap = StrokeCap.Round,
      )
    }

    // 6. Seafloor Coral / Kelp Silhouettes
    drawSeafloorSilhouettes(w, h, sim.waveTime, zone.waterDeepColor)

    // 7. Ambient Bubbles
    sim.bubbles.forEach { b ->
      val bx = b.xNorm * w
      val by = horizonY + 24f + b.depthFraction * (h - horizonY - 36f)
      drawCircle(
        color = Color.White.copy(alpha = 0.16f),
        radius = b.radiusDp.dp.toPx(),
        center = Offset(bx, by),
      )
    }

    // 8. Ambient & Curious Fish Swimming
    val maxViewDepth = zone.maxDepthM.coerceAtLeast(25f)
    val waterSpanY = (h - horizonY - 56f).coerceAtLeast(100f)
    sim.ambientFish.forEach { fish ->
      val fx = fish.xNorm * w
      val depthNorm = (fish.depthMeters / maxViewDepth).coerceIn(0.05f, 0.94f)
      val fy = horizonY + 26f + depthNorm * waterSpanY
      val lengthPx = (34f * fish.sizeScale).dp.toPx()
      drawStyledFish(
        species = fish.species,
        center = Offset(fx, fy),
        lengthPx = lengthPx,
        facingRight = fish.facingRight,
        swimPhase = fish.swimPhase,
        alpha = if (fish.interestedInHook) 0.96f else 0.78f,
      )
    }

    // 9. Ocean Wave Surface Crest
    drawSurfaceWaves(w, horizonY, sim.waveTime, zone.waterSurfaceColor, sky)

    // 10. Boat & Angler Silhouette
    val boatX = sim.boatXNorm * w
    val boatWaveY = waveOffsetAt(sim.boatXNorm, sim.waveTime, 6.dp.toPx())
    val boatSlope =
      waveOffsetAt(sim.boatXNorm + 0.03f, sim.waveTime, 6.dp.toPx()) -
        waveOffsetAt(sim.boatXNorm - 0.03f, sim.waveTime, 6.dp.toPx())
    val boatTiltDeg = (boatSlope * 0.65f).coerceIn(-6f, 6f)
    val boatY = horizonY + boatWaveY

    val rodTip =
      drawBoatAndAngler(
        boatCenter = Offset(boatX, boatY),
        tiltDeg = boatTiltDeg,
        boatLevel = progress.boatLevel,
        tension = sim.lineTension,
        isNight = sky.isNightStarsVisible > 0.35f,
      )

    // 11. Fishing Line, Bobber & Hook
    drawFishingLineAndHook(
      sim = sim,
      rodTip = rodTip,
      w = w,
      horizonY = horizonY,
      waterSpanY = waterSpanY,
      maxViewDepth = maxViewDepth,
      baitTint = progress.selectedBait.tint,
    )

    // 12. Expanding Water Ripples
    sim.ripples.forEach { ripple ->
      val rx = ripple.xNorm * w
      val ry = horizonY + waveOffsetAt(ripple.xNorm, sim.waveTime, 6.dp.toPx()) + ripple.yOffsetPx
      val radius = ripple.maxRadiusDp.dp.toPx() * ripple.progress
      drawOval(
        color = Color(0xFFFAF3E0).copy(alpha = (1f - ripple.progress) * 0.55f),
        topLeft = Offset(rx - radius, ry - radius * 0.28f),
        size = Size(radius * 2f, radius * 0.56f),
        style = Stroke(width = 2.dp.toPx()),
      )
    }
  }
}

private fun DrawScope.drawStars(w: Float, horizonY: Float, visibility: Float, time: Float) {
  val starCoords =
    listOf(
      0.08f to 0.14f,
      0.16f to 0.32f,
      0.24f to 0.18f,
      0.33f to 0.42f,
      0.41f to 0.12f,
      0.49f to 0.28f,
      0.56f to 0.15f,
      0.64f to 0.38f,
      0.79f to 0.16f,
      0.88f to 0.29f,
      0.94f to 0.11f,
      0.12f to 0.55f,
      0.53f to 0.52f,
      0.86f to 0.58f,
    )
  starCoords.forEachIndexed { idx, (sx, sy) ->
    val twinkle = 0.55f + 0.45f * sin(time * 2.1f + idx * 1.7f)
    drawCircle(
      color = Color(0xFFFAF3E0).copy(alpha = visibility * twinkle * 0.85f),
      radius = (1.2f + (idx % 3) * 0.5f).dp.toPx(),
      center = Offset(sx * w, sy * horizonY * 0.85f),
    )
  }
}

private fun DrawScope.drawDistantIslands(
  w: Float,
  horizonY: Float,
  worldOffset: Float,
  color: Color,
) {
  val shift = ((worldOffset * 80f) % w)
  val path =
    Path().apply {
      moveTo(-w, horizonY + 4f)
      for (rep in -1..1) {
        val base = rep * w - shift
        lineTo(base + w * 0.05f, horizonY - 12.dp.toPx())
        quadraticTo(base + w * 0.18f, horizonY - 46.dp.toPx(), base + w * 0.36f, horizonY - 8.dp.toPx())
        quadraticTo(base + w * 0.54f, horizonY - 26.dp.toPx(), base + w * 0.72f, horizonY - 4.dp.toPx())
        quadraticTo(base + w * 0.88f, horizonY - 34.dp.toPx(), base + w * 1.0f, horizonY + 4f)
      }
      lineTo(w * 2f, horizonY + 12f)
      close()
    }
  drawPath(path, color = color.copy(alpha = 0.72f))
}

private fun DrawScope.drawSurfaceWaves(
  w: Float,
  horizonY: Float,
  waveTime: Float,
  surfaceColor: Color,
  sky: SkyPalette,
) {
  val amp = 5.5.dp.toPx()
  val crestPath =
    Path().apply {
      moveTo(0f, horizonY + 18f)
      val steps = 36
      for (i in 0..steps) {
        val xNorm = i / steps.toFloat()
        val y = horizonY + waveOffsetAt(xNorm, waveTime, amp)
        lineTo(xNorm * w, y)
      }
      lineTo(w, horizonY + 26f)
      close()
    }
  drawPath(crestPath, color = surfaceColor.copy(alpha = 0.88f))

  val foamPath =
    Path().apply {
      val steps = 36
      for (i in 0..steps) {
        val xNorm = i / steps.toFloat()
        val y = horizonY + waveOffsetAt(xNorm, waveTime, amp)
        if (i == 0) moveTo(0f, y) else lineTo(xNorm * w, y)
      }
    }
  drawPath(
    path = foamPath,
    color = sky.horizonColor.copy(alpha = 0.45f),
    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
  )
}

private fun DrawScope.drawSeafloorSilhouettes(
  w: Float,
  h: Float,
  waveTime: Float,
  deepColor: Color,
) {
  val floorColor =
    Color(
      red = (deepColor.red * 0.55f).coerceAtLeast(0.01f),
      green = (deepColor.green * 0.55f).coerceAtLeast(0.02f),
      blue = (deepColor.blue * 0.7f).coerceAtLeast(0.04f),
      alpha = 0.9f,
    )
  val floorPath =
    Path().apply {
      moveTo(0f, h)
      lineTo(0f, h - 22.dp.toPx())
      quadraticTo(w * 0.25f, h - 38.dp.toPx(), w * 0.52f, h - 18.dp.toPx())
      quadraticTo(w * 0.78f, h - 42.dp.toPx(), w, h - 24.dp.toPx())
      lineTo(w, h)
      close()
    }
  drawPath(floorPath, floorColor)

  // Gentle swaying kelp fronds
  val kelpXs = listOf(0.12f, 0.16f, 0.78f, 0.83f, 0.87f)
  kelpXs.forEachIndexed { idx, kx ->
    val baseX = kx * w
    val sway = sin(waveTime * 1.4f + idx) * 8.dp.toPx()
    val kelp =
      Path().apply {
        moveTo(baseX, h - 14.dp.toPx())
        quadraticTo(baseX + sway * 0.5f, h - 44.dp.toPx(), baseX + sway, h - (62 + (idx % 3) * 14).dp.toPx())
      }
    drawPath(kelp, color = floorColor, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
  }
}

private fun DrawScope.drawBoatAndAngler(
  boatCenter: Offset,
  tiltDeg: Float,
  boatLevel: Int,
  tension: Float,
  isNight: Boolean,
): Offset {
  val scale = 1f + (boatLevel - 1) * 0.1f
  val hullHalfW = 36.dp.toPx() * scale
  val hullH = 14.dp.toPx() * scale
  val silhouette = Color(0xFF131926)
  val woodAccent = Color(0xFF2B354B)

  var rodTipWorld = boatCenter

  withTransform({
    translate(boatCenter.x, boatCenter.y)
    rotate(tiltDeg, pivot = Offset.Zero)
  }) {
    // Boat cabin for boatLevel >= 3
    if (boatLevel >= 3) {
      drawRoundRect(
        color = woodAccent,
        topLeft = Offset(-hullHalfW * 0.55f, -hullH * 1.9f),
        size = Size(hullHalfW * 0.72f, hullH * 1.3f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
      )
      drawRect(
        color = if (isNight) Color(0xFFF4A261) else Color(0xFF8ECAE6).copy(alpha = 0.65f),
        topLeft = Offset(-hullHalfW * 0.40f, -hullH * 1.6f),
        size = Size(hullHalfW * 0.35f, hullH * 0.55f),
      )
    }

    // Hull silhouette
    val hull =
      Path().apply {
        moveTo(-hullHalfW, -hullH * 0.6f)
        lineTo(hullHalfW * 1.05f, -hullH * 0.75f)
        quadraticTo(hullHalfW * 0.8f, hullH * 0.85f, hullHalfW * 0.35f, hullH * 0.9f)
        lineTo(-hullHalfW * 0.72f, hullH * 0.85f)
        quadraticTo(-hullHalfW * 0.95f, hullH * 0.3f, -hullHalfW, -hullH * 0.6f)
        close()
      }
    drawPath(hull, silhouette)

    // Warm boat lantern at night / dusk
    val lanternPos = Offset(-hullHalfW * 0.65f, -hullH * 1.35f)
    if (isNight || boatLevel >= 2) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0xFFF4A261).copy(alpha = if (isNight) 0.55f else 0.25f), Color.Transparent),
            center = lanternPos,
            radius = 22.dp.toPx(),
          ),
        radius = 22.dp.toPx(),
        center = lanternPos,
      )
      drawCircle(color = Color(0xFFFFD166), radius = 3.dp.toPx(), center = lanternPos)
    }

    // Seated Angler Silhouette
    val anglerX = hullHalfW * 0.15f
    val anglerBaseY = -hullH * 0.65f
    drawCircle(color = silhouette, radius = 5.5.dp.toPx(), center = Offset(anglerX, anglerBaseY - 21.dp.toPx()))
    // Cozy fisherman hat brim
    drawLine(
      color = silhouette,
      start = Offset(anglerX - 8.dp.toPx(), anglerBaseY - 24.dp.toPx()),
      end = Offset(anglerX + 9.dp.toPx(), anglerBaseY - 23.dp.toPx()),
      strokeWidth = 3.dp.toPx(),
      cap = StrokeCap.Round,
    )
    // Torso
    drawLine(
      color = silhouette,
      start = Offset(anglerX, anglerBaseY),
      end = Offset(anglerX + 2.dp.toPx(), anglerBaseY - 16.dp.toPx()),
      strokeWidth = 7.dp.toPx(),
      cap = StrokeCap.Round,
    )

    // Curved Fishing Rod flexing with lineTension
    val rodBase = Offset(anglerX + 5.dp.toPx(), anglerBaseY - 10.dp.toPx())
    val bend = tension * 18.dp.toPx()
    val tipLocal = Offset(anglerX + 44.dp.toPx(), anglerBaseY - 46.dp.toPx() + bend)
    val rodPath =
      Path().apply {
        moveTo(rodBase.x, rodBase.y)
        quadraticTo(anglerX + 26.dp.toPx(), anglerBaseY - 44.dp.toPx(), tipLocal.x, tipLocal.y)
      }
    drawPath(rodPath, color = Color(0xFF1F273B), style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))

    val rad = tiltDeg * (PI / 180.0)
    val cosR = cos(rad).toFloat()
    val sinR = sin(rad).toFloat()
    rodTipWorld =
      Offset(
        x = boatCenter.x + (tipLocal.x * cosR - tipLocal.y * sinR),
        y = boatCenter.y + (tipLocal.x * sinR + tipLocal.y * cosR),
      )
  }

  return rodTipWorld
}

private fun DrawScope.drawFishingLineAndHook(
  sim: FishingSimState,
  rodTip: Offset,
  w: Float,
  horizonY: Float,
  waterSpanY: Float,
  maxViewDepth: Float,
  baitTint: Color,
) {
  if (sim.phase == FishingPhase.IDLE || sim.phase == FishingPhase.CHARGING_CAST) {
    // Idle hanging line just above water
    val hang = Offset(rodTip.x + 2.dp.toPx(), rodTip.y + 18.dp.toPx())
    drawLine(
      color = Color(0xFFFAF3E0).copy(alpha = 0.65f),
      start = rodTip,
      end = hang,
      strokeWidth = 1.4.dp.toPx(),
    )
    drawCircle(color = baitTint, radius = 3.dp.toPx(), center = hang)
    return
  }

  if (sim.phase == FishingPhase.CASTING_FLIGHT) {
    val t = sim.flightProgress.coerceIn(0f, 1f)
    val targetX = sim.hookXNorm * w
    val targetY = horizonY + waveOffsetAt(sim.hookXNorm, sim.waveTime, 5.5.dp.toPx())
    val arcX = rodTip.x + (targetX - rodTip.x) * t
    val arcLift = sin(t * PI.toFloat()) * 64.dp.toPx()
    val arcY = rodTip.y + (targetY - rodTip.y) * t - arcLift

    val linePath =
      Path().apply {
        moveTo(rodTip.x, rodTip.y)
        quadraticTo((rodTip.x + arcX) * 0.5f, minOf(rodTip.y, arcY) - 24.dp.toPx(), arcX, arcY)
      }
    drawPath(linePath, color = Color(0xFFFAF3E0).copy(alpha = 0.7f), style = Stroke(width = 1.3.dp.toPx()))
    drawCircle(color = Color(0xFFE76F51), radius = 4.5.dp.toPx(), center = Offset(arcX, arcY))
    return
  }

  // Hook underwater
  val bobberX = sim.hookXNorm * w
  val surfaceY = horizonY + waveOffsetAt(sim.hookXNorm, sim.waveTime, 5.5.dp.toPx())
  val bobberPlunge = if (sim.phase == FishingPhase.BITE_ALERT) 9.dp.toPx() else 0f
  val bobberPos = Offset(bobberX, surfaceY + bobberPlunge)

  val depthNorm = (sim.hookDepthM / maxViewDepth).coerceIn(0f, 0.96f)
  val hookY = surfaceY + depthNorm * waterSpanY
  val hookPos = Offset(bobberX, hookY)

  val lineColor =
    when {
      sim.lineTension > 0.82f -> Color(0xFFEF476F)
      sim.lineTension > 0.55f -> Color(0xFFF4A261)
      else -> Color(0xFFFAF3E0).copy(alpha = 0.72f)
    }

  // Above-water line from rod tip to bobber
  val slackDip = if (sim.isReelingHeld || sim.phase == FishingPhase.REELING) 6.dp.toPx() else 18.dp.toPx()
  val abovePath =
    Path().apply {
      moveTo(rodTip.x, rodTip.y)
      quadraticTo((rodTip.x + bobberPos.x) * 0.5f, maxOf(rodTip.y, bobberPos.y) + slackDip, bobberPos.x, bobberPos.y)
    }
  drawPath(abovePath, color = lineColor, style = Stroke(width = 1.5.dp.toPx()))

  // Underwater line from bobber to hook
  drawLine(
    color = lineColor.copy(alpha = 0.7f),
    start = bobberPos,
    end = hookPos,
    strokeWidth = 1.4.dp.toPx(),
  )

  // Red & Cream Bobber
  drawCircle(color = Color(0xFFFAF3E0), radius = 5.dp.toPx(), center = bobberPos)
  drawCircle(color = Color(0xFFE76F51), radius = 5.dp.toPx(), center = Offset(bobberPos.x, bobberPos.y - 2.dp.toPx()))

  // Bait/Lure glow underwater
  drawCircle(
    color = baitTint.copy(alpha = 0.3f),
    radius = 10.dp.toPx(),
    center = hookPos,
  )
  drawCircle(color = baitTint, radius = 3.5.dp.toPx(), center = hookPos)

  // If hooked & reeling, draw the hooked fish pulling on the hook!
  val hooked = sim.hookedFish
  if (hooked != null && (sim.phase == FishingPhase.REELING || sim.phase == FishingPhase.BITE_ALERT)) {
    val thrash = if (sim.isFishSurging) sin(sim.waveTime * 24f) * 8.dp.toPx() else 0f
    drawStyledFish(
      species = hooked,
      center = Offset(hookPos.x + 12.dp.toPx() + thrash, hookPos.y + 8.dp.toPx()),
      lengthPx = 42.dp.toPx(),
      facingRight = false,
      swimPhase = sim.waveTime * (if (sim.isFishSurging) 16f else 8f),
    )
  }
}
