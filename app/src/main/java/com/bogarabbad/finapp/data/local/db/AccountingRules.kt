package com.bogarabbad.finapp.data.local.db

/**
 * Reglas contables del modelo local.
 *
 * **Kardex (`MOVIMIENTO`)**
 * - Cada movimiento es un asiento del kardex de cuenta(s).
 * - Salida de una cuenta: `CUENTA_ORIGEN = esa cuenta`.
 * - Entrada a una cuenta: `CUENTA_DESTINO = esa cuenta`.
 * - Debe existir al menos origen o destino.
 *
 * **Saldo contable (`CUENTAS.MONTO`)**
 * - Debe coincidir con: suma(entradas) − suma(salidas) de los movimientos
 *   de esa cuenta (mantenido por triggers sobre `MOVIMIENTO`).
 * - Los saldos en proceso (`CUENTAS_SALDOS` sin movimiento) no forman parte
 *   del saldo contable hasta que se afectan.
 * - `PERMITE_NEGATIVOS`: si es false, la app rechaza movimientos cuyo saldo
 *   resultante en esa cuenta sería negativo.
 *
 * **CUENTAS_SALDOS (saldos en proceso / apartados)**
 * - Se gestionan desde el detalle de cuenta.
 * - Hasta afectarse no alteran `CUENTAS.MONTO`.
 * - Un registro está **afectado** cuando `MOVIMIENTO IS NOT NULL`:
 *   al afectar se crea el movimiento del kardex según `CUENTAS_SALDOS_ESTATUS.DIRECCION`
 *   y se vincula el ID.
 * - Ver columna calculada `AFECTADO` en la vista `V_CUENTAS_SALDOS`.
 * - Afectados: solo lectura (no editar/eliminar).
 *
 * **BITACORA (previas de gasto/movimiento)**
 * - Registro ágil fuera del kardex: solo monto + descripción.
 * - Por defecto dirección salida (-1); no altera `CUENTAS.MONTO` hasta afectar.
 * - Al **afectar** (desde Inicio) el usuario elige cuenta, concepto y descripción
 *   final; se crea `MOVIMIENTO` y se vincula `BITACORA.MOVIMIENTO`.
 *
 * **Cuenta principal (`CUENTAS.ES_PRINCIPAL`)**
 * - Como máximo una por `USUARIO_ID` (índice único parcial).
 * - Ancla prevista para el registro rápido de movimientos en la pantalla Inicio
 *   (UI de movimientos pendiente).
 */
object AccountingRules
