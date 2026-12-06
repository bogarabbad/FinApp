package com.bogarabbad.finapp.data.local.db

import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class MigrationSafetyTest {

    @Test
    fun acceptsAdditiveMigration() {
        val script = """
            -- Migración segura
            ALTER TABLE CUENTAS ADD COLUMN NOTA TEXT;
            CREATE TABLE IF NOT EXISTS FOO (ID INTEGER PRIMARY KEY);
            CREATE INDEX IF NOT EXISTS IDX_FOO ON FOO (ID);
        """.trimIndent()

        assertTrue(MigrationSafety.findViolations(script).isEmpty())
        MigrationSafety.assertSafeMigration(script, "db/migrations/012_ok.sql")
    }

    @Test
    fun rejectsDropTable() {
        val script = "DROP TABLE CUENTAS;"
        assertTrue(MigrationSafety.findViolations(script).any { it.contains("DROP TABLE") })
        try {
            MigrationSafety.assertSafeMigration(script, "db/migrations/012_bad.sql")
            fail("Debía rechazar DROP TABLE")
        } catch (_: IllegalStateException) {
            // esperado
        }
    }

    @Test
    fun rejectsDeleteFrom() {
        val script = "DELETE FROM MOVIMIENTO;"
        assertTrue(MigrationSafety.findViolations(script).any { it.contains("DELETE FROM") })
    }

    @Test
    fun ignoresForbiddenKeywordsInsideComments() {
        val script = """
            -- DROP TABLE CUENTAS;
            -- DELETE FROM MOVIMIENTO;
            ALTER TABLE CUENTAS ADD COLUMN X INTEGER NOT NULL DEFAULT 0;
        """.trimIndent()
        assertTrue(MigrationSafety.findViolations(script).isEmpty())
    }
}
