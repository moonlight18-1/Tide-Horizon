package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FishingDao {
  @Query("SELECT * FROM fish_collection ORDER BY firstCaughtAtMs DESC")
  fun getAllCaughtFish(): Flow<List<CaughtFishEntity>>

  @Query("SELECT * FROM fish_collection WHERE speciesId = :speciesId LIMIT 1")
  suspend fun getCaughtById(speciesId: String): CaughtFishEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCaughtFish(entity: CaughtFishEntity)

  @Query("SELECT * FROM aquarium_fish ORDER BY addedAtMs DESC")
  fun getAllAquariumFish(): Flow<List<AquariumFishEntity>>

  @Query("SELECT COUNT(*) FROM aquarium_fish")
  suspend fun getAquariumCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAquariumFish(entity: AquariumFishEntity)

  @Query("DELETE FROM aquarium_fish WHERE id = :id")
  suspend fun deleteAquariumFishById(id: Long)
}
