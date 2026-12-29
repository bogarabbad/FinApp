package com.bogarabbad.finapp.data.local.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Una fecha concreta en la que se espera un [MovimientoPlaneado]. */
data class PlaneadoOcurrencia(
    val planeado: MovimientoPlaneado,
    /** `yyyy-MM-dd`. */
    val fecha: String,
    /** 1-based. */
    val numero: Int,
    val total: Int,
) {
    val monto: Double get() = planeado.monto
    val direccion: Int get() = planeado.direccion
}

/** Tope de seguridad para recurrencias muy largas. */
private const val MAX_OCURRENCIAS = 1000

/**
 * Expande un planeado en sus fechas: una si no es recurrente; si lo es,
 * [MovimientoPlaneado.cantidadPagos] fechas separadas por su frecuencia.
 */
fun MovimientoPlaneado.ocurrencias(): List<PlaneadoOcurrencia> {
    val inicio = parseFechaPlaneado(fechaEstimada) ?: return emptyList()
    val total = if (esRecurrente) {
        (cantidadPagos ?: 1).coerceIn(1, MAX_OCURRENCIAS)
    } else {
        1
    }
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return (0 until total).map { index ->
        val cal = inicio.clone() as Calendar
        if (index > 0) avanzar(cal, index)
        PlaneadoOcurrencia(
            planeado = this,
            fecha = format.format(cal.time),
            numero = index + 1,
            total = total,
        )
    }
}

fun List<MovimientoPlaneado>.ocurrencias(): List<PlaneadoOcurrencia> =
    flatMap { it.ocurrencias() }.sortedWith(compareBy({ it.fecha }, { it.planeado.id }))

private fun MovimientoPlaneado.avanzar(cal: Calendar, pasos: Int) {
    val dias = diasPeriodo
    if (dias != null && dias >= 1) {
        cal.add(Calendar.DAY_OF_MONTH, dias * pasos)
        return
    }
    when (periodo ?: PeriodoPlaneado.MES) {
        PeriodoPlaneado.DIA -> cal.add(Calendar.DAY_OF_MONTH, pasos)
        PeriodoPlaneado.SEMANA -> cal.add(Calendar.DAY_OF_MONTH, 7 * pasos)
        PeriodoPlaneado.MES -> cal.add(Calendar.MONTH, pasos)
        PeriodoPlaneado.ANIO -> cal.add(Calendar.YEAR, pasos)
    }
}

/**
 * Saldo disponible de un presupuesto: lo disponible hoy en cuentas más las
 * entradas pendientes (fecha ≥ hoy) menos las salidas pendientes.
 */
data class PresupuestoSaldo(
    val disponibleHoy: Double,
    val entradasPendientes: Double,
    val salidasPendientes: Double,
    val entradasTotales: Double,
    val salidasTotales: Double,
) {
    val proyectado: Double get() = disponibleHoy + entradasPendientes - salidasPendientes
}

fun calcularSaldoPresupuesto(
    ocurrencias: List<PlaneadoOcurrencia>,
    disponibleHoy: Double,
    hoy: String,
): PresupuestoSaldo {
    val pendientes = ocurrencias.filter { it.fecha >= hoy }
    return PresupuestoSaldo(
        disponibleHoy = disponibleHoy,
        entradasPendientes = pendientes.filter { it.direccion == 1 }.sumOf { it.monto },
        salidasPendientes = pendientes.filter { it.direccion == -1 }.sumOf { it.monto },
        entradasTotales = ocurrencias.filter { it.direccion == 1 }.sumOf { it.monto },
        salidasTotales = ocurrencias.filter { it.direccion == -1 }.sumOf { it.monto },
    )
}

/**
 * Saldo proyectado al cierre de [fecha]: disponible hoy más las ocurrencias
 * entre hoy y [fecha] (inclusive). Para fechas pasadas devuelve el disponible hoy.
 */
fun saldoProyectadoAl(
    ocurrencias: List<PlaneadoOcurrencia>,
    disponibleHoy: Double,
    hoy: String,
    fecha: String,
): Double {
    if (fecha < hoy) return disponibleHoy
    return disponibleHoy + ocurrencias
        .filter { it.fecha >= hoy && it.fecha <= fecha }
        .sumOf { it.monto * it.direccion }
}

internal fun parseFechaPlaneado(value: String): Calendar? {
    if (value.length < 10) return null
    return runCatching {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val date = format.parse(value.take(10)) ?: return null
        Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }.getOrNull()
}
