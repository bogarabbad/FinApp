-- Migración 020: dirección (entrada/salida) en MOVIMIENTO_PLANEADO.
-- Aditiva. Filas existentes quedan como salida (-1), el caso más frecuente.

ALTER TABLE MOVIMIENTO_PLANEADO
    ADD COLUMN DIRECCION INTEGER NOT NULL DEFAULT -1
        CHECK (DIRECCION IN (1, -1));
