package com.bogarabbad.finapp.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.CuentaAgrupacion
import com.bogarabbad.finapp.data.local.model.CuentaAgrupacionDetalle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CuentaAgrupacionDao(
    private val db: SQLiteDatabase,
) {
    fun listDetalles(usuarioId: Long = LocalUsuario.ID): List<CuentaAgrupacionDetalle> {
        val agrupaciones = listAgrupaciones(usuarioId)
        if (agrupaciones.isEmpty()) return emptyList()
        val miembros = listMiembrosPorAgrupacion(usuarioId)
        val cuentas = CuentaDao(db).getAll(usuarioId).associateBy { it.id }
        return agrupaciones.map { grupo ->
            val ids = miembros[grupo.id].orEmpty()
            CuentaAgrupacionDetalle(
                agrupacion = grupo,
                cuentas = ids.mapNotNull { cuentas[it] },
            )
        }
    }

    fun listAgrupaciones(usuarioId: Long = LocalUsuario.ID): List<CuentaAgrupacion> {
        db.rawQuery(
            """
            SELECT ID, USUARIO_ID, CLAVE, NOMBRE, DESCRIPCION, ORDEN,
                CREADO_EN, ACTUALIZADO_EN
            FROM CUENTAS_AGRUPACIONES
            WHERE USUARIO_ID = ?
            ORDER BY ORDEN ASC, NOMBRE COLLATE NOCASE
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toAgrupacion())
            }
        }
    }

    fun getById(id: Long, usuarioId: Long = LocalUsuario.ID): CuentaAgrupacion? {
        db.rawQuery(
            """
            SELECT ID, USUARIO_ID, CLAVE, NOMBRE, DESCRIPCION, ORDEN,
                CREADO_EN, ACTUALIZADO_EN
            FROM CUENTAS_AGRUPACIONES
            WHERE ID = ? AND USUARIO_ID = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(id.toString(), usuarioId.toString()),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toAgrupacion() else null
        }
    }

    fun insert(agrupacion: CuentaAgrupacion): Long {
        val values = ContentValues().apply {
            put("USUARIO_ID", agrupacion.usuarioId)
            put("CLAVE", agrupacion.clave.trim())
            put("NOMBRE", agrupacion.nombre.trim())
            put("DESCRIPCION", agrupacion.descripcion?.trim().orEmpty().ifBlank { null })
            put("ORDEN", agrupacion.orden)
            put("CREADO_EN", now())
            put("ACTUALIZADO_EN", now())
        }
        return db.insertOrThrow("CUENTAS_AGRUPACIONES", null, values)
    }

    fun update(agrupacion: CuentaAgrupacion): Int {
        val values = ContentValues().apply {
            put("CLAVE", agrupacion.clave.trim())
            put("NOMBRE", agrupacion.nombre.trim())
            put("DESCRIPCION", agrupacion.descripcion?.trim().orEmpty().ifBlank { null })
            put("ORDEN", agrupacion.orden)
            put("ACTUALIZADO_EN", now())
        }
        return db.update(
            "CUENTAS_AGRUPACIONES",
            values,
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(agrupacion.id.toString(), agrupacion.usuarioId.toString()),
        )
    }

    fun delete(id: Long, usuarioId: Long = LocalUsuario.ID): Int {
        return db.delete(
            "CUENTAS_AGRUPACIONES",
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    fun listCuentaIds(agrupacionId: Long, usuarioId: Long = LocalUsuario.ID): List<Long> {
        db.rawQuery(
            """
            SELECT CUENTA_ID
            FROM CUENTAS_AGRUPACION_MIEMBROS
            WHERE AGRUPACION_ID = ? AND USUARIO_ID = ?
            ORDER BY CUENTA_ID
            """.trimIndent(),
            arrayOf(agrupacionId.toString(), usuarioId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) {
                    add(cursor.getLong(0))
                }
            }
        }
    }

    fun replaceMiembros(
        agrupacionId: Long,
        cuentaIds: Collection<Long>,
        usuarioId: Long = LocalUsuario.ID,
    ) {
        db.delete(
            "CUENTAS_AGRUPACION_MIEMBROS",
            "AGRUPACION_ID = ? AND USUARIO_ID = ?",
            arrayOf(agrupacionId.toString(), usuarioId.toString()),
        )
        val stamp = now()
        cuentaIds.distinct().forEach { cuentaId ->
            val values = ContentValues().apply {
                put("AGRUPACION_ID", agrupacionId)
                put("CUENTA_ID", cuentaId)
                put("USUARIO_ID", usuarioId)
                put("CREADO_EN", stamp)
            }
            db.insertOrThrow("CUENTAS_AGRUPACION_MIEMBROS", null, values)
        }
    }

    private fun listMiembrosPorAgrupacion(usuarioId: Long): Map<Long, List<Long>> {
        db.rawQuery(
            """
            SELECT AGRUPACION_ID, CUENTA_ID
            FROM CUENTAS_AGRUPACION_MIEMBROS
            WHERE USUARIO_ID = ?
            ORDER BY AGRUPACION_ID, CUENTA_ID
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            val map = linkedMapOf<Long, MutableList<Long>>()
            while (cursor.moveToNext()) {
                val agrupacionId = cursor.getLong(0)
                val cuentaId = cursor.getLong(1)
                map.getOrPut(agrupacionId) { mutableListOf() }.add(cuentaId)
            }
            return map
        }
    }

    private fun Cursor.toAgrupacion(): CuentaAgrupacion {
        return CuentaAgrupacion(
            id = getLong(getColumnIndexOrThrow("ID")),
            usuarioId = getLong(getColumnIndexOrThrow("USUARIO_ID")),
            clave = getString(getColumnIndexOrThrow("CLAVE")),
            nombre = getString(getColumnIndexOrThrow("NOMBRE")),
            descripcion = getStringOrNull("DESCRIPCION"),
            orden = getInt(getColumnIndexOrThrow("ORDEN")),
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
