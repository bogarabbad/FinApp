package com.bogarabbad.finapp.ui.movimientos

import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import org.junit.Assert.assertEquals
import org.junit.Test

class MovimientosResumenTransferenciaTest {

    @Test
    fun resumen_incluyeTransferenciaSiNoEstaExcluida() {
        val lineas = listOf(
            linea(concepto = "Nómina", entrada = 100.0, salida = 0.0, categoriaId = 1, esTransferencia = false, movimientoId = 1),
            linea(concepto = "Comida", entrada = 0.0, salida = 40.0, categoriaId = 2, esTransferencia = false, movimientoId = 2),
            linea(concepto = "Transferencia", entrada = 0.0, salida = 25.0, categoriaId = 3, esTransferencia = true, movimientoId = 3),
            linea(concepto = "Transferencia", entrada = 25.0, salida = 0.0, categoriaId = 3, esTransferencia = true, movimientoId = 3),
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
    fun resumen_excluyeCategoriasDeTotalesYGraficas() {
        val lineas = listOf(
            linea(concepto = "Nómina", entrada = 100.0, salida = 0.0, categoriaId = 1, esTransferencia = false, movimientoId = 1),
            linea(concepto = "Comida", entrada = 0.0, salida = 40.0, categoriaId = 2, esTransferencia = false, movimientoId = 2),
            linea(concepto = "Transferencia", entrada = 0.0, salida = 25.0, categoriaId = 3, esTransferencia = true, movimientoId = 3),
        )
        val resumen = lineas.toResumen(
            fechaDesde = "2026-12-01",
            fechaHasta = "2026-12-11",
            categoriasExcluidasIds = setOf(3L),
        )
        assertEquals(100.0, resumen.entradas, 0.000_000_1)
        assertEquals(40.0, resumen.salidas, 0.000_000_1)
        assertEquals(2, resumen.movimientos)
        assertEquals(false, resumen.porCategoria.any { it.nombre == "Transferencia" })
        val dia = resumen.porPeriodo.first { it.fecha == "2026-12-11" }
        assertEquals(100.0, dia.entradas, 0.000_000_1)
        assertEquals(40.0, dia.salidas, 0.000_000_1)
    }

    @Test
    fun resumen_elPeriodoSumaLaTransferenciaSiIncluida() {
        val lineas = listOf(
            linea(concepto = "Comida", entrada = 0.0, salida = 15.0, categoriaId = 2, esTransferencia = false),
            linea(concepto = "Transferencia", entrada = 0.0, salida = 80.0, categoriaId = 3, esTransferencia = true),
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

    @Test
    fun resumen_absolutoCombinaEntradasYSalidasPorCategoria() {
        val lineas = listOf(
            linea(concepto = "Nómina", entrada = 100.0, salida = 0.0, categoriaId = 1, esTransferencia = false, movimientoId = 1),
            linea(concepto = "Comida", entrada = 0.0, salida = 40.0, categoriaId = 2, esTransferencia = false, movimientoId = 2),
        )
        val resumen = lineas.toResumen(
            fechaDesde = "2026-12-01",
            fechaHasta = "2026-12-11",
            direccionCategoria = ResumenDireccion.TODAS,
        )
        assertEquals(2, resumen.porCategoria.size)
        assertEquals(100.0, resumen.porCategoria.single { it.nombre == "Nómina" }.monto, 0.000_000_1)
        assertEquals(40.0, resumen.porCategoria.single { it.nombre == "Comida" }.monto, 0.000_000_1)
    }

    @Test
    fun resumen_direccionGlobalRestringePorCategoria() {
        val lineas = listOf(
            linea(concepto = "Nómina", entrada = 100.0, salida = 0.0, categoriaId = 1, esTransferencia = false, movimientoId = 1),
            linea(concepto = "Comida", entrada = 0.0, salida = 40.0, categoriaId = 2, esTransferencia = false, movimientoId = 2),
        )
        val soloEntradas = lineas.toResumen(
            fechaDesde = "2026-12-01",
            fechaHasta = "2026-12-11",
            direccion = ResumenDireccion.ENTRADA,
            direccionCategoria = ResumenDireccion.TODAS,
        )
        assertEquals(listOf("Nómina"), soloEntradas.porCategoria.map { it.nombre })

        val soloSalidas = lineas.toResumen(
            fechaDesde = "2026-12-01",
            fechaHasta = "2026-12-11",
            direccion = ResumenDireccion.SALIDA,
            direccionCategoria = ResumenDireccion.ENTRADA,
        )
        assertEquals(listOf("Comida"), soloSalidas.porCategoria.map { it.nombre })
    }

    @Test
    fun resumen_listaMovimientosRespetaCategoriaODia() {
        val lineas = listOf(
            linea(
                concepto = "Comida",
                entrada = 0.0,
                salida = 40.0,
                categoriaId = 2,
                esTransferencia = false,
                movimientoId = 1,
                fecha = "2026-12-10 09:00:00",
            ),
            linea(
                concepto = "Comida",
                entrada = 0.0,
                salida = 15.0,
                categoriaId = 2,
                esTransferencia = false,
                movimientoId = 2,
                fecha = "2026-12-11 09:00:00",
            ),
            linea(
                concepto = "Nómina",
                entrada = 100.0,
                salida = 0.0,
                categoriaId = 1,
                esTransferencia = false,
                movimientoId = 3,
                fecha = "2026-12-11 10:00:00",
            ),
        )
        val porCategoria = lineas.toResumen(
            fechaDesde = "2026-12-01",
            fechaHasta = "2026-12-11",
            periodo = ResumenPeriodo.DIA,
            categoria = ResumenCategoriaFiltro(nombre = "Comida", direccion = -1),
        )
        assertEquals(listOf(2L, 1L), porCategoria.lineasCategoria.map { it.movimientoId })

        val porDiaSalidas = lineas.toResumen(
            fechaDesde = "2026-12-01",
            fechaHasta = "2026-12-11",
            periodo = ResumenPeriodo.DIA,
            bucket = ResumenBucketFiltro(clave = "2026-12-11", etiqueta = "11/12"),
            direccionCategoria = ResumenDireccion.SALIDA,
        )
        // El listado de «Por categoría» sigue la dirección del bloque (salidas).
        assertEquals(listOf(2L), porDiaSalidas.lineasCategoria.map { it.movimientoId })

        val porDiaTodas = lineas.toResumen(
            fechaDesde = "2026-12-01",
            fechaHasta = "2026-12-11",
            periodo = ResumenPeriodo.DIA,
            bucket = ResumenBucketFiltro(clave = "2026-12-11", etiqueta = "11/12"),
            direccionCategoria = ResumenDireccion.TODAS,
        )
        assertEquals(listOf(3L, 2L), porDiaTodas.lineasCategoria.map { it.movimientoId })
    }

    private fun linea(
        concepto: String,
        entrada: Double,
        salida: Double,
        categoriaId: Long,
        esTransferencia: Boolean,
        movimientoId: Long = concepto.hashCode().toLong() + entrada.toLong() + salida.toLong(),
        fecha: String = "2026-12-11 09:00:00",
    ): CuentaKardexLinea {
        return CuentaKardexLinea(
            movimientoId = movimientoId,
            fecha = fecha,
            concepto = concepto,
            descripcion = null,
            entrada = entrada,
            salida = salida,
            saldo = 0.0,
            categoriaId = categoriaId,
            esTransferencia = esTransferencia,
            contraparte = if (esTransferencia) "Ahorro" else null,
        )
    }
}
