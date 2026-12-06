package com.bogarabbad.finapp.data.local.db

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SqlScriptRunnerTest {

    @Test
    fun splitStatements_keepsTriggerBodyIntact() {
        val script = """
            CREATE TRIGGER trg_demo
            AFTER INSERT ON MOVIMIENTO
            BEGIN
                UPDATE CUENTAS SET MONTO = 0 WHERE ID = NEW.CUENTA_ORIGEN;
                UPDATE CUENTAS SET MONTO = 1 WHERE ID = NEW.CUENTA_DESTINO;
            END;
            PRAGMA foreign_keys = ON;
        """.trimIndent()

        val statements = SqlScriptRunner.splitStatements(script)
        assertEquals(2, statements.size)
        assertTrue(statements[0].contains("UPDATE CUENTAS SET MONTO = 0"))
        assertTrue(statements[0].trim().endsWith("END"))
        assertEquals("PRAGMA foreign_keys = ON", statements[1])
    }

    @Test
    fun splitStatements_keepsCaseInsideTriggerIntact() {
        val script = """
            CREATE TRIGGER trg_movimiento_ai_sync_cuenta_monto
            AFTER INSERT ON MOVIMIENTO
            BEGIN
                UPDATE CUENTAS
                SET
                    MONTO = (
                        SELECT COALESCE(SUM(
                            CASE
                                WHEN m.CUENTA_DESTINO = CUENTAS.ID THEN m.MONTO
                                WHEN m.CUENTA_ORIGEN = CUENTAS.ID THEN -m.MONTO
                                ELSE 0
                            END
                        ), 0)
                        FROM MOVIMIENTO m
                        WHERE m.CUENTA_ORIGEN = CUENTAS.ID OR m.CUENTA_DESTINO = CUENTAS.ID
                    ),
                    ACTUALIZADO_EN = datetime('now')
                WHERE ID = NEW.CUENTA_ORIGEN OR ID = NEW.CUENTA_DESTINO;
            END;
            UPDATE CUENTAS SET MONTO = 0;
        """.trimIndent()

        val statements = SqlScriptRunner.splitStatements(script)
        assertEquals(2, statements.size)
        assertTrue(statements[0].startsWith("CREATE TRIGGER"))
        assertTrue(statements[0].contains("CASE"))
        assertTrue(statements[0].trim().endsWith("END"))
        assertEquals("UPDATE CUENTAS SET MONTO = 0", statements[1])
    }
}
