package com.example.data

import android.content.Context
import com.example.data.local.HumanagotchiDatabase
import com.example.data.repository.SoulRepository
import com.example.model.MemorialRecord
import kotlinx.coroutines.runBlocking

/**
 * Backward-compatible helper for memorial records backed by Room database.
 */
class MemorialStorage(context: Context) {
    private val db = HumanagotchiDatabase.getDatabase(context)
    private val repository = SoulRepository(
        db.activeSoulDao(),
        db.soulHistoryDao(),
        db.characterDao(),
        db.humanDao()
    )

    fun getRecords(): List<MemorialRecord> = runBlocking {
        repository.getAllHistory()
    }

    fun saveRecord(record: MemorialRecord) = runBlocking {
        repository.saveMemorial(record)
    }
}
