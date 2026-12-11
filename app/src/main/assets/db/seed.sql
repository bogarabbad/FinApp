-- Datos seed del sistema (IDs fijos).
-- Idempotente: se revalida en cada create/upgrade.
-- Los registros pueden modificarse; no deben eliminarse (la app lo bloquea).
-- IMPORTANTE (datos productivos ≥ SchemaVersion.PRODUCTION_BASELINE):
-- no borrar ni sobrescribir filas de usuario; solo asegurar IDs seed y
-- liberar claves reservadas si un registro no-seed las ocupó.

-- Si otra fila no-seed ocupó la clave reservada, la libera.
UPDATE CATEGORIAS_CUENTAS
SET
    CLAVE = 'GENERAL_USR_' || ID,
    ACTUALIZADO_EN = datetime('now')
WHERE USUARIO_ID = 0
  AND UPPER(CLAVE) = 'GENERAL'
  AND ID != 1;

INSERT INTO CATEGORIAS_CUENTAS (
    ID, USUARIO_ID, CLAVE, DESCRIPCION, CREADO_EN, ACTUALIZADO_EN
)
SELECT
    1, 0, 'GENERAL', 'Categoría general', datetime('now'), datetime('now')
WHERE NOT EXISTS (
    SELECT 1 FROM CATEGORIAS_CUENTAS WHERE ID = 1
);

UPDATE CUENTAS
SET
    CLAVE = 'PRINCIPAL_USR_' || ID,
    ACTUALIZADO_EN = datetime('now')
WHERE USUARIO_ID = 0
  AND UPPER(CLAVE) = 'PRINCIPAL'
  AND ID != 1;

INSERT INTO CUENTAS (
    ID, USUARIO_ID, CLAVE, NOMBRE, DESCRIPCION, CATEGORIA, MONTO, ES_PRINCIPAL,
    PERMITE_NEGATIVOS, CREADO_EN, ACTUALIZADO_EN
)
SELECT
    1, 0, 'PRINCIPAL', 'Cuenta principal', 'Cuenta principal del sistema', 1, 0, 0, 1,
    datetime('now'), datetime('now')
WHERE NOT EXISTS (
    SELECT 1 FROM CUENTAS WHERE ID = 1
);

-- En instalación nueva (u sin principal), la seed queda como principal.
UPDATE CUENTAS
SET
    ES_PRINCIPAL = 1,
    ACTUALIZADO_EN = datetime('now')
WHERE ID = 1
  AND USUARIO_ID = 0
  AND NOT EXISTS (
      SELECT 1 FROM CUENTAS c
      WHERE c.USUARIO_ID = 0 AND c.ES_PRINCIPAL = 1
  );

-- Categorías de movimiento seed: ENTRADA (1) / SALIDA (-1).
UPDATE MOVIMIENTOS_CATEGORIAS
SET
    CLAVE = 'ENTRADA_USR_' || ID,
    ACTUALIZADO_EN = datetime('now')
WHERE USUARIO_ID = 0
  AND UPPER(CLAVE) = 'ENTRADA'
  AND ID != 1;

UPDATE MOVIMIENTOS_CATEGORIAS
SET
    CLAVE = 'SALIDA_USR_' || ID,
    ACTUALIZADO_EN = datetime('now')
WHERE USUARIO_ID = 0
  AND UPPER(CLAVE) = 'SALIDA'
  AND ID != 2;

INSERT INTO MOVIMIENTOS_CATEGORIAS (
    ID, USUARIO_ID, CLAVE, NOMBRE, DESCRIPCION, DIRECCION, CREADO_EN, ACTUALIZADO_EN
)
SELECT
    1, 0, 'ENTRADA', 'Entrada', 'Movimiento de entrada a una cuenta', 1,
    datetime('now'), datetime('now')
WHERE NOT EXISTS (
    SELECT 1 FROM MOVIMIENTOS_CATEGORIAS WHERE ID = 1
);

INSERT INTO MOVIMIENTOS_CATEGORIAS (
    ID, USUARIO_ID, CLAVE, NOMBRE, DESCRIPCION, DIRECCION, CREADO_EN, ACTUALIZADO_EN
)
SELECT
    2, 0, 'SALIDA', 'Salida', 'Movimiento de salida de una cuenta', -1,
    datetime('now'), datetime('now')
WHERE NOT EXISTS (
    SELECT 1 FROM MOVIMIENTOS_CATEGORIAS WHERE ID = 2
);

-- Categoría reservada de transferencias. Sin ID fijo: en dispositivos
-- con datos el 3 en adelante puede ser una categoría del usuario.
-- Si alguien ya usó la clave, se libera y se conserva su fila.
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

-- Estatus de saldos en proceso / apartados.
UPDATE CUENTAS_SALDOS_ESTATUS
SET
    CLAVE = 'APARTADO_USR_' || ID,
    ACTUALIZADO_EN = datetime('now')
WHERE USUARIO_ID = 0
  AND UPPER(CLAVE) = 'APARTADO'
  AND ID != 1;

UPDATE CUENTAS_SALDOS_ESTATUS
SET
    CLAVE = 'POR_COBRAR_USR_' || ID,
    ACTUALIZADO_EN = datetime('now')
WHERE USUARIO_ID = 0
  AND UPPER(CLAVE) = 'POR_COBRAR'
  AND ID != 2;

UPDATE CUENTAS_SALDOS_ESTATUS
SET
    CLAVE = 'POR_PAGAR_USR_' || ID,
    ACTUALIZADO_EN = datetime('now')
WHERE USUARIO_ID = 0
  AND UPPER(CLAVE) = 'POR_PAGAR'
  AND ID != 3;

INSERT INTO CUENTAS_SALDOS_ESTATUS (
    ID, USUARIO_ID, CLAVE, NOMBRE, DIRECCION, CREADO_EN, ACTUALIZADO_EN
)
SELECT
    1, 0, 'APARTADO', 'Apartado', -1, datetime('now'), datetime('now')
WHERE NOT EXISTS (
    SELECT 1 FROM CUENTAS_SALDOS_ESTATUS WHERE ID = 1
);

INSERT INTO CUENTAS_SALDOS_ESTATUS (
    ID, USUARIO_ID, CLAVE, NOMBRE, DIRECCION, CREADO_EN, ACTUALIZADO_EN
)
SELECT
    2, 0, 'POR_COBRAR', 'Por cobrar', 1, datetime('now'), datetime('now')
WHERE NOT EXISTS (
    SELECT 1 FROM CUENTAS_SALDOS_ESTATUS WHERE ID = 2
);

INSERT INTO CUENTAS_SALDOS_ESTATUS (
    ID, USUARIO_ID, CLAVE, NOMBRE, DIRECCION, CREADO_EN, ACTUALIZADO_EN
)
SELECT
    3, 0, 'POR_PAGAR', 'Por pagar', -1, datetime('now'), datetime('now')
WHERE NOT EXISTS (
    SELECT 1 FROM CUENTAS_SALDOS_ESTATUS WHERE ID = 3
);

-- Mantener AUTOINCREMENT por encima de los IDs seed (si ya existe sqlite_sequence).
UPDATE sqlite_sequence
SET seq = (SELECT IFNULL(MAX(ID), 0) FROM CATEGORIAS_CUENTAS)
WHERE name = 'CATEGORIAS_CUENTAS';

UPDATE sqlite_sequence
SET seq = (SELECT IFNULL(MAX(ID), 0) FROM CUENTAS)
WHERE name = 'CUENTAS';

UPDATE sqlite_sequence
SET seq = (SELECT IFNULL(MAX(ID), 0) FROM MOVIMIENTOS_CATEGORIAS)
WHERE name = 'MOVIMIENTOS_CATEGORIAS';

UPDATE sqlite_sequence
SET seq = (SELECT IFNULL(MAX(ID), 0) FROM CUENTAS_SALDOS_ESTATUS)
WHERE name = 'CUENTAS_SALDOS_ESTATUS';
