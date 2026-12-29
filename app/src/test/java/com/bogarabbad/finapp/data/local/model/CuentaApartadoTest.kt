package com.bogarabbad.finapp.data.local.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CuentaApartadoTest {
    @Test
    fun saldoDisponibleNeto_restaApartadosDelSaldoContable() {
        val cuenta = Cuenta(
            clave = "BBVA",
            nombre = "BBVA",
            monto = 5000.0,
            montoApartado = 1200.0,
        )
        assertEquals(3800.0, cuenta.saldoDisponibleNeto, 0.0001)
    }

    @Test
    fun montoApartadoPendiente_soloCuentaSalidasSinAfectar() {
        val saldos = listOf(
            CuentaSaldo(
                cuentaId = 1,
                estatusId = 1,
                estatusDireccion = -1,
                monto = 800.0,
            ),
            CuentaSaldo(
                cuentaId = 1,
                estatusId = 3,
                estatusDireccion = -1,
                monto = 200.0,
            ),
            CuentaSaldo(
                cuentaId = 1,
                estatusId = 2,
                estatusDireccion = 1,
                monto = 500.0,
            ),
            CuentaSaldo(
                cuentaId = 1,
                estatusId = 1,
                estatusDireccion = -1,
                monto = 300.0,
                movimientoId = 9,
            ),
        )
        assertEquals(1000.0, saldos.montoApartadoPendiente(), 0.0001)
        assertTrue(saldos[0].reservaSaldo)
        assertFalse(saldos[2].reservaSaldo)
        assertFalse(saldos[3].reservaSaldo)
    }
}
