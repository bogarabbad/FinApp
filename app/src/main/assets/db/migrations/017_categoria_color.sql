-- Migración 017: color fijo por categoría de movimiento (gráficas del dashboard).
-- Aditiva. Filas existentes reciben el default.

ALTER TABLE MOVIMIENTOS_CATEGORIAS
    ADD COLUMN COLOR TEXT NOT NULL DEFAULT '#5B8FA8';
