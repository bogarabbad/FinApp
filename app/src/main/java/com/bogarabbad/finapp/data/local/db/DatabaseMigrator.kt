package com.bogarabbad.finapp.data.local.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log

/**
 * Aplica migraciones incrementales desde `assets/db/migrations/`.
 *
 * Convención de archivos: `001_descripcion.sql`, `002_descripcion.sql`, …
 * El número al inicio debe coincidir con la versión de esquema destino.
 *
 * Cada archivo se valida con [MigrationSafety] antes de ejecutarse.
 * El caller ([FinAppDatabase.onUpgrade]) debe envolver el upgrade en transacción.
 */
class DatabaseMigrator(
    private val context: Context,
) {
    fun migrate(db: SQLiteDatabase, fromVersion: Int, toVersion: Int) {
        require(toVersion >= fromVersion) {
            "Versión destino ($toVersion) no puede ser menor que la origen ($fromVersion)"
        }
        if (fromVersion == toVersion) return

        for (version in (fromVersion + 1)..toVersion) {
            val assetPath = findMigrationAsset(version)
                ?: error(
                    "Falta migración para la versión $version en assets/db/migrations/. " +
                        "Añade un archivo tipo ${"%03d".format(version)}_descripcion.sql",
                )
            Log.i(TAG, "Aplicando migración: $assetPath")
            val script = context.assets.open(assetPath).use { stream ->
                stream.bufferedReader().readText()
            }
            if (version > SchemaVersion.PRODUCTION_BASELINE) {
                MigrationSafety.assertSafeMigration(script, assetPath)
            }
            SqlScriptRunner.execute(db, script)
        }
    }

    private fun findMigrationAsset(version: Int): String? {
        val prefix = "%03d_".format(version)
        val migrations = context.assets.list(MIGRATIONS_DIR).orEmpty()
        return migrations
            .firstOrNull { it.startsWith(prefix) && it.endsWith(".sql") }
            ?.let { "$MIGRATIONS_DIR/$it" }
    }

    companion object {
        private const val TAG = "DatabaseMigrator"
        private const val MIGRATIONS_DIR = "db/migrations"
    }
}
