package com.example.ourdraft

import android.app.Application
import com.example.ourdraft.data.local.AppPreferences
import com.example.ourdraft.data.local.OurDraftDatabase
import com.example.ourdraft.data.repository.NoteRepositoryImpl
import com.example.ourdraft.domain.repository.NoteRepository

/**
 * Application class sebagai penyedia dependensi ringan (Database, Preferensi & Repository).
 */
class OurDraftApplication : Application() {
    val database: OurDraftDatabase by lazy {
        OurDraftDatabase.getInstance(this)
    }

    val appPreferences: AppPreferences by lazy {
        AppPreferences(this)
    }

    val noteRepository: NoteRepository by lazy {
        NoteRepositoryImpl(database.noteDao())
    }
}
