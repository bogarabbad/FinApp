-- Migración 006: DESCRIPCION en CUENTAS_SALDOS (motivo/observación del saldo en proceso).
-- Debe reflejarse también en init.sql.

ALTER TABLE CUENTAS_SALDOS ADD COLUMN DESCRIPCION TEXT;
