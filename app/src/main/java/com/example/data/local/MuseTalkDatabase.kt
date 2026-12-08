package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [BridgeJobEntity::class, BridgeLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MuseTalkDatabase : RoomDatabase() {
    abstract fun bridgeDao(): BridgeDao

    companion object {
        @Volatile
        private var INSTANCE: MuseTalkDatabase? = null

        fun getInstance(context: Context): MuseTalkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MuseTalkDatabase::class.java,
                    "musetalk_bridge.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
