package com.example.domain.model

import androidx.compose.ui.graphics.Color

enum class BaitType(
  val id: String,
  val displayName: String,
  val description: String,
  val packPrice: Long,
  val packQuantity: Int,
  val rarityMultiplier: Float,
  val nightBonus: Float,
  val tint: Color,
) {
  BASIC_WORM(
    id = "basic_worm",
    displayName = "Tide Worm",
    description = "Reliable everyday bait for shallow and mid-water catches.",
    packPrice = 20L,
    packQuantity = 5,
    rarityMultiplier = 1.0f,
    nightBonus = 1.0f,
    tint = Color(0xFFE07A5F),
  ),
  GLOW_LURE(
    id = "glow_lure",
    displayName = "Luminous Lure",
    description = "Soft bioluminescent glow that attracts twilight and night species.",
    packPrice = 65L,
    packQuantity = 4,
    rarityMultiplier = 1.45f,
    nightBonus = 2.0f,
    tint = Color(0xFF4ECDC4),
  ),
  ROYAL_SHRIMP(
    id = "royal_shrimp",
    displayName = "Golden Krill",
    description = "Prized deep-sea bait favored by rare and legendary predators.",
    packPrice = 140L,
    packQuantity = 3,
    rarityMultiplier = 2.25f,
    nightBonus = 1.35f,
    tint = Color(0xFFF4A261),
  ),
}

enum class FishRarity(val label: String, val badgeColor: Color) {
  COMMON("Common", Color(0xFF94A3B8)),
  UNCOMMON("Uncommon", Color(0xFF4ECDC4)),
  RARE("Rare", Color(0xFFF4A261)),
  LEGENDARY("Legendary", Color(0xFFE9C46A)),
}

enum class TimePreference(val label: String) {
  ANY("All Hours"),
  DAY("Daytime"),
  SUNSET("Golden Hour"),
  NIGHT("Nighttime"),
}

enum class DayPhase(val label: String) {
  DAWN("Dawn"),
  DAY("Daylight"),
  SUNSET("Golden Hour"),
  DUSK("Twilight"),
  NIGHT("Starlight"),
}

enum class FishShape {
  SLIM,
  TROPICAL,
  ROUND,
  EEL,
  SHARK,
  LANTERN,
  RAY,
  WHALE,
}

data class FishSpecies(
  val id: String,
  val name: String,
  val zoneId: String,
  val rarity: FishRarity,
  val minDepthM: Float,
  val maxDepthM: Float,
  val baseCoins: Int,
  val aquariumCoinsPerMin: Int,
  val minWeightKg: Float,
  val maxWeightKg: Float,
  val minLengthCm: Float,
  val maxLengthCm: Float,
  val struggleStrength: Float, // 0.3f (gentle) to 1.45f (fierce)
  val timePreference: TimePreference,
  val shape: FishShape,
  val primaryColor: Color,
  val secondaryColor: Color,
  val accentColor: Color,
  val isBioluminescent: Boolean = false,
  val description: String,
)

data class SeaZone(
  val id: String,
  val name: String,
  val subtitle: String,
  val requiredBoatLevel: Int,
  val unlockCostCoins: Long,
  val maxDepthM: Float,
  val waterSurfaceColor: Color,
  val waterDeepColor: Color,
  val islandSilhouetteColor: Color,
)

data class RodTier(
  val level: Int,
  val name: String,
  val maxDepthM: Float,
  val tensionControl: Float, // higher = slower tension buildup
  val castDistanceBonus: Float,
  val upgradeCost: Long,
)

data class LineTier(
  val level: Int,
  val name: String,
  val maxDurability: Float,
  val reelSpeed: Float,
  val upgradeCost: Long,
)

data class BoatTier(
  val level: Int,
  val name: String,
  val description: String,
  val hullWidthScale: Float,
  val upgradeCost: Long,
)

data class PlayerProgress(
  val coins: Long = 150L,
  val rodLevel: Int = 1,
  val lineLevel: Int = 1,
  val boatLevel: Int = 1,
  val aquariumCapacity: Int = 6,
  val wormBaitCount: Int = 8,
  val glowBaitCount: Int = 1,
  val rareBaitCount: Int = 0,
  val selectedBait: BaitType = BaitType.BASIC_WORM,
  val currentZoneId: String = "golden_cove",
  val unlockedZoneIds: Set<String> = setOf("golden_cove"),
  val lastAquariumClaimMs: Long = 0L,
  val dayTimeProgress: Float = 0.52f, // 0..1 where 0.52 = golden sunset
  val totalFishCaught: Int = 0,
) {
  fun baitCount(type: BaitType): Int =
    when (type) {
      BaitType.BASIC_WORM -> wormBaitCount
      BaitType.GLOW_LURE -> glowBaitCount
      BaitType.ROYAL_SHRIMP -> rareBaitCount
    }
}

data class CaughtRecord(
  val speciesId: String,
  val catchCount: Int,
  val bestWeightKg: Float,
  val bestLengthCm: Float,
  val firstCaughtAtMs: Long,
)

data class AquariumFishItem(
  val id: Long,
  val speciesId: String,
  val weightKg: Float,
  val coinsPerMinute: Int,
  val addedAtMs: Long,
)

data class ActiveCatch(
  val species: FishSpecies,
  val weightKg: Float,
  val lengthCm: Float,
  val coinValue: Int,
  val isNewDiscovery: Boolean,
  val isNewRecord: Boolean,
)
