-- Migración 009: introduce seeds (categoría GENERAL + cuenta principal).
-- La definición canónica e idempotente está en db/seed.sql
-- (FinAppDatabase la revalida al final de cada create/upgrade).

PRAGMA foreign_keys = ON;
