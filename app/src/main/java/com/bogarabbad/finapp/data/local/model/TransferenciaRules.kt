package com.bogarabbad.finapp.data.local.model

/**
 * Reglas de una transferencia entre cuentas.
 *
 * Es un solo movimiento con origen y destino distintos. El saldo de origen
 * baja y el de destino sube por el mismo monto. No es ingreso ni egreso.
 */
object TransferenciaRules {
    const val CLAVE_CATEGORIA = "TRANSFERENCIA"

    fun validarCuentasYMonto(origenId: Long?, destinoId: Long?, monto: Double) {
        require(origenId != null && origenId > 0L) { "Elige la cuenta de origen" }
        require(destinoId != null && destinoId > 0L) { "Elige la cuenta de destino" }
        require(origenId != destinoId) {
            "La cuenta de origen y la de destino deben ser distintas"
        }
        require(monto.isFinite() && monto > 0.0) { "El monto debe ser mayor a cero" }
    }

    fun esMovimientoTransferencia(origenId: Long?, destinoId: Long?): Boolean {
        return origenId != null && destinoId != null && origenId != destinoId
    }

    /**
     * Efecto de un movimiento sobre una cuenta: destino suma, origen resta.
     * Si la cuenta no participa, el efecto es 0.
     */
    fun efectoEnCuenta(
        cuentaId: Long,
        origenId: Long?,
        destinoId: Long?,
        monto: Double,
    ): Double {
        var efecto = 0.0
        if (origenId == cuentaId) efecto -= monto
        if (destinoId == cuentaId) efecto += monto
        return efecto
    }

    /**
     * Saldo proyectado al reemplazar el movimiento anterior por el nuevo.
     * [saldoActual] ya incluye el movimiento anterior.
     */
    fun saldoTrasCambio(
        saldoActual: Double,
        cuentaId: Long,
        origenAntes: Long?,
        destinoAntes: Long?,
        montoAntes: Double,
        origenDespues: Long?,
        destinoDespues: Long?,
        montoDespues: Double,
    ): Double {
        return saldoActual -
            efectoEnCuenta(cuentaId, origenAntes, destinoAntes, montoAntes) +
            efectoEnCuenta(cuentaId, origenDespues, destinoDespues, montoDespues)
    }
}

/**
 * Alta o edición de una transferencia.
 * [id] nulo crea el movimiento; con id actualiza el existente.
 * [creadoEn] es la fecha de registro (`yyyy-MM-dd HH:mm:ss`).
 */
data class GuardarTransferencia(
    val id: Long? = null,
    val cuentaOrigenId: Long,
    val cuentaDestinoId: Long,
    val descripcion: String? = null,
    val monto: Double,
    val creadoEn: String,
)
