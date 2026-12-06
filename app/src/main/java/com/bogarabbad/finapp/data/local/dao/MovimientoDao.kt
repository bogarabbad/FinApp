package com.bogarabbad.finapp.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import com.bogarabbad.finapp.data.local.model.Movimiento
import com.bogarabbad.finapp.data.local.model.MovimientoFiltro
import com.bogarabbad.finapp.data.local.model.NuevoMovimiento
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MovimientoDao(
    private val db: SQLiteDatabase,
) {
    fun list(
        filtro: MovimientoFiltro,
        usuarioId: Long = LocalUsuario.ID,
    ): List<Movimiento> {
        val args = mutableListOf(usuarioId.toString())
        val where = buildString {
            append("m.USUARIO_ID = ?")
            if (!filtro.fechaDesde.isNullOrBlank()) {
                append(" AND date(m.CREADO_EN) >= date(?)")
                args.add(filtro.fechaDesde.trim())
            }
            if (!filtro.fechaHasta.isNullOrBlank()) {
                append(" AND date(m.CREADO_EN) <= date(?)")
                args.add(filtro.fechaHasta.trim())
            }
            if (filtro.categoriaId != null) {
                append(" AND m.CATEGORIA = ?")
                args.add(filtro.categoriaId.toString())
            }
        }

        db.rawQuery(
            """
            SELECT
                m.ID, m.USUARIO_ID,
                m.CUENTA_ORIGEN, origen.NOMBRE AS CUENTA_ORIGEN_NOMBRE,
                m.CUENTA_DESTINO, destino.NOMBRE AS CUENTA_DESTINO_NOMBRE,
                m.CATEGORIA, cat.CLAVE AS CATEGORIA_CLAVE, cat.NOMBRE AS CATEGORIA_NOMBRE,
                cat.DIRECCION AS CATEGORIA_DIRECCION,
                m.DESCRIPCION, m.MONTO, m.CREADO_EN, m.ACTUALIZADO_EN
            FROM MOVIMIENTO m
            LEFT JOIN CUENTAS origen ON origen.ID = m.CUENTA_ORIGEN
            LEFT JOIN CUENTAS destino ON destino.ID = m.CUENTA_DESTINO
            INNER JOIN MOVIMIENTOS_CATEGORIAS cat ON cat.ID = m.CATEGORIA
            WHERE $where
            ORDER BY m.CREADO_EN DESC, m.ID DESC
            """.trimIndent(),
            args.toTypedArray(),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toMovimiento())
            }
        }
    }

    /**
     * Kardex de una cuenta en orden cronológico, con saldo acumulado.
     * Entrada = CUENTA_DESTINO; salida = CUENTA_ORIGEN.
     */
    fun listKardex(
        cuentaId: Long,
        usuarioId: Long = LocalUsuario.ID,
    ): List<CuentaKardexLinea> {
        db.rawQuery(
            """
            SELECT
                m.ID,
                m.CUENTA_ORIGEN,
                m.CUENTA_DESTINO,
                m.DESCRIPCION,
                m.MONTO,
                m.CREADO_EN,
                cat.NOMBRE AS CATEGORIA_NOMBRE,
                cat.CLAVE AS CATEGORIA_CLAVE
            FROM MOVIMIENTO m
            INNER JOIN MOVIMIENTOS_CATEGORIAS cat ON cat.ID = m.CATEGORIA
            WHERE m.USUARIO_ID = ?
              AND (m.CUENTA_ORIGEN = ? OR m.CUENTA_DESTINO = ?)
            ORDER BY m.CREADO_EN ASC, m.ID ASC
            """.trimIndent(),
            arrayOf(usuarioId.toString(), cuentaId.toString(), cuentaId.toString()),
        ).use { cursor ->
            var saldo = 0.0
            return buildList {
                while (cursor.moveToNext()) {
                    val origenIndex = cursor.getColumnIndexOrThrow("CUENTA_ORIGEN")
                    val destinoIndex = cursor.getColumnIndexOrThrow("CUENTA_DESTINO")
                    val monto = cursor.getDouble(cursor.getColumnIndexOrThrow("MONTO"))
                    val esOrigen = !cursor.isNull(origenIndex) &&
                        cursor.getLong(origenIndex) == cuentaId
                    val esDestino = !cursor.isNull(destinoIndex) &&
                        cursor.getLong(destinoIndex) == cuentaId
                    val entrada = if (esDestino) monto else 0.0
                    val salida = if (esOrigen) monto else 0.0
                    saldo += entrada - salida
                    val concepto = cursor.getStringOrNull("CATEGORIA_NOMBRE")
                        ?.takeIf { it.isNotBlank() }
                        ?: cursor.getStringOrNull("CATEGORIA_CLAVE").orEmpty()
                    add(
                        CuentaKardexLinea(
                            movimientoId = cursor.getLong(cursor.getColumnIndexOrThrow("ID")),
                            fecha = cursor.getStringOrNull("CREADO_EN"),
                            concepto = concepto,
                            descripcion = cursor.getStringOrNull("DESCRIPCION"),
                            entrada = entrada,
                            salida = salida,
                            saldo = saldo,
                        ),
                    )
                }
            }
        }
    }

    fun insert(nuevo: NuevoMovimiento, usuarioId: Long = LocalUsuario.ID): Long {
        val values = ContentValues().apply {
            put("USUARIO_ID", usuarioId)
            if (nuevo.cuentaOrigenId != null) {
                put("CUENTA_ORIGEN", nuevo.cuentaOrigenId)
            } else {
                putNull("CUENTA_ORIGEN")
            }
            if (nuevo.cuentaDestinoId != null) {
                put("CUENTA_DESTINO", nuevo.cuentaDestinoId)
            } else {
                putNull("CUENTA_DESTINO")
            }
            put("CATEGORIA", nuevo.categoriaId)
            put("DESCRIPCION", nuevo.descripcion?.trim().orEmpty().ifBlank { null })
            put("MONTO", nuevo.monto)
            put("CREADO_EN", now())
            put("ACTUALIZADO_EN", now())
        }
        return db.insertOrThrow("MOVIMIENTO", null, values)
    }

    private fun Cursor.toMovimiento(): Movimiento {
        val origenIndex = getColumnIndexOrThrow("CUENTA_ORIGEN")
        val destinoIndex = getColumnIndexOrThrow("CUENTA_DESTINO")
        return Movimiento(
            id = getLong(getColumnIndexOrThrow("ID")),
            usuarioId = getLong(getColumnIndexOrThrow("USUARIO_ID")),
            cuentaOrigenId = if (isNull(origenIndex)) null else getLong(origenIndex),
            cuentaOrigenNombre = getStringOrNull("CUENTA_ORIGEN_NOMBRE"),
            cuentaDestinoId = if (isNull(destinoIndex)) null else getLong(destinoIndex),
            cuentaDestinoNombre = getStringOrNull("CUENTA_DESTINO_NOMBRE"),
            categoriaId = getLong(getColumnIndexOrThrow("CATEGORIA")),
            categoriaClave = getStringOrNull("CATEGORIA_CLAVE"),
            categoriaNombre = getStringOrNull("CATEGORIA_NOMBRE"),
            categoriaDireccion = getInt(getColumnIndexOrThrow("CATEGORIA_DIRECCION")),
            descripcion = getStringOrNull("DESCRIPCION"),
            monto = getDouble(getColumnIndexOrThrow("MONTO")),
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
