-- Migración 007: reglas contables (AFECTADO, kardex, sync de CUENTAS.MONTO).
-- La definición canónica vive en db/accounting_rules.sql y se reaplica
-- automáticamente al final de create/upgrade en FinAppDatabase.
-- Este archivo marca la versión; el contenido se ejecuta desde accounting_rules.sql.

PRAGMA foreign_keys = ON;
