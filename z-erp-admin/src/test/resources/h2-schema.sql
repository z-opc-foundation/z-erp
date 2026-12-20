CREATE TABLE IF NOT EXISTS z_erp_material (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    category VARCHAR(64),
    spec VARCHAR(128),
    unit VARCHAR(16),
    price DECIMAL(18, 2),
    cost_price DECIMAL(18, 2),
    safety_stock DECIMAL(18, 2),
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    remark TEXT,
    create_time DATETIME,
    update_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_supplier (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    contact_name VARCHAR(64),
    phone VARCHAR(32),
    email VARCHAR(128),
    address VARCHAR(255),
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    remark TEXT,
    create_time DATETIME,
    update_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_warehouse (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    location VARCHAR(255),
    keeper VARCHAR(64),
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    remark TEXT,
    create_time DATETIME,
    update_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_inventory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    warehouse_id BIGINT NOT NULL,
    material_id BIGINT NOT NULL,
    quantity DECIMAL(18, 2) NOT NULL DEFAULT 0,
    create_time DATETIME,
    update_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_stock_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    warehouse_id BIGINT NOT NULL,
    material_id BIGINT NOT NULL,
    record_type VARCHAR(16) NOT NULL,
    quantity DECIMAL(18, 2) NOT NULL,
    before_qty DECIMAL(18, 2),
    after_qty DECIMAL(18, 2),
    ref_type VARCHAR(16),
    ref_id BIGINT,
    remark VARCHAR(255),
    operator VARCHAR(64),
    create_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_purchase_order (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(64) NOT NULL,
    supplier_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    total_amount DECIMAL(18, 2),
    remark VARCHAR(255),
    owner VARCHAR(64),
    received_time DATETIME,
    create_time DATETIME,
    update_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_purchase_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    material_id BIGINT NOT NULL,
    quantity DECIMAL(18, 2) NOT NULL,
    unit_price DECIMAL(18, 2),
    amount DECIMAL(18, 2),
    create_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_sales_order (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(64) NOT NULL,
    customer_name VARCHAR(128) NOT NULL,
    warehouse_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    total_amount DECIMAL(18, 2),
    remark VARCHAR(255),
    owner VARCHAR(64),
    shipped_time DATETIME,
    create_time DATETIME,
    update_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_sales_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    material_id BIGINT NOT NULL,
    quantity DECIMAL(18, 2) NOT NULL,
    unit_price DECIMAL(18, 2),
    amount DECIMAL(18, 2),
    create_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_purchase_return (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    return_no VARCHAR(64) NOT NULL,
    order_id BIGINT,
    supplier_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    total_amount DECIMAL(18, 2),
    remark VARCHAR(255),
    owner VARCHAR(64),
    returned_time DATETIME,
    create_time DATETIME,
    update_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_purchase_return_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    return_id BIGINT NOT NULL,
    material_id BIGINT NOT NULL,
    quantity DECIMAL(18, 2) NOT NULL,
    unit_price DECIMAL(18, 2),
    amount DECIMAL(18, 2),
    create_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_sales_return (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    return_no VARCHAR(64) NOT NULL,
    order_id BIGINT,
    customer_name VARCHAR(128) NOT NULL,
    warehouse_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    total_amount DECIMAL(18, 2),
    remark VARCHAR(255),
    owner VARCHAR(64),
    returned_time DATETIME,
    create_time DATETIME,
    update_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_sales_return_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    return_id BIGINT NOT NULL,
    material_id BIGINT NOT NULL,
    quantity DECIMAL(18, 2) NOT NULL,
    unit_price DECIMAL(18, 2),
    amount DECIMAL(18, 2),
    create_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_stock_transfer (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transfer_no VARCHAR(64) NOT NULL,
    from_warehouse_id BIGINT NOT NULL,
    to_warehouse_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    remark VARCHAR(255),
    owner VARCHAR(64),
    transferred_time DATETIME,
    create_time DATETIME,
    update_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_stock_transfer_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transfer_id BIGINT NOT NULL,
    material_id BIGINT NOT NULL,
    quantity DECIMAL(18, 2) NOT NULL,
    create_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_stocktake (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    stocktake_no VARCHAR(64) NOT NULL,
    warehouse_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    remark VARCHAR(255),
    owner VARCHAR(64),
    done_time DATETIME,
    create_time DATETIME,
    update_time DATETIME
);

CREATE TABLE IF NOT EXISTS z_erp_stocktake_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    stocktake_id BIGINT NOT NULL,
    material_id BIGINT NOT NULL,
    book_qty DECIMAL(18, 2),
    actual_qty DECIMAL(18, 2),
    diff_qty DECIMAL(18, 2),
    create_time DATETIME
);

-- 与 deploy init/schema.sql 对齐的唯一键（并发安全：库存唯一维度/编码/单号）
ALTER TABLE z_erp_material ADD CONSTRAINT IF NOT EXISTS uk_material_code UNIQUE (code);
ALTER TABLE z_erp_supplier ADD CONSTRAINT IF NOT EXISTS uk_supplier_code UNIQUE (code);
ALTER TABLE z_erp_warehouse ADD CONSTRAINT IF NOT EXISTS uk_warehouse_code UNIQUE (code);
ALTER TABLE z_erp_inventory ADD CONSTRAINT IF NOT EXISTS uk_inventory_warehouse_material UNIQUE (warehouse_id, material_id);
ALTER TABLE z_erp_purchase_order ADD CONSTRAINT IF NOT EXISTS uk_purchase_order_no UNIQUE (order_no);
ALTER TABLE z_erp_sales_order ADD CONSTRAINT IF NOT EXISTS uk_sales_order_no UNIQUE (order_no);
ALTER TABLE z_erp_purchase_return ADD CONSTRAINT IF NOT EXISTS uk_purchase_return_no UNIQUE (return_no);
ALTER TABLE z_erp_sales_return ADD CONSTRAINT IF NOT EXISTS uk_sales_return_no UNIQUE (return_no);
ALTER TABLE z_erp_stock_transfer ADD CONSTRAINT IF NOT EXISTS uk_stock_transfer_no UNIQUE (transfer_no);
ALTER TABLE z_erp_stocktake ADD CONSTRAINT IF NOT EXISTS uk_stocktake_no UNIQUE (stocktake_no);
