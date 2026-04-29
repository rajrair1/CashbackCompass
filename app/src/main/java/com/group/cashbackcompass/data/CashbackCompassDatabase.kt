package com.group.cashbackcompass.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CardEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CashbackCompassDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao

    companion object {
        @Volatile
        private var INSTANCE: CashbackCompassDatabase? = null

        fun getDatabase(context: Context): CashbackCompassDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CashbackCompassDatabase::class.java,
                    "cashback_compass.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
