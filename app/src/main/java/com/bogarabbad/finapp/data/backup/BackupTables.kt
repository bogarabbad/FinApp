package com.bogarabbad.finapp.data.backup

/**
 * Tablas de datos de usuario, en orden de inserción (padres primero).
 * El borrado al restaurar usa el orden inverso.
 */
object BackupTables {
    const val FORMAT = "finapp-backup"
    const val FORMAT_VERSION = 1
    const val JSON_ENTRY = "respaldo.json"
    const val README_ENTRY = "LEEME.txt"
    const val ANALYTICS_DIR = "analitica"

    val INSERT_ORDER: List<String> = listOf(
        "CATEGORIAS_CUENTAS",
        "CUENTAS_SALDOS_ESTATUS",
        "MOVIMIENTOS_CATEGORIAS",
        "CUENTAS",
        "PRESUPUESTO",
        "CUENTAS_AGRUPACIONES",
        "MOVIMIENTO",
        "CUENTAS_SALDOS",
        "BITACORA",
        "DIARIO",
        "MOVIMIENTO_PLANEADO",
        "CUENTAS_AGRUPACION_MIEMBROS",
    )

    val DELETE_ORDER: List<String> = INSERT_ORDER.asReversed()

    val SEQUENCE_TABLES: List<String> = INSERT_ORDER.filter {
        it != "CUENTAS_AGRUPACION_MIEMBROS"
    }

    /**
     * Orden conocido de FKs, más cualquier tabla de usuario nueva que aún no
     * esté en [INSERT_ORDER]. Así un export no pierde una tabla recién migrada.
     */
    fun insertOrder(existingTables: Collection<String>): List<String> {
        val existing = existingTables.toSet()
        val known = INSERT_ORDER.filter { it in existing }
        val extras = existing.filter { it !in INSERT_ORDER }.sorted()
        return known + extras
    }

    fun deleteOrder(existingTables: Collection<String>): List<String> {
        return insertOrder(existingTables).asReversed()
    }

    fun sequenceTables(existingTables: Collection<String>): List<String> {
        return insertOrder(existingTables).filter { table ->
            table != "CUENTAS_AGRUPACION_MIEMBROS"
        }
    }
}
