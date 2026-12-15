-- Schema produced by running the Laravel migrations (php artisan migrate) on PostgreSQL 18, dumped with pg_dump --schema-only and reduced to
-- the accounting tables plus roles/users/migrations. Simulates a database that existed before ledger-core.

CREATE TABLE contenedores_polizas (
    id bigint NOT NULL,
    empresa_id bigint NOT NULL,
    tipo_poliza_id bigint NOT NULL,
    descripcion character varying(255) NOT NULL,
    fecha date NOT NULL,
    total_cargos numeric(15,2) DEFAULT '0'::numeric NOT NULL,
    total_abonos numeric(15,2) DEFAULT '0'::numeric NOT NULL,
    finalizado boolean DEFAULT false NOT NULL,
    created_at timestamp(0) without time zone,
    updated_at timestamp(0) without time zone
);

CREATE SEQUENCE contenedores_polizas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE contenedores_polizas_id_seq OWNED BY contenedores_polizas.id;

CREATE TABLE cuentas (
    id bigint NOT NULL,
    empresa_id bigint NOT NULL,
    parent_id bigint,
    numero character varying(255) NOT NULL,
    nombre character varying(255) NOT NULL,
    tipo character varying(255) NOT NULL,
    haber numeric(15,2) DEFAULT '0'::numeric NOT NULL,
    cargo numeric(15,2) DEFAULT '0'::numeric NOT NULL,
    created_at timestamp(0) without time zone,
    updated_at timestamp(0) without time zone,
    CONSTRAINT cuentas_tipo_check CHECK (((tipo)::text = ANY ((ARRAY['acumulativa'::character varying, 'detalle'::character varying])::text[])))
);

CREATE SEQUENCE cuentas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE cuentas_id_seq OWNED BY cuentas.id;

CREATE TABLE empresas (
    id bigint NOT NULL,
    nombre character varying(255) NOT NULL,
    razon_social character varying(255) NOT NULL,
    rfc character varying(255) NOT NULL,
    direccion character varying(255) NOT NULL,
    telefono character varying(255) NOT NULL,
    email character varying(255) NOT NULL,
    representante_legal character varying(255) NOT NULL,
    fecha_creacion date NOT NULL,
    estatus boolean DEFAULT true NOT NULL,
    created_at timestamp(0) without time zone,
    updated_at timestamp(0) without time zone
);

CREATE SEQUENCE empresas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE empresas_id_seq OWNED BY empresas.id;

CREATE TABLE lineas_polizas (
    id bigint NOT NULL,
    contenedor_poliza_id bigint NOT NULL,
    cuenta_id bigint NOT NULL,
    descripcion text,
    cargo numeric(15,2) DEFAULT '0'::numeric NOT NULL,
    abono numeric(15,2) DEFAULT '0'::numeric NOT NULL,
    created_at timestamp(0) without time zone,
    updated_at timestamp(0) without time zone
);

CREATE SEQUENCE lineas_polizas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE lineas_polizas_id_seq OWNED BY lineas_polizas.id;

CREATE TABLE migrations (
    id integer NOT NULL,
    migration character varying(255) NOT NULL,
    batch integer NOT NULL
);

CREATE SEQUENCE migrations_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE migrations_id_seq OWNED BY migrations.id;

CREATE TABLE roles (
    id bigint NOT NULL,
    name character varying(255) NOT NULL,
    created_at timestamp(0) without time zone,
    updated_at timestamp(0) without time zone
);

CREATE SEQUENCE roles_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE roles_id_seq OWNED BY roles.id;

CREATE TABLE tipos_polizas (
    id bigint NOT NULL,
    empresa_id bigint NOT NULL,
    tipo character varying(255) NOT NULL,
    descripcion text,
    created_at timestamp(0) without time zone,
    updated_at timestamp(0) without time zone
);

CREATE SEQUENCE tipos_polizas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE tipos_polizas_id_seq OWNED BY tipos_polizas.id;

CREATE TABLE users (
    id bigint NOT NULL,
    name character varying(255) NOT NULL,
    ap1 character varying(255) DEFAULT ''::character varying NOT NULL,
    ap2 character varying(255) DEFAULT ''::character varying NOT NULL,
    email character varying(255) NOT NULL,
    curp character varying(255),
    sexo smallint DEFAULT '1'::smallint NOT NULL,
    id_rol bigint DEFAULT '2'::bigint NOT NULL,
    password character varying(255) NOT NULL,
    email_verified_at timestamp(0) without time zone,
    remember_token character varying(100),
    created_at timestamp(0) without time zone,
    updated_at timestamp(0) without time zone
);

CREATE SEQUENCE users_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE users_id_seq OWNED BY users.id;

ALTER TABLE ONLY contenedores_polizas ALTER COLUMN id SET DEFAULT nextval('contenedores_polizas_id_seq'::regclass);

ALTER TABLE ONLY cuentas ALTER COLUMN id SET DEFAULT nextval('cuentas_id_seq'::regclass);

ALTER TABLE ONLY empresas ALTER COLUMN id SET DEFAULT nextval('empresas_id_seq'::regclass);

ALTER TABLE ONLY lineas_polizas ALTER COLUMN id SET DEFAULT nextval('lineas_polizas_id_seq'::regclass);

ALTER TABLE ONLY migrations ALTER COLUMN id SET DEFAULT nextval('migrations_id_seq'::regclass);

ALTER TABLE ONLY roles ALTER COLUMN id SET DEFAULT nextval('roles_id_seq'::regclass);

ALTER TABLE ONLY tipos_polizas ALTER COLUMN id SET DEFAULT nextval('tipos_polizas_id_seq'::regclass);

ALTER TABLE ONLY users ALTER COLUMN id SET DEFAULT nextval('users_id_seq'::regclass);

ALTER TABLE ONLY contenedores_polizas
    ADD CONSTRAINT contenedores_polizas_pkey PRIMARY KEY (id);

ALTER TABLE ONLY cuentas
    ADD CONSTRAINT cuentas_empresa_id_numero_unique UNIQUE (empresa_id, numero);

ALTER TABLE ONLY cuentas
    ADD CONSTRAINT cuentas_pkey PRIMARY KEY (id);

ALTER TABLE ONLY empresas
    ADD CONSTRAINT empresas_nombre_unique UNIQUE (nombre);

ALTER TABLE ONLY empresas
    ADD CONSTRAINT empresas_pkey PRIMARY KEY (id);

ALTER TABLE ONLY empresas
    ADD CONSTRAINT empresas_rfc_unique UNIQUE (rfc);

ALTER TABLE ONLY lineas_polizas
    ADD CONSTRAINT lineas_polizas_pkey PRIMARY KEY (id);

ALTER TABLE ONLY migrations
    ADD CONSTRAINT migrations_pkey PRIMARY KEY (id);

ALTER TABLE ONLY roles
    ADD CONSTRAINT roles_name_unique UNIQUE (name);

ALTER TABLE ONLY roles
    ADD CONSTRAINT roles_pkey PRIMARY KEY (id);

ALTER TABLE ONLY tipos_polizas
    ADD CONSTRAINT tipos_polizas_pkey PRIMARY KEY (id);

ALTER TABLE ONLY users
    ADD CONSTRAINT users_curp_unique UNIQUE (curp);

ALTER TABLE ONLY users
    ADD CONSTRAINT users_email_unique UNIQUE (email);

ALTER TABLE ONLY users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);

CREATE INDEX contenedores_polizas_reporting_idx ON contenedores_polizas USING btree (empresa_id, finalizado, fecha);

CREATE INDEX cuentas_parent_id_index ON cuentas USING btree (parent_id);

CREATE INDEX empresas_nombre_index ON empresas USING btree (nombre);

CREATE INDEX empresas_rfc_index ON empresas USING btree (rfc);

CREATE INDEX lineas_polizas_contenedor_poliza_id_index ON lineas_polizas USING btree (contenedor_poliza_id);

CREATE INDEX lineas_polizas_cuenta_id_index ON lineas_polizas USING btree (cuenta_id);

ALTER TABLE ONLY contenedores_polizas
    ADD CONSTRAINT contenedores_polizas_empresa_id_foreign FOREIGN KEY (empresa_id) REFERENCES empresas(id) ON DELETE CASCADE;

ALTER TABLE ONLY contenedores_polizas
    ADD CONSTRAINT contenedores_polizas_tipo_poliza_id_foreign FOREIGN KEY (tipo_poliza_id) REFERENCES tipos_polizas(id) ON DELETE CASCADE;

ALTER TABLE ONLY cuentas
    ADD CONSTRAINT cuentas_empresa_id_foreign FOREIGN KEY (empresa_id) REFERENCES empresas(id) ON DELETE CASCADE;

ALTER TABLE ONLY cuentas
    ADD CONSTRAINT cuentas_parent_id_foreign FOREIGN KEY (parent_id) REFERENCES cuentas(id) ON DELETE CASCADE;

ALTER TABLE ONLY lineas_polizas
    ADD CONSTRAINT lineas_polizas_contenedor_poliza_id_foreign FOREIGN KEY (contenedor_poliza_id) REFERENCES contenedores_polizas(id) ON DELETE CASCADE;

ALTER TABLE ONLY lineas_polizas
    ADD CONSTRAINT lineas_polizas_cuenta_id_foreign FOREIGN KEY (cuenta_id) REFERENCES cuentas(id) ON DELETE CASCADE;

ALTER TABLE ONLY tipos_polizas
    ADD CONSTRAINT tipos_polizas_empresa_id_foreign FOREIGN KEY (empresa_id) REFERENCES empresas(id) ON DELETE CASCADE;

ALTER TABLE ONLY users
    ADD CONSTRAINT users_id_rol_foreign FOREIGN KEY (id_rol) REFERENCES roles(id);
