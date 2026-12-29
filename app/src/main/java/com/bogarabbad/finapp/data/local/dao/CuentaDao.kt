package com.bogarabbad.finapp.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.model.Cuenta
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CuentaDao(
    private val db: SQLiteDatabase,
) {
    fun getAll(usuarioId: Long = LocalUsuario.ID): List<Cuenta> {
        db.rawQuery(
            """
            SELECT
                c.ID, c.USUARIO_ID, c.CLAVE, c.NOMBRE, c.DESCRIPCION,
                c.CATEGORIA, c.MONTO, c.ES_PRINCIPAL, c.PERMITE_NEGATIVOS,
                c.ES_SALDO_DISPONIBLE, c.CREADO_EN, c.ACTUALIZADO_EN,
                cat.CLAVE AS CATEGORIA_CLAVE,
                $MONTO_APARTADO_SQL AS MONTO_APARTADO
            FROM CUENTAS c
            LEFT JOIN CATEGORIAS_CUENTAS cat ON cat.ID = c.CATEGORIA
            WHERE c.USUARIO_ID = ?
            ORDER BY c.ES_PRINCIPAL DESC, c.NOMBRE COLLATE NOCASE
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.toCuenta())
            }
        }
    }

    fun getById(id: Long, usuarioId: Long = LocalUsuario.ID): Cuenta? {
        db.rawQuery(
            """
            SELECT
                c.ID, c.USUARIO_ID, c.CLAVE, c.NOMBRE, c.DESCRIPCION,
                c.CATEGORIA, c.MONTO, c.ES_PRINCIPAL, c.PERMITE_NEGATIVOS,
                c.ES_SALDO_DISPONIBLE, c.CREADO_EN, c.ACTUALIZADO_EN,
                cat.CLAVE AS CATEGORIA_CLAVE,
                $MONTO_APARTADO_SQL AS MONTO_APARTADO
            FROM CUENTAS c
            LEFT JOIN CATEGORIAS_CUENTAS cat ON cat.ID = c.CATEGORIA
            WHERE c.ID = ? AND c.USUARIO_ID = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(id.toString(), usuarioId.toString()),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toCuenta() else null
        }
    }

    fun getPrincipal(usuarioId: Long = LocalUsuario.ID): Cuenta? {
        db.rawQuery(
            """
            SELECT
                c.ID, c.USUARIO_ID, c.CLAVE, c.NOMBRE, c.DESCRIPCION,
                c.CATEGORIA, c.MONTO, c.ES_PRINCIPAL, c.PERMITE_NEGATIVOS,
                c.ES_SALDO_DISPONIBLE, c.CREADO_EN, c.ACTUALIZADO_EN,
                cat.CLAVE AS CATEGORIA_CLAVE,
                $MONTO_APARTADO_SQL AS MONTO_APARTADO
            FROM CUENTAS c
            LEFT JOIN CATEGORIAS_CUENTAS cat ON cat.ID = c.CATEGORIA
            WHERE c.USUARIO_ID = ? AND c.ES_PRINCIPAL = 1
            LIMIT 1
            """.trimIndent(),
            arrayOf(usuarioId.toString()),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toCuenta() else null
        }
    }

    fun clearPrincipal(usuarioId: Long = LocalUsuario.ID) {
        val values = ContentValues().apply {
            put("ES_PRINCIPAL", 0)
            put("ACTUALIZADO_EN", now())
        }
        db.update(
            "CUENTAS",
            values,
            "USUARIO_ID = ? AND ES_PRINCIPAL = 1",
            arrayOf(usuarioId.toString()),
        )
    }

    fun insert(cuenta: Cuenta): Long {
        val values = ContentValues().apply {
            put("USUARIO_ID", cuenta.usuarioId)
            put("CLAVE", cuenta.clave.trim())
            put("NOMBRE", cuenta.nombre.trim())
            put("DESCRIPCION", cuenta.descripcion?.trim().orEmpty().ifBlank { null })
            if (cuenta.categoriaId != null) put("CATEGORIA", cuenta.categoriaId) else putNull("CATEGORIA")
            put("MONTO", cuenta.monto)
            put("ES_PRINCIPAL", if (cuenta.esPrincipal) 1 else 0)
            put("PERMITE_NEGATIVOS", if (cuenta.permiteNegativos) 1 else 0)
            put("ES_SALDO_DISPONIBLE", if (cuenta.esSaldoDisponible) 1 else 0)
            put("CREADO_EN", now())
            put("ACTUALIZADO_EN", now())
        }
        return db.insertOrThrow("CUENTAS", null, values)
    }

    fun update(cuenta: Cuenta): Int {
        val values = ContentValues().apply {
            put("CLAVE", cuenta.clave.trim())
            put("NOMBRE", cuenta.nombre.trim())
            put("DESCRIPCION", cuenta.descripcion?.trim().orEmpty().ifBlank { null })
            if (cuenta.categoriaId != null) put("CATEGORIA", cuenta.categoriaId) else putNull("CATEGORIA")
            put("ES_PRINCIPAL", if (cuenta.esPrincipal) 1 else 0)
            put("PERMITE_NEGATIVOS", if (cuenta.permiteNegativos) 1 else 0)
            put("ES_SALDO_DISPONIBLE", if (cuenta.esSaldoDisponible) 1 else 0)
            put("ACTUALIZADO_EN", now())
        }
        return db.update(
            "CUENTAS",
            values,
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(cuenta.id.toString(), cuenta.usuarioId.toString()),
        )
    }

    fun delete(id: Long, usuarioId: Long = LocalUsuario.ID): Int {
        return db.delete(
            "CUENTAS",
            "ID = ? AND USUARIO_ID = ?",
            arrayOf(id.toString(), usuarioId.toString()),
        )
    }

    private fun Cursor.toCuenta(): Cuenta {
        val categoriaIndex = getColumnIndexOrThrow("CATEGORIA")
        return Cuenta(
            id = getLong(getColumnIndexOrThrow("ID")),
            usuarioId = getLong(getColumnIndexOrThrow("USUARIO_ID")),
            clave = getString(getColumnIndexOrThrow("CLAVE")),
            nombre = getString(getColumnIndexOrThrow("NOMBRE")),
            descripcion = getStringOrNull("DESCRIPCION"),
            categoriaId = if (isNull(categoriaIndex)) null else getLong(categoriaIndex),
            categoriaClave = getStringOrNull("CATEGORIA_CLAVE"),
            monto = getDouble(getColumnIndexOrThrow("MONTO")),
            esPrincipal = getInt(getColumnIndexOrThrow("ES_PRINCIPAL")) == 1,
            permiteNegativos = getInt(getColumnIndexOrThrow("PERMITE_NEGATIVOS")) == 1,
            esSaldoDisponible = getInt(getColumnIndexOrThrow("ES_SALDO_DISPONIBLE")) == 1,
            montoApartado = getDouble(getColumnIndexOrThrow("MONTO_APARTADO")),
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
        /**
         * Apartados pendientes de salida sobre la cuenta `c`.
         * Los ya afectados al kardex no cuentan: el saldo contable ya los refleja.
         */
        private const val MONTO_APARTADO_SQL = """
            (
                SELECT COALESCE(SUM(s.MONTO), 0)
                FROM CUENTAS_SALDOS s
                INNER JOIN CUENTAS_SALDOS_ESTATUS e ON e.ID = s.ESTATUS
                WHERE s.CUENTA = c.ID
                  AND s.MOVIMIENTO IS NULL
                  AND e.DIRECCION = -1
            )
        """
    }
}
