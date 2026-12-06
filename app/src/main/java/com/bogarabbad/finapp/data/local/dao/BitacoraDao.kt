package com.bogarabbad.finapp.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.model.BitacoraEntrada
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BitacoraDao(
    private val db: SQLiteDatabase,
) {
    fun listPendientes(usuarioId: Long = LocalUsuario.ID): List<BitacoraEntrada> {
        db.rawQuery(
            """
            SELECT
                ID, USUARIO_ID, MONTO, DESCRIPCION, DIRECCION,
                CUENTA, CATEGORIA, MOVIMIENTO, CREADO_EN, ACTUALIZADO_EN
            FROM BITACORA
            WHERE USUARIO_ID = ? AND MOVIMIENTO IS NULL
            ORDER BY CREADO_EN DESC, ID DESC
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toEntrada())
            }
        }
    }

    fun getById(id: Long, usuarioId: Long = LocalUsuario.ID): BitacoraEntrada? {
        db.rawQuery(
            """
            SELECT
                ID, USUARIO_ID, MONTO, DESCRIPCION, DIRECCION,
                CUENTA, CATEGORIA, MOVIMIENTO, CREADO_EN, ACTUALIZADO_EN
            FROM BITACORA
            WHERE ID = ? AND USUARIO_ID = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(id.toString(), usuarioId.toString()),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toEntrada() else null
        }
    }

    fun insert(entrada: BitacoraEntrada): Long {
        val values = ContentValues().apply {
            put("USUARIO_ID", entrada.usuarioId)
            put("MONTO", entrada.monto)
            put("DESCRIPCION", entrada.descripcion?.trim().orEmpty().ifBlank { null })
            put("DIRECCION", entrada.direccion)
            putNull("CUENTA")
            putNull("CATEGORIA")
            putNull("MOVIMIENTO")
            put("CREADO_EN", now())
            put("ACTUALIZADO_EN", now())
        }
        return db.insertOrThrow("BITACORA", null, values)
    }

    fun updatePendiente(entrada: BitacoraEntrada): Int {
        val values = ContentValues().apply {
            put("MONTO", entrada.monto)
            put("DESCRIPCION", entrada.descripcion?.trim().orEmpty().ifBlank { null })
            put("DIRECCION", entrada.direccion)
            put("ACTUALIZADO_EN", now())
        }
        return db.update(
            "BITACORA",
            values,
            "ID = ? AND USUARIO_ID = ? AND MOVIMIENTO IS NULL",
            arrayOf(entrada.id.toString(), entrada.usuarioId.toString()),
        )
    }

    fun marcarAfectada(
        id: Long,
        movimientoId: Long,
        cuentaId: Long,
        categoriaId: Long,
        direccion: Int,
        descripcion: String?,
        usuarioId: Long = LocalUsuario.ID,
    ): Int {
        val values = ContentValues().apply {
            put("MOVIMIENTO", movimientoId)
            put("CUENTA", cuentaId)
            put("CATEGORIA", categoriaId)
            put("DIRECCION", direccion)
            put("DESCRIPCION", descripcion?.trim().orEmpty().ifBlank { null })
            put("ACTUALIZADO_EN", now())
        }
        return db.update(
            "BITACORA",
            values,
            "ID = ? AND USUARIO_ID = ? AND MOVIMIENTO IS NULL",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    fun deletePendiente(id: Long, usuarioId: Long = LocalUsuario.ID): Int {
        return db.delete(
            "BITACORA",
            "ID = ? AND USUARIO_ID = ? AND MOVIMIENTO IS NULL",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    private fun Cursor.toEntrada(): BitacoraEntrada {
        val cuentaIndex = getColumnIndexOrThrow("CUENTA")
        val categoriaIndex = getColumnIndexOrThrow("CATEGORIA")
        val movimientoIndex = getColumnIndexOrThrow("MOVIMIENTO")
        return BitacoraEntrada(
            id = getLong(getColumnIndexOrThrow("ID")),
            usuarioId = getLong(getColumnIndexOrThrow("USUARIO_ID")),
            monto = getDouble(getColumnIndexOrThrow("MONTO")),
            descripcion = getStringOrNull("DESCRIPCION"),
            direccion = getInt(getColumnIndexOrThrow("DIRECCION")),
            cuentaId = if (isNull(cuentaIndex)) null else getLong(cuentaIndex),
            categoriaId = if (isNull(categoriaIndex)) null else getLong(categoriaIndex),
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
