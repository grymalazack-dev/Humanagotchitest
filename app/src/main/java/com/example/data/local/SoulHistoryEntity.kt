package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.MemorialRecord

/**
 * Room entity representing an entry in the Soul History / Memorial Hall.
 */
@Entity(tableName = "soul_history")
data class SoulHistoryEntity(
    @PrimaryKey
    val soulId: String,
    val name: String,
    val occupation: String,
    val age: Int,
    val survivedSeconds: Long,
    val outcomeStatus: String,
    val timestamp: Long = System.currentTimeMillis(),
    val finalQuote: String
) {
    fun toMemorialRecord(): MemorialRecord {
        return MemorialRecord(
            soulId = soulId,
            name = name,
            occupation = occupation,
            age = age,
            survivedSeconds = survivedSeconds,
            outcomeStatus = outcomeStatus,
            timestamp = timestamp,
            finalQuote = finalQuote
        )
    }
}

fun MemorialRecord.toHistoryEntity(): SoulHistoryEntity {
    return SoulHistoryEntity(
        soulId = soulId,
        name = name,
        occupation = occupation,
        age = age,
        survivedSeconds = survivedSeconds,
        outcomeStatus = outcomeStatus,
        timestamp = timestamp,
        finalQuote = finalQuote
    )
}
