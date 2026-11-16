-- =====================================================================
-- PIGIT - DATABASE SCHEMA v2 (MySQL 8.0.16+)
--
-- Quy ước chung:
--  * Tiền VND: BIGINT (không dùng FLOAT/DOUBLE).
--  * Thời gian DATETIME lưu theo UTC. Spring Boot cấu hình:
--      spring.jpa.properties.hibernate.jdbc.time_zone=UTC
--      JDBC url: ...?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true
--    Hiển thị Asia/Ho_Chi_Minh và ngày âm lịch xử lý ở backend/frontend.
--  * Tên bảng số nhiều, snake_case.
--  * MySQL < 8.0.16 sẽ bỏ qua (không thực thi) CHECK, nên cần >= 8.0.16.
--  * Phần TRIGGER ở cuối dùng DELIMITER: chạy bằng MySQL Workbench / mysql CLI
--    (không chạy bằng spring.sql.init vì không hiểu DELIMITER).
-- =====================================================================

SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS pigit
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE pigit;

-- =====================================================================
-- NHÓM 1: HỆ THỐNG & PHÂN QUYỀN
-- =====================================================================

CREATE TABLE IF NOT EXISTS roles (
  role_id    TINYINT      NOT NULL PRIMARY KEY,
  role_code  VARCHAR(20)  NOT NULL UNIQUE,
  role_name  VARCHAR(50)  NOT NULL
) ENGINE=InnoDB;

INSERT IGNORE INTO roles (role_id, role_code, role_name) VALUES
  (1, 'ADMIN',         'Admin'),
  (2, 'SENIOR_STAFF',  'Nhân viên cao cấp'),
  (3, 'COMPANY_STAFF', 'Nhân viên công ty'),
  (4, 'FARM_STAFF',    'Nhân viên trại heo'),
  (5, 'CUSTOMER',      'Khách hàng'),
  (6, 'SHIPPER',       'Shipper');

CREATE TABLE IF NOT EXISTS users (
  user_id               BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  role_id               TINYINT      NOT NULL,
  full_name             VARCHAR(100) NOT NULL,
  phone                 VARCHAR(20)  NOT NULL,
  password_hash         VARCHAR(100) NOT NULL,            -- bcrypt/argon2, KHÔNG lưu mật khẩu thô
  is_active             BOOLEAN      NOT NULL DEFAULT TRUE,
  failed_login_attempts INT          NOT NULL DEFAULT 0,
  locked_until          DATETIME     NULL,                -- NULL = không khóa; hết hạn tự mở
  last_login_at         DATETIME     NULL,
  mfa_enabled           BOOLEAN      NOT NULL DEFAULT FALSE,
  mfa_secret_enc        VARBINARY(255) NULL,              -- đã mã hóa ở backend
  created_at            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  -- Ràng buộc "duy nhất 1 Admin, duy nhất 1 NV cao cấp":
  -- MySQL không có partial unique index, nên dùng cột sinh + UNIQUE
  -- (UNIQUE cho phép nhiều NULL, nên các role khác không bị ảnh hưởng).
  single_role_key       TINYINT GENERATED ALWAYS AS
                          (CASE WHEN role_id IN (1, 2) THEN role_id END) STORED,
  UNIQUE KEY uq_users_phone (phone),
  UNIQUE KEY uq_users_single_role (single_role_key),
  KEY idx_users_role (role_id),
  CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (role_id)
) ENGINE=InnoDB;

-- Khách hàng tách khỏi users: khách đặt qua điện thoại có thể chưa có tài khoản.
CREATE TABLE IF NOT EXISTS customers (
  customer_id  BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  full_name    VARCHAR(100) NOT NULL,
  phone        VARCHAR(20)  NOT NULL,
  address_text VARCHAR(500) NOT NULL,                     -- text tự do theo mong muốn Admin
  user_id      BIGINT       NULL,                         -- NULL = chưa có tài khoản
  is_active    BOOLEAN      NOT NULL DEFAULT TRUE,
  note         VARCHAR(500) NULL,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_customers_user (user_id),
  KEY idx_customers_phone (phone),
  KEY idx_customers_name (full_name),
  CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users (user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS farms (
  farm_id    BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  farm_name  VARCHAR(100) NOT NULL,
  address    VARCHAR(500) NULL,
  is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
  UNIQUE KEY uq_farms_name (farm_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS employee_farms (
  user_id  BIGINT NOT NULL,
  farm_id  BIGINT NOT NULL,
  PRIMARY KEY (user_id, farm_id),
  KEY idx_employee_farms_farm (farm_id),
  CONSTRAINT fk_ef_user FOREIGN KEY (user_id) REFERENCES users (user_id),
  CONSTRAINT fk_ef_farm FOREIGN KEY (farm_id) REFERENCES farms (farm_id)
) ENGINE=InnoDB;

-- =====================================================================
-- NHÓM 2: MODULE 1 - SẢN PHẨM, NHẬP HÀNG, TỒN KHO
-- =====================================================================

CREATE TABLE IF NOT EXISTS categories (
  category_id   BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  category_name VARCHAR(100) NOT NULL,
  UNIQUE KEY uq_categories_name (category_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS suppliers (
  supplier_id   BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  supplier_name VARCHAR(150) NOT NULL,
  phone         VARCHAR(20)  NULL,
  UNIQUE KEY uq_suppliers_name (supplier_name)
) ENGINE=InnoDB;

-- Products chỉ là "danh mục" sản phẩm. NSX/HSD thuộc về LÔ NHẬP (import_details).
CREATE TABLE IF NOT EXISTS products (
  product_id      BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  product_code    VARCHAR(30)  NOT NULL,
  product_name    VARCHAR(150) NOT NULL,
  category_id     BIGINT       NOT NULL,
  supplier_id     BIGINT       NOT NULL,
  unit            VARCHAR(20)  NOT NULL DEFAULT 'bao',
  unit_weight_kg  DECIMAL(8,2) NOT NULL,                  -- VD: 25.00 kg/bao
  import_price    BIGINT       NOT NULL DEFAULT 0,        -- giá nhập tham chiếu hiện tại
  sale_price      BIGINT       NOT NULL DEFAULT 0,        -- giá bán hiện tại
  min_stock_alert INT          NOT NULL DEFAULT 0,        -- tồn kho (kho nhà) dưới mức này thì cảnh báo
  is_active       BOOLEAN      NOT NULL DEFAULT TRUE,     -- xóa mềm
  deleted_at      DATETIME     NULL,
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_products_code (product_code),
  KEY idx_products_name (product_name),
  KEY idx_products_category (category_id),
  KEY idx_products_supplier (supplier_id),
  CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (category_id),
  CONSTRAINT fk_products_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (supplier_id),
  CONSTRAINT chk_products_prices CHECK (import_price >= 0 AND sale_price >= 0 AND unit_weight_kg > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS import_batches (
  batch_id     BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  import_date  DATE         NOT NULL,
  supplier_id  BIGINT       NOT NULL,
  note         VARCHAR(500) NULL,
  created_by   BIGINT       NOT NULL,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_import_batches_date (import_date),
  CONSTRAINT fk_ib_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (supplier_id),
  CONSTRAINT fk_ib_user     FOREIGN KEY (created_by)  REFERENCES users (user_id)
  -- Không lưu total_quantity: là dữ liệu dẫn xuất (SUM các detail), tính khi truy vấn.
) ENGINE=InnoDB;

-- Mỗi dòng = 1 sản phẩm x 1 nơi nhận. VD "100 bao X: 50 về trại A, 50 về trại B"
-- => 2 dòng cho X (mỗi dòng 1 destination_farm_id), thêm 1 dòng cho Y (về nhà).
CREATE TABLE IF NOT EXISTS import_details (
  detail_id           BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  batch_id            BIGINT   NOT NULL,
  product_id          BIGINT   NOT NULL,
  quantity            INT      NOT NULL,
  unit_cost           BIGINT   NOT NULL,                  -- giá nhập thực tế lần này (snapshot)
  destination_farm_id BIGINT   NULL,                      -- NULL = về nhà (kho bán hàng)
  manufacture_date    DATE     NOT NULL,
  expiry_date         DATE GENERATED ALWAYS AS (DATE_ADD(manufacture_date, INTERVAL 2 MONTH)) STORED,
  KEY idx_id_batch (batch_id),
  KEY idx_id_product (product_id),
  KEY idx_id_expiry (expiry_date),
  CONSTRAINT fk_id_batch   FOREIGN KEY (batch_id)            REFERENCES import_batches (batch_id),
  CONSTRAINT fk_id_product FOREIGN KEY (product_id)          REFERENCES products (product_id),
  CONSTRAINT fk_id_farm    FOREIGN KEY (destination_farm_id) REFERENCES farms (farm_id),
  CONSTRAINT chk_id_qty CHECK (quantity > 0 AND unit_cost >= 0)
) ENGINE=InnoDB;

-- Sổ cái kho (append-only): tồn kho = SUM(qty_change). Nguồn sự thật của tồn kho.
CREATE TABLE IF NOT EXISTS stock_movements (
  movement_id      BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  product_id       BIGINT      NOT NULL,
  farm_id          BIGINT      NULL,                      -- vị trí: NULL = kho nhà
  qty_change       INT         NOT NULL,                  -- +nhập / -xuất
  reason           ENUM('IMPORT','SALE','FEED_ISSUE','TRANSFER_IN','TRANSFER_OUT','ADJUSTMENT') NOT NULL,
  import_detail_id BIGINT      NULL,                      -- thuộc lô nào (để cảnh báo hạn theo lô)
  order_id         BIGINT      NULL,                      -- khi reason = SALE
  feed_usage_id    BIGINT      NULL,                      -- khi reason = FEED_ISSUE
  note             VARCHAR(255) NULL,
  created_by       BIGINT      NULL,
  created_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_sm_product_loc (product_id, farm_id),
  KEY idx_sm_lot (import_detail_id),
  KEY idx_sm_order (order_id),
  KEY idx_sm_feed (feed_usage_id),
  CONSTRAINT chk_sm_nonzero CHECK (qty_change <> 0),
  CONSTRAINT chk_sm_refs CHECK (
    (reason = 'IMPORT'     AND import_detail_id IS NOT NULL AND qty_change > 0)
    OR (reason = 'SALE'       AND order_id IS NOT NULL AND qty_change < 0)
    OR (reason = 'FEED_ISSUE' AND feed_usage_id IS NOT NULL AND qty_change < 0)
    OR reason IN ('TRANSFER_IN','TRANSFER_OUT','ADJUSTMENT')
  ),
  CONSTRAINT fk_sm_product FOREIGN KEY (product_id)       REFERENCES products (product_id),
  CONSTRAINT fk_sm_farm    FOREIGN KEY (farm_id)          REFERENCES farms (farm_id),
  CONSTRAINT fk_sm_lot     FOREIGN KEY (import_detail_id) REFERENCES import_details (detail_id),
  CONSTRAINT fk_sm_user    FOREIGN KEY (created_by)       REFERENCES users (user_id)
  -- fk_sm_order, fk_sm_feed được thêm bằng ALTER TABLE ở cuối (vì orders/feed_usages tạo sau)
) ENGINE=InnoDB;

-- Bảng cache tồn hiện tại theo (sản phẩm, vị trí). Cập nhật CÙNG transaction với stock_movements.
-- Dùng @Version (optimistic lock) để tránh trừ kho đồng thời.
CREATE TABLE IF NOT EXISTS inventories (
  inventory_id BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  product_id   BIGINT   NOT NULL,
  farm_id      BIGINT   NULL,                             -- NULL = kho nhà
  location_key BIGINT GENERATED ALWAYS AS (IFNULL(farm_id, 0)) STORED,
  quantity     INT      NOT NULL DEFAULT 0,
  version      BIGINT   NOT NULL DEFAULT 0,               -- @Version
  updated_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_inventory_loc (product_id, location_key),
  CONSTRAINT chk_inv_qty CHECK (quantity >= 0),
  CONSTRAINT fk_inv_product FOREIGN KEY (product_id) REFERENCES products (product_id),
  CONSTRAINT fk_inv_farm    FOREIGN KEY (farm_id)    REFERENCES farms (farm_id)
) ENGINE=InnoDB;

-- =====================================================================
-- NHÓM 3: MODULE 4 - VẬN CHUYỂN (tạo trước orders vì trip_stops tham chiếu cả hai)
-- =====================================================================

CREATE TABLE IF NOT EXISTS trips (
  trip_id        BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  trip_code      VARCHAR(20) NOT NULL,                    -- "Mã chuyến"
  shipper_id     BIGINT      NOT NULL,                    -- user có role SHIPPER (kiểm ở service)
  trip_date      DATE        NOT NULL,
  start_time     DATETIME    NULL,
  end_time       DATETIME    NULL,
  trip_status    ENUM('ACTIVE','COMPLETED_LOCKED') NOT NULL DEFAULT 'ACTIVE',
  payment_amount BIGINT      NULL,                        -- Admin tự quyết định từng chuyến
  payment_status ENUM('UNPAID','PAID') NOT NULL DEFAULT 'UNPAID',
  paid_at        DATETIME    NULL,
  paid_by        BIGINT      NULL,
  created_by     BIGINT      NOT NULL,
  created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_trips_code (trip_code),
  KEY idx_trips_shipper_date (shipper_id, trip_date),
  KEY idx_trips_status (trip_status),
  CONSTRAINT chk_trips_paid CHECK (
    payment_status = 'UNPAID'
    OR (payment_amount IS NOT NULL AND paid_at IS NOT NULL AND paid_by IS NOT NULL)),
  CONSTRAINT chk_trips_amount CHECK (payment_amount IS NULL OR payment_amount >= 0),
  CONSTRAINT fk_trips_shipper FOREIGN KEY (shipper_id) REFERENCES users (user_id),
  CONSTRAINT fk_trips_paid_by FOREIGN KEY (paid_by)    REFERENCES users (user_id),
  CONSTRAINT fk_trips_created FOREIGN KEY (created_by) REFERENCES users (user_id)
) ENGINE=InnoDB;

-- =====================================================================
-- NHÓM 4: MODULE 1 - ĐƠN HÀNG
-- =====================================================================

CREATE TABLE IF NOT EXISTS orders (
  order_id             BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  customer_id          BIGINT   NOT NULL,                 -- trỏ customers (không phải users)
  order_source         ENUM('PHONE','APP') NOT NULL,
  order_status         ENUM('AWAITING_CONFIRMATION','PENDING','DELIVERING','DELIVERED',
                            'MISMATCH_QTY','FAILED','CANCELLED') NOT NULL,
  payment_status       ENUM('PAID','DEBT') NOT NULL DEFAULT 'DEBT',
  order_date           DATE     NOT NULL,
  expected_receive_date DATE    NULL,
  total_amount         BIGINT   NOT NULL DEFAULT 0,       -- tổng theo SL đặt x giá chụp
  note                 VARCHAR(500) NULL,
  created_by           BIGINT   NOT NULL,                 -- Admin (PHONE) hoặc tài khoản khách (APP)
  confirmed_by         BIGINT   NULL,
  confirmed_at         DATETIME NULL,
  created_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_orders_customer_status (customer_id, order_status),
  KEY idx_orders_status (order_status),
  KEY idx_orders_date (order_date),
  CONSTRAINT chk_orders_total CHECK (total_amount >= 0),
  -- Đơn APP đã vượt qua bước chờ duyệt (và không bị hủy) thì phải có người duyệt
  CONSTRAINT chk_orders_confirm CHECK (
    order_source = 'PHONE'
    OR order_status IN ('AWAITING_CONFIRMATION','CANCELLED')
    OR (confirmed_by IS NOT NULL AND confirmed_at IS NOT NULL)),
  CONSTRAINT fk_orders_customer  FOREIGN KEY (customer_id)  REFERENCES customers (customer_id),
  CONSTRAINT fk_orders_created   FOREIGN KEY (created_by)   REFERENCES users (user_id),
  CONSTRAINT fk_orders_confirmed FOREIGN KEY (confirmed_by) REFERENCES users (user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS order_details (
  order_detail_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  order_id        BIGINT NOT NULL,
  product_id      BIGINT NOT NULL,
  ordered_qty     INT    NOT NULL,
  delivered_qty   INT    NULL,                            -- Shipper cập nhật thực tế
  unit_price      BIGINT NOT NULL,                        -- GIÁ CHỤP tại thời điểm đặt
  UNIQUE KEY uq_od_order_product (order_id, product_id),
  KEY idx_od_product (product_id),
  CONSTRAINT chk_od_qty CHECK (ordered_qty > 0 AND (delivered_qty IS NULL OR delivered_qty >= 0) AND unit_price >= 0),
  CONSTRAINT fk_od_order   FOREIGN KEY (order_id)   REFERENCES orders (order_id),
  CONSTRAINT fk_od_product FOREIGN KEY (product_id) REFERENCES products (product_id)
) ENGINE=InnoDB;

-- Trạng thái giao + lý do thất bại thuộc về LẦN GIAO (không thuộc đơn).
-- Một đơn có thể nằm ở nhiều chuyến: chuyến 1 thất bại, chuyến 2 thành công.
CREATE TABLE IF NOT EXISTS trip_stops (
  stop_id      BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  trip_id      BIGINT NOT NULL,
  order_id     BIGINT NOT NULL,
  stop_order   INT    NOT NULL DEFAULT 1,
  stop_status  ENUM('PENDING','DELIVERED','MISMATCH_QTY','FAILED') NOT NULL DEFAULT 'PENDING',
  fail_reason  VARCHAR(500) NULL,
  delivered_at DATETIME NULL,
  UNIQUE KEY uq_stops_trip_order (trip_id, order_id),
  KEY idx_stops_order (order_id),
  CONSTRAINT chk_stops_fail CHECK (stop_status <> 'FAILED' OR (fail_reason IS NOT NULL AND CHAR_LENGTH(TRIM(fail_reason)) > 0)),
  CONSTRAINT fk_stops_trip  FOREIGN KEY (trip_id)  REFERENCES trips (trip_id),
  CONSTRAINT fk_stops_order FOREIGN KEY (order_id) REFERENCES orders (order_id)
) ENGINE=InnoDB;

-- =====================================================================
-- NHÓM 5: MODULE 1 - SỔ NHÁP, SỔ CHÍNH, NHẬT KÝ
-- =====================================================================

-- Sổ nháp: số tiền NV nhập (amount) GIỮ NGUYÊN; số Admin sửa nằm ở main_ledgers.
CREATE TABLE IF NOT EXISTS draft_ledgers (
  draft_id         BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  created_by       BIGINT   NOT NULL,                     -- NV cao cấp (kiểm role ở service)
  customer_id      BIGINT   NOT NULL,
  transaction_type ENUM('DEBT','PAYMENT') NOT NULL,
  amount           BIGINT   NOT NULL,
  note             VARCHAR(500) NULL,
  transaction_date DATE     NOT NULL,
  status           ENUM('PENDING','CONFIRMED','ADJUSTED','CANCELLED') NOT NULL DEFAULT 'PENDING',
  processed_by     BIGINT   NULL,                         -- Admin xử lý
  processed_at     DATETIME NULL,
  cancel_reason    VARCHAR(500) NULL,
  created_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_draft_status (status),
  KEY idx_draft_creator_status (created_by, status),
  KEY idx_draft_customer (customer_id),
  CONSTRAINT chk_draft_amount CHECK (amount > 0),
  CONSTRAINT chk_draft_processed CHECK (
    status = 'PENDING' OR (processed_by IS NOT NULL AND processed_at IS NOT NULL)),
  CONSTRAINT fk_draft_creator   FOREIGN KEY (created_by)   REFERENCES users (user_id),
  CONSTRAINT fk_draft_customer  FOREIGN KEY (customer_id)  REFERENCES customers (customer_id),
  CONSTRAINT fk_draft_processor FOREIGN KEY (processed_by) REFERENCES users (user_id)
) ENGINE=InnoDB;

-- Sổ chính: APPEND-ONLY (cấm UPDATE/DELETE bằng trigger ở cuối file).
-- Sửa sai = thêm bút toán ADMIN_ADJUSTMENT trỏ về dòng gốc qua adjusts_ledger_id.
--   VD: dòng gốc DEBT 1.000.000, thực tế chỉ 800.000
--       => thêm dòng PAYMENT 200.000, source_type = ADMIN_ADJUSTMENT, adjusts_ledger_id = id dòng gốc.
CREATE TABLE IF NOT EXISTS main_ledgers (
  ledger_id         BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  customer_id       BIGINT   NOT NULL,
  transaction_type  ENUM('DEBT','PAYMENT') NOT NULL,
  amount            BIGINT   NOT NULL,                    -- VND, luôn dương
  source_type       ENUM('DRAFT_APPROVED','DELIVERY_SUCCESS','DELIVERY_MISMATCH_MANUAL',
                         'ADMIN_DIRECT','ADMIN_ADJUSTMENT') NOT NULL,
  draft_id          BIGINT   NULL,
  order_id          BIGINT   NULL,
  adjusts_ledger_id BIGINT   NULL,
  note              VARCHAR(500) NULL,
  created_by        BIGINT   NULL,                        -- NULL = hệ thống tự ghi (DELIVERY_SUCCESS)
  transaction_date  DATE     NOT NULL,
  created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_ml_draft (draft_id),                      -- chống ghi trùng từ cùng 1 nháp
  UNIQUE KEY uq_ml_order (order_id),                      -- chống ghi trùng từ cùng 1 đơn (shipper bấm 2 lần)
  KEY idx_ml_customer_date (customer_id, transaction_date),
  KEY idx_ml_adjusts (adjusts_ledger_id),
  CONSTRAINT chk_ml_amount CHECK (amount > 0),
  -- Đúng 1 nguồn, khớp với source_type
  CONSTRAINT chk_ml_source CHECK (
    (source_type = 'DRAFT_APPROVED'
       AND draft_id IS NOT NULL AND order_id IS NULL AND adjusts_ledger_id IS NULL)
    OR (source_type IN ('DELIVERY_SUCCESS','DELIVERY_MISMATCH_MANUAL')
       AND order_id IS NOT NULL AND draft_id IS NULL AND adjusts_ledger_id IS NULL)
    OR (source_type = 'ADMIN_DIRECT'
       AND draft_id IS NULL AND order_id IS NULL AND adjusts_ledger_id IS NULL)
    OR (source_type = 'ADMIN_ADJUSTMENT'
       AND adjusts_ledger_id IS NOT NULL AND draft_id IS NULL AND order_id IS NULL)),
  -- Giao hàng luôn là ghi nợ
  CONSTRAINT chk_ml_delivery_debt CHECK (
    source_type NOT IN ('DELIVERY_SUCCESS','DELIVERY_MISMATCH_MANUAL') OR transaction_type = 'DEBT'),
  -- Chỉ DELIVERY_SUCCESS do hệ thống tự ghi; còn lại luôn có người thực hiện
  CONSTRAINT chk_ml_creator CHECK (
    (source_type = 'DELIVERY_SUCCESS' AND created_by IS NULL)
    OR (source_type <> 'DELIVERY_SUCCESS' AND created_by IS NOT NULL)),
  CONSTRAINT fk_ml_customer FOREIGN KEY (customer_id)       REFERENCES customers (customer_id),
  CONSTRAINT fk_ml_draft    FOREIGN KEY (draft_id)          REFERENCES draft_ledgers (draft_id),
  CONSTRAINT fk_ml_order    FOREIGN KEY (order_id)          REFERENCES orders (order_id),
  CONSTRAINT fk_ml_adjusts  FOREIGN KEY (adjusts_ledger_id) REFERENCES main_ledgers (ledger_id),
  CONSTRAINT fk_ml_creator  FOREIGN KEY (created_by)        REFERENCES users (user_id)
) ENGINE=InnoDB;

-- Nhật ký thao tác của Admin trên sổ nháp/sổ chính (append-only).
-- Hủy nháp thì không sinh dòng sổ chính => chỉ có draft_id. Bút toán trực tiếp => chỉ có ledger_id.
CREATE TABLE IF NOT EXISTS ledger_audit_logs (
  log_id      BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  draft_id    BIGINT   NULL,
  ledger_id   BIGINT   NULL,
  admin_id    BIGINT   NOT NULL,
  action      ENUM('CONFIRM','ADJUST','CANCEL','DIRECT_ENTRY','MANUAL_DELIVERY_ENTRY','LEDGER_ADJUSTMENT') NOT NULL,
  old_amount  BIGINT   NULL,                              -- giá trị gốc (NV nhập)
  new_amount  BIGINT   NULL,                              -- giá trị sau xử lý
  note        VARCHAR(500) NULL,
  action_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_lal_draft (draft_id),
  KEY idx_lal_ledger (ledger_id),
  KEY idx_lal_time (action_time),
  CONSTRAINT chk_lal_ref CHECK (draft_id IS NOT NULL OR ledger_id IS NOT NULL),
  CONSTRAINT fk_lal_draft  FOREIGN KEY (draft_id)  REFERENCES draft_ledgers (draft_id),
  CONSTRAINT fk_lal_ledger FOREIGN KEY (ledger_id) REFERENCES main_ledgers (ledger_id),
  CONSTRAINT fk_lal_admin  FOREIGN KEY (admin_id)  REFERENCES users (user_id)
) ENGINE=InnoDB;

-- =====================================================================
-- NHÓM 6: MODULE 2 - TRANG TRẠI HEO
-- =====================================================================

CREATE TABLE IF NOT EXISTS pens (
  pen_id    BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  farm_id   BIGINT       NOT NULL,
  pen_name  VARCHAR(50)  NOT NULL,
  is_active BOOLEAN      NOT NULL DEFAULT TRUE,
  UNIQUE KEY uq_pens_farm_name (farm_id, pen_name),
  CONSTRAINT fk_pens_farm FOREIGN KEY (farm_id) REFERENCES farms (farm_id)
) ENGINE=InnoDB;

-- 1. BẢNG CẤP ĐỘ ĐỢT/CHUYẾN NHẬP (Không gắn với chuồng nào)
CREATE TABLE IF NOT EXISTS pig_import_batches (
  import_batch_id      BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  batch_code           VARCHAR(50)  NOT NULL UNIQUE,               -- Mã lô nhập (VD: LOH-20261106-A)
  import_date          DATE         NOT NULL,
  source               VARCHAR(200) NOT NULL,                      -- nguồn heo giống
  pig_type             ENUM('FARM_PIG','NORMAL_PIG') NOT NULL,
  total_qty            INT          NOT NULL,                      -- Tổng số lượng nhập của cả chuyến
  purchase_cost        BIGINT       NOT NULL DEFAULT 0,            -- Tổng chi phí giống
  expected_export_date DATE GENERATED ALWAYS AS (DATE_ADD(import_date, INTERVAL 120 DAY)) STORED,
  note                 TEXT         NULL,
  created_by           BIGINT       NOT NULL,
  created_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_pib_qty CHECK (total_qty > 0 AND purchase_cost >= 0),
  CONSTRAINT fk_pib_user FOREIGN KEY (created_by) REFERENCES users (user_id)
) ENGINE=InnoDB;

-- 2. BẢNG CẤP ĐỘ PHÂN BỔ VÀO CHUỒNG (Chi tiết đàn heo tại từng chuồng)
CREATE TABLE IF NOT EXISTS pig_batch_allocations (
  allocation_id        BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  import_batch_id      BIGINT       NOT NULL,
  pen_id               BIGINT       NOT NULL,
  allocated_date       DATE         NOT NULL,
  initial_qty          INT          NOT NULL,                      -- Số lượng phân bổ vào chuồng này
  current_qty          INT          NOT NULL,                      -- cache: initial - chết - xuất
  actual_export_date   DATE         NULL,
  status               ENUM('RAISING','CLOSED') NOT NULL DEFAULT 'RAISING',
  created_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_pba_batch (import_batch_id),
  KEY idx_pba_pen (pen_id),
  KEY idx_pba_status (status),
  CONSTRAINT chk_pba_qty CHECK (initial_qty > 0 AND current_qty >= 0 AND current_qty <= initial_qty),
  CONSTRAINT fk_pba_batch FOREIGN KEY (import_batch_id) REFERENCES pig_import_batches (import_batch_id),
  CONSTRAINT fk_pba_pen   FOREIGN KEY (pen_id)          REFERENCES pens (pen_id)
) ENGINE=InnoDB;

-- Báo cáo sức khỏe (gắn với ô chuồng / đàn phân bổ cụ thể)
CREATE TABLE IF NOT EXISTS pig_health_reports (
  health_id      BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  allocation_id  BIGINT   NOT NULL,                                -- Thay pig_batch_id bằng allocation_id
  report_date    DATE     NOT NULL,
  sick_qty       INT      NOT NULL,
  symptoms       VARCHAR(500) NULL,
  status         ENUM('NEEDS_RESOLUTION','RESOLVED') NOT NULL DEFAULT 'NEEDS_RESOLUTION',
  reported_by    BIGINT   NOT NULL,                                -- NV trại
  resolved_by    BIGINT   NULL,                                    -- Admin
  resolved_at    DATETIME NULL,
  treatment_note VARCHAR(500) NULL,
  treatment_cost BIGINT   NOT NULL DEFAULT 0,                      -- chi phí thuốc (tính lợi nhuận)
  KEY idx_phr_alloc (allocation_id),
  KEY idx_phr_status (status),
  CONSTRAINT chk_phr_qty CHECK (sick_qty > 0 AND treatment_cost >= 0),
  CONSTRAINT chk_phr_resolved CHECK (
    status = 'NEEDS_RESOLUTION' OR (resolved_by IS NOT NULL AND resolved_at IS NOT NULL)),
  CONSTRAINT fk_phr_alloc    FOREIGN KEY (allocation_id) REFERENCES pig_batch_allocations (allocation_id),
  CONSTRAINT fk_phr_reporter FOREIGN KEY (reported_by)   REFERENCES users (user_id),
  CONSTRAINT fk_phr_resolver FOREIGN KEY (resolved_by)   REFERENCES users (user_id)
) ENGINE=InnoDB;

-- Báo cáo heo chết (gắn với ô chuồng / đàn phân bổ cụ thể)
CREATE TABLE IF NOT EXISTS pig_deaths (
  death_id       BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  allocation_id  BIGINT   NOT NULL,                                -- Thay pig_batch_id bằng allocation_id
  dead_qty       INT      NOT NULL,
  reason         VARCHAR(500) NULL,                                -- "nếu xác định được"
  report_date    DATE     NOT NULL,
  reported_by    BIGINT   NOT NULL,
  KEY idx_pd_alloc (allocation_id),
  CONSTRAINT chk_pd_qty CHECK (dead_qty > 0),
  CONSTRAINT fk_pd_alloc FOREIGN KEY (allocation_id) REFERENCES pig_batch_allocations (allocation_id),
  CONSTRAINT fk_pd_user  FOREIGN KEY (reported_by)   REFERENCES users (user_id)
) ENGINE=InnoDB;

-- Doanh thu bán heo (xuất bán từ chuồng nào thì trừ số lượng chuồng đó)
CREATE TABLE IF NOT EXISTS pig_sales (
  sale_id        BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  allocation_id  BIGINT   NOT NULL,                                -- Thay pig_batch_id bằng allocation_id
  sale_date      DATE     NOT NULL,
  qty            INT      NOT NULL,
  total_weight_kg DECIMAL(10,2) NULL,
  total_revenue  BIGINT   NOT NULL,
  buyer          VARCHAR(200) NULL,
  recorded_by    BIGINT   NOT NULL,
  KEY idx_ps_alloc (allocation_id),
  CONSTRAINT chk_ps CHECK (qty > 0 AND total_revenue >= 0),
  CONSTRAINT fk_ps_alloc FOREIGN KEY (allocation_id) REFERENCES pig_batch_allocations (allocation_id),
  CONSTRAINT fk_ps_user  FOREIGN KEY (recorded_by)   REFERENCES users (user_id)
) ENGINE=InnoDB;

-- Cám cấp cho trại
CREATE TABLE IF NOT EXISTS feed_usages (
  usage_id       BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  farm_id        BIGINT       NOT NULL,
  pen_id         BIGINT       NULL,
  allocation_id  BIGINT       NULL,                                -- Cấp cám cho đàn phân bổ nào để tính P&L
  source         ENUM('WAREHOUSE','MANUAL') NOT NULL,
  product_id     BIGINT       NULL,
  feed_name      VARCHAR(150) NULL,
  quantity       INT          NOT NULL,
  unit           VARCHAR(20)  NOT NULL DEFAULT 'bao',
  unit_cost      BIGINT       NOT NULL DEFAULT 0,                  -- giá chụp / đơn vị
  usage_date     DATE         NOT NULL,
  recorded_by    BIGINT       NOT NULL,
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_fu_farm_date (farm_id, usage_date),
  KEY idx_fu_alloc (allocation_id),
  CONSTRAINT chk_fu_qty CHECK (quantity > 0 AND unit_cost >= 0),
  CONSTRAINT chk_fu_source CHECK (
    (source = 'WAREHOUSE' AND product_id IS NOT NULL)
    OR (source = 'MANUAL' AND feed_name IS NOT NULL)),
  CONSTRAINT fk_fu_farm    FOREIGN KEY (farm_id)       REFERENCES farms (farm_id),
  CONSTRAINT fk_fu_pen     FOREIGN KEY (pen_id)        REFERENCES pens (pen_id),
  CONSTRAINT fk_fu_alloc   FOREIGN KEY (allocation_id) REFERENCES pig_batch_allocations (allocation_id),
  CONSTRAINT fk_fu_product FOREIGN KEY (product_id)    REFERENCES products (product_id),
  CONSTRAINT fk_fu_user    FOREIGN KEY (recorded_by)   REFERENCES users (user_id)
) ENGINE=InnoDB;

-- FK của stock_movements
ALTER TABLE stock_movements
  ADD CONSTRAINT fk_sm_order FOREIGN KEY (order_id)      REFERENCES orders (order_id),
  ADD CONSTRAINT fk_sm_feed  FOREIGN KEY (feed_usage_id) REFERENCES feed_usages (usage_id);

-- =====================================================================
-- NHÓM 7: MODULE 3 - NHÂN SỰ (Admin và Shipper KHÔNG có chấm công/lương)
-- =====================================================================

-- 1-N theo thời gian: tăng lương thì thêm dòng mới, tháng cũ vẫn tính đúng.
-- Công thức gợi ý:
--   FIXED_DAILY: lương = (số buổi làm / 2) x base_rate + OT_giờ x (base_rate / standard_hours_per_day) x overtime_multiplier
--   HOURLY     : lương = giờ làm x base_rate + OT_giờ x base_rate x overtime_multiplier
CREATE TABLE IF NOT EXISTS salary_configs (
  config_id              BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id                BIGINT   NOT NULL,
  salary_type            ENUM('FIXED_DAILY','HOURLY') NOT NULL,
  base_rate              BIGINT   NOT NULL,               -- VND/ngày hoặc VND/giờ
  overtime_multiplier    DECIMAL(4,2) NOT NULL DEFAULT 1.50,
  standard_hours_per_day DECIMAL(4,2) NOT NULL DEFAULT 8.00,
  effective_from         DATE     NOT NULL,
  effective_to           DATE     NULL,                   -- NULL = đang áp dụng
  created_by             BIGINT   NOT NULL,
  UNIQUE KEY uq_sc_user_from (user_id, effective_from),
  CONSTRAINT chk_sc CHECK (base_rate >= 0 AND overtime_multiplier >= 1
                           AND (effective_to IS NULL OR effective_to >= effective_from)),
  CONSTRAINT fk_sc_user    FOREIGN KEY (user_id)    REFERENCES users (user_id),
  CONSTRAINT fk_sc_creator FOREIGN KEY (created_by) REFERENCES users (user_id)
) ENGINE=InnoDB;

-- 1 dòng / người / ngày
CREATE TABLE IF NOT EXISTS timesheets (
  timesheet_id     BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id          BIGINT   NOT NULL,
  work_date        DATE     NOT NULL,
  morning_worked   BOOLEAN  NOT NULL DEFAULT FALSE,
  afternoon_worked BOOLEAN  NOT NULL DEFAULT FALSE,
  hours_worked     DECIMAL(4,2) NULL,                     -- cần cho lương HOURLY
  overtime_hours   DECIMAL(4,2) NOT NULL DEFAULT 0,
  farm_id          BIGINT   NULL,                         -- làm ở trại nào (tùy chọn)
  note             VARCHAR(255) NULL,
  recorded_by      BIGINT   NOT NULL,                     -- Admin chấm công thủ công
  UNIQUE KEY uq_ts_user_date (user_id, work_date),
  KEY idx_ts_date (work_date),
  CONSTRAINT chk_ts CHECK (overtime_hours >= 0 AND (hours_worked IS NULL OR hours_worked >= 0)),
  CONSTRAINT fk_ts_user     FOREIGN KEY (user_id)     REFERENCES users (user_id),
  CONSTRAINT fk_ts_farm     FOREIGN KEY (farm_id)     REFERENCES farms (farm_id),
  CONSTRAINT fk_ts_recorder FOREIGN KEY (recorded_by) REFERENCES users (user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS payrolls (
  payroll_id         BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id            BIGINT   NOT NULL,
  pay_year           SMALLINT NOT NULL,
  pay_month          TINYINT  NOT NULL,
  salary_config_id   BIGINT   NOT NULL,                   -- cấu hình đã dùng để tính
  total_work_days    DECIMAL(5,1) NOT NULL DEFAULT 0,     -- snapshot đầu vào
  total_hours        DECIMAL(7,2) NOT NULL DEFAULT 0,
  total_overtime_hours DECIMAL(7,2) NOT NULL DEFAULT 0,
  calculated_amount  BIGINT   NOT NULL,                   -- hệ thống tự tính
  adjustment_amount  BIGINT   NOT NULL DEFAULT 0,         -- Admin điều chỉnh (có thể âm)
  adjustment_note    VARCHAR(500) NULL,
  final_amount       BIGINT GENERATED ALWAYS AS (calculated_amount + adjustment_amount) STORED,
  status             ENUM('DRAFT','FINALIZED') NOT NULL DEFAULT 'DRAFT',
  finalized_by       BIGINT   NULL,
  finalized_at       DATETIME NULL,
  UNIQUE KEY uq_payroll_period (user_id, pay_year, pay_month),
  CONSTRAINT chk_pr CHECK (pay_month BETWEEN 1 AND 12 AND calculated_amount >= 0),
  CONSTRAINT chk_pr_final CHECK (status = 'DRAFT' OR (finalized_by IS NOT NULL AND finalized_at IS NOT NULL)),
  CONSTRAINT fk_pr_user   FOREIGN KEY (user_id)          REFERENCES users (user_id),
  CONSTRAINT fk_pr_config FOREIGN KEY (salary_config_id) REFERENCES salary_configs (config_id),
  CONSTRAINT fk_pr_final  FOREIGN KEY (finalized_by)     REFERENCES users (user_id)
) ENGINE=InnoDB;

-- =====================================================================
-- NHÓM 8: THÔNG BÁO & AUDIT
-- =====================================================================

CREATE TABLE IF NOT EXISTS notifications (
  notification_id BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT      NOT NULL,                   -- người nhận
  type            VARCHAR(40) NOT NULL,                   -- NEW_ORDER_FOR_SHIPPER, ORDER_AWAITING_CONFIRM,
                                                          -- DELIVERY_MISMATCH, DELIVERY_FAILED, PIG_SICK,
                                                          -- LOW_STOCK, NEAR_EXPIRY, ...
  title           VARCHAR(200) NOT NULL,
  ref_type        VARCHAR(30) NULL,                       -- 'ORDER','TRIP','PIG_HEALTH','PRODUCT'...
  ref_id          BIGINT      NULL,
  is_read         BOOLEAN     NOT NULL DEFAULT FALSE,
  created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  read_at         DATETIME    NULL,
  KEY idx_noti_user_unread (user_id, is_read, created_at),
  CONSTRAINT fk_noti_user FOREIGN KEY (user_id) REFERENCES users (user_id)
) ENGINE=InnoDB;

-- Audit bảo mật chung (spec mục 7): ai, làm gì, bảng nào, lúc nào, giá trị cũ/mới
CREATE TABLE IF NOT EXISTS audit_logs (
  audit_id   BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT      NULL,                            -- NULL nếu chưa đăng nhập (login fail)
  action     VARCHAR(50) NOT NULL,                        -- LOGIN_SUCCESS, LOGIN_FAILED, CREATE, UPDATE, ...
  table_name VARCHAR(64) NULL,
  record_id  BIGINT      NULL,
  old_values JSON        NULL,
  new_values JSON        NULL,
  ip_address VARCHAR(45) NULL,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_audit_user_time (user_id, created_at),
  KEY idx_audit_table_rec (table_name, record_id),
  CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users (user_id)
) ENGINE=InnoDB;

-- =====================================================================
-- VIEWS: dữ liệu dẫn xuất (không lưu thành cột sửa tay được)
-- =====================================================================

-- Công nợ từng khách.
--  current_debt = SUM(DEBT) - SUM(PAYMENT)  (bao gồm bút toán điều chỉnh)
--  total_paid   = chỉ tiền khách thực sự trả (loại bút toán ADMIN_ADJUSTMENT)
CREATE VIEW v_customer_balances AS
SELECT c.customer_id,
       c.full_name,
       COALESCE(SUM(CASE WHEN l.transaction_type = 'DEBT' THEN l.amount END), 0)
         - COALESCE(SUM(CASE WHEN l.transaction_type = 'PAYMENT' THEN l.amount END), 0) AS current_debt,
       COALESCE(SUM(CASE WHEN l.transaction_type = 'PAYMENT'
                          AND l.source_type <> 'ADMIN_ADJUSTMENT' THEN l.amount END), 0) AS total_paid
FROM customers c
LEFT JOIN main_ledgers l ON l.customer_id = c.customer_id
GROUP BY c.customer_id, c.full_name;

-- Số lượng đã mua theo khách + sản phẩm (theo số thực giao)
CREATE VIEW v_customer_purchases AS
SELECT o.customer_id,
       od.product_id,
       SUM(od.delivered_qty)                    AS total_qty,
       SUM(od.delivered_qty * p.unit_weight_kg) AS total_weight_kg
FROM orders o
JOIN order_details od ON od.order_id = o.order_id
JOIN products p       ON p.product_id = od.product_id
WHERE o.order_status IN ('DELIVERED','MISMATCH_QTY')
GROUP BY o.customer_id, od.product_id;

-- Tồn kho theo sản phẩm + vị trí (farm_id NULL = kho nhà), tính từ sổ cái kho
CREATE VIEW v_stock_balances AS
SELECT product_id, farm_id, SUM(qty_change) AS quantity
FROM stock_movements
GROUP BY product_id, farm_id;

-- Tồn theo từng lô -> cảnh báo hết hạn theo lô
CREATE VIEW v_lot_balances AS
SELECT d.detail_id, d.product_id, d.batch_id, d.destination_farm_id,
       d.manufacture_date, d.expiry_date,
       COALESCE(SUM(m.qty_change), 0) AS qty_remaining
FROM import_details d
LEFT JOIN stock_movements m ON m.import_detail_id = d.detail_id
GROUP BY d.detail_id, d.product_id, d.batch_id, d.destination_farm_id,
         d.manufacture_date, d.expiry_date;

-- Lô còn hàng và sắp hết hạn trong 30 ngày (hoặc đã hết hạn)
CREATE VIEW v_expiring_lots AS
SELECT * FROM v_lot_balances
WHERE qty_remaining > 0 AND expiry_date <= DATE_ADD(CURDATE(), INTERVAL 30 DAY);

-- Sản phẩm dưới ngưỡng tồn kho (chỉ tính kho nhà)
CREATE VIEW v_low_stock AS
SELECT p.product_id, p.product_code, p.product_name, p.min_stock_alert,
       COALESCE(SUM(m.qty_change), 0) AS home_stock
FROM products p
LEFT JOIN stock_movements m ON m.product_id = p.product_id AND m.farm_id IS NULL
WHERE p.is_active = TRUE
GROUP BY p.product_id, p.product_code, p.product_name, p.min_stock_alert
HAVING home_stock <= p.min_stock_alert;

-- Số heo thực tế của từng ô chuồng (để đối chiếu với cache current_qty)
CREATE OR REPLACE VIEW v_pig_allocation_stats AS
SELECT a.allocation_id,
       a.import_batch_id,
       a.pen_id,
       a.initial_qty,
       (SELECT COALESCE(SUM(dead_qty), 0) FROM pig_deaths d WHERE d.allocation_id = a.allocation_id) AS dead_qty,
       (SELECT COALESCE(SUM(qty), 0)      FROM pig_sales s WHERE s.allocation_id = a.allocation_id) AS sold_qty,

       -- Tính toán tồn heo thực tế (initial - chết - bán)
       a.initial_qty
         - (SELECT COALESCE(SUM(dead_qty), 0) FROM pig_deaths d WHERE d.allocation_id = a.allocation_id)
         - (SELECT COALESCE(SUM(qty), 0)      FROM pig_sales s WHERE s.allocation_id = a.allocation_id) AS computed_current_qty,

       a.current_qty AS cached_current_qty
FROM pig_batch_allocations a;

-- Doanh thu và chi phí trực tiếp theo từng phân bổ chuồng (chưa gồm nhân công)
CREATE OR REPLACE VIEW v_allocation_costs AS
SELECT a.allocation_id,
       a.pen_id,
       a.import_batch_id,

       -- 1. Doanh thu bán heo từ chuồng này
       (SELECT COALESCE(SUM(total_revenue), 0)
        FROM pig_sales ps WHERE ps.allocation_id = a.allocation_id) AS revenue,

       -- 2. Phân bổ chi phí giống: (Số heo thả vào chuồng / Tổng heo cả đợt nhập) * Tổng chi phí giống
       ROUND((a.initial_qty * 1.0 / ib.total_qty) * ib.purchase_cost) AS seed_cost,

       -- 3. Chi phí cám cấp riêng cho chuồng/đàn này
       (SELECT COALESCE(SUM(quantity * unit_cost), 0)
        FROM feed_usages fu WHERE fu.allocation_id = a.allocation_id) AS feed_cost,

       -- 4. Chi phí thuốc/điều trị bệnh cho chuồng/đàn này
       (SELECT COALESCE(SUM(treatment_cost), 0)
        FROM pig_health_reports h WHERE h.allocation_id = a.allocation_id) AS medicine_cost

FROM pig_batch_allocations a
JOIN pig_import_batches ib ON a.import_batch_id = ib.import_batch_id;

-- Nhân công phân bổ: lương đã chốt của mỗi NV chia đều cho số trại NV đó phụ trách.
-- (Chỉ NV có dòng trong employee_farms mới được tính vào trại)
CREATE VIEW v_farm_labor_cost AS
SELECT ef.farm_id, p.pay_year, p.pay_month,
       ROUND(SUM(p.final_amount / fc.farm_count)) AS labor_cost
FROM payrolls p
JOIN employee_farms ef ON ef.user_id = p.user_id
JOIN (SELECT user_id, COUNT(*) AS farm_count FROM employee_farms GROUP BY user_id) fc
  ON fc.user_id = p.user_id
WHERE p.status = 'FINALIZED'
GROUP BY ef.farm_id, p.pay_year, p.pay_month;

-- =====================================================================
-- TRIGGERS (chạy bằng Workbench / mysql CLI vì có DELIMITER)
-- =====================================================================
DELIMITER $$

-- Sổ chính: cấm sửa/xóa
CREATE TRIGGER trg_main_ledgers_bu BEFORE UPDATE ON main_ledgers FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'main_ledgers is append-only: UPDATE is not allowed';
END$$

CREATE TRIGGER trg_main_ledgers_bd BEFORE DELETE ON main_ledgers FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'main_ledgers is append-only: DELETE is not allowed';
END$$

-- Nhật ký sổ: cấm sửa/xóa
CREATE TRIGGER trg_ledger_audit_bu BEFORE UPDATE ON ledger_audit_logs FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'ledger_audit_logs is append-only: UPDATE is not allowed';
END$$

CREATE TRIGGER trg_ledger_audit_bd BEFORE DELETE ON ledger_audit_logs FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'ledger_audit_logs is append-only: DELETE is not allowed';
END$$

-- Sổ nháp: mục đã xử lý thì khóa vĩnh viễn
CREATE TRIGGER trg_draft_bu BEFORE UPDATE ON draft_ledgers FOR EACH ROW
BEGIN
  IF OLD.status <> 'PENDING' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'draft_ledgers: processed drafts are locked';
  END IF;
END$$

CREATE TRIGGER trg_draft_bd BEFORE DELETE ON draft_ledgers FOR EACH ROW
BEGIN
  IF OLD.status <> 'PENDING' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'draft_ledgers: processed drafts cannot be deleted';
  END IF;
END$$

-- Chuyến hàng đã hoàn tất: khóa các điểm giao
CREATE TRIGGER trg_trip_stops_bi BEFORE INSERT ON trip_stops FOR EACH ROW
BEGIN
  IF (SELECT trip_status FROM trips WHERE trip_id = NEW.trip_id) = 'COMPLETED_LOCKED' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Trip is locked: cannot add stops';
  END IF;
END$$

CREATE TRIGGER trg_trip_stops_bu BEFORE UPDATE ON trip_stops FOR EACH ROW
BEGIN
  IF (SELECT trip_status FROM trips WHERE trip_id = OLD.trip_id) = 'COMPLETED_LOCKED' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Trip is locked: cannot modify stops';
  END IF;
END$$

-- Chuyến hàng đã COMPLETED_LOCKED thì không được phép mở lại hoặc sửa ngày/shipper
CREATE TRIGGER trg_trips_bu BEFORE UPDATE ON trips FOR EACH ROW
BEGIN
  IF OLD.trip_status = 'COMPLETED_LOCKED' AND NEW.trip_status <> 'COMPLETED_LOCKED' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trips: Cannot reopen a COMPLETED_LOCKED trip';
  END IF;

  -- Khi đã khóa, chỉ cho phép cập nhật thông tin thanh toán công (payment fields)
  IF OLD.trip_status = 'COMPLETED_LOCKED' AND (
     OLD.shipper_id <> NEW.shipper_id OR
     OLD.trip_code <> NEW.trip_code OR
     OLD.trip_date <> NEW.trip_date
  ) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trips: Trip details are locked, only payment update is allowed';
  END IF;
END$$

CREATE TRIGGER trg_trip_stops_bd BEFORE DELETE ON trip_stops FOR EACH ROW
BEGIN
  IF (SELECT trip_status FROM trips WHERE trip_id = OLD.trip_id) = 'COMPLETED_LOCKED' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Trip is locked: cannot delete stops';
  END IF;
END$$

DELIMITER ;

-- =====================================================================
-- GHI CHÚ CHO TẦNG SERVICE (DB không tự kiểm được)
--  * trips.shipper_id phải là user role SHIPPER; draft_ledgers.created_by là role SENIOR_STAFF;
--    customers.user_id là role CUSTOMER; salary_configs/timesheets/payrolls chỉ cho role 3 và 4
--    (Admin và Shipper không có lương).
--  * Ghi sổ chính từ shipper, trừ kho, cập nhật inventories: gói trong @Transactional.
--  * Khi trip_status chuyển COMPLETED_LOCKED, service cũng chặn sửa order_details.delivered_qty.
--  * Giá sổ chính từ giao hàng = SUM(delivered_qty x unit_price) của đơn.
-- =====================================================================


