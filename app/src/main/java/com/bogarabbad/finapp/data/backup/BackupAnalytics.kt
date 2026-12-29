package com.bogarabbad.finapp.data.backup

import android.database.sqlite.SQLiteDatabase

/**
 * CSV denormalizados para abrir en Excel, Sheets, Python o R.
 */
object BackupAnalytics {
    fun exportAll(db: SQLiteDatabase): LinkedHashMap<String, String> {
        val files = LinkedHashMap<String, String>()
        files["movimientos.csv"] = queryCsv(
            db,
            """
            SELECT
                m.ID AS id,
                m.CREADO_EN AS fecha,
                CASE
                    WHEN m.CUENTA_ORIGEN IS NOT NULL
                     AND m.CUENTA_DESTINO IS NOT NULL
                     AND m.CUENTA_ORIGEN != m.CUENTA_DESTINO
                    THEN 'transferencia'
                    WHEN m.CUENTA_DESTINO IS NOT NULL THEN 'entrada'
                    ELSE 'salida'
                END AS tipo,
                m.MONTO AS monto,
                m.DESCRIPCION AS descripcion,
                m.CATEGORIA AS categoria_id,
                cat.NOMBRE AS categoria,
                cat.CLAVE AS categoria_clave,
                cat.DIRECCION AS categoria_direccion,
                m.CUENTA_ORIGEN AS cuenta_origen_id,
                origen.NOMBRE AS cuenta_origen,
                m.CUENTA_DESTINO AS cuenta_destino_id,
                destino.NOMBRE AS cuenta_destino,
                m.ACTUALIZADO_EN AS actualizado_en
            FROM MOVIMIENTO m
            LEFT JOIN MOVIMIENTOS_CATEGORIAS cat ON cat.ID = m.CATEGORIA
            LEFT JOIN CUENTAS origen ON origen.ID = m.CUENTA_ORIGEN
            LEFT JOIN CUENTAS destino ON destino.ID = m.CUENTA_DESTINO
            ORDER BY m.CREADO_EN ASC, m.ID ASC
            """.trimIndent(),
        )
        files["cuentas.csv"] = queryCsv(
            db,
            """
            SELECT
                c.ID AS id,
                c.CLAVE AS clave,
                c.NOMBRE AS nombre,
                c.DESCRIPCION AS descripcion,
                c.CATEGORIA AS categoria_id,
                cat.CLAVE AS categoria,
                c.MONTO AS monto,
                c.ES_PRINCIPAL AS es_principal,
                c.PERMITE_NEGATIVOS AS permite_negativos,
                c.ES_SALDO_DISPONIBLE AS es_saldo_disponible,
                c.CREADO_EN AS creado_en,
                c.ACTUALIZADO_EN AS actualizado_en
            FROM CUENTAS c
            LEFT JOIN CATEGORIAS_CUENTAS cat ON cat.ID = c.CATEGORIA
            ORDER BY c.NOMBRE COLLATE NOCASE, c.ID
            """.trimIndent(),
        )
        files["categorias_movimientos.csv"] = queryCsv(
            db,
            """
            SELECT
                ID AS id, CLAVE AS clave, NOMBRE AS nombre, DESCRIPCION AS descripcion,
                DIRECCION AS direccion, ES_TRANSFERENCIA AS es_transferencia, COLOR AS color,
                CREADO_EN AS creado_en, ACTUALIZADO_EN AS actualizado_en
            FROM MOVIMIENTOS_CATEGORIAS
            ORDER BY NOMBRE COLLATE NOCASE, ID
            """.trimIndent(),
        )
        files["categorias_cuentas.csv"] = queryCsv(
            db,
            """
            SELECT
                ID AS id, CLAVE AS clave, DESCRIPCION AS descripcion,
                CREADO_EN AS creado_en, ACTUALIZADO_EN AS actualizado_en
            FROM CATEGORIAS_CUENTAS
            ORDER BY CLAVE COLLATE NOCASE, ID
            """.trimIndent(),
        )
        files["apartados.csv"] = queryCsv(
            db,
            """
            SELECT
                s.ID AS id,
                s.CUENTA AS cuenta_id,
                c.NOMBRE AS cuenta,
                s.ESTATUS AS estatus_id,
                e.NOMBRE AS estatus,
                e.DIRECCION AS direccion,
                s.MONTO AS monto,
                s.DESCRIPCION AS descripcion,
                s.MOVIMIENTO AS movimiento_id,
                CASE WHEN s.MOVIMIENTO IS NOT NULL THEN 1 ELSE 0 END AS afectado,
                s.CREADO_EN AS creado_en,
                s.ACTUALIZADO_EN AS actualizado_en
            FROM CUENTAS_SALDOS s
            LEFT JOIN CUENTAS c ON c.ID = s.CUENTA
            LEFT JOIN CUENTAS_SALDOS_ESTATUS e ON e.ID = s.ESTATUS
            ORDER BY s.CREADO_EN ASC, s.ID ASC
            """.trimIndent(),
        )
        files["estatus_apartados.csv"] = queryCsv(
            db,
            """
            SELECT
                ID AS id, CLAVE AS clave, NOMBRE AS nombre, DIRECCION AS direccion,
                CREADO_EN AS creado_en, ACTUALIZADO_EN AS actualizado_en
            FROM CUENTAS_SALDOS_ESTATUS
            ORDER BY ID
            """.trimIndent(),
        )
        files["bitacora.csv"] = queryCsv(
            db,
            """
            SELECT
                b.ID AS id,
                b.CREADO_EN AS fecha,
                b.MONTO AS monto,
                b.DESCRIPCION AS descripcion,
                b.DIRECCION AS direccion,
                b.CUENTA AS cuenta_id,
                c.NOMBRE AS cuenta,
                b.CATEGORIA AS categoria_id,
                cat.NOMBRE AS categoria,
                b.MOVIMIENTO AS movimiento_id,
                CASE WHEN b.MOVIMIENTO IS NOT NULL THEN 1 ELSE 0 END AS afectada,
                b.ACTUALIZADO_EN AS actualizado_en
            FROM BITACORA b
            LEFT JOIN CUENTAS c ON c.ID = b.CUENTA
            LEFT JOIN MOVIMIENTOS_CATEGORIAS cat ON cat.ID = b.CATEGORIA
            ORDER BY b.CREADO_EN ASC, b.ID ASC
            """.trimIndent(),
        )
        files["notas.csv"] = queryCsv(
            db,
            """
            SELECT ID AS id, TEXTO AS texto, CREADO_EN AS creado_en
            FROM DIARIO
            ORDER BY CREADO_EN ASC, ID ASC
            """.trimIndent(),
        )
        files["agrupaciones.csv"] = queryCsv(
            db,
            """
            SELECT
                ID AS id, CLAVE AS clave, NOMBRE AS nombre, DESCRIPCION AS descripcion,
                ORDEN AS orden, CREADO_EN AS creado_en, ACTUALIZADO_EN AS actualizado_en
            FROM CUENTAS_AGRUPACIONES
            ORDER BY ORDEN, NOMBRE COLLATE NOCASE, ID
            """.trimIndent(),
        )
        files["agrupacion_miembros.csv"] = queryCsv(
            db,
            """
            SELECT
                m.AGRUPACION_ID AS agrupacion_id,
                a.NOMBRE AS agrupacion,
                m.CUENTA_ID AS cuenta_id,
                c.NOMBRE AS cuenta,
                m.CREADO_EN AS creado_en
            FROM CUENTAS_AGRUPACION_MIEMBROS m
            LEFT JOIN CUENTAS_AGRUPACIONES a ON a.ID = m.AGRUPACION_ID
            LEFT JOIN CUENTAS c ON c.ID = m.CUENTA_ID
            ORDER BY a.NOMBRE COLLATE NOCASE, c.NOMBRE COLLATE NOCASE
            """.trimIndent(),
        )
        files["presupuestos.csv"] = queryCsv(
            db,
            """
            SELECT
                ID AS id, CLAVE AS clave, NOMBRE AS nombre, DESCRIPCION AS descripcion,
                CREADO_EN AS creado_en, ACTUALIZADO_EN AS actualizado_en
            FROM PRESUPUESTO
            ORDER BY NOMBRE COLLATE NOCASE, ID
            """.trimIndent(),
        )
        BackupSqlite.listUserTables(db).forEach { table ->
            files["tablas/$table.csv"] = BackupSqlite.tableCsv(db, table)
        }
        files["planeados.csv"] = queryCsv(
            db,
            """
            SELECT
                p.ID AS id,
                p.PRESUPUESTO AS presupuesto_id,
                pre.NOMBRE AS presupuesto,
                p.CATEGORIA AS categoria_id,
                cat.NOMBRE AS categoria,
                p.DIRECCION AS direccion,
                p.FECHA_ESTIMADA AS fecha_estimada,
                p.MONTO AS monto,
                p.ES_RECURRENTE AS es_recurrente,
                p.PERIODO AS periodo,
                p.DIAS_PERIODO AS dias_periodo,
                p.CANTIDAD_PAGOS AS cantidad_pagos,
                p.DESCRIPCION AS descripcion,
                p.CREADO_EN AS creado_en,
                p.ACTUALIZADO_EN AS actualizado_en
            FROM MOVIMIENTO_PLANEADO p
            LEFT JOIN PRESUPUESTO pre ON pre.ID = p.PRESUPUESTO
            LEFT JOIN MOVIMIENTOS_CATEGORIAS cat ON cat.ID = p.CATEGORIA
            ORDER BY p.FECHA_ESTIMADA ASC, p.ID ASC
            """.trimIndent(),
        )
        BackupSqlite.listUserTables(db).forEach { table ->
            files["tablas/$table.csv"] = BackupSqlite.tableCsv(db, table)
        }
        return files
    }

    private fun queryCsv(db: SQLiteDatabase, sql: String): String {
        db.rawQuery(sql, null).use { cursor ->
            val headers = cursor.columnNames.toList()
            val rows = buildList {
                while (cursor.moveToNext()) {
                    add(headers.indices.map { index -> BackupSqlite.cursorValue(cursor, index) })
                }
            }
            return CsvWriter.write(headers, rows)
        }
    }
}
