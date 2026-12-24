package com.milista.app

import android.app.Application
import com.milista.app.data.db.AppDatabase
import com.milista.app.data.preferences.AppPreferences
import com.milista.app.data.repository.MiListaRepository
import com.milista.app.data.storage.InternalStorageManager

/**
 * Clase Application que inicializa las dependencias locales de Mi Lista.
 */
class MiListaApplication : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var storageManager: InternalStorageManager
        private set

    lateinit var preferences: AppPreferences
        private set

    lateinit var repository: MiListaRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        storageManager = InternalStorageManager(this)
        preferences = AppPreferences(this)
        repository = MiListaRepository(database, storageManager)
    }
}
