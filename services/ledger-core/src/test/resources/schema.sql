-- Mirrors the Laravel migrations (database/migrations/2023_10_10_00000{3..7}_*.php) for the columns this service reads.
CREATE TABLE empresas (
    id BIGINT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL UNIQUE,
    razon_social VARCHAR(255) NOT NULL,
    rfc VARCHAR(255) NOT NULL UNIQUE,
    direccion VARCHAR(255) NOT NULL DEFAULT '',
    telefono VARCHAR(255) NOT NULL DEFAULT '',
    email VARCHAR(255) NOT NULL DEFAULT '',
    representante_legal VARCHAR(255) NOT NULL DEFAULT '',
    fecha_creacion DATE NOT NULL DEFAULT CURRENT_DATE,
    estatus BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NULL,
    updated_at TIMESTAMP NULL
);

CREATE TABLE cuentas (
    id BIGINT PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas (id) ON DELETE CASCADE,
    parent_id BIGINT NULL REFERENCES cuentas (id) ON DELETE CASCADE,
    numero VARCHAR(255) NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    tipo VARCHAR(255) NOT NULL CHECK (tipo IN ('acumulativa', 'detalle')),
    haber DECIMAL(15, 2) NOT NULL DEFAULT 0,
    cargo DECIMAL(15, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NULL,
    updated_at TIMESTAMP NULL,
    UNIQUE (empresa_id, numero)
);

CREATE TABLE tipos_polizas (
    id BIGINT PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas (id) ON DELETE CASCADE,
    tipo VARCHAR(255) NOT NULL,
    descripcion TEXT NULL,
    created_at TIMESTAMP NULL,
    updated_at TIMESTAMP NULL
);

CREATE TABLE contenedores_polizas (
    id BIGINT PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas (id) ON DELETE CASCADE,
    tipo_poliza_id BIGINT NOT NULL REFERENCES tipos_polizas (id) ON DELETE CASCADE,
    descripcion VARCHAR(255) NOT NULL,
    fecha DATE NOT NULL,
    total_cargos DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_abonos DECIMAL(15, 2) NOT NULL DEFAULT 0,
    finalizado BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NULL,
    updated_at TIMESTAMP NULL
);

CREATE TABLE lineas_polizas (
    id BIGINT PRIMARY KEY,
    contenedor_poliza_id BIGINT NOT NULL REFERENCES contenedores_polizas (id) ON DELETE CASCADE,
    cuenta_id BIGINT NOT NULL REFERENCES cuentas (id) ON DELETE CASCADE,
    descripcion TEXT NULL,
    cargo DECIMAL(15, 2) NOT NULL DEFAULT 0,
    abono DECIMAL(15, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NULL,
    updated_at TIMESTAMP NULL
);
