package com.bogarabbad.finapp.data.local.dao

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.model.CuentaSaldoEstatus

class CuentaSaldoEstatusDao(
    private val db: SQLiteDatabase,
) {
    fun getAll(usuarioId: Long = LocalUsuario.ID): List<CuentaSaldoEstatus> {
        db.rawQuery(
            """
            SELECT ID, USUARIO_ID, CLAVE, NOMBRE, DIRECCION, CREADO_EN, ACTUALIZADO_EN
            FROM CUENTAS_SALDOS_ESTATUS
            WHERE USUARIO_ID = ?
            ORDER BY DIRECCION DESC, CLAVE COLLATE NOCASE
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toEstatus())
            }
        }
    }

    fun getById(id: Long, usuarioId: Long = LocalUsuario.ID): CuentaSaldoEstatus? {
        db.rawQuery(
            """
            SELECT ID, USUARIO_ID, CLAVE, NOMBRE, DIRECCION, CREADO_EN, ACTUALIZADO_EN
            FROM CUENTAS_SALDOS_ESTATUS
            WHERE ID = ? AND USUARIO_ID = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(id.toString(), usuarioId.toString()),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toEstatus() else null
        }
    }

    private fun Cursor.toEstatus(): CuentaSaldoEstatus {
        return CuentaSaldoEstatus(
            id = getLong(getColumnIndexOrThrow("ID")),
            usuarioId = getLong(getColumnIndexOrThrow("USUARIO_ID")),
            clave = getString(getColumnIndexOrThrow("CLAVE")),
            nombre = getString(getColumnIndexOrThrow("NOMBRE")),
            direccion = getInt(getColumnIndexOrThrow("DIRECCION")),
            creadoEn = getStringOrNull("CREADO_EN"),
            actualizadoEn = getStringOrNull("ACTUALIZADO_EN"),
        )
    }

    private fun Cursor.getStringOrNull(column: String): String? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getString(index)
    }
}
