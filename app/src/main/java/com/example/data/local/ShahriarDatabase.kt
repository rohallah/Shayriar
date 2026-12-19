package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PoemEntity::class, BeitEntity::class, DownloadEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ShahriarDatabase : RoomDatabase() {
    abstract fun poemDao(): PoemDao
    abstract fun beitDao(): BeitDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        @Volatile
        private var INSTANCE: ShahriarDatabase? = null

        fun getInstance(context: Context): ShahriarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShahriarDatabase::class.java,
                    "ostad_shahriar.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
