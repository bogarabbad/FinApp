package com.bogarabbad.finapp.data.remote

/**
 * Contrato previsto para el webservice en la nube.
 *
 * FinApp maneja finanzas personales de forma local (SQLite) por ahora.
 * Más adelante se podrá conectar a un webservice (aún no existe) para:
 * - sincronizar y respaldar datos en la nube
 * - operar en modo multi-tenant filtrando por [USUARIO_ID]
 *
 * Hasta que exista ese servicio, no hay cliente HTTP ni sincronización activa.
 * La capa local ya incluye USUARIO_ID en todas las tablas para facilitar la migración.
 *
 * Una transferencia entre cuentas es una sola fila de MOVIMIENTO con
 * CUENTA_ORIGEN y CUENTA_DESTINO distintas. SINCRONIZADO = 0 marca pendiente
 * de envío tanto el movimiento como las cuentas cuyo saldo cambió.
 * No es un ingreso ni un egreso.
 */
interface CloudDataContract {
    /** Indica si hay un backend remoto configurado y disponible. */
    fun isCloudAvailable(): Boolean = false
}
