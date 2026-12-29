package com.bogarabbad.finapp.data.local.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaneadoOcurrenciasTest {

    @Test
    fun noRecurrente_unaSolaFecha() {
        val fechas = planeado(fecha = "2026-12-15").ocurrencias().map { it.fecha }
        assertEquals(listOf("2026-12-15"), fechas)
    }

    @Test
    fun mensual_avanzaPorMes() {
        val fechas = planeado(
            fecha = "2026-12-15",
            recurrente = true,
            periodo = PeriodoPlaneado.MES,
            pagos = 3,
        ).ocurrencias().map { it.fecha }
        assertEquals(listOf("2026-12-15", "2027-01-15", "2027-02-15"), fechas)
    }

    @Test
    fun semanal_avanzaSieteDias() {
        val fechas = planeado(
            fecha = "2026-12-28",
            recurrente = true,
            periodo = PeriodoPlaneado.SEMANA,
            pagos = 2,
        ).ocurrencias().map { it.fecha }
        assertEquals(listOf("2026-12-28", "2027-01-04"), fechas)
    }

    @Test
    fun cadaNDias_usaDiasPeriodo() {
        val fechas = planeado(
            fecha = "2026-12-01",
            recurrente = true,
            dias = 10,
            pagos = 3,
        ).ocurrencias().map { it.fecha }
        assertEquals(listOf("2026-12-01", "2026-12-11", "2026-12-21"), fechas)
    }

    @Test
    fun saldo_soloCuentaPendientesDesdeHoy() {
        val ocurrencias = listOf(
            planeado(fecha = "2026-12-01", monto = 500.0, direccion = -1),
            planeado(fecha = "2026-12-20", monto = 300.0, direccion = -1),
            planeado(fecha = "2026-12-25", monto = 1000.0, direccion = 1),
        ).ocurrencias()

        val saldo = calcularSaldoPresupuesto(ocurrencias, disponibleHoy = 2000.0, hoy = "2026-12-10")

        assertEquals(1000.0, saldo.entradasPendientes, 0.0001)
        assertEquals(300.0, saldo.salidasPendientes, 0.0001)
        assertEquals(800.0, saldo.salidasTotales, 0.0001)
        assertEquals(2700.0, saldo.proyectado, 0.0001)
        assertEquals(
            1700.0,
            saldoProyectadoAl(ocurrencias, 2000.0, hoy = "2026-12-10", fecha = "2026-12-20"),
            0.0001,
        )
    }

    private fun planeado(
        fecha: String,
        monto: Double = 100.0,
        direccion: Int = -1,
        recurrente: Boolean = false,
        periodo: PeriodoPlaneado? = null,
        dias: Int? = null,
        pagos: Int? = null,
    ) = MovimientoPlaneado(
        id = fecha.hashCode().toLong(),
        direccion = direccion,
        fechaEstimada = fecha,
        monto = monto,
        esRecurrente = recurrente,
        periodo = periodo,
        diasPeriodo = dias,
        cantidadPagos = pagos,
        descripcion = "Prueba",
    )
}
