package com.bogarabbad.finapp.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.model.CuentaSaldo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CuentaSaldoDao(
    private val db: SQLiteDatabase,
) {
    fun listByCuenta(
        cuentaId: Long,
        usuarioId: Long = LocalUsuario.ID,
    ): List<CuentaSaldo> {
        db.rawQuery(
            """
            SELECT
                s.ID, s.USUARIO_ID, s.CUENTA, s.ESTATUS, s.MONTO, s.DESCRIPCION,
                s.MOVIMIENTO, s.CREADO_EN, s.ACTUALIZADO_EN,
                e.CLAVE AS ESTATUS_CLAVE, e.NOMBRE AS ESTATUS_NOMBRE,
                e.DIRECCION AS ESTATUS_DIRECCION
            FROM CUENTAS_SALDOS s
            INNER JOIN CUENTAS_SALDOS_ESTATUS e ON e.ID = s.ESTATUS
            WHERE s.USUARIO_ID = ? AND s.CUENTA = ?
            ORDER BY
                CASE WHEN s.MOVIMIENTO IS NULL THEN 0 ELSE 1 END,
                s.CREADO_EN DESC,
                s.ID DESC
            """.trimIndent(),
            arrayOf(usuarioId.toString(), cuentaId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toSaldo())
            }
        }
    }

    /** Saldos en proceso pendientes (aún no afectados), de todas las cuentas. */
    fun listPendientes(usuarioId: Long = LocalUsuario.ID): List<CuentaSaldo> {
        db.rawQuery(
            """
            SELECT
                s.ID, s.USUARIO_ID, s.CUENTA, s.ESTATUS, s.MONTO, s.DESCRIPCION,
                s.MOVIMIENTO, s.CREADO_EN, s.ACTUALIZADO_EN,
                e.CLAVE AS ESTATUS_CLAVE, e.NOMBRE AS ESTATUS_NOMBRE,
                e.DIRECCION AS ESTATUS_DIRECCION
            FROM CUENTAS_SALDOS s
            INNER JOIN CUENTAS_SALDOS_ESTATUS e ON e.ID = s.ESTATUS
            WHERE s.USUARIO_ID = ? AND s.MOVIMIENTO IS NULL
            ORDER BY s.CREADO_EN DESC, s.ID DESC
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toSaldo())
            }
        }
    }

    fun getById(id: Long, usuarioId: Long = LocalUsuario.ID): CuentaSaldo? {
        db.rawQuery(
            """
            SELECT
                s.ID, s.USUARIO_ID, s.CUENTA, s.ESTATUS, s.MONTO, s.DESCRIPCION,
                s.MOVIMIENTO, s.CREADO_EN, s.ACTUALIZADO_EN,
                e.CLAVE AS ESTATUS_CLAVE, e.NOMBRE AS ESTATUS_NOMBRE,
                e.DIRECCION AS ESTATUS_DIRECCION
            FROM CUENTAS_SALDOS s
            INNER JOIN CUENTAS_SALDOS_ESTATUS e ON e.ID = s.ESTATUS
            WHERE s.ID = ? AND s.USUARIO_ID = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(id.toString(), usuarioId.toString()),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toSaldo() else null
        }
    }

    fun insert(saldo: CuentaSaldo): Long {
        val values = ContentValues().apply {
            put("USUARIO_ID", saldo.usuarioId)
            put("CUENTA", saldo.cuentaId)
            put("ESTATUS", saldo.estatusId)
            put("MONTO", saldo.monto)
            put("DESCRIPCION", saldo.descripcion?.trim().orEmpty().ifBlank { null })
            if (saldo.movimientoId != null) {
                put("MOVIMIENTO", saldo.movimientoId)
            } else {
                putNull("MOVIMIENTO")
            }
            put("CREADO_EN", now())
            put("ACTUALIZADO_EN", now())
        }
        return db.insertOrThrow("CUENTAS_SALDOS", null, values)
    }

    fun update(saldo: CuentaSaldo): Int {
        val values = ContentValues().apply {
            put("ESTATUS", saldo.estatusId)
            put("MONTO", saldo.monto)
            put("DESCRIPCION", saldo.descripcion?.trim().orEmpty().ifBlank { null })
            put("ACTUALIZADO_EN", now())
        }
        return db.update(
            "CUENTAS_SALDOS",
            values,
            "ID = ? AND USUARIO_ID = ? AND MOVIMIENTO IS NULL",
            arrayOf(saldo.id.toString(), saldo.usuarioId.toString()),
        )
    }

    fun setMovimiento(
        id: Long,
        movimientoId: Long,
        usuarioId: Long = LocalUsuario.ID,
    ): Int {
        val values = ContentValues().apply {
            put("MOVIMIENTO", movimientoId)
            put("ACTUALIZADO_EN", now())
        }
        return db.update(
            "CUENTAS_SALDOS",
            values,
            "ID = ? AND USUARIO_ID = ? AND MOVIMIENTO IS NULL",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    fun delete(id: Long, usuarioId: Long = LocalUsuario.ID): Int {
        return db.delete(
            "CUENTAS_SALDOS",
            "ID = ? AND USUARIO_ID = ? AND MOVIMIENTO IS NULL",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    private fun Cursor.toSaldo(): CuentaSaldo {
        val movimientoIndex = getColumnIndexOrThrow("MOVIMIENTO")
        return CuentaSaldo(
            id = getLong(getColumnIndexOrThrow("ID")),
            usuarioId = getLong(getColumnIndexOrThrow("USUARIO_ID")),
            cuentaId = getLong(getColumnIndexOrThrow("CUENTA")),
            estatusId = getLong(getColumnIndexOrThrow("ESTATUS")),
            estatusClave = getStringOrNull("ESTATUS_CLAVE"),
            estatusNombre = getStringOrNull("ESTATUS_NOMBRE"),
            estatusDireccion = getInt(getColumnIndexOrThrow("ESTATUS_DIRECCION")),
            monto = getDouble(getColumnIndexOrThrow("MONTO")),
            descripcion = getStringOrNull("DESCRIPCION"),
            movimientoId = if (isNull(movimientoIndex)) null else getLong(movimientoIndex),
            creadoEn = getStringOrNull("CREADO_EN"),
            actualizadoEn = getStringOrNull("ACTUALIZADO_EN"),
        )
    }

    private fun Cursor.getStringOrNull(column: String): String? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getString(index)
    }

    private fun now(): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
    }
}
