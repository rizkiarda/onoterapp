package com.example.ourdraft

import android.app.Application
import com.example.ourdraft.data.local.OurDraftDatabase
import com.example.ourdraft.data.repository.NoteRepositoryImpl
import com.example.ourdraft.domain.repository.NoteRepository

/**
 * Application class sebagai penyedia dependensi ringan (Database & Repository).
 */
class OurDraftApplication : Application() {
    val database: OurDraftDatabase by lazy {
        OurDraftDatabase.getInstance(this)
    }

    val noteRepository: NoteRepository by lazy {
        NoteRepositoryImpl(database.noteDao())
    }
}
