package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fish_collection")
data class CaughtFishEntity(
  @PrimaryKey val speciesId: String,
  val catchCount: Int,
  val bestWeightKg: Float,
  val bestLengthCm: Float,
  val firstCaughtAtMs: Long,
)

@Entity(tableName = "aquarium_fish")
data class AquariumFishEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val speciesId: String,
  val weightKg: Float,
  val coinsPerMinute: Int,
  val addedAtMs: Long,
)
