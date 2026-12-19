-- =============================================================================
-- z-erp MySQL 初始化 DDL（幂等：CREATE TABLE IF NOT EXISTS）
-- 库：z_erp（可用 ZERP_DB_NAME 覆盖）
-- =============================================================================

CREATE TABLE IF NOT EXISTS z_erp_material (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    code VARCHAR(64) NOT NULL COMMENT '物料编码',
    name VARCHAR(128) NOT NULL COMMENT '物料名称',
    category VARCHAR(64) DEFAULT NULL COMMENT '物料分类',
    spec VARCHAR(128) DEFAULT NULL COMMENT '规格型号',
    unit VARCHAR(16) DEFAULT NULL COMMENT '计量单位',
    price DECIMAL(18, 2) DEFAULT NULL COMMENT '销售单价',
    cost_price DECIMAL(18, 2) DEFAULT NULL COMMENT '成本单价',
    safety_stock DECIMAL(18, 2) DEFAULT NULL COMMENT '安全库存',
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '状态 ENABLED|DISABLED',
    remark TEXT COMMENT '备注',
    create_time DATETIME DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME DEFAULT NULL COMMENT '更新时间',
    UNIQUE KEY uk_material_code (code),
    KEY idx_material_category (category),
    KEY idx_material_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ERP 物料';

CREATE TABLE IF NOT EXISTS z_erp_supplier (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    code VARCHAR(64) NOT NULL COMMENT '供应商编码',
    name VARCHAR(128) NOT NULL COMMENT '供应商名称',
    contact_name VARCHAR(64) DEFAULT NULL COMMENT '联系人',
    phone VARCHAR(32) DEFAULT NULL COMMENT '电话',
    email VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
    address VARCHAR(255) DEFAULT NULL COMMENT '地址',
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '状态 ENABLED|DISABLED',
    remark TEXT COMMENT '备注',
    create_time DATETIME DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME DEFAULT NULL COMMENT '更新时间',
    UNIQUE KEY uk_supplier_code (code),
    KEY idx_supplier_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ERP 供应商';

CREATE TABLE IF NOT EXISTS z_erp_warehouse (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    code VARCHAR(64) NOT NULL COMMENT '仓库编码',
    name VARCHAR(128) NOT NULL COMMENT '仓库名称',
    location VARCHAR(255) DEFAULT NULL COMMENT '仓库位置',
    keeper VARCHAR(64) DEFAULT NULL COMMENT '仓管员',
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '状态 ENABLED|DISABLED',
    remark TEXT COMMENT '备注',
    create_time DATETIME DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME DEFAULT NULL COMMENT '更新时间',
    UNIQUE KEY uk_warehouse_code (code),
    KEY idx_warehouse_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ERP 仓库';

CREATE TABLE IF NOT EXISTS z_erp_inventory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
    material_id BIGINT NOT NULL COMMENT '物料ID',
    quantity DECIMAL(18, 2) NOT NULL DEFAULT 0 COMMENT '库存数量',
    create_time DATETIME DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME DEFAULT NULL COMMENT '更新时间',
    UNIQUE KEY uk_inventory_warehouse_material (warehouse_id, material_id),
    KEY idx_inventory_material (material_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ERP 库存';

CREATE TABLE IF NOT EXISTS z_erp_stock_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
    material_id BIGINT NOT NULL COMMENT '物料ID',
    record_type VARCHAR(16) NOT NULL COMMENT '流水类型 IN|OUT',
    quantity DECIMAL(18, 2) NOT NULL COMMENT '变动数量',
    before_qty DECIMAL(18, 2) DEFAULT NULL COMMENT '变动前数量',
    after_qty DECIMAL(18, 2) DEFAULT NULL COMMENT '变动后数量',
    ref_type VARCHAR(16) DEFAULT NULL COMMENT '来源类型 PURCHASE|SALE|ADJUST',
    ref_id BIGINT DEFAULT NULL COMMENT '来源单据ID',
    remark VARCHAR(255) DEFAULT NULL COMMENT '备注',
    operator VARCHAR(64) DEFAULT NULL COMMENT '操作人',
    create_time DATETIME DEFAULT NULL COMMENT '创建时间',
    KEY idx_record_warehouse_material (warehouse_id, material_id),
    KEY idx_record_type (record_type),
    KEY idx_record_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ERP 库存流水';

CREATE TABLE IF NOT EXISTS z_erp_purchase_order (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    order_no VARCHAR(64) NOT NULL COMMENT '采购单号',
    supplier_id BIGINT NOT NULL COMMENT '供应商ID',
    warehouse_id BIGINT NOT NULL COMMENT '入库仓库ID',
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' COMMENT '状态 DRAFT|RECEIVED|CANCELLED',
    total_amount DECIMAL(18, 2) DEFAULT NULL COMMENT '总金额',
    remark VARCHAR(255) DEFAULT NULL COMMENT '备注',
    owner VARCHAR(64) DEFAULT NULL COMMENT '经办人',
    received_time DATETIME DEFAULT NULL COMMENT '收货时间',
    create_time DATETIME DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME DEFAULT NULL COMMENT '更新时间',
    UNIQUE KEY uk_purchase_order_no (order_no),
    KEY idx_purchase_supplier (supplier_id),
    KEY idx_purchase_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ERP 采购单';

CREATE TABLE IF NOT EXISTS z_erp_purchase_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    order_id BIGINT NOT NULL COMMENT '采购单ID',
    material_id BIGINT NOT NULL COMMENT '物料ID',
    quantity DECIMAL(18, 2) NOT NULL COMMENT '数量',
    unit_price DECIMAL(18, 2) DEFAULT NULL COMMENT '单价',
    amount DECIMAL(18, 2) DEFAULT NULL COMMENT '小计金额',
    create_time DATETIME DEFAULT NULL COMMENT '创建时间',
    KEY idx_purchase_item_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ERP 采购单明细';

CREATE TABLE IF NOT EXISTS z_erp_sales_order (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    order_no VARCHAR(64) NOT NULL COMMENT '销售单号',
    customer_name VARCHAR(128) NOT NULL COMMENT '客户名称',
    warehouse_id BIGINT NOT NULL COMMENT '发货仓库ID',
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' COMMENT '状态 DRAFT|SHIPPED|CANCELLED',
    total_amount DECIMAL(18, 2) DEFAULT NULL COMMENT '总金额',
    remark VARCHAR(255) DEFAULT NULL COMMENT '备注',
    owner VARCHAR(64) DEFAULT NULL COMMENT '经办人',
    shipped_time DATETIME DEFAULT NULL COMMENT '发货时间',
    create_time DATETIME DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME DEFAULT NULL COMMENT '更新时间',
    UNIQUE KEY uk_sales_order_no (order_no),
    KEY idx_sales_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ERP 销售单';

CREATE TABLE IF NOT EXISTS z_erp_sales_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    order_id BIGINT NOT NULL COMMENT '销售单ID',
    material_id BIGINT NOT NULL COMMENT '物料ID',
    quantity DECIMAL(18, 2) NOT NULL COMMENT '数量',
    unit_price DECIMAL(18, 2) DEFAULT NULL COMMENT '单价',
    amount DECIMAL(18, 2) DEFAULT NULL COMMENT '小计金额',
    create_time DATETIME DEFAULT NULL COMMENT '创建时间',
    KEY idx_sales_item_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ERP 销售单明细';
