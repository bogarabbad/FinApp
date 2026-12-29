package com.bogarabbad.finapp.data.backup

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.bogarabbad.finapp.data.local.db.FinAppDatabase
import com.bogarabbad.finapp.data.local.db.SchemaVersion
import com.bogarabbad.finapp.data.settings.AppSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupRepository(
    context: Context,
    private val database: FinAppDatabase,
    private val appSettings: AppSettings,
) {
    private val appContext = context.applicationContext

    suspend fun exportTo(uri: Uri): String = withContext(Dispatchers.IO) {
        val snapshot = captureSnapshot()
        val analytics = BackupAnalytics.exportAll(database.readableDatabase)
        val fileName = BackupArchive.suggestedFileName(snapshot.exportedAt)
        appContext.contentResolver.openOutputStream(uri)?.use { output ->
            BackupArchive.write(output, snapshot, analytics, BackupArchive.readme())
        } ?: throw BackupException("No se pudo guardar el archivo.")
        fileName
    }

    suspend fun preview(uri: Uri): BackupPreview = withContext(Dispatchers.IO) {
        BackupJson.preview(readSnapshot(uri))
    }

    suspend fun importFrom(uri: Uri) = withContext(Dispatchers.IO) {
        val snapshot = readSnapshot(uri)
        restore(snapshot)
    }

    fun suggestedExportName(): String {
        return BackupArchive.suggestedFileName(nowIso())
    }

    private fun readSnapshot(uri: Uri): BackupSnapshot {
        val snapshot = appContext.contentResolver.openInputStream(uri)?.use { input ->
            BackupArchive.readSnapshot(input)
        } ?: throw BackupException("No se pudo leer el archivo.")
        if (snapshot.schemaVersion > SchemaVersion.CURRENT) {
            throw BackupException(
                "Este respaldo es de una versión más nueva de FinApp. Actualiza la app para cargarlo.",
            )
        }
        return snapshot
    }

    private fun captureSnapshot(): BackupSnapshot {
        val db = database.readableDatabase
        val tables = LinkedHashMap<String, List<LinkedHashMap<String, Any?>>>()
        BackupTables.insertOrder(BackupSqlite.listUserTables(db)).forEach { table ->
            tables[table] = BackupSqlite.readTable(db, table)
        }
        return BackupSnapshot(
            formatVersion = BackupTables.FORMAT_VERSION,
            schemaVersion = SchemaVersion.CURRENT,
            exportedAt = nowIso(),
            appVersion = appVersion(),
            settings = appSettings.snapshot(),
            tables = tables,
        )
    }

    private fun restore(snapshot: BackupSnapshot) {
        val db = database.writableDatabase
        db.beginTransaction()
        try {
            val currentTables = BackupSqlite.listUserTables(db)
            BackupTables.deleteOrder(currentTables).forEach { table ->
                db.delete(table, null, null)
            }
            BackupTables.insertOrder(currentTables).forEach { table ->
                val rows = snapshot.tables[table].orEmpty()
                val columns = tableColumns(db, table)
                rows.forEach { row -> insertRow(db, table, columns, row) }
            }
            BackupTables.sequenceTables(currentTables).forEach { table ->
                syncSequence(db, table)
            }
            database.reapplyRulesAndSeed(db)
            db.setTransactionSuccessful()
        } catch (error: BackupException) {
            throw error
        } catch (error: Exception) {
            throw BackupException("No se pudo cargar el respaldo. Los datos actuales se conservaron.", error)
        } finally {
            db.endTransaction()
        }
        appSettings.restore(snapshot.settings)
    }

    private fun insertRow(
        db: SQLiteDatabase,
        table: String,
        columns: Set<String>,
        row: Map<String, Any?>,
    ) {
        val values = ContentValues()
        row.forEach { (column, value) ->
            if (column !in columns) return@forEach
            when (value) {
                null -> values.putNull(column)
                is Long -> values.put(column, value)
                is Int -> values.put(column, value)
                is Double -> values.put(column, value)
                is Float -> values.put(column, value)
                is Boolean -> values.put(column, if (value) 1 else 0)
                else -> values.put(column, value.toString())
            }
        }
        val id = db.insertOrThrow(table, null, values)
        if (id == -1L) {
            throw BackupException("El respaldo está incompleto o dañado.")
        }
    }

    private fun tableColumns(db: SQLiteDatabase, table: String): Set<String> {
        db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            return buildSet {
                while (cursor.moveToNext()) add(cursor.getString(nameIndex))
            }
        }
    }

    private fun syncSequence(db: SQLiteDatabase, table: String) {
        if ("ID" !in tableColumns(db, table)) return
        val maxId = db.rawQuery("SELECT IFNULL(MAX(ID), 0) FROM $table", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        }
        val updated = db.compileStatement(
            "UPDATE sqlite_sequence SET seq = ? WHERE name = ?",
        ).use { statement ->
            statement.bindLong(1, maxId)
            statement.bindString(2, table)
            statement.executeUpdateDelete()
        }
        if (updated == 0 && maxId > 0) {
            db.execSQL(
                "INSERT INTO sqlite_sequence(name, seq) VALUES (?, ?)",
                arrayOf<Any>(table, maxId),
            )
        }
    }

    private fun appVersion(): String {
        return runCatching {
            appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    private fun nowIso(): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        format.timeZone = TimeZone.getDefault()
        return format.format(Date())
    }
}
