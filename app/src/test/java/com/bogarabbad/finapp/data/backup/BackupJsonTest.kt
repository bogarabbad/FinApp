package com.bogarabbad.finapp.data.backup

import com.bogarabbad.finapp.data.settings.AppSettingsSnapshot
import com.bogarabbad.finapp.data.settings.UiMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupJsonTest {
    @Test
    fun encodeDecode_roundTripPreservesRowsAndSettings() {
        val snapshot = sampleSnapshot()
        val decoded = BackupJson.decode(BackupJson.encode(snapshot))

        assertEquals(snapshot.formatVersion, decoded.formatVersion)
        assertEquals(snapshot.schemaVersion, decoded.schemaVersion)
        assertEquals(snapshot.exportedAt, decoded.exportedAt)
        assertEquals(UiMode.DARK, decoded.settings.uiMode)
        assertEquals(setOf(3L, 8L), decoded.settings.dashboardCategoriasExcluidasIds)
        assertEquals("Café", decoded.tables["CUENTAS"]?.first()?.get("NOMBRE"))
        assertEquals(1500.5, decoded.tables["MOVIMIENTO"]?.first()?.get("MONTO"))
        assertEquals(null, decoded.tables["MOVIMIENTO"]?.first()?.get("CUENTA_ORIGEN"))
    }

    @Test
    fun decode_rejectsUnknownFormat() {
        val error = runCatching { BackupJson.decode("""{"format":"otro"}""") }.exceptionOrNull()
        assertTrue(error is BackupException)
        assertEquals("Este archivo no es un respaldo de FinApp.", error?.message)
    }

    @Test
    fun archive_roundTripReadsJsonFromZip() {
        val snapshot = sampleSnapshot()
        val bytes = BackupArchive.toBytes(
            snapshot = snapshot,
            analytics = mapOf("movimientos.csv" to CsvWriter.write(listOf("id"), listOf(listOf(1)))),
        )
        val decoded = BackupArchive.readSnapshot(bytes.inputStream())
        assertEquals(2, decoded.tables["CUENTAS"]?.size)
        assertEquals("FinApp-respaldo-20261229-141100.zip", BackupArchive.suggestedFileName(snapshot.exportedAt))
        assertTrue(BackupArchive.readme().contains("tablas/*.csv"))
    }

    private fun sampleSnapshot(): BackupSnapshot {
        val cuentas = listOf(
            linkedMapOf<String, Any?>(
                "ID" to 1L,
                "NOMBRE" to "Café",
                "MONTO" to 10L,
            ),
            linkedMapOf<String, Any?>(
                "ID" to 2L,
                "NOMBRE" to "Ahorro",
                "MONTO" to 20.25,
            ),
        )
        val movimientos = listOf(
            linkedMapOf<String, Any?>(
                "ID" to 9L,
                "CUENTA_ORIGEN" to null,
                "CUENTA_DESTINO" to 1L,
                "MONTO" to 1500.5,
                "DESCRIPCION" to "Nómina \"quincena\"",
            ),
        )
        return BackupSnapshot(
            formatVersion = 1,
            schemaVersion = 22,
            exportedAt = "2026-12-29T14:11:00",
            appVersion = "1.0",
            settings = AppSettingsSnapshot(
                uiMode = UiMode.DARK,
                dashboardCategoriasExcluidasPersonalizado = true,
                dashboardCategoriasExcluidasIds = setOf(8L, 3L),
            ),
            tables = linkedMapOf(
                "CUENTAS" to cuentas,
                "MOVIMIENTO" to movimientos,
            ),
        )
    }
}
