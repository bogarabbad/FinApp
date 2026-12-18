package com.bogarabbad.finapp.ui.movimientos

import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class ResumenPeriodo {
    DIA,
    SEMANA,
    ANIO,
}

enum class ResumenDireccion {
    TODAS,
    ENTRADA,
    SALIDA,
}

enum class ResumenCategoriaGrafica {
    BARRAS,
    PASTEL,
}

/** Segmento de categoría dentro de un periodo (para barras apiladas). */
data class MovimientoPeriodoSegmento(
    val nombre: String,
    val direccion: Int,
    val monto: Double,
)

data class MovimientoDia(
    val fecha: String,
    val etiqueta: String,
    val entradas: Double,
    val salidas: Double,
    /** Desglose por categoría del periodo (entradas y/o salidas según filtro). */
    val segmentos: List<MovimientoPeriodoSegmento> = emptyList(),
)

data class MovimientoCategoriaTotal(
    val nombre: String,
    val direccion: Int,
    val monto: Double,
    val movimientos: Int,
)

data class MovimientosResumen(
    val entradas: Double,
    val salidas: Double,
    val movimientos: Int,
    val porPeriodo: List<MovimientoDia>,
    val porCategoria: List<MovimientoCategoriaTotal>,
    /**
     * Movimientos del listado inferior: mismos filtros que los totales
     * (categoría y/o día-periodo seleccionados + dirección).
     */
    val lineasCategoria: List<CuentaKardexLinea> = emptyList(),
) {
    val neto: Double get() = entradas - salidas
}

data class ResumenCategoriaFiltro(
    val nombre: String,
    val direccion: Int,
)

data class ResumenBucketFiltro(
    val clave: String,
    val etiqueta: String,
)

fun List<CuentaKardexLinea>.filtrarKardex(
    direccion: ResumenDireccion = ResumenDireccion.TODAS,
    categoria: ResumenCategoriaFiltro? = null,
    periodo: ResumenPeriodo = ResumenPeriodo.DIA,
    bucket: ResumenBucketFiltro? = null,
): List<CuentaKardexLinea> {
    return filter { linea ->
        linea.coincideDireccion(direccion) &&
            linea.coincideCategoria(categoria) &&
            linea.coincideBucket(periodo, bucket)
    }
}

fun List<CuentaKardexLinea>.toResumen(
    fechaDesde: String,
    fechaHasta: String,
    periodo: ResumenPeriodo = ResumenPeriodo.DIA,
    direccion: ResumenDireccion = ResumenDireccion.TODAS,
    categoria: ResumenCategoriaFiltro? = null,
    bucket: ResumenBucketFiltro? = null,
    /** Solo ENTRADA o SALIDA: la gráfica de categorías no mezcla direcciones. */
    direccionCategoria: ResumenDireccion = ResumenDireccion.SALIDA,
    /**
     * Categorías omitidas de totales y gráficas (p. ej. transferencias).
     * No afecta el kardex listado fuera del dashboard.
     */
    categoriasExcluidasIds: Set<Long> = emptySet(),
): MovimientosResumen {
    val medibles = if (categoriasExcluidasIds.isEmpty()) {
        this
    } else {
        filter { it.categoriaId !in categoriasExcluidasIds }
    }
    val filtrado = medibles.filtrarKardex(
        direccion = direccion,
        categoria = categoria,
        periodo = periodo,
        bucket = bucket,
    )
    // La gráfica de periodo conserva todos los buckets para poder cambiar el filtro.
    val lineasPeriodo = medibles.filtrarKardex(
        direccion = direccion,
        categoria = categoria,
        periodo = periodo,
        bucket = null,
    )
    // Por categoría respeta el filtro global de Dirección; si es Entrada/Salida,
    // anula el absoluto / chips locales del bloque.
    val dirCategoria = when (direccion) {
        ResumenDireccion.ENTRADA -> ResumenDireccion.ENTRADA
        ResumenDireccion.SALIDA -> ResumenDireccion.SALIDA
        ResumenDireccion.TODAS -> when (direccionCategoria) {
            ResumenDireccion.ENTRADA -> ResumenDireccion.ENTRADA
            ResumenDireccion.SALIDA -> ResumenDireccion.SALIDA
            ResumenDireccion.TODAS -> ResumenDireccion.TODAS
        }
    }
    // Categorías: dirección efectiva + bucket.
    val categoriasBase = medibles.filtrarKardex(
        direccion = dirCategoria,
        categoria = null,
        periodo = periodo,
        bucket = bucket,
    )
    val porPeriodo = construirPeriodos(
        lineas = lineasPeriodo,
        fechaDesde = fechaDesde,
        fechaHasta = fechaHasta,
        periodo = periodo,
        direccion = direccion,
    )
    val porCategoria = when (dirCategoria) {
        ResumenDireccion.TODAS -> {
            categoriasBase
                .flatMap { linea ->
                    buildList {
                        if (linea.entrada > 0.0) {
                            add(
                                Triple(
                                    linea.concepto.ifBlank { "Sin concepto" },
                                    1,
                                    linea.entrada,
                                ),
                            )
                        }
                        if (linea.salida > 0.0) {
                            add(
                                Triple(
                                    linea.concepto.ifBlank { "Sin concepto" },
                                    -1,
                                    linea.salida,
                                ),
                            )
                        }
                    }
                }
                .groupBy { it.first to it.second }
                .map { (clave, partes) ->
                    MovimientoCategoriaTotal(
                        nombre = clave.first,
                        direccion = clave.second,
                        monto = partes.sumOf { it.third },
                        movimientos = partes.size,
                    )
                }
                .filter { it.monto > 0.0 }
                .sortedByDescending { it.monto }
        }
        ResumenDireccion.ENTRADA, ResumenDireccion.SALIDA -> {
            categoriasBase
                .groupBy { it.concepto.ifBlank { "Sin concepto" } }
                .mapNotNull { (concepto, lineas) ->
                    val monto = when (dirCategoria) {
                        ResumenDireccion.ENTRADA -> lineas.sumOf { it.entrada }
                        else -> lineas.sumOf { it.salida }
                    }
                    if (monto <= 0.0) {
                        null
                    } else {
                        MovimientoCategoriaTotal(
                            nombre = concepto,
                            direccion = if (dirCategoria == ResumenDireccion.ENTRADA) 1 else -1,
                            monto = monto,
                            movimientos = when (dirCategoria) {
                                ResumenDireccion.ENTRADA -> lineas.count { it.entrada > 0.0 }
                                else -> lineas.count { it.salida > 0.0 }
                            },
                        )
                    }
                }
                .sortedByDescending { it.monto }
        }
    }
    val direccionListado = when {
        categoria != null -> {
            if (categoria.direccion == 1) ResumenDireccion.ENTRADA else ResumenDireccion.SALIDA
        }
        else -> dirCategoria
    }
    val lineasListado = medibles.filtrarKardex(
        direccion = direccionListado,
        categoria = categoria,
        periodo = periodo,
        bucket = bucket,
    ).sortedByDescending { it.fecha.orEmpty() }
    return MovimientosResumen(
        entradas = filtrado.sumOf { it.entrada },
        salidas = filtrado.sumOf { it.salida },
        movimientos = filtrado.map { it.movimientoId }.distinct().size,
        porPeriodo = porPeriodo,
        porCategoria = porCategoria,
        lineasCategoria = lineasListado,
    )
}

internal fun rangoMovimientos(desde: String, hasta: String): String {
    if (desde.isBlank() && hasta.isBlank()) return "Todos los movimientos"
    if (desde.isBlank()) return "Hasta ${fechaCorta(hasta)}"
    if (hasta.isBlank()) return "Desde ${fechaCorta(desde)}"
    return "${fechaCorta(desde)} – ${fechaCorta(hasta)}"
}

internal fun tituloPeriodo(periodo: ResumenPeriodo): String = when (periodo) {
    ResumenPeriodo.DIA -> "Por día"
    ResumenPeriodo.SEMANA -> "Por semana"
    ResumenPeriodo.ANIO -> "Por mes"
}

/** Texto del filtro activo, p. ej. «Día 07/12 - Domingo». */
internal fun etiquetaBucketSeleccionado(
    periodo: ResumenPeriodo,
    bucket: ResumenBucketFiltro,
): String = when (periodo) {
    ResumenPeriodo.DIA -> {
        val dia = etiquetaDia(bucket.clave)
        val semana = nombreDiaSemana(bucket.clave)
        if (semana.isBlank()) "Día $dia" else "Día $dia - $semana"
    }
    ResumenPeriodo.SEMANA -> "Semana: ${bucket.etiqueta}"
    ResumenPeriodo.ANIO -> "Mes: ${bucket.etiqueta}"
}

private fun CuentaKardexLinea.coincideDireccion(direccion: ResumenDireccion): Boolean =
    when (direccion) {
        ResumenDireccion.TODAS -> true
        ResumenDireccion.ENTRADA -> entrada > 0.0
        ResumenDireccion.SALIDA -> salida > 0.0
    }

private fun CuentaKardexLinea.coincideCategoria(categoria: ResumenCategoriaFiltro?): Boolean {
    if (categoria == null) return true
    val concepto = concepto.ifBlank { "Sin concepto" }
    if (concepto != categoria.nombre) return false
    return when (categoria.direccion) {
        1 -> entrada > 0.0
        -1 -> salida > 0.0
        else -> true
    }
}

private fun CuentaKardexLinea.coincideBucket(
    periodo: ResumenPeriodo,
    bucket: ResumenBucketFiltro?,
): Boolean {
    if (bucket == null) return true
    return clavePeriodo(fecha, periodo) == bucket.clave
}

private fun construirPeriodos(
    lineas: List<CuentaKardexLinea>,
    fechaDesde: String,
    fechaHasta: String,
    periodo: ResumenPeriodo,
    direccion: ResumenDireccion,
): List<MovimientoDia> {
    val porClave = lineas.groupBy { clavePeriodo(it.fecha, periodo) }
    val claves = clavesPeriodoCompletas(fechaDesde, fechaHasta, periodo)
    return claves.map { clave ->
        val grupo = porClave[clave.clave].orEmpty()
        val entradas = when (direccion) {
            ResumenDireccion.SALIDA -> 0.0
            else -> grupo.sumOf { it.entrada }
        }
        val salidas = when (direccion) {
            ResumenDireccion.ENTRADA -> 0.0
            else -> grupo.sumOf { it.salida }
        }
        val segmentos = grupo
            .flatMap { linea ->
                buildList {
                    val concepto = linea.concepto.ifBlank { "Sin concepto" }
                    if (direccion != ResumenDireccion.SALIDA && linea.entrada > 0.0) {
                        add(Triple(concepto, 1, linea.entrada))
                    }
                    if (direccion != ResumenDireccion.ENTRADA && linea.salida > 0.0) {
                        add(Triple(concepto, -1, linea.salida))
                    }
                }
            }
            .groupBy { it.first to it.second }
            .map { (claveCat, partes) ->
                MovimientoPeriodoSegmento(
                    nombre = claveCat.first,
                    direccion = claveCat.second,
                    monto = partes.sumOf { it.third },
                )
            }
            .filter { it.monto > 0.0 }
            .sortedByDescending { it.monto }
        MovimientoDia(
            fecha = clave.clave,
            etiqueta = clave.etiqueta,
            entradas = entradas,
            salidas = salidas,
            segmentos = segmentos,
        )
    }
}

private data class PeriodoClave(
    val clave: String,
    val etiqueta: String,
)

private fun clavePeriodo(fechaRaw: String?, periodo: ResumenPeriodo): String {
    val fecha = fechaRaw?.take(10).orEmpty()
    if (fecha.length < 10) return "sin-fecha"
    return when (periodo) {
        ResumenPeriodo.DIA -> fecha
        ResumenPeriodo.SEMANA -> {
            val cal = parseFecha(fecha) ?: return "sin-fecha"
            val year = cal.get(Calendar.YEAR)
            val week = cal.get(Calendar.WEEK_OF_YEAR)
            "%04d-W%02d".format(year, week)
        }
        ResumenPeriodo.ANIO -> fecha.take(7)
    }
}

private fun clavesPeriodoCompletas(
    fechaDesde: String,
    fechaHasta: String,
    periodo: ResumenPeriodo,
): List<PeriodoClave> {
    val inicio = resolveInicioRango(fechaDesde, fechaHasta, periodo)
    val fin = resolveFinRango(fechaDesde, fechaHasta, periodo)
    if (inicio == null || fin == null || inicio.after(fin)) {
        return emptyList()
    }
    val formatDia = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getDefault()
    }
    val claves = mutableListOf<PeriodoClave>()
    val cursor = (inicio.clone() as Calendar)
    when (periodo) {
        ResumenPeriodo.DIA -> {
            while (!cursor.after(fin)) {
                val clave = formatDia.format(cursor.time)
                claves += PeriodoClave(clave = clave, etiqueta = etiquetaDia(clave))
                cursor.add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        ResumenPeriodo.SEMANA -> {
            cursor.set(Calendar.DAY_OF_WEEK, cursor.firstDayOfWeek)
            while (!cursor.after(fin)) {
                val year = cursor.get(Calendar.YEAR)
                val week = cursor.get(Calendar.WEEK_OF_YEAR)
                val clave = "%04d-W%02d".format(year, week)
                val finSemana = (cursor.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_MONTH, 6)
                }
                claves += PeriodoClave(
                    clave = clave,
                    etiqueta = "${etiquetaDia(formatDia.format(cursor.time))}–${etiquetaDia(formatDia.format(finSemana.time))}",
                )
                cursor.add(Calendar.WEEK_OF_YEAR, 1)
            }
        }
        ResumenPeriodo.ANIO -> {
            cursor.set(Calendar.DAY_OF_MONTH, 1)
            while (!cursor.after(fin)) {
                val year = cursor.get(Calendar.YEAR)
                val month = cursor.get(Calendar.MONTH) + 1
                val clave = "%04d-%02d".format(year, month)
                claves += PeriodoClave(clave = clave, etiqueta = etiquetaMes(clave))
                cursor.add(Calendar.MONTH, 1)
            }
        }
    }
    return claves.distinctBy { it.clave }
}

/**
 * Día/semana: completa los meses del rango (aunque el mes no haya terminado).
 * Año: completa enero–diciembre de cada año tocado por el rango.
 */
private fun resolveInicioRango(
    fechaDesde: String,
    fechaHasta: String,
    periodo: ResumenPeriodo,
): Calendar? {
    val base = parseFecha(fechaDesde.take(10).ifBlank { fechaHasta.take(10) })
        ?: Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
    return (base.clone() as Calendar).apply {
        when (periodo) {
            ResumenPeriodo.DIA, ResumenPeriodo.SEMANA -> set(Calendar.DAY_OF_MONTH, 1)
            ResumenPeriodo.ANIO -> {
                set(Calendar.MONTH, Calendar.JANUARY)
                set(Calendar.DAY_OF_MONTH, 1)
            }
        }
        clearTime()
    }
}

private fun resolveFinRango(
    fechaDesde: String,
    fechaHasta: String,
    periodo: ResumenPeriodo,
): Calendar? {
    val base = parseFecha(fechaHasta.take(10).ifBlank { fechaDesde.take(10) })
        ?: Calendar.getInstance()
    return (base.clone() as Calendar).apply {
        when (periodo) {
            ResumenPeriodo.DIA, ResumenPeriodo.SEMANA -> {
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            }
            ResumenPeriodo.ANIO -> {
                set(Calendar.MONTH, Calendar.DECEMBER)
                set(Calendar.DAY_OF_MONTH, 31)
            }
        }
        clearTime()
    }
}

private fun Calendar.clearTime() {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}

private fun parseFecha(value: String): Calendar? {
    if (value.length < 10) return null
    return runCatching {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getDefault()
        }
        val date = format.parse(value.take(10)) ?: return null
        Calendar.getInstance().apply {
            time = date
            clearTime()
        }
    }.getOrNull()
}

private fun fechaCorta(fecha: String): String {
    val partes = fecha.take(10).split("-")
    if (partes.size != 3) return fecha
    return "${partes[2]}/${partes[1]}/${partes[0]}"
}

private fun etiquetaDia(fecha: String): String {
    val partes = fecha.take(10).split("-")
    if (partes.size != 3) return fecha
    return "${partes[2]}/${partes[1]}"
}

private fun nombreDiaSemana(fecha: String): String {
    val cal = parseFecha(fecha) ?: return ""
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SUNDAY -> "Domingo"
        Calendar.MONDAY -> "Lunes"
        Calendar.TUESDAY -> "Martes"
        Calendar.WEDNESDAY -> "Miércoles"
        Calendar.THURSDAY -> "Jueves"
        Calendar.FRIDAY -> "Viernes"
        Calendar.SATURDAY -> "Sábado"
        else -> ""
    }
}

private fun etiquetaMes(fechaYm: String): String {
    val partes = fechaYm.split("-")
    if (partes.size != 2) return fechaYm
    val meses = listOf(
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic",
    )
    val mes = partes[1].toIntOrNull()?.coerceIn(1, 12) ?: return fechaYm
    return "${meses[mes - 1]} ${partes[0].takeLast(2)}"
}
