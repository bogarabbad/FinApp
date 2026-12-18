package com.bogarabbad.finapp.data.local.model

/**
 * Movimiento planeado (forecast).
 * Independiente de cuentas y del kardex contable.
 */
data class MovimientoPlaneado(
    val id: Long = 0,
    val usuarioId: Long = 0,
    /** Presupuesto al que pertenece el planeado (forecast). */
    val presupuestoId: Long? = null,
    val presupuestoNombre: String? = null,
    val categoriaId: Long? = null,
    val categoriaNombre: String? = null,
    /** 1 = entrada, -1 = salida. */
    val direccion: Int = -1,
    /**
     * Fecha esperada (`yyyy-MM-dd`) para la que hay que tener el monto
     * disponible y efectuar el pago (o cobrar la entrada).
     */
    val fechaEstimada: String,
    val monto: Double,
    val esRecurrente: Boolean = false,
    /**
     * Frecuencia predefinida (diario / semanal / mensual / anual legacy).
     * Nulo si [diasPeriodo] define un intervalo manual en días.
     */
    val periodo: PeriodoPlaneado? = null,
    /** Cada N días. Mutuamente exclusivo con [periodo] cuando es recurrente. */
    val diasPeriodo: Int? = null,
    val cantidadPagos: Int? = null,
    val descripcion: String,
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
) {
    /** Etiqueta legible de la frecuencia (solo si es recurrente). */
    fun etiquetaFrecuencia(): String? {
        if (!esRecurrente) return null
        val dias = diasPeriodo
        if (dias != null && dias >= 1) {
            return if (dias == 1) "cada día" else "cada $dias días"
        }
        val p = periodo ?: return null
        return "cada ${p.etiqueta.lowercase()}"
    }
}

/**
 * Frecuencias predefinidas de un planeado recurrente.
 * Para un intervalo manual en días se usa [MovimientoPlaneado.diasPeriodo]
 * con [periodo] nulo.
 */
enum class PeriodoPlaneado(val storage: String, val etiqueta: String) {
    DIA("DIA", "Diario"),
    SEMANA("SEMANA", "Semanal"),
    MES("MES", "Mensual"),
    /** Solo lectura de datos legacy; no se ofrece al crear/editar. */
    ANIO("ANIO", "Anual"),
    ;

    companion object {
        /** Opciones seleccionables en el editor (sin anual legacy). */
        val seleccionables: List<PeriodoPlaneado> = listOf(DIA, SEMANA, MES)

        fun fromStorage(value: String?): PeriodoPlaneado? {
            if (value.isNullOrBlank()) return null
            return entries.firstOrNull { it.storage.equals(value, ignoreCase = true) }
        }
    }
}
