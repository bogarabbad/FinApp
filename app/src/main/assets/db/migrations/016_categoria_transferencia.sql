-- Migración 016: categoría reservada para transferencias entre cuentas.
-- Aditiva. No borra cuentas, movimientos ni categorías del usuario.
-- ES_TRANSFERENCIA identifica la categoría del sistema sin fijar un ID:
-- los dispositivos ya pueden tener categorías de usuario a partir del 3.
-- La dirección -1 solo cumple el CHECK de la tabla. La app no la trata
-- como egreso: una transferencia es un movimiento con origen y destino.

ALTER TABLE MOVIMIENTOS_CATEGORIAS
    ADD COLUMN ES_TRANSFERENCIA INTEGER NOT NULL DEFAULT 0
        CHECK (ES_TRANSFERENCIA IN (0, 1));

-- Libera la clave reservada si una categoría del usuario ya la usa.
-- Conserva nombre, descripción y los movimientos que apuntan a ese ID.
UPDATE MOVIMIENTOS_CATEGORIAS
SET
    CLAVE = 'TRANSFERENCIA_USR_' || ID,
    ACTUALIZADO_EN = datetime('now'),
    SINCRONIZADO = 0
WHERE USUARIO_ID = 0
  AND UPPER(CLAVE) = 'TRANSFERENCIA'
  AND ES_TRANSFERENCIA = 0;

INSERT INTO MOVIMIENTOS_CATEGORIAS (
    USUARIO_ID, CLAVE, NOMBRE, DESCRIPCION, DIRECCION, ES_TRANSFERENCIA,
    CREADO_EN, ACTUALIZADO_EN
)
SELECT
    0, 'TRANSFERENCIA', 'Transferencia',
    'Traspaso entre cuentas. No es ingreso ni egreso.',
    -1, 1, datetime('now'), datetime('now')
WHERE NOT EXISTS (
    SELECT 1 FROM MOVIMIENTOS_CATEGORIAS WHERE ES_TRANSFERENCIA = 1
);
