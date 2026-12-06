package com.bogarabbad.finapp.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.model.CategoriaCuenta

class CategoriaCuentaDao(
    private val db: SQLiteDatabase,
) {
    fun getAll(usuarioId: Long = LocalUsuario.ID): List<CategoriaCuenta> {
        db.rawQuery(
            """
            SELECT ID, USUARIO_ID, CLAVE, DESCRIPCION, CREADO_EN, ACTUALIZADO_EN
            FROM CATEGORIAS_CUENTAS
            WHERE USUARIO_ID = ?
            ORDER BY CLAVE COLLATE NOCASE
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toCategoria())
            }
        }
    }

    fun getById(id: Long): CategoriaCuenta? {
        db.rawQuery(
            """
            SELECT ID, USUARIO_ID, CLAVE, DESCRIPCION, CREADO_EN, ACTUALIZADO_EN
            FROM CATEGORIAS_CUENTAS
            WHERE ID = ?
            """.trimIndent(),
            arrayOf(id.toString()),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toCategoria() else null
        }
    }

    fun insert(categoria: CategoriaCuenta): Long {
        val values = ContentValues().apply {
            put("USUARIO_ID", categoria.usuarioId)
            put("CLAVE", categoria.clave.trim())
            put("DESCRIPCION", categoria.descripcion?.trim().orEmpty().ifBlank { null })
            put("CREADO_EN", now())
            put("ACTUALIZADO_EN", now())
        }
        return db.insertOrThrow("CATEGORIAS_CUENTAS", null, values)
    }

    fun update(categoria: CategoriaCuenta): Int {
        val values = ContentValues().apply {
            put("CLAVE", categoria.clave.trim())
            put("DESCRIPCION", categoria.descripcion?.trim().orEmpty().ifBlank { null })
            put("ACTUALIZADO_EN", now())
        }
        return db.update(
            "CATEGORIAS_CUENTAS",
            values,
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(categoria.id.toString(), categoria.usuarioId.toString()),
        )
    }

    fun delete(id: Long, usuarioId: Long = LocalUsuario.ID): Int {
        return db.delete(
            "CATEGORIAS_CUENTAS",
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    private fun Cursor.toCategoria(): CategoriaCuenta {
        return CategoriaCuenta(
            id = getLong(getColumnIndexOrThrow("ID")),
            usuarioId = getLong(getColumnIndexOrThrow("USUARIO_ID")),
            clave = getString(getColumnIndexOrThrow("CLAVE")),
            descripcion = getStringOrNull("DESCRIPCION"),
            creadoEn = getStringOrNull("CREADO_EN"),
            actualizadoEn = getStringOrNull("ACTUALIZADO_EN"),
        )
    }

    private fun Cursor.getStringOrNull(column: String): String? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getString(index)
    }

    private fun now(): String {
        return java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
            .format(java.util.Date())
    }
}
