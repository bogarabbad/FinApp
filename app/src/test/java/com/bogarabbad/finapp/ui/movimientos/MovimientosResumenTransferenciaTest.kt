package com.bogarabbad.finapp.ui.movimientos

import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import org.junit.Assert.assertEquals
import org.junit.Test

class MovimientosResumenTransferenciaTest {

    @Test
    fun resumen_incluyeTransferenciaEnEntradasSalidasYCategoria() {
        val lineas = listOf(
            linea(concepto = "Nómina", entrada = 100.0, salida = 0.0, esTransferencia = false, movimientoId = 1),
            linea(concepto = "Comida", entrada = 0.0, salida = 40.0, esTransferencia = false, movimientoId = 2),
            linea(concepto = "Transferencia", entrada = 0.0, salida = 25.0, esTransferencia = true, movimientoId = 3),
            linea(concepto = "Transferencia", entrada = 25.0, salida = 0.0, esTransferencia = true, movimientoId = 3),
        )

        assertEquals(4, lineas.filtrarKardex().size)

        val resumen = lineas.toResumen(
            fechaDesde = "2026-12-01",
            fechaHasta = "2026-12-11",
        )

        assertEquals(125.0, resumen.entradas, 0.000_000_1)
        assertEquals(65.0, resumen.salidas, 0.000_000_1)
        assertEquals(60.0, resumen.neto, 0.000_000_1)
        assertEquals(3, resumen.movimientos)
        val transferencia = resumen.porCategoria.single { it.nombre == "Transferencia" }
        assertEquals(25.0, transferencia.monto, 0.000_000_1)
    }

    @Test
    fun resumen_elPeriodoSumaLaTransferencia() {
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
        assertEquals(95.0, dia.salidas, 0.000_000_1)
    }

    private fun linea(
        concepto: String,
        entrada: Double,
        salida: Double,
        esTransferencia: Boolean,
        movimientoId: Long = concepto.hashCode().toLong() + entrada.toLong() + salida.toLong(),
    ): CuentaKardexLinea {
        return CuentaKardexLinea(
            movimientoId = movimientoId,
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
