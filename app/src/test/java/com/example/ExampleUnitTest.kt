package com.example

import com.example.data.catalog.FishCatalog
import com.example.domain.model.BaitType
import com.example.domain.model.DayPhase
import com.example.ui.simulation.DayNightInterpolator
import com.example.ui.simulation.FishSpawner
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun catalog_zones_and_species_are_valid() {
    val zoneIds = FishCatalog.zones.map { it.id }.toSet()
    assertEquals(4, zoneIds.size)
    assertEquals(24, FishCatalog.species.size)
    assertEquals(24, FishCatalog.species.map { it.id }.toSet().size)
    FishCatalog.species.forEach { sp ->
      assertTrue(sp.zoneId in zoneIds)
      assertTrue(sp.minDepthM < sp.maxDepthM)
      assertTrue(sp.baseCoins > 0)
    }
  }

  @Test
  fun day_night_cycle_covers_all_phases() {
    assertEquals(DayPhase.DAWN, DayNightInterpolator.phaseFor(0.05f))
    assertEquals(DayPhase.DAY, DayNightInterpolator.phaseFor(0.30f))
    assertEquals(DayPhase.SUNSET, DayNightInterpolator.phaseFor(0.52f))
    assertEquals(DayPhase.DUSK, DayNightInterpolator.phaseFor(0.68f))
    assertEquals(DayPhase.NIGHT, DayNightInterpolator.phaseFor(0.86f))
  }

  @Test
  fun spawner_picks_species_from_target_zone() {
    val picked = FishSpawner.pickZoneFish("coral_shallows", 25f, 0.52f, BaitType.GLOW_LURE, Random(42))
    assertEquals("coral_shallows", picked.zoneId)
  }
}
