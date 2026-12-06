package com.bogarabbad.finapp

import android.app.Application
import com.bogarabbad.finapp.data.local.db.FinAppDatabase
import com.bogarabbad.finapp.data.settings.AppSettings

/**
 * Aplicación de finanzas personales.
 *
 * Persistencia actual: SQLite local + preferencias (modo UI).
 * Futuro: conexión a un webservice en la nube para multi-tenant y sincronización
 * (el servicio aún no existe; la app debe seguir funcionando offline).
 */
class FinApp : Application() {
    lateinit var database: FinAppDatabase
        private set

    lateinit var appSettings: AppSettings
        private set

    override fun onCreate() {
        super.onCreate()
        appSettings = AppSettings(this)
        database = FinAppDatabase.getInstance(this)
        // Abre la BD para crear o migrar el esquema en el arranque.
        database.writableDatabase
    }
}
