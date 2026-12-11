package com.bogarabbad.finapp.ui.movimientos

import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MovimientosResumenTransferenciaTest {

    @Test
    fun resumen_noCuentaTransferenciasComoIngresoNiEgreso() {
        val lineas = listOf(
            linea(concepto = "Nómina", entrada = 100.0, salida = 0.0, esTransferencia = false),
            linea(concepto = "Comida", entrada = 0.0, salida = 40.0, esTransferencia = false),
            linea(concepto = "Transferencia", entrada = 0.0, salida = 25.0, esTransferencia = true),
            linea(concepto = "Transferencia", entrada = 25.0, salida = 0.0, esTransferencia = true),
        )

        assertEquals(4, lineas.filtrarKardex().size)

        val resumen = lineas.toResumen(
            fechaDesde = "2026-12-01",
            fechaHasta = "2026-12-11",
        )

        assertEquals(100.0, resumen.entradas, 0.000_000_1)
        assertEquals(40.0, resumen.salidas, 0.000_000_1)
        assertEquals(60.0, resumen.neto, 0.000_000_1)
        assertEquals(2, resumen.movimientos)
        assertTrue(resumen.porCategoria.none { it.nombre == "Transferencia" })
        assertEquals(40.0, resumen.porCategoria.single().monto, 0.000_000_1)
    }

    @Test
    fun resumen_elPeriodoTampocoSumaLaTransferencia() {
        val lineas = listOf(
            linea(concepto = "Comida", entrada = 0.0, salida = 15.0, esTransferencia = false),
            linea(concepto = "Transferencia", entrada = 0.0, salida = 80.0, esTransferencia = true),
        )
        val resumen = lineas.toResumen(
            fechaDesde = "2026-12-11",
            fechaHasta = "2026-12-11",
            periodo = ResumenPeriodo.DIA,
        )
        val dia = resumen.porPeriodo.first { it.fecha == "2026-12-11" }
        assertEquals(0.0, dia.entradas, 0.000_000_1)
        assertEquals(15.0, dia.salidas, 0.000_000_1)
    }

    private fun linea(
        concepto: String,
        entrada: Double,
        salida: Double,
        esTransferencia: Boolean,
    ): CuentaKardexLinea {
        return CuentaKardexLinea(
            movimientoId = concepto.hashCode().toLong() + entrada.toLong() + salida.toLong(),
            fecha = "2026-12-11 09:00:00",
            concepto = concepto,
            descripcion = null,
            entrada = entrada,
            salida = salida,
            saldo = 0.0,
            esTransferencia = esTransferencia,
            contraparte = if (esTransferencia) "Ahorro" else null,
        )
    }
}
