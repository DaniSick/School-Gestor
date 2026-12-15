-- Fixture used by the integration tests. Reporting period under test: 2026-01-01 .. 2026-01-31.
INSERT INTO empresas (id, nombre, razon_social, rfc, direccion, telefono, email, representante_legal, fecha_creacion) VALUES
    (1, 'Acme', 'Acme SA de CV', 'ACM010101AAA', '', '', '', '', DATE '2020-01-01'),
    (2, 'Otra', 'Otra SA de CV', 'OTR010101BBB', '', '', '', '', DATE '2020-01-01');

INSERT INTO cuentas (id, empresa_id, parent_id, numero, nombre, tipo) VALUES
    (10, 1, NULL, '1000', 'Activo', 'acumulativa'),
    (11, 1, 10, '1101', 'Caja', 'detalle'),
    (12, 1, 10, '1102', 'Bancos', 'detalle'),
    (15, 1, NULL, '2101', 'Proveedores', 'detalle'),
    (13, 1, NULL, '4101', 'Ventas', 'detalle'),
    (14, 1, NULL, '5101', 'Gastos', 'detalle'),
    (20, 2, NULL, '1101', 'Caja E2', 'detalle');

INSERT INTO tipos_polizas (id, empresa_id, tipo, descripcion) VALUES
    (1, 1, 'Dr', 'Diario'),
    (2, 1, 'Ig', 'Ingresos'),
    (3, 2, 'Dr', 'Diario');

INSERT INTO contenedores_polizas (id, empresa_id, tipo_poliza_id, descripcion, fecha, total_cargos, total_abonos, finalizado) VALUES
    (100, 1, 1, 'Saldo inicial',        DATE '2025-12-15', 500.00, 500.00, TRUE),   -- before period: saldo only
    (102, 1, 1, 'Ventas cierre de mes', DATE '2026-01-31', 250.50, 250.50, TRUE),   -- last day: included
    (101, 1, 2, 'Venta de contado',     DATE '2026-01-05', 100.00, 100.00, TRUE),
    (105, 1, 1, 'Traspaso',             DATE '2026-01-05',  10.00,  10.00, TRUE),
    (103, 1, 1, 'Borrador',             DATE '2026-01-20', 999.00, 999.00, FALSE),  -- not finalized: excluded
    (104, 1, 1, 'Febrero',              DATE '2026-02-01',  70.00,  70.00, TRUE),   -- after hasta: excluded
    (200, 2, 3, 'Otra empresa',         DATE '2026-01-10', 1000.00, 1000.00, TRUE);

INSERT INTO lineas_polizas (id, contenedor_poliza_id, cuenta_id, descripcion, cargo, abono) VALUES
    (1000, 100, 11, 'Apertura caja', 500.00, 0),
    (1001, 100, 15, 'Apertura proveedores', 0, 500.00),
    (1011, 101, 13, 'Venta', 0, 100.00),
    (1010, 101, 11, 'Cobro', 100.00, 0),
    (1020, 102, 12, 'Depósito', 250.50, 0),
    (1021, 102, 11, NULL, 0, 50.25),
    (1022, 102, 13, 'Venta', 0, 200.25),
    (1030, 103, 11, 'Borrador', 999.00, 0),
    (1031, 103, 13, 'Borrador', 0, 999.00),
    (1040, 104, 11, 'Febrero', 70.00, 0),
    (1041, 104, 12, 'Febrero', 0, 70.00),
    (1050, 105, 12, 'Traspaso', 10.00, 0),
    (1051, 105, 11, 'Traspaso', 0, 10.00),
    (2000, 200, 20, 'Otra', 1000.00, 0),
    (2001, 200, 20, 'Otra', 0, 1000.00);
