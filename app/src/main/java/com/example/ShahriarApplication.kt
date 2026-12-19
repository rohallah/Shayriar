package com.example

import android.app.Application
import com.example.audio.ShahriarAudioController
import com.example.data.local.ShahriarDatabase
import com.example.data.local.UserPreferences
import com.example.data.repository.ShahriarRepository

class ShahriarApplication : Application() {
    val database: ShahriarDatabase by lazy { ShahriarDatabase.getInstance(this) }
    val repository: ShahriarRepository by lazy { ShahriarRepository(this, database) }
    val preferences: UserPreferences by lazy { UserPreferences(this) }
    val audioController: ShahriarAudioController by lazy { ShahriarAudioController(this) }
}
