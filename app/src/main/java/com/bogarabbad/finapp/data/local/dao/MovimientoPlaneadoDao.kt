package com.bogarabbad.finapp.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.model.MovimientoPlaneado
import com.bogarabbad.finapp.data.local.model.PeriodoPlaneado
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MovimientoPlaneadoDao(
    private val db: SQLiteDatabase,
) {
    fun getAll(usuarioId: Long = LocalUsuario.ID): List<MovimientoPlaneado> {
        db.rawQuery(
            """
            SELECT
                p.ID, p.USUARIO_ID, p.PRESUPUESTO, p.CATEGORIA, p.DIRECCION,
                p.FECHA_ESTIMADA, p.MONTO, p.ES_RECURRENTE, p.PERIODO, p.DIAS_PERIODO,
                p.CANTIDAD_PAGOS, p.DESCRIPCION, p.CREADO_EN, p.ACTUALIZADO_EN,
                cat.NOMBRE AS CATEGORIA_NOMBRE,
                pr.NOMBRE AS PRESUPUESTO_NOMBRE
            FROM MOVIMIENTO_PLANEADO p
            LEFT JOIN MOVIMIENTOS_CATEGORIAS cat ON cat.ID = p.CATEGORIA
            LEFT JOIN PRESUPUESTO pr ON pr.ID = p.PRESUPUESTO
            WHERE p.USUARIO_ID = ?
            ORDER BY p.FECHA_ESTIMADA ASC, p.ID ASC
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toPlaneado())
            }
        }
    }

    fun listByPresupuesto(
        presupuestoId: Long,
        usuarioId: Long = LocalUsuario.ID,
    ): List<MovimientoPlaneado> {
        db.rawQuery(
            """
            SELECT
                p.ID, p.USUARIO_ID, p.PRESUPUESTO, p.CATEGORIA, p.DIRECCION,
                p.FECHA_ESTIMADA, p.MONTO, p.ES_RECURRENTE, p.PERIODO, p.DIAS_PERIODO,
                p.CANTIDAD_PAGOS, p.DESCRIPCION, p.CREADO_EN, p.ACTUALIZADO_EN,
                cat.NOMBRE AS CATEGORIA_NOMBRE,
                pr.NOMBRE AS PRESUPUESTO_NOMBRE
            FROM MOVIMIENTO_PLANEADO p
            LEFT JOIN MOVIMIENTOS_CATEGORIAS cat ON cat.ID = p.CATEGORIA
            LEFT JOIN PRESUPUESTO pr ON pr.ID = p.PRESUPUESTO
            WHERE p.USUARIO_ID = ? AND p.PRESUPUESTO = ?
            ORDER BY p.FECHA_ESTIMADA ASC, p.ID ASC
            """.trimIndent(),
            arrayOf(usuarioId.toString(), presupuestoId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toPlaneado())
            }
        }
    }

    fun getById(id: Long, usuarioId: Long = LocalUsuario.ID): MovimientoPlaneado? {
        db.rawQuery(
            """
            SELECT
                p.ID, p.USUARIO_ID, p.PRESUPUESTO, p.CATEGORIA, p.DIRECCION,
                p.FECHA_ESTIMADA, p.MONTO, p.ES_RECURRENTE, p.PERIODO, p.DIAS_PERIODO,
                p.CANTIDAD_PAGOS, p.DESCRIPCION, p.CREADO_EN, p.ACTUALIZADO_EN,
                cat.NOMBRE AS CATEGORIA_NOMBRE,
                pr.NOMBRE AS PRESUPUESTO_NOMBRE
            FROM MOVIMIENTO_PLANEADO p
            LEFT JOIN MOVIMIENTOS_CATEGORIAS cat ON cat.ID = p.CATEGORIA
            LEFT JOIN PRESUPUESTO pr ON pr.ID = p.PRESUPUESTO
            WHERE p.ID = ? AND p.USUARIO_ID = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(id.toString(), usuarioId.toString()),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toPlaneado() else null
        }
    }

    fun insert(item: MovimientoPlaneado): Long {
        val values = contentValues(item, includeCreated = true)
        return db.insertOrThrow("MOVIMIENTO_PLANEADO", null, values)
    }

    fun update(item: MovimientoPlaneado): Int {
        val values = contentValues(item, includeCreated = false)
        return db.update(
            "MOVIMIENTO_PLANEADO",
            values,
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(item.id.toString(), item.usuarioId.toString()),
        )
    }

    fun delete(id: Long, usuarioId: Long = LocalUsuario.ID): Int {
        return db.delete(
            "MOVIMIENTO_PLANEADO",
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    private fun contentValues(
        item: MovimientoPlaneado,
        includeCreated: Boolean,
    ): ContentValues {
        return ContentValues().apply {
            put("USUARIO_ID", item.usuarioId)
            if (item.presupuestoId != null) {
                put("PRESUPUESTO", item.presupuestoId)
            } else {
                putNull("PRESUPUESTO")
            }
            if (item.categoriaId != null) {
                put("CATEGORIA", item.categoriaId)
            } else {
                putNull("CATEGORIA")
            }
            put("DIRECCION", item.direccion)
            put("FECHA_ESTIMADA", item.fechaEstimada.trim())
            put("MONTO", item.monto)
            put("ES_RECURRENTE", if (item.esRecurrente) 1 else 0)
            if (item.esRecurrente && item.diasPeriodo != null) {
                putNull("PERIODO")
                put("DIAS_PERIODO", item.diasPeriodo)
            } else if (item.esRecurrente && item.periodo != null) {
                put("PERIODO", item.periodo.storage)
                putNull("DIAS_PERIODO")
            } else {
                putNull("PERIODO")
                putNull("DIAS_PERIODO")
            }
            if (item.esRecurrente && item.cantidadPagos != null) {
                put("CANTIDAD_PAGOS", item.cantidadPagos)
            } else {
                putNull("CANTIDAD_PAGOS")
            }
            put("DESCRIPCION", item.descripcion.trim())
            put("ACTUALIZADO_EN", now())
            if (includeCreated) {
                put("CREADO_EN", now())
            }
        }
    }

    private fun Cursor.toPlaneado(): MovimientoPlaneado {
        val presupuestoIndex = getColumnIndexOrThrow("PRESUPUESTO")
        val categoriaIndex = getColumnIndexOrThrow("CATEGORIA")
        val cantidadIndex = getColumnIndexOrThrow("CANTIDAD_PAGOS")
        val diasIndex = getColumnIndexOrThrow("DIAS_PERIODO")
        return MovimientoPlaneado(
            id = getLong(getColumnIndexOrThrow("ID")),
            usuarioId = getLong(getColumnIndexOrThrow("USUARIO_ID")),
            presupuestoId = if (isNull(presupuestoIndex)) null else getLong(presupuestoIndex),
            presupuestoNombre = getStringOrNull("PRESUPUESTO_NOMBRE"),
            categoriaId = if (isNull(categoriaIndex)) null else getLong(categoriaIndex),
            categoriaNombre = getStringOrNull("CATEGORIA_NOMBRE"),
            direccion = getInt(getColumnIndexOrThrow("DIRECCION")),
            fechaEstimada = getString(getColumnIndexOrThrow("FECHA_ESTIMADA")),
            monto = getDouble(getColumnIndexOrThrow("MONTO")),
            esRecurrente = getInt(getColumnIndexOrThrow("ES_RECURRENTE")) == 1,
            periodo = PeriodoPlaneado.fromStorage(getStringOrNull("PERIODO")),
            diasPeriodo = if (isNull(diasIndex)) null else getInt(diasIndex),
            cantidadPagos = if (isNull(cantidadIndex)) null else getInt(cantidadIndex),
            descripcion = getString(getColumnIndexOrThrow("DESCRIPCION")),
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
