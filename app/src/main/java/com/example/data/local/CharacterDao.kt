package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterDao {

    @Query("SELECT * FROM characters ORDER BY createdAt DESC")
    fun getAllCharactersFlow(): Flow<List<Character>>

    @Query("SELECT * FROM characters WHERE id = :id LIMIT 1")
    fun getCharacterByIdFlow(id: String): Flow<Character?>

    @Query("SELECT * FROM characters WHERE id = :id LIMIT 1")
    suspend fun getCharacterById(id: String): Character?

    @Query("SELECT * FROM characters WHERE isCurrentlyActive = 1 LIMIT 1")
    fun getActiveCharacterFlow(): Flow<Character?>

    @Query("SELECT * FROM characters WHERE isCurrentlyActive = 1 LIMIT 1")
    suspend fun getActiveCharacter(): Character?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(character: Character)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(characters: List<Character>)

    @Update
    suspend fun updateCharacter(character: Character)

    @Delete
    suspend fun deleteCharacter(character: Character)

    @Query("DELETE FROM characters WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE characters SET isCurrentlyActive = 0")
    suspend fun clearActiveStatus()

    @Transaction
    suspend fun setActiveCharacter(id: String) {
        clearActiveStatus()
        setActiveStatus(id)
    }

    @Query("UPDATE characters SET isCurrentlyActive = 1 WHERE id = :id")
    suspend fun setActiveStatus(id: String)

    @Query("SELECT COUNT(*) FROM characters")
    suspend fun getCharacterCount(): Int
}
