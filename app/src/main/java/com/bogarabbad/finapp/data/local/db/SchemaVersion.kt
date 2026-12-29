package com.bogarabbad.finapp.data.local.db

/**
 * Versión actual del esquema SQLite.
 *
 * Debe coincidir con el número de la última migración en
 * `assets/db/migrations/` (p. ej. 001 → 1) y con el estado de `init.sql`.
 *
 * ## Datos productivos
 *
 * Desde [PRODUCTION_BASELINE] hay (o puede haber) datos reales en dispositivos.
 * **Nunca** se debe perder información de usuario en un upgrade.
 *
 * Reglas obligatorias para migraciones ≥ [PRODUCTION_BASELINE] + 1:
 * 1. Solo cambios aditivos: `ALTER TABLE … ADD COLUMN`, `CREATE TABLE IF NOT EXISTS`,
 *    `CREATE INDEX IF NOT EXISTS`, etc.
 * 2. Prohibido: `DROP TABLE`, `DELETE FROM`, `REPLACE INTO`, `INSERT OR REPLACE`,
 *    recrear la BD, o cualquier wipe. Lo valida [MigrationSafety].
 * 3. Defaults seguros en columnas nuevas (`NOT NULL DEFAULT …`) para filas existentes.
 * 4. `seed.sql` debe seguir siendo idempotente (`INSERT … WHERE NOT EXISTS`);
 *    no debe sobrescribir datos que el usuario ya modificó (salvo claves seed
 *    reservadas, como hoy).
 * 5. Actualizar `init.sql` al esquema completo más reciente (instalaciones nuevas).
 * 6. Añadir `assets/db/migrations/00N_descripcion.sql` e incrementar [CURRENT] a N.
 * 7. No soportar downgrade ([FinAppDatabase.onDowngrade] falla a propósito).
 * 8. Actualizar el respaldo (`data/backup`) para exportar tablas/columnas nuevas
 *    y para que un ZIP de esquema anterior siga importándose.
 *
 * El upgrade corre en una sola transacción: si falla, no se confirma la versión
 * nueva y SQLite revierte los cambios de esa actualización.
 */
object SchemaVersion {
    /**
     * Última versión con la que ya puede haber datos productivos en dispositivos.
     * Toda migración posterior a este valor debe preservar esos datos.
     */
    const val PRODUCTION_BASELINE = 11

    const val CURRENT = 22
}
