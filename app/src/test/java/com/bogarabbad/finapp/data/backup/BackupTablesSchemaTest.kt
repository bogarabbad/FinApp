package com.bogarabbad.finapp.data.backup

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTablesSchemaTest {
    @Test
    fun insertOrder_coversEveryTableInInitSql() {
        val initSql = readInitSql()
        val tables = CREATE_TABLE.findAll(initSql).map { it.groupValues[1] }.toList()
        assertTrue("init.sql no declara tablas", tables.isNotEmpty())
        assertEquals(tables.toSet(), BackupTables.INSERT_ORDER.toSet())
        assertEquals(tables.size, BackupTables.INSERT_ORDER.size)
    }

    @Test
    fun insertOrder_appendsUnknownFutureTables() {
        val order = BackupTables.insertOrder(BackupTables.INSERT_ORDER + "NUEVA_TABLA")
        assertEquals("NUEVA_TABLA", order.last())
        assertTrue(order.containsAll(BackupTables.INSERT_ORDER))
    }

    @Test
    fun decode_acceptsBackupMissingNewerTables() {
        val json = """
            {
              "format": "finapp-backup",
              "formatVersion": 1,
              "schemaVersion": 11,
              "exportedAt": "2026-01-01T00:00:00",
              "appVersion": "1.0",
              "settings": { "uiMode": "LIGHT" },
              "tables": {
                "CUENTAS": [ { "ID": 1, "NOMBRE": "Principal" } ]
              }
            }
        """.trimIndent()
        val snapshot = BackupJson.decode(json)
        assertEquals(11, snapshot.schemaVersion)
        assertEquals(1, snapshot.tables["CUENTAS"]?.size)
        assertEquals(null, snapshot.tables["PRESUPUESTO"])
        assertEquals(0, BackupJson.preview(snapshot).movimientos)
    }

    private fun readInitSql(): String {
        val candidates = listOf(
            File("src/main/assets/db/init.sql"),
            File("app/src/main/assets/db/init.sql"),
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("No se encontró init.sql para validar el respaldo")
        return file.readText()
    }

    companion object {
        private val CREATE_TABLE =
            Regex("""CREATE TABLE IF NOT EXISTS\s+([A-Z0-9_]+)""", RegexOption.IGNORE_CASE)
    }
}
