package com.bogarabbad.finapp.data.local.model

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TransferenciaRulesTest {

    @Test
    fun aceptaOrigenDestinoYMontoValidos() {
        TransferenciaRules.validarCuentasYMonto(origenId = 1L, destinoId = 2L, monto = 25.5)
        assertTrue(TransferenciaRules.esMovimientoTransferencia(1L, 2L))
    }

    @Test
    fun rechazaLaMismaCuenta() {
        val error = expectArgument {
            TransferenciaRules.validarCuentasYMonto(origenId = 4L, destinoId = 4L, monto = 10.0)
        }
        assertTrue(error.message.orEmpty().contains("distintas"))
        assertFalse(TransferenciaRules.esMovimientoTransferencia(4L, 4L))
    }

    @Test
    fun rechazaCuentasVaciasYMontoNoPositivo() {
        expectArgument {
            TransferenciaRules.validarCuentasYMonto(origenId = null, destinoId = 2L, monto = 10.0)
        }
        expectArgument {
            TransferenciaRules.validarCuentasYMonto(origenId = 1L, destinoId = null, monto = 10.0)
        }
        expectArgument {
            TransferenciaRules.validarCuentasYMonto(origenId = 1L, destinoId = 2L, monto = 0.0)
        }
        expectArgument {
            TransferenciaRules.validarCuentasYMonto(origenId = 1L, destinoId = 2L, monto = -3.0)
        }
        assertFalse(TransferenciaRules.esMovimientoTransferencia(1L, null))
        assertFalse(TransferenciaRules.esMovimientoTransferencia(null, 2L))
    }

    @Test
    fun crearTransferencia_restaOrigenYSumaDestino() {
        val origen = TransferenciaRules.saldoTrasCambio(
            saldoActual = 100.0,
            cuentaId = 1L,
            origenAntes = null,
            destinoAntes = null,
            montoAntes = 0.0,
            origenDespues = 1L,
            destinoDespues = 2L,
            montoDespues = 30.0,
        )
        val destino = TransferenciaRules.saldoTrasCambio(
            saldoActual = 50.0,
            cuentaId = 2L,
            origenAntes = null,
            destinoAntes = null,
            montoAntes = 0.0,
            origenDespues = 1L,
            destinoDespues = 2L,
            montoDespues = 30.0,
        )
        assertEquals(70.0, origen, 0.000_000_1)
        assertEquals(80.0, destino, 0.000_000_1)
    }

    @Test
    fun editarMonto_reaplicaElEfectoEnAmbasCuentas() {
        val origen = TransferenciaRules.saldoTrasCambio(
            saldoActual = 70.0,
            cuentaId = 1L,
            origenAntes = 1L,
            destinoAntes = 2L,
            montoAntes = 30.0,
            origenDespues = 1L,
            destinoDespues = 2L,
            montoDespues = 10.0,
        )
        val destino = TransferenciaRules.saldoTrasCambio(
            saldoActual = 80.0,
            cuentaId = 2L,
            origenAntes = 1L,
            destinoAntes = 2L,
            montoAntes = 30.0,
            origenDespues = 1L,
            destinoDespues = 2L,
            montoDespues = 10.0,
        )
        assertEquals(90.0, origen, 0.000_000_1)
        assertEquals(60.0, destino, 0.000_000_1)
    }

    @Test
    fun cambiarDestino_restauraLaCuentaAnteriorYAplicaLaNueva() {
        val anterior = TransferenciaRules.saldoTrasCambio(
            saldoActual = 80.0,
            cuentaId = 2L,
            origenAntes = 1L,
            destinoAntes = 2L,
            montoAntes = 30.0,
            origenDespues = 1L,
            destinoDespues = 3L,
            montoDespues = 30.0,
        )
        val nueva = TransferenciaRules.saldoTrasCambio(
            saldoActual = 10.0,
            cuentaId = 3L,
            origenAntes = 1L,
            destinoAntes = 2L,
            montoAntes = 30.0,
            origenDespues = 1L,
            destinoDespues = 3L,
            montoDespues = 30.0,
        )
        assertEquals(50.0, anterior, 0.000_000_1)
        assertEquals(40.0, nueva, 0.000_000_1)
    }

    @Test
    fun eliminar_devuelveElSaldoALasDosCuentas() {
        val origen = TransferenciaRules.saldoTrasCambio(
            saldoActual = 70.0,
            cuentaId = 1L,
            origenAntes = 1L,
            destinoAntes = 2L,
            montoAntes = 30.0,
            origenDespues = null,
            destinoDespues = null,
            montoDespues = 0.0,
        )
        val destino = TransferenciaRules.saldoTrasCambio(
            saldoActual = 80.0,
            cuentaId = 2L,
            origenAntes = 1L,
            destinoAntes = 2L,
            montoAntes = 30.0,
            origenDespues = null,
            destinoDespues = null,
            montoDespues = 0.0,
        )
        assertEquals(100.0, origen, 0.000_000_1)
        assertEquals(50.0, destino, 0.000_000_1)
    }

    private fun expectArgument(block: () -> Unit): IllegalArgumentException {
        try {
            block()
            fail("Debía rechazar el dato")
        } catch (error: IllegalArgumentException) {
            return error
        }
        error("unreachable")
    }
}

class MigracionTransferenciaSafetyTest {

    @Test
    fun migracion016_esAditiva() {
        val file = migrationFile()
        val script = file.readText()
        assertTrue(script.contains("ADD COLUMN ES_TRANSFERENCIA"))
        assertTrue(script.contains("WHERE NOT EXISTS"))
        assertTrue(com.bogarabbad.finapp.data.local.db.MigrationSafety.findViolations(script).isEmpty())
        com.bogarabbad.finapp.data.local.db.MigrationSafety.assertSafeMigration(
            script,
            "db/migrations/016_categoria_transferencia.sql",
        )
    }

    private fun migrationFile(): File {
        val candidates = listOf(
            File("src/main/assets/db/migrations/016_categoria_transferencia.sql"),
            File("app/src/main/assets/db/migrations/016_categoria_transferencia.sql"),
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("No se encontró la migración 016. cwd=${File(".").absolutePath}")
    }
}
