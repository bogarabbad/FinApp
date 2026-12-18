package com.bogarabbad.finapp.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.model.Presupuesto
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PresupuestoDao(
    private val db: SQLiteDatabase,
) {
    fun getAll(usuarioId: Long = LocalUsuario.ID): List<Presupuesto> {
        db.rawQuery(
            """
            SELECT ID, USUARIO_ID, CLAVE, NOMBRE, DESCRIPCION,
                CREADO_EN, ACTUALIZADO_EN
            FROM PRESUPUESTO
            WHERE USUARIO_ID = ?
            ORDER BY NOMBRE COLLATE NOCASE
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toPresupuesto())
            }
        }
    }

    fun getById(id: Long, usuarioId: Long = LocalUsuario.ID): Presupuesto? {
        db.rawQuery(
            """
            SELECT ID, USUARIO_ID, CLAVE, NOMBRE, DESCRIPCION,
                CREADO_EN, ACTUALIZADO_EN
            FROM PRESUPUESTO
            WHERE ID = ? AND USUARIO_ID = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(id.toString(), usuarioId.toString()),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toPresupuesto() else null
        }
    }

    /** Siguiente clave consecutiva con prefijo `PR` (PR1, PR2, …). */
    fun nextClave(usuarioId: Long = LocalUsuario.ID): String {
        db.rawQuery(
            """
            SELECT CLAVE
            FROM PRESUPUESTO
            WHERE USUARIO_ID = ?
              AND UPPER(CLAVE) GLOB 'PR[0-9]*'
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            var max = 0
            while (cursor.moveToNext()) {
                val clave = cursor.getString(0).orEmpty()
                val numero = CLAVE_PR_REGEX.matchEntire(clave)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.toIntOrNull()
                    ?: continue
                if (numero > max) max = numero
            }
            return "PR${max + 1}"
        }
    }

    fun insert(item: Presupuesto): Long {
        val values = ContentValues().apply {
            put("USUARIO_ID", item.usuarioId)
            put("CLAVE", item.clave.trim())
            put("NOMBRE", item.nombre.trim())
            put("DESCRIPCION", item.descripcion?.trim().orEmpty().ifBlank { null })
            put("CREADO_EN", now())
            put("ACTUALIZADO_EN", now())
        }
        return db.insertOrThrow("PRESUPUESTO", null, values)
    }

    fun update(item: Presupuesto): Int {
        val values = ContentValues().apply {
            put("CLAVE", item.clave.trim())
            put("NOMBRE", item.nombre.trim())
            put("DESCRIPCION", item.descripcion?.trim().orEmpty().ifBlank { null })
            put("ACTUALIZADO_EN", now())
        }
        return db.update(
            "PRESUPUESTO",
            values,
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(item.id.toString(), item.usuarioId.toString()),
        )
    }

    fun delete(id: Long, usuarioId: Long = LocalUsuario.ID): Int {
        return db.delete(
            "PRESUPUESTO",
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    private fun Cursor.toPresupuesto(): Presupuesto {
        return Presupuesto(
            id = getLong(getColumnIndexOrThrow("ID")),
            usuarioId = getLong(getColumnIndexOrThrow("USUARIO_ID")),
            clave = getString(getColumnIndexOrThrow("CLAVE")),
            nombre = getString(getColumnIndexOrThrow("NOMBRE")),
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
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
    }

    companion object {
        private val CLAVE_PR_REGEX = Regex("^PR(\\d+)$", RegexOption.IGNORE_CASE)
    }
}
