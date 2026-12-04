package com.example.ui.simulation

import androidx.compose.ui.graphics.Color
import com.example.data.catalog.FishCatalog
import com.example.domain.model.BaitType
import com.example.domain.model.DayPhase
import com.example.domain.model.FishRarity
import com.example.domain.model.FishSpecies
import com.example.domain.model.TimePreference
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class FishingPhase {
  IDLE,
  CHARGING_CAST,
  CASTING_FLIGHT,
  SINKING,
  WAITING_BITE,
  BITE_ALERT,
  REELING,
  CATCH_RESULT,
  LINE_SNAPPED,
}

data class AmbientFish(
  val uid: Int,
  val species: FishSpecies,
  val xNorm: Float, // -0.2f .. 1.2f across viewport width
  val depthMeters: Float,
  val speedNormPerSec: Float,
  val facingRight: Boolean,
  val swimPhase: Float,
  val sizeScale: Float,
  val interestedInHook: Boolean = false,
)

data class WaterRipple(
  val xNorm: Float,
  val yOffsetPx: Float = 0f,
  val progress: Float, // 0f..1f
  val maxRadiusDp: Float = 34f,
)

data class BubbleParticle(
  val xNorm: Float,
  val depthFraction: Float,
  val radiusDp: Float,
  val speed: Float,
)

data class SkyPalette(
  val phase: DayPhase,
  val topColor: Color,
  val midColor: Color,
  val horizonColor: Color,
  val celestialColor: Color,
  val celestialProgressY: Float, // 0 = high sky, 1 = horizon
  val isNightStarsVisible: Float, // 0f..1f
  val waterTintOverlay: Color,
)

object DayNightInterpolator {

  fun phaseFor(progress: Float): DayPhase {
    val p = ((progress % 1f) + 1f) % 1f
    return when {
      p < 0.18f -> DayPhase.DAWN
      p < 0.44f -> DayPhase.DAY
      p < 0.62f -> DayPhase.SUNSET
      p < 0.76f -> DayPhase.DUSK
      else -> DayPhase.NIGHT
    }
  }

  fun timePreferenceFor(progress: Float): TimePreference {
    return when (phaseFor(progress)) {
      DayPhase.DAWN, DayPhase.DAY -> TimePreference.DAY
      DayPhase.SUNSET, DayPhase.DUSK -> TimePreference.SUNSET
      DayPhase.NIGHT -> TimePreference.NIGHT
    }
  }

  fun paletteFor(progress: Float): SkyPalette {
    val p = ((progress % 1f) + 1f) % 1f

    // Keyframes around the 24h cycle:
    // 0.00 = Dawn, 0.30 = Noon, 0.54 = Golden Sunset, 0.68 = Dusk, 0.85 = Midnight
    data class Keyframe(
      val t: Float,
      val top: Color,
      val mid: Color,
      val horizon: Color,
      val celestial: Color,
      val stars: Float,
      val tint: Color,
    )

    val keyframes =
      listOf(
        Keyframe(
          t = 0.00f,
          top = Color(0xFF2B2D42),
          mid = Color(0xFF9B6A83),
          horizon = Color(0xFFF6BD60),
          celestial = Color(0xFFFFD166),
          stars = 0.15f,
          tint = Color(0x22F6BD60),
        ),
        Keyframe(
          t = 0.28f,
          top = Color(0xFF3A7CA5),
          mid = Color(0xFF6BA8C9),
          horizon = Color(0xFFB8E0D2),
          celestial = Color(0xFFFFF3B0),
          stars = 0.0f,
          tint = Color(0x14A8DADC),
        ),
        Keyframe(
          t = 0.52f,
          top = Color(0xFF2D264B),
          mid = Color(0xFFD46A5E),
          horizon = Color(0xFFF4A261),
          celestial = Color(0xFFFFCF7D),
          stars = 0.08f,
          tint = Color(0x2AF4A261),
        ),
        Keyframe(
          t = 0.68f,
          top = Color(0xFF1A1833),
          mid = Color(0xFF5D3A6A),
          horizon = Color(0xFFC96868),
          celestial = Color(0xFFE07A5F),
          stars = 0.45f,
          tint = Color(0x331D1E3A),
        ),
        Keyframe(
          t = 0.84f,
          top = Color(0xFF070B19),
          mid = Color(0xFF111D38),
          horizon = Color(0xFF1E3254),
          celestial = Color(0xFFFAF3E0),
          stars = 1.0f,
          tint = Color(0x55040A16),
        ),
        Keyframe(
          t = 1.00f,
          top = Color(0xFF2B2D42),
          mid = Color(0xFF9B6A83),
          horizon = Color(0xFFF6BD60),
          celestial = Color(0xFFFFD166),
          stars = 0.15f,
          tint = Color(0x22F6BD60),
        ),
      )

    var prev = keyframes.first()
    var next = keyframes.last()
    for (i in 0 until keyframes.lastIndex) {
      if (p >= keyframes[i].t && p <= keyframes[i + 1].t) {
        prev = keyframes[i]
        next = keyframes[i + 1]
        break
      }
    }
    val span = (next.t - prev.t).coerceAtLeast(0.0001f)
    val frac = ((p - prev.t) / span).coerceIn(0f, 1f)

    // Sun/Moon arc: rises at 0.0, peaks at 0.28, sets at 0.65, moon peaks at 0.85
    val celestialY =
      if (p <= 0.66f) {
        val dayArc = (p / 0.66f) * PI.toFloat()
        1f - sin(dayArc) * 0.78f
      } else {
        val nightArc = ((p - 0.66f) / 0.34f) * PI.toFloat()
        1f - sin(nightArc) * 0.72f
      }

    return SkyPalette(
      phase = phaseFor(p),
      topColor = lerpColor(prev.top, next.top, frac),
      midColor = lerpColor(prev.mid, next.mid, frac),
      horizonColor = lerpColor(prev.horizon, next.horizon, frac),
      celestialColor = lerpColor(prev.celestial, next.celestial, frac),
      celestialProgressY = celestialY.coerceIn(0.14f, 0.92f),
      isNightStarsVisible = prev.stars + (next.stars - prev.stars) * frac,
      waterTintOverlay = lerpColor(prev.tint, next.tint, frac),
    )
  }

  private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val c = t.coerceIn(0f, 1f)
    return Color(
      red = a.red + (b.red - a.red) * c,
      green = a.green + (b.green - a.green) * c,
      blue = a.blue + (b.blue - a.blue) * c,
      alpha = a.alpha + (b.alpha - a.alpha) * c,
    )
  }
}

object FishSpawner {

  fun pickZoneFish(
    zoneId: String,
    depthMeters: Float,
    dayProgress: Float,
    bait: BaitType,
    random: Random = Random.Default,
  ): FishSpecies {
    val zoneSpecies = FishCatalog.species.filter { it.zoneId == zoneId }
    if (zoneSpecies.isEmpty()) return FishCatalog.species.first()

    val currentTimePref = DayNightInterpolator.timePreferenceFor(dayProgress)
    val weighted =
      zoneSpecies.map { sp ->
        val depthCenter = (sp.minDepthM + sp.maxDepthM) * 0.5f
        val depthHalfSpan = ((sp.maxDepthM - sp.minDepthM) * 0.5f).coerceAtLeast(4f)
        val depthDist = kotlin.math.abs(depthMeters - depthCenter)
        val depthFactor =
          if (depthMeters in sp.minDepthM..sp.maxDepthM) 2.2f
          else (1.0f - (depthDist / (depthHalfSpan * 2.5f))).coerceAtLeast(0.15f)

        val rarityBase =
          when (sp.rarity) {
            FishRarity.COMMON -> 55f
            FishRarity.UNCOMMON -> 26f * bait.rarityMultiplier
            FishRarity.RARE -> 10f * bait.rarityMultiplier
            FishRarity.LEGENDARY -> 3.5f * bait.rarityMultiplier * bait.rarityMultiplier
          }

        val timeFactor =
          when {
            sp.timePreference == TimePreference.ANY -> 1.0f
            sp.timePreference == currentTimePref -> 2.1f * (if (currentTimePref == TimePreference.NIGHT) bait.nightBonus else 1f)
            else -> 0.42f
          }

        sp to (rarityBase * depthFactor * timeFactor).coerceAtLeast(0.5f)
      }

    val totalWeight = weighted.sumOf { it.second.toDouble() }.toFloat()
    var roll = random.nextFloat() * totalWeight
    for ((sp, w) in weighted) {
      roll -= w
      if (roll <= 0f) return sp
    }
    return weighted.last().first
  }

  fun createAmbientSchool(
    zoneId: String,
    dayProgress: Float,
    count: Int = 10,
    random: Random = Random.Default,
  ): List<AmbientFish> {
    val zone = FishCatalog.findZone(zoneId)
    return List(count) { index ->
      val depth = 2f + random.nextFloat() * (zone.maxDepthM - 3f)
      val species = pickZoneFish(zoneId, depth, dayProgress, BaitType.BASIC_WORM, random)
      val right = random.nextBoolean()
      val sizeScale =
        when (species.shape) {
          com.example.domain.model.FishShape.WHALE -> 1.45f
          com.example.domain.model.FishShape.SHARK,
          com.example.domain.model.FishShape.RAY -> 1.18f
          com.example.domain.model.FishShape.EEL -> 1.1f
          else -> 0.78f + random.nextFloat() * 0.34f
        }
      AmbientFish(
        uid = index + 1,
        species = species,
        xNorm = random.nextFloat(),
        depthMeters = depth,
        speedNormPerSec = (0.045f + random.nextFloat() * 0.065f) * (if (right) 1f else -1f),
        facingRight = right,
        swimPhase = random.nextFloat() * (2f * PI.toFloat()),
        sizeScale = sizeScale,
      )
    }
  }
}

fun formatTimeClock(dayProgress: Float): String {
  val totalMinutes = (((dayProgress % 1f) + 1f) % 1f * 24f * 60f).toInt()
  // Offset so 0.0 = 06:00 AM, 0.52 = ~18:30 Sunset
  val shiftedMinutes = (totalMinutes + 6 * 60) % (24 * 60)
  val hour = shiftedMinutes / 60
  val minute = (shiftedMinutes % 60 / 10) * 10
  val amPm = if (hour < 12) "AM" else "PM"
  val h12 = when {
    hour == 0 -> 12
    hour > 12 -> hour - 12
    else -> hour
  }
  return "%d:%02d %s".format(h12, minute, amPm)
}

fun waveOffsetAt(xNorm: Float, waveTime: Float, amplitude: Float): Float {
  return (sin(xNorm * 8.5f + waveTime * 1.9f) * 0.6f +
    cos(xNorm * 14f - waveTime * 1.25f) * 0.4f) * amplitude
}
