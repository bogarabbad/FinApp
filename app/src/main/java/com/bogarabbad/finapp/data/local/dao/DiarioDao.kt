package com.bogarabbad.finapp.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.model.DiarioEntrada
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DiarioDao(
    private val db: SQLiteDatabase,
) {
    fun listRecientes(
        limit: Int = 40,
        usuarioId: Long = LocalUsuario.ID,
    ): List<DiarioEntrada> {
        db.rawQuery(
            """
            SELECT ID, USUARIO_ID, TEXTO, CREADO_EN
            FROM DIARIO
            WHERE USUARIO_ID = ?
            ORDER BY CREADO_EN DESC, ID DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(usuarioId.toString(), limit.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toEntrada())
            }
        }
    }

    fun insert(entrada: DiarioEntrada): Long {
        val values = ContentValues().apply {
            put("USUARIO_ID", entrada.usuarioId)
            put("TEXTO", entrada.texto.trim())
            put("CREADO_EN", now())
        }
        return db.insertOrThrow("DIARIO", null, values)
    }

    fun updateTexto(
        id: Long,
        texto: String,
        usuarioId: Long = LocalUsuario.ID,
    ): Int {
        val values = ContentValues().apply {
            put("TEXTO", texto.trim())
        }
        return db.update(
            "DIARIO",
            values,
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    fun delete(id: Long, usuarioId: Long = LocalUsuario.ID): Int {
        return db.delete(
            "DIARIO",
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    private fun Cursor.toEntrada(): DiarioEntrada {
        return DiarioEntrada(
            id = getLong(getColumnIndexOrThrow("ID")),
            usuarioId = getLong(getColumnIndexOrThrow("USUARIO_ID")),
            texto = getString(getColumnIndexOrThrow("TEXTO")),
            creadoEn = getStringOrNull("CREADO_EN"),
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
