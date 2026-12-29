package com.bogarabbad.finapp.data.backup

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase

/** Lectura genérica de tablas de usuario para exportar sin perder columnas. */
object BackupSqlite {
    fun listUserTables(db: SQLiteDatabase): List<String> {
        db.rawQuery(
            """
            SELECT name FROM sqlite_master
            WHERE type = 'table'
              AND name NOT LIKE 'sqlite_%'
              AND name != 'android_metadata'
            ORDER BY name
            """.trimIndent(),
            null,
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.getString(0))
            }
        }
    }

    fun readTable(db: SQLiteDatabase, table: String): List<LinkedHashMap<String, Any?>> {
        db.rawQuery("SELECT * FROM $table", null).use { cursor ->
            val names = cursor.columnNames
            return buildList {
                while (cursor.moveToNext()) {
                    val row = LinkedHashMap<String, Any?>()
                    names.forEachIndexed { index, name ->
                        row[name] = cursorValue(cursor, index)
                    }
                    add(row)
                }
            }
        }
    }

    fun tableCsv(db: SQLiteDatabase, table: String): String {
        db.rawQuery("SELECT * FROM $table", null).use { cursor ->
            val headers = cursor.columnNames.toList()
            val rows = buildList {
                while (cursor.moveToNext()) {
                    add(headers.indices.map { index -> cursorValue(cursor, index) })
                }
            }
            return CsvWriter.write(headers, rows)
        }
    }

    fun cursorValue(cursor: Cursor, index: Int): Any? {
        return when (cursor.getType(index)) {
            Cursor.FIELD_TYPE_NULL -> null
            Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
            Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index)
            else -> cursor.getString(index)
        }
    }
}
