-- Migración 014: DIARIO (ánimo / cómo me siento).
-- Dominio personal aislado del kardex y de BITACORA económica.
-- Sin FK a cuentas, categorías ni movimientos. Solo texto + CREADO_EN.

CREATE TABLE IF NOT EXISTS DIARIO (
    ID INTEGER PRIMARY KEY AUTOINCREMENT,
    USUARIO_ID INTEGER NOT NULL DEFAULT 0,
    TEXTO TEXT NOT NULL,
    CREADO_EN TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE INDEX IF NOT EXISTS IDX_DIARIO_USUARIO_CREADO
    ON DIARIO (USUARIO_ID, CREADO_EN DESC);
