-- Add commercial units, immutable transaction snapshots and reversible party lifecycle.
-- A SKU keeps its current stock semantics; this migration does not convert quantities.

CREATE TYPE unit_of_measure AS ENUM (
    'UNIDAD', 'KG', 'G', 'L', 'ML', 'BOTELLA', 'CAJA', 'PAQUETE', 'SACO'
);

ALTER TABLE product
    ADD COLUMN unit_of_measure unit_of_measure,
    ADD COLUMN presentation_label VARCHAR(100);

UPDATE product
SET unit_of_measure = CASE
    WHEN sale_type = 'GRANEL' THEN 'KG'::unit_of_measure
    ELSE 'UNIDAD'::unit_of_measure
END;

UPDATE product SET unit_of_measure = 'PAQUETE', presentation_label = 'Bolsa de 1 kg'
WHERE sku = 'ARRO-0001-DEMO';
UPDATE product SET unit_of_measure = 'KG', presentation_label = 'A granel'
WHERE sku IN ('AZUC-0002-DEMO', 'ALIM-0011-DEMO');
UPDATE product SET unit_of_measure = 'BOTELLA', presentation_label = 'Botella de 1 L'
WHERE sku = 'ACEI-0003-DEMO';
UPDATE product SET unit_of_measure = 'BOTELLA', presentation_label = 'Botella de 625 ml'
WHERE sku = 'AGUA-0004-DEMO';
UPDATE product SET unit_of_measure = 'PAQUETE', presentation_label = 'Paquete de 250 g'
WHERE sku = 'CAFE-0005-DEMO';
UPDATE product SET unit_of_measure = 'CAJA', presentation_label = 'Caja de 1 L'
WHERE sku = 'LECH-0006-DEMO';
UPDATE product SET unit_of_measure = 'BOTELLA', presentation_label = 'Botella'
WHERE sku = 'DETE-0007-DEMO';
UPDATE product SET unit_of_measure = 'UNIDAD', presentation_label = 'Barra'
WHERE sku = 'JABO-0008-DEMO';
UPDATE product SET unit_of_measure = 'PAQUETE', presentation_label = 'Paquete'
WHERE sku IN ('PANA-0009-DEMO', 'GALL-0010-DEMO');

ALTER TABLE product ALTER COLUMN unit_of_measure SET NOT NULL;

ALTER TABLE order_detail
    ADD COLUMN unit_of_measure unit_of_measure,
    ADD COLUMN presentation_label VARCHAR(100);

UPDATE order_detail detail
SET unit_of_measure = product.unit_of_measure,
    presentation_label = product.presentation_label
FROM product
WHERE product.product_id = detail.id_product;

ALTER TABLE order_detail ALTER COLUMN unit_of_measure SET NOT NULL;

ALTER TABLE sale_detail
    ADD COLUMN unit_of_measure unit_of_measure,
    ADD COLUMN presentation_label VARCHAR(100);

UPDATE sale_detail detail
SET unit_of_measure = product.unit_of_measure,
    presentation_label = product.presentation_label
FROM product
WHERE product.product_id = detail.id_product;

ALTER TABLE sale_detail ALTER COLUMN unit_of_measure SET NOT NULL;

ALTER TABLE customer
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE supplier
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE INDEX idx_customer_active_full_name ON customer (active, full_name);
CREATE INDEX idx_supplier_active_name ON supplier (active, supplier_name);

ALTER TYPE permission ADD VALUE IF NOT EXISTS 'CUSTOMER_UPDATE';
ALTER TYPE permission ADD VALUE IF NOT EXISTS 'CUSTOMER_CHANGE_STATUS';
ALTER TYPE permission ADD VALUE IF NOT EXISTS 'SUPPLIER_UPDATE';
ALTER TYPE permission ADD VALUE IF NOT EXISTS 'SUPPLIER_CHANGE_STATUS';
