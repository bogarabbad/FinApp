package com.bogarabbad.finapp.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MovimientoCategoriaDao(
    private val db: SQLiteDatabase,
) {
    fun getAll(usuarioId: Long = LocalUsuario.ID): List<MovimientoCategoria> {
        db.rawQuery(
            """
            SELECT ID, USUARIO_ID, CLAVE, NOMBRE, DESCRIPCION, DIRECCION,
                ES_TRANSFERENCIA, COLOR, CREADO_EN, ACTUALIZADO_EN
            FROM MOVIMIENTOS_CATEGORIAS
            WHERE USUARIO_ID = ?
            ORDER BY DIRECCION DESC, CLAVE COLLATE NOCASE
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toCategoria())
            }
        }
    }

    fun insert(categoria: MovimientoCategoria): Long {
        val values = ContentValues().apply {
            put("USUARIO_ID", categoria.usuarioId)
            put("CLAVE", categoria.clave.trim())
            put("NOMBRE", categoria.nombre.trim())
            put("DESCRIPCION", categoria.descripcion?.trim().orEmpty().ifBlank { null })
            put("DIRECCION", categoria.direccion)
            put("COLOR", normalizeColor(categoria.color))
            put("CREADO_EN", now())
            put("ACTUALIZADO_EN", now())
        }
        return db.insertOrThrow("MOVIMIENTOS_CATEGORIAS", null, values)
    }

    fun update(categoria: MovimientoCategoria): Int {
        val values = ContentValues().apply {
            put("CLAVE", categoria.clave.trim())
            put("NOMBRE", categoria.nombre.trim())
            put("DESCRIPCION", categoria.descripcion?.trim().orEmpty().ifBlank { null })
            put("DIRECCION", categoria.direccion)
            put("COLOR", normalizeColor(categoria.color))
            put("ACTUALIZADO_EN", now())
        }
        return db.update(
            "MOVIMIENTOS_CATEGORIAS",
            values,
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(categoria.id.toString(), categoria.usuarioId.toString()),
        )
    }

    fun delete(id: Long, usuarioId: Long = LocalUsuario.ID): Int {
        return db.delete(
            "MOVIMIENTOS_CATEGORIAS",
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    private fun Cursor.toCategoria(): MovimientoCategoria {
        return MovimientoCategoria(
            id = getLong(getColumnIndexOrThrow("ID")),
            usuarioId = getLong(getColumnIndexOrThrow("USUARIO_ID")),
            clave = getString(getColumnIndexOrThrow("CLAVE")),
            nombre = getString(getColumnIndexOrThrow("NOMBRE")),
            descripcion = getStringOrNull("DESCRIPCION"),
            direccion = getInt(getColumnIndexOrThrow("DIRECCION")),
            esTransferencia = getInt(getColumnIndexOrThrow("ES_TRANSFERENCIA")) == 1,
            color = normalizeColor(getStringOrNull("COLOR")),
            creadoEn = getStringOrNull("CREADO_EN"),
            actualizadoEn = getStringOrNull("ACTUALIZADO_EN"),
        )
    }

    private fun Cursor.getStringOrNull(column: String): String? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getString(index)
    }

    private fun normalizeColor(raw: String?): String {
        val value = raw?.trim().orEmpty()
        return if (value.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
            "#${value.drop(1).uppercase()}"
        } else {
            COLOR_DEFAULT
        }
    }

    private fun now(): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
    }

    companion object {
        private const val COLOR_DEFAULT = "#5B8FA8"
    }
}
