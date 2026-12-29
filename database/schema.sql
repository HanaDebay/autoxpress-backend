-- ============================================================================
-- AutoXpress Business Management System: database schema (MySQL 8.0.16 or newer)
--
-- WARNING: this script DROPS and recreates the database autoxpress_db.
--          Every table and every row in it is deleted. Use it on a fresh setup.
--
-- Rules followed in every table:
--   * BIGINT auto-increment primary keys
--   * money is DECIMAL(15,2), which is MySQL's NUMERIC(15,2)
--   * foreign keys use the default RESTRICT, so a record that still has history
--     (a customer with sales, a product with stock movements...) cannot be deleted
--   * CHECK constraints are a second safety net behind the Java rules, for example
--     stock can never be negative and a payment must be greater than zero
--   * enums are stored as readable text (ENUM), matching @Enumerated(EnumType.STRING)
--   * column names match what Spring Boot derives from the entity fields
--     (customerType becomes customer_type), so ddl-auto=validate accepts this schema
-- ============================================================================

DROP DATABASE IF EXISTS autoxpress_db;
CREATE DATABASE autoxpress_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE autoxpress_db;

-- ---------------------------------------------------------------------------
-- Master data
-- ---------------------------------------------------------------------------

CREATE TABLE customers (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    name              VARCHAR(150) NOT NULL,
    customer_type     ENUM('INDIVIDUAL', 'ORGANIZATION') NOT NULL,
    phone             VARCHAR(30)  NOT NULL,
    email             VARCHAR(150) NULL,
    address           VARCHAR(255) NULL,
    registration_date DATE         NOT NULL,
    PRIMARY KEY (id),
    KEY idx_customers_name (name)
) ENGINE = InnoDB;

CREATE TABLE suppliers (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    name           VARCHAR(150) NOT NULL,
    country        VARCHAR(100) NOT NULL,
    contact_person VARCHAR(150) NULL,
    phone          VARCHAR(30)  NULL,
    email          VARCHAR(150) NULL,
    address        VARCHAR(255) NULL,
    PRIMARY KEY (id),
    KEY idx_suppliers_name (name)
) ENGINE = InnoDB;

-- There is deliberately NO purchase cost here: costs live in import_batch_items,
-- one per batch, so history is never overwritten.
-- quantity_in_stock is changed only by the application (imports, sales, adjustments),
-- and every change also writes a stock_movements row.
-- version is used by Hibernate's @Version for optimistic locking.
CREATE TABLE products (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    name              VARCHAR(150)   NOT NULL,
    category          ENUM('NEW_TYRE', 'USED_TYRE', 'SPARE_PART') NOT NULL,
    brand             VARCHAR(100)   NULL,
    description       VARCHAR(500)   NULL,
    quantity_in_stock INT            NOT NULL DEFAULT 0,
    selling_price     DECIMAL(15, 2) NOT NULL,
    reorder_level     INT            NOT NULL DEFAULT 0,
    version           BIGINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_products_name (name),
    KEY idx_products_category (category),
    CONSTRAINT chk_products_stock_not_negative CHECK (quantity_in_stock >= 0),
    CONSTRAINT chk_products_price_positive     CHECK (selling_price > 0),
    CONSTRAINT chk_products_reorder_not_negative CHECK (reorder_level >= 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------------
-- Imports and inventory
-- ---------------------------------------------------------------------------

CREATE TABLE import_batches (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    batch_number      VARCHAR(50)    NOT NULL,
    supplier_id       BIGINT         NOT NULL,
    country_of_origin VARCHAR(100)   NOT NULL,
    import_date       DATE           NOT NULL,
    total_value       DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    notes             VARCHAR(500)   NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_import_batches_number (batch_number),
    KEY idx_import_batches_supplier (supplier_id),
    KEY idx_import_batches_date (import_date),
    CONSTRAINT fk_import_batches_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id),
    CONSTRAINT chk_import_batches_total CHECK (total_value >= 0)
) ENGINE = InnoDB;

-- One product line in a batch: this is where the historical purchase cost is kept.
CREATE TABLE import_batch_items (
    id                 BIGINT         NOT NULL AUTO_INCREMENT,
    import_batch_id    BIGINT         NOT NULL,
    product_id         BIGINT         NOT NULL,
    quantity           INT            NOT NULL,
    unit_purchase_cost DECIMAL(15, 2) NOT NULL,
    unit_selling_price DECIMAL(15, 2) NULL,
    line_total         DECIMAL(15, 2) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_import_items_batch (import_batch_id),
    KEY idx_import_items_product (product_id),
    CONSTRAINT fk_import_items_batch   FOREIGN KEY (import_batch_id) REFERENCES import_batches (id),
    CONSTRAINT fk_import_items_product FOREIGN KEY (product_id)      REFERENCES products (id),
    CONSTRAINT chk_import_items_quantity CHECK (quantity > 0),
    CONSTRAINT chk_import_items_cost     CHECK (unit_purchase_cost > 0),
    CONSTRAINT chk_import_items_total    CHECK (line_total > 0)
) ENGINE = InnoDB;

-- The audit trail of every stock change. quantity is always positive;
-- movement_type says whether it adds or removes stock.
CREATE TABLE stock_movements (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    product_id     BIGINT       NOT NULL,
    movement_type  ENUM('IMPORT', 'SALE', 'ADJUSTMENT_IN', 'ADJUSTMENT_OUT') NOT NULL,
    quantity       INT          NOT NULL,
    movement_date  DATETIME(6)  NOT NULL,
    reference_type VARCHAR(30)  NULL,
    reference_id   BIGINT       NULL,
    description    VARCHAR(255) NULL,
    PRIMARY KEY (id),
    KEY idx_stock_movements_product (product_id),
    KEY idx_stock_movements_date (movement_date),
    KEY idx_stock_movements_reference (reference_type, reference_id),
    CONSTRAINT fk_stock_movements_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT chk_stock_movements_quantity CHECK (quantity > 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------------
-- Sales and payments
-- ---------------------------------------------------------------------------

CREATE TABLE sales (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    invoice_number VARCHAR(30)    NOT NULL,
    customer_id    BIGINT         NOT NULL,
    sale_date      DATETIME(6)    NOT NULL,
    total_amount   DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sales_invoice (invoice_number),
    KEY idx_sales_customer (customer_id),
    KEY idx_sales_date (sale_date),
    CONSTRAINT fk_sales_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT chk_sales_total CHECK (total_amount >= 0)
) ENGINE = InnoDB;

-- unit_price is a COPY of the product's selling price at the time of the sale,
-- so old invoices never change when prices change.
CREATE TABLE sale_items (
    id         BIGINT         NOT NULL AUTO_INCREMENT,
    sale_id    BIGINT         NOT NULL,
    product_id BIGINT         NOT NULL,
    quantity   INT            NOT NULL,
    unit_price DECIMAL(15, 2) NOT NULL,
    line_total DECIMAL(15, 2) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_sale_items_sale (sale_id),
    KEY idx_sale_items_product (product_id),
    CONSTRAINT fk_sale_items_sale    FOREIGN KEY (sale_id)    REFERENCES sales (id),
    CONSTRAINT fk_sale_items_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT chk_sale_items_quantity CHECK (quantity > 0),
    CONSTRAINT chk_sale_items_price    CHECK (unit_price > 0),
    CONSTRAINT chk_sale_items_total    CHECK (line_total > 0)
) ENGINE = InnoDB;

-- One row per payment. Paid amount and status are CALCULATED from these rows,
-- never stored on the sale.
CREATE TABLE payments (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    sale_id          BIGINT         NOT NULL,
    amount_paid      DECIMAL(15, 2) NOT NULL,
    payment_method   ENUM('CASH', 'MOBILE_MONEY', 'BANK_TRANSFER') NOT NULL,
    payment_date     DATETIME(6)    NOT NULL,
    reference_number VARCHAR(50)    NULL,
    PRIMARY KEY (id),
    KEY idx_payments_sale (sale_id),
    CONSTRAINT fk_payments_sale FOREIGN KEY (sale_id) REFERENCES sales (id),
    CONSTRAINT chk_payments_amount CHECK (amount_paid > 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------------
-- Tire clinic (kept separate from product sales)
-- ---------------------------------------------------------------------------

-- The clinic's price list
CREATE TABLE clinic_services (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    name            VARCHAR(100)   NOT NULL,
    description     VARCHAR(255)   NULL,
    standard_charge DECIMAL(15, 2) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_clinic_services_name (name),
    CONSTRAINT chk_clinic_services_charge CHECK (standard_charge > 0)
) ENGINE = InnoDB;

CREATE TABLE clinic_jobs (
    id                   BIGINT         NOT NULL AUTO_INCREMENT,
    job_number           VARCHAR(30)    NOT NULL,
    customer_id          BIGINT         NOT NULL,
    vehicle_registration VARCHAR(20)    NULL,
    tyre_description     VARCHAR(255)   NOT NULL,
    reported_problem     VARCHAR(500)   NOT NULL,
    status               ENUM('RECEIVED', 'IN_PROGRESS', 'COMPLETED', 'COLLECTED', 'CANCELLED') NOT NULL,
    received_date        DATETIME(6)    NOT NULL,
    completed_date       DATETIME(6)    NULL,
    total_charge         DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    PRIMARY KEY (id),
    UNIQUE KEY uk_clinic_jobs_number (job_number),
    KEY idx_clinic_jobs_customer (customer_id),
    KEY idx_clinic_jobs_status (status),
    KEY idx_clinic_jobs_vehicle (vehicle_registration),
    CONSTRAINT fk_clinic_jobs_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT chk_clinic_jobs_total CHECK (total_charge >= 0)
) ENGINE = InnoDB;

-- A service PERFORMED on a job. charge is a copy of the price used for this job
-- (the standard charge, or a negotiated one).
CREATE TABLE clinic_job_services (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    clinic_job_id     BIGINT         NOT NULL,
    clinic_service_id BIGINT         NOT NULL,
    quantity          INT            NOT NULL,
    charge            DECIMAL(15, 2) NOT NULL,
    line_total        DECIMAL(15, 2) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_clinic_job_services_job (clinic_job_id),
    KEY idx_clinic_job_services_service (clinic_service_id),
    CONSTRAINT fk_clinic_job_services_job     FOREIGN KEY (clinic_job_id)     REFERENCES clinic_jobs (id),
    CONSTRAINT fk_clinic_job_services_service FOREIGN KEY (clinic_service_id) REFERENCES clinic_services (id),
    CONSTRAINT chk_clinic_job_services_quantity CHECK (quantity > 0),
    CONSTRAINT chk_clinic_job_services_charge   CHECK (charge > 0),
    CONSTRAINT chk_clinic_job_services_total    CHECK (line_total > 0)
) ENGINE = InnoDB;

CREATE TABLE clinic_payments (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    clinic_job_id    BIGINT         NOT NULL,
    amount_paid      DECIMAL(15, 2) NOT NULL,
    payment_method   ENUM('CASH', 'MOBILE_MONEY', 'BANK_TRANSFER') NOT NULL,
    payment_date     DATETIME(6)    NOT NULL,
    reference_number VARCHAR(50)    NULL,
    PRIMARY KEY (id),
    KEY idx_clinic_payments_job (clinic_job_id),
    CONSTRAINT fk_clinic_payments_job FOREIGN KEY (clinic_job_id) REFERENCES clinic_jobs (id),
    CONSTRAINT chk_clinic_payments_amount CHECK (amount_paid > 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------------
-- Security: login accounts
-- ---------------------------------------------------------------------------

-- Passwords are NEVER stored as text: password_hash holds a BCrypt hash.
-- The first ADMIN is created by the application at startup (AdminInitializer)
-- from the ADMIN_PASSWORD environment variable, so no password appears in this script.
CREATE TABLE app_users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(100) NULL,
    role          ENUM('ADMIN', 'STAFF') NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uk_app_users_username UNIQUE (username)
) ENGINE = InnoDB;
