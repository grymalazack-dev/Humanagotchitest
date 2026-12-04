package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ActiveSoulDao {

    @Query("SELECT * FROM active_soul WHERE slotId = :slotId LIMIT 1")
    fun getActiveSoulFlow(slotId: String = ActiveSoulEntity.PRIMARY_SLOT_ID): Flow<ActiveSoulEntity?>

    @Query("SELECT * FROM active_soul WHERE slotId = :slotId LIMIT 1")
    suspend fun getActiveSoul(slotId: String = ActiveSoulEntity.PRIMARY_SLOT_ID): ActiveSoulEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(entity: ActiveSoulEntity)

    @Query("DELETE FROM active_soul WHERE slotId = :slotId")
    suspend fun clearActiveSoul(slotId: String = ActiveSoulEntity.PRIMARY_SLOT_ID)
}
