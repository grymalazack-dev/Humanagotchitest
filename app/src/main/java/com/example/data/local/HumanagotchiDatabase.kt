package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        Human::class,
        Character::class,
        ActiveSoulEntity::class,
        SoulHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(SoulConverters::class)
abstract class HumanagotchiDatabase : RoomDatabase() {

    abstract fun humanDao(): HumanDao
    abstract fun characterDao(): CharacterDao
    abstract fun activeSoulDao(): ActiveSoulDao
    abstract fun soulHistoryDao(): SoulHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: HumanagotchiDatabase? = null

        fun getDatabase(context: Context): HumanagotchiDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HumanagotchiDatabase::class.java,
                    "humanagotchi_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

typealias AppDatabase = HumanagotchiDatabase

