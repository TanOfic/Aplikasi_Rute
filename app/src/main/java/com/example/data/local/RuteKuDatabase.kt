package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [TripRouteEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class RuteKuDatabase : RoomDatabase() {
    abstract fun tripRouteDao(): TripRouteDao

    companion object {
        @Volatile
        private var INSTANCE: RuteKuDatabase? = null

        fun getInstance(context: Context): RuteKuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RuteKuDatabase::class.java,
                    "ruteku_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
