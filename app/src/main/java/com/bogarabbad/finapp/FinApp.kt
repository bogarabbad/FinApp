package com.bogarabbad.finapp

import android.app.Application
import com.bogarabbad.finapp.data.local.db.FinAppDatabase
import com.bogarabbad.finapp.data.settings.AppSettings
import com.bogarabbad.finapp.notifications.BitacoraNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Aplicación de finanzas personales.
 *
 * Persistencia actual: SQLite local + preferencias (modo UI).
 * Futuro: conexión a un webservice en la nube para multi-tenant y sincronización
 * (el servicio aún no existe; la app debe seguir funcionando offline).
 *
 * Propósito de producto: captura ágil de gastos (bitácora) y clasificación
 * posterior al kardex.
 */
class FinApp : Application() {
    lateinit var database: FinAppDatabase
        private set

    lateinit var appSettings: AppSettings
        private set

    private val _bitacoraPendientesRevision = MutableStateFlow(0L)
    /** Incrementa cuando cambia el listado de previas de bitácora. */
    val bitacoraPendientesRevision: StateFlow<Long> = _bitacoraPendientesRevision.asStateFlow()

    fun notifyBitacoraPendientesChanged() {
        _bitacoraPendientesRevision.update { it + 1 }
    }

    override fun onCreate() {
        super.onCreate()
        appSettings = AppSettings(this)
        database = FinAppDatabase.getInstance(this)
        // Abre la BD para crear o migrar el esquema en el arranque.
        database.writableDatabase
        BitacoraNotificationHelper.ensureChannel(this)
        BitacoraNotificationHelper.showPersistent(this)
    }
}
