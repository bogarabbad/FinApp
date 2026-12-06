-- Migración 011: PERMITE_NEGATIVOS en CUENTAS.
-- True (1) permite movimientos que dejen el saldo contable en negativo.
-- Default True para cuentas nuevas y existentes.

ALTER TABLE CUENTAS ADD COLUMN PERMITE_NEGATIVOS INTEGER NOT NULL DEFAULT 1;
