package com.example.ourdraft.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Database SQLite utama OurDraft. Data tetap tersimpan aman saat aplikasi ditutup.
 */
@Database(
    entities = [NoteEntity::class],
    version = 3,
    exportSchema = false
)
abstract class OurDraftDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile
        private var INSTANCE: OurDraftDatabase? = null

        fun getInstance(context: Context): OurDraftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OurDraftDatabase::class.java,
                    "ourdraft.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
