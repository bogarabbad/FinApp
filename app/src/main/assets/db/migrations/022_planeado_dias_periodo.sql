-- Migración 022: frecuencia manual en días para MOVIMIENTO_PLANEADO recurrente.
-- Si DIAS_PERIODO está definido, la frecuencia es cada N días (PERIODO nulo).
-- PERIODO DIA|SEMANA|MES|ANIO sigue aplicando cuando DIAS_PERIODO es nulo.

ALTER TABLE MOVIMIENTO_PLANEADO
    ADD COLUMN DIAS_PERIODO INTEGER
        CHECK (DIAS_PERIODO IS NULL OR DIAS_PERIODO >= 1);
