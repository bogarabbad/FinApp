-- Reglas contables / kardex (vistas y triggers).
-- Incluido desde init.sql y desde la migración que las introduce.
--
-- CUENTAS.MONTO = entradas (destino) − salidas (origen) de MOVIMIENTO.
-- CUENTAS_SALDOS está AFECTADO cuando referencia un MOVIMIENTO.

DROP VIEW IF EXISTS V_CUENTAS_SALDOS;
CREATE VIEW V_CUENTAS_SALDOS AS
SELECT
    s.ID,
    s.USUARIO_ID,
    s.CUENTA,
    s.ESTATUS,
    s.MONTO,
    s.DESCRIPCION,
    s.MOVIMIENTO,
    s.CREADO_EN,
    s.ACTUALIZADO_EN,
    CASE WHEN s.MOVIMIENTO IS NOT NULL THEN 1 ELSE 0 END AS AFECTADO
FROM CUENTAS_SALDOS s;

DROP VIEW IF EXISTS V_CUENTAS_SALDO_KARDEX;
CREATE VIEW V_CUENTAS_SALDO_KARDEX AS
SELECT
    c.ID AS CUENTA,
    c.USUARIO_ID,
    COALESCE(
        (
            SELECT SUM(
                CASE
                    WHEN m.CUENTA_DESTINO = c.ID THEN m.MONTO
                    WHEN m.CUENTA_ORIGEN = c.ID THEN -m.MONTO
                    ELSE 0
                END
            )
            FROM MOVIMIENTO m
            WHERE m.CUENTA_ORIGEN = c.ID OR m.CUENTA_DESTINO = c.ID
        ),
        0
    ) AS SALDO_KARDEX
FROM CUENTAS c;

DROP TRIGGER IF EXISTS trg_movimiento_ai_sync_cuenta_monto;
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
        ACTUALIZADO_EN = datetime('now'),
        SINCRONIZADO = 0
    WHERE ID = NEW.CUENTA_ORIGEN OR ID = NEW.CUENTA_DESTINO;
END;

DROP TRIGGER IF EXISTS trg_movimiento_au_sync_cuenta_monto;
CREATE TRIGGER trg_movimiento_au_sync_cuenta_monto
AFTER UPDATE ON MOVIMIENTO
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
        ACTUALIZADO_EN = datetime('now'),
        SINCRONIZADO = 0
    WHERE ID IN (
        OLD.CUENTA_ORIGEN,
        OLD.CUENTA_DESTINO,
        NEW.CUENTA_ORIGEN,
        NEW.CUENTA_DESTINO
    );
END;

DROP TRIGGER IF EXISTS trg_movimiento_ad_sync_cuenta_monto;
CREATE TRIGGER trg_movimiento_ad_sync_cuenta_monto
AFTER DELETE ON MOVIMIENTO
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
        ACTUALIZADO_EN = datetime('now'),
        SINCRONIZADO = 0
    WHERE ID = OLD.CUENTA_ORIGEN OR ID = OLD.CUENTA_DESTINO;
END;

-- Recalcula saldos contables existentes (idempotente).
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
    ACTUALIZADO_EN = datetime('now');
