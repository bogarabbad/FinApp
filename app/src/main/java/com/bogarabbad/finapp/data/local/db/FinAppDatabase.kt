package com.bogarabbad.finapp.data.local.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log

/**
 * Base de datos SQLite local de FinApp.
 *
 * Instalación nueva: `init.sql` + `accounting_rules.sql` + `seed.sql`.
 * Actualización: migraciones pendientes y reaplicación de reglas + seeds,
 * todo en una transacción para no dejar el esquema a medias ni perder datos.
 *
 * **Datos productivos:** desde [SchemaVersion.PRODUCTION_BASELINE] los upgrades
 * deben preservar la información del usuario (ver [MigrationSafety]).
 * No hay wipe ni recreate de la BD en [onUpgrade] / [onDowngrade].
 *
 * Los datos viven en el dispositivo. Un webservice en la nube (aún no creado)
 * podrá sincronizarlos más adelante; ver [com.bogarabbad.finapp.data.remote.CloudDataContract].
 *
 * Reglas de kardex / saldo afectado: [AccountingRules].
 * Seeds protegidos por ID: [SeedData].
 */
class FinAppDatabase private constructor(
    context: Context,
) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    SchemaVersion.CURRENT,
) {
    private val appContext = context.applicationContext
    private val migrator = DatabaseMigrator(appContext)

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        Log.i(TAG, "Creando base de datos con init.sql (versión ${SchemaVersion.CURRENT})")
        executeAsset(db, INIT_SCRIPT)
        executeAsset(db, ACCOUNTING_RULES_SCRIPT)
        executeAsset(db, SEED_SCRIPT)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        Log.i(TAG, "Actualizando base de datos de v$oldVersion a v$newVersion (preservando datos)")
        db.beginTransaction()
        try {
            migrator.migrate(db, oldVersion, newVersion)
            executeAsset(db, ACCOUNTING_RULES_SCRIPT)
            executeAsset(db, SEED_SCRIPT)
            db.setTransactionSuccessful()
            Log.i(TAG, "Upgrade a v$newVersion completado")
        } finally {
            db.endTransaction()
        }
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        if (!db.isReadOnly) {
            repairMissingColumns(db)
        }
    }

    /**
     * Red de seguridad aditiva: si una BD quedó marcada con la versión actual pero
     * sin una columna añadida por migración, la crea (sin tocar datos existentes).
     */
    private fun repairMissingColumns(db: SQLiteDatabase) {
        ensureColumn(
            db = db,
            table = "MOVIMIENTO_PLANEADO",
            column = "DIAS_PERIODO",
            ddl = "ALTER TABLE MOVIMIENTO_PLANEADO ADD COLUMN DIAS_PERIODO INTEGER " +
                "CHECK (DIAS_PERIODO IS NULL OR DIAS_PERIODO >= 1)",
        )
    }

    private fun ensureColumn(
        db: SQLiteDatabase,
        table: String,
        column: String,
        ddl: String,
    ) {
        val exists = db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            var found = false
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex).equals(column, ignoreCase = true)) {
                    found = true
                    break
                }
            }
            found
        }
        if (!exists) {
            Log.w(TAG, "Falta columna $table.$column; añadiéndola (aditivo)")
            db.execSQL(ddl)
        }
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // No borrar ni recrear la BD: eso destruiría datos productivos.
        error(
            "Downgrade de esquema no soportado ($oldVersion → $newVersion). " +
                "Los datos del dispositivo se conservan; actualiza la app a una " +
                "versión con SchemaVersion ≥ $oldVersion.",
        )
    }

    /** Reaplica triggers/vistas de kardex y seeds idempotentes. */
    fun reapplyRulesAndSeed(db: SQLiteDatabase) {
        executeAsset(db, ACCOUNTING_RULES_SCRIPT)
        executeAsset(db, SEED_SCRIPT)
    }

    private fun executeAsset(db: SQLiteDatabase, assetPath: String) {
        appContext.assets.open(assetPath).use { stream ->
            SqlScriptRunner.execute(db, stream)
        }
    }

    companion object {
        private const val TAG = "FinAppDatabase"
        const val DATABASE_NAME = "finapp.db"
        private const val INIT_SCRIPT = "db/init.sql"
        private const val ACCOUNTING_RULES_SCRIPT = "db/accounting_rules.sql"
        private const val SEED_SCRIPT = "db/seed.sql"

        @Volatile
        private var instance: FinAppDatabase? = null

        fun getInstance(context: Context): FinAppDatabase {
            return instance ?: synchronized(this) {
                instance ?: FinAppDatabase(context).also { instance = it }
            }
        }
    }
}
