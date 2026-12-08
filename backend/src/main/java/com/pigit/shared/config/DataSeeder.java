package com.pigit.shared.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensureExtensionColumns();

        Integer userCount = jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
        if (userCount != null && userCount > 0) {
            log.info("Database already seeded ({} users). Skipping seed.", userCount);
            return;
        }

        log.info("Seeding initial Pigit operational data...");

        // 0. Ensure roles exist (schema import sometimes skips seed INSERTs)
        jdbc.update("""
            INSERT IGNORE INTO roles (role_id, role_code, role_name) VALUES
            (1, 'ADMIN',         'Admin'),
            (2, 'SENIOR_STAFF',  'Nhân viên cao cấp'),
            (3, 'COMPANY_STAFF', 'Nhân viên công ty'),
            (4, 'FARM_STAFF',    'Nhân viên trại heo'),
            (5, 'CUSTOMER',      'Khách hàng'),
            (6, 'SHIPPER',       'Shipper')
        """);

        // 1. Seed 6 distinct role accounts with BCrypt hashes
        // Admin: 0905214387 / admin123 | Others: phone / 123456
        String adminHash = passwordEncoder.encode("admin123");
        String staffHash = passwordEncoder.encode("123456");

        jdbc.update("""
            INSERT INTO users (role_id, full_name, phone, email, password_hash, is_active) VALUES
            (1, 'Nguyễn Văn Phúc',  '0905214387', 'admin@pigit.vn',   ?, TRUE),
            (2, 'Trần Thị Mai',     '0912345678', 'mai@pigit.vn',     ?, TRUE),
            (3, 'Lê Hoàng Nam',     '0935112890', 'nam@pigit.vn',     ?, TRUE),
            (4, 'Võ Minh Tuấn',     '0987654321', 'tuan@pigit.vn',    ?, TRUE),
            (5, 'Lê Văn Hùng',      '0905888111', 'hung@pigit.vn',    ?, TRUE),
            (6, 'Nguyễn Thành Long','0933445566', 'long@pigit.vn',    ?, TRUE),
            (6, 'Trần Quốc Bảo',    '0905991204', 'bao@pigit.vn',     ?, TRUE)
        """, adminHash, staffHash, staffHash, staffHash, staffHash, staffHash, staffHash);

        Long adminId = getUserIdByPhone("0905214387");
        Long seniorId = getUserIdByPhone("0912345678");
        Long companyStaffId = getUserIdByPhone("0935112890");
        Long farmStaffId = getUserIdByPhone("0987654321");
        Long customerUserId = getUserIdByPhone("0905888111");
        Long shipper1Id = getUserIdByPhone("0933445566");
        Long shipper2Id = getUserIdByPhone("0905991204");

        // 2. Farms & employee assignments
        jdbc.update("""
            INSERT INTO farms (farm_name, address) VALUES
            ('Trại Heo Khu A', 'Thôn 2, Hòa Phong, Hòa Vang'),
            ('Trại Heo Khu B', 'Thôn 5, Hòa Phong, Hòa Vang')
        """);
        Long farmAId = jdbc.queryForObject("SELECT farm_id FROM farms WHERE farm_name = 'Trại Heo Khu A'", Long.class);
        Long farmBId = jdbc.queryForObject("SELECT farm_id FROM farms WHERE farm_name = 'Trại Heo Khu B'", Long.class);

        jdbc.update("INSERT INTO employee_farms (user_id, farm_id) VALUES (?, ?), (?, ?), (?, ?)",
                farmStaffId, farmAId, farmStaffId, farmBId, companyStaffId, farmAId);

        // 3. Customers (linked & phone-only)
        jdbc.update("""
            INSERT INTO customers (full_name, phone, address_text, user_id, credit_limit, tier, note) VALUES
            ('Lê Văn Hùng',    '0905888111', 'Thôn 3, Hòa Phong, Hòa Vang',      ?, 80000000,  'Trại vệ tinh',   'Nuôi 3 chuồng heo thịt, thanh toán đúng hẹn'),
            ('Phạm Thị Lan',   '0914882190', 'Gần cầu Hào Lễ, Điện Thọ',         NULL, 150000000, 'Đại lý cấp 1',   'Đại lý phân phối khu vực Điện Bàn'),
            ('Võ Minh Tuấn',   '0983115602', 'Xóm Đông, Điện Thọ, Điện Bàn',     NULL, 40000000,  'Hộ chăn nuôi lẻ','Khách đặt qua điện thoại'),
            ('Nguyễn Thị Hoa', '0935719404', 'Thôn Phong Nam, Hòa Châu',         NULL, 60000000,  'Trại vệ tinh',   'Sắp xuất lứa heo tháng này')
        """, customerUserId);

        Long cust1 = jdbc.queryForObject("SELECT customer_id FROM customers WHERE phone = '0905888111'", Long.class);
        Long cust2 = jdbc.queryForObject("SELECT customer_id FROM customers WHERE phone = '0914882190'", Long.class);
        Long cust3 = jdbc.queryForObject("SELECT customer_id FROM customers WHERE phone = '0983115602'", Long.class);
        Long cust4 = jdbc.queryForObject("SELECT customer_id FROM customers WHERE phone = '0935719404'", Long.class);

        // 4. Categories, Suppliers & Products
        jdbc.update("INSERT INTO categories (category_name) VALUES ('Cám Heo Con'), ('Cám Heo Thịt'), ('Cám Heo Nái'), ('Cám Đậm Đặc')");
        jdbc.update("INSERT INTO suppliers (supplier_name, phone) VALUES ('C.P. Việt Nam', '02838221111'), ('Cargill', '02838222222'), ('Anco (Masan)', '02838223333'), ('De Heus', '02838224444')");

        Long catCon = jdbc.queryForObject("SELECT category_id FROM categories WHERE category_name = 'Cám Heo Con'", Long.class);
        Long catThit = jdbc.queryForObject("SELECT category_id FROM categories WHERE category_name = 'Cám Heo Thịt'", Long.class);
        Long catNai = jdbc.queryForObject("SELECT category_id FROM categories WHERE category_name = 'Cám Heo Nái'", Long.class);

        Long supCP = jdbc.queryForObject("SELECT supplier_id FROM suppliers WHERE supplier_name = 'C.P. Việt Nam'", Long.class);
        Long supCG = jdbc.queryForObject("SELECT supplier_id FROM suppliers WHERE supplier_name = 'Cargill'", Long.class);
        Long supAC = jdbc.queryForObject("SELECT supplier_id FROM suppliers WHERE supplier_name = 'Anco (Masan)'", Long.class);
        Long supDH = jdbc.queryForObject("SELECT supplier_id FROM suppliers WHERE supplier_name = 'De Heus'", Long.class);

        jdbc.update("""
            INSERT INTO products (product_code, product_name, category_id, supplier_id, unit, unit_weight_kg, import_price, sale_price, min_stock_alert) VALUES
            ('CP-551',  'Cám Heo Tập Ăn CP 551',              ?, ?, 'bao', 25.00, 410000, 480000, 100),
            ('CG-566',  'Cám Heo Thịt Siêu Nạc Cargill 566',  ?, ?, 'bao', 40.00, 455000, 520000, 150),
            ('AC-9104', 'Cám Heo Vỗ Béo Anco 9104',           ?, ?, 'bao', 25.00, 345000, 405000, 100),
            ('DH-7602', 'Cám Heo Nái Nuôi Con De Heus 7602',  ?, ?, 'bao', 25.00, 390000, 450000, 80)
        """, catCon, supCP, catThit, supCG, catThit, supAC, catNai, supDH);

        Long prodCP = jdbc.queryForObject("SELECT product_id FROM products WHERE product_code = 'CP-551'", Long.class);
        Long prodCG = jdbc.queryForObject("SELECT product_id FROM products WHERE product_code = 'CG-566'", Long.class);
        Long prodAC = jdbc.queryForObject("SELECT product_id FROM products WHERE product_code = 'AC-9104'", Long.class);
        Long prodDH = jdbc.queryForObject("SELECT product_id FROM products WHERE product_code = 'DH-7602'", Long.class);

        // 5. Import batches, lots, stock_movements & inventories
        jdbc.update("INSERT INTO import_batches (import_date, supplier_id, note, created_by) VALUES ('2026-10-15', ?, 'Đợt nhập cám đầu tháng', ?)", supCP, adminId);
        Long batch1 = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        jdbc.update("INSERT INTO import_details (batch_id, product_id, quantity, unit_cost, destination_farm_id, manufacture_date) VALUES (?, ?, 340, 410000, NULL, '2026-10-10')", batch1, prodCP);
        Long lotCPHome = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("INSERT INTO import_details (batch_id, product_id, quantity, unit_cost, destination_farm_id, manufacture_date) VALUES (?, ?, 120, 455000, NULL, '2026-10-05')", batch1, prodCG);
        Long lotCGHome = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("INSERT INTO import_details (batch_id, product_id, quantity, unit_cost, destination_farm_id, manufacture_date) VALUES (?, ?, 450, 345000, NULL, '2026-10-20')", batch1, prodAC);
        Long lotACHome = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("INSERT INTO import_details (batch_id, product_id, quantity, unit_cost, destination_farm_id, manufacture_date) VALUES (?, ?, 65, 390000, NULL, '2026-10-18')", batch1, prodDH);
        Long lotDHHome = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("INSERT INTO import_details (batch_id, product_id, quantity, unit_cost, destination_farm_id, manufacture_date) VALUES (?, ?, 100, 410000, ?, '2026-10-12')", batch1, prodCP, farmAId);
        Long lotCPFarmA = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        jdbc.update("""
            INSERT INTO stock_movements (product_id, farm_id, qty_change, reason, import_detail_id, note, created_by) VALUES
            (?, NULL, 340, 'IMPORT', ?, 'Nhập kho cửa hàng', ?),
            (?, NULL, 120, 'IMPORT', ?, 'Nhập kho cửa hàng', ?),
            (?, NULL, 450, 'IMPORT', ?, 'Nhập kho cửa hàng', ?),
            (?, NULL,  65, 'IMPORT', ?, 'Nhập kho cửa hàng', ?),
            (?, ?,    100, 'IMPORT', ?, 'Nhập thẳng Trại Khu A', ?)
        """,
                prodCP, lotCPHome, adminId,
                prodCG, lotCGHome, adminId,
                prodAC, lotACHome, adminId,
                prodDH, lotDHHome, adminId,
                prodCP, farmAId, lotCPFarmA, adminId
        );

        jdbc.update("""
            INSERT INTO inventories (product_id, farm_id, quantity) VALUES
            (?, NULL, 340),
            (?, NULL, 120),
            (?, NULL, 450),
            (?, NULL, 65),
            (?, ?, 100)
        """, prodCP, prodCG, prodAC, prodDH, prodCP, farmAId);

        // 6. Draft ledgers (some PENDING, some CONFIRMED -> main_ledgers)
        jdbc.update("""
            INSERT INTO draft_ledgers (created_by, customer_id, transaction_type, amount, note, transaction_date, status, processed_by, processed_at) VALUES
            (?, ?, 'DEBT',    13650000, '20 bao CP 551 · 10 bao Anco 9104', '2026-11-04', 'CONFIRMED', ?, UTC_TIMESTAMP()),
            (?, ?, 'DEBT',    14400000, '30 bao CP 551 (lấy tại cửa hàng)', '2026-11-04', 'PENDING', NULL, NULL),
            (?, ?, 'DEBT',     9600000, '20 bao CP 551 (xe ba gác tự chở)', '2026-11-04', 'PENDING', NULL, NULL),
            (?, ?, 'PAYMENT', 12000000, 'Thu tiền mặt trả nợ tại quầy',     '2026-11-04', 'PENDING', NULL, NULL)
        """, seniorId, cust1, adminId, seniorId, cust4, seniorId, cust1, seniorId, cust3);

        Long confirmedDraftId = jdbc.queryForObject("SELECT draft_id FROM draft_ledgers WHERE status = 'CONFIRMED' LIMIT 1", Long.class);

        // 7. Orders & Trips (for Logistics & Portal & Main Ledger Source B)
        jdbc.update("""
            INSERT INTO orders (customer_id, order_source, order_status, payment_status, order_date, total_amount, note, created_by, confirmed_by, confirmed_at) VALUES
            (?, 'PHONE', 'DELIVERED',    'DEBT', '2026-11-03', 20800000, 'Giao 40 bao Cargill 566', ?, ?, UTC_TIMESTAMP()),
            (?, 'PHONE', 'MISMATCH_QTY', 'DEBT', '2026-11-04', 12300000, 'Đặt 30 bao, thực giao 28 bao (2 bao sứt chỉ)', ?, ?, UTC_TIMESTAMP()),
            (?, 'APP',   'DELIVERING',   'DEBT', '2026-11-04', 10125000, 'Giao 25 bao Anco 9104 tới Thôn 3', ?, ?, UTC_TIMESTAMP()),
            (?, 'PHONE', 'PENDING',      'DEBT', '2026-11-04', 14400000, 'Chờ ghép chuyến giao sáng mai', ?, ?, UTC_TIMESTAMP())
        """,
                cust2, adminId, adminId,
                cust4, adminId, adminId,
                cust1, customerUserId, adminId,
                cust1, adminId, adminId
        );

        Long ord1 = jdbc.queryForObject("SELECT order_id FROM orders WHERE order_status = 'DELIVERED' LIMIT 1", Long.class);
        Long ord2 = jdbc.queryForObject("SELECT order_id FROM orders WHERE order_status = 'MISMATCH_QTY' LIMIT 1", Long.class);
        Long ord3 = jdbc.queryForObject("SELECT order_id FROM orders WHERE order_status = 'DELIVERING' LIMIT 1", Long.class);
        Long ord4 = jdbc.queryForObject("SELECT order_id FROM orders WHERE order_status = 'PENDING' LIMIT 1", Long.class);

        jdbc.update("""
            INSERT INTO order_details (order_id, product_id, ordered_qty, delivered_qty, unit_price) VALUES
            (?, ?, 40, 40, 520000),
            (?, ?, 30, 28, 410000),
            (?, ?, 25, NULL, 405000),
            (?, ?, 30, NULL, 480000)
        """, ord1, prodCG, ord2, prodCP, ord3, prodAC, ord4, prodCP);

        jdbc.update("""
            INSERT INTO trips (trip_code, shipper_id, trip_date, trip_status, payment_amount, payment_status, paid_at, paid_by, created_by) VALUES
            ('CH-0912', ?, '2026-11-04', 'ACTIVE', 450000, 'UNPAID', NULL, NULL, ?),
            ('CH-0910', ?, '2026-11-02', 'COMPLETED_LOCKED', 400000, 'PAID', UTC_TIMESTAMP(), ?, ?)
        """, shipper1Id, adminId, shipper2Id, adminId, adminId);

        Long tripActive = jdbc.queryForObject("SELECT trip_id FROM trips WHERE trip_code = 'CH-0912'", Long.class);
        jdbc.update("""
            INSERT INTO trip_stops (trip_id, order_id, stop_order, stop_status, delivered_at) VALUES
            (?, ?, 1, 'DELIVERED', UTC_TIMESTAMP()),
            (?, ?, 2, 'MISMATCH_QTY', UTC_TIMESTAMP()),
            (?, ?, 3, 'PENDING', NULL)
        """, tripActive, ord1, tripActive, ord2, tripActive, ord3);

        // 8. Main Ledgers (append-only!)
        jdbc.update("""
            INSERT INTO main_ledgers (customer_id, transaction_type, amount, source_type, draft_id, order_id, adjusts_ledger_id, note, created_by, transaction_date) VALUES
            (?, 'DEBT',    13650000, 'DRAFT_APPROVED',   ?, NULL, NULL, '20 bao CP 551 · 10 bao Anco 9104', ?, '2026-11-04'),
            (?, 'DEBT',    20800000, 'DELIVERY_SUCCESS', NULL, ?, NULL, '40 bao Cargill 566 · Chuyến CH-0912', NULL, '2026-11-03'),
            (?, 'DEBT',    45000000, 'ADMIN_DIRECT',     NULL, NULL, NULL, 'Công nợ đầu kỳ tháng 9 ÂL', ?, '2026-10-10'),
            (?, 'PAYMENT', 15000000, 'ADMIN_DIRECT',     NULL, NULL, NULL, 'Trả nợ tiền mặt tại cửa hàng', ?, '2026-11-03'),
            (?, 'DEBT',    62000000, 'ADMIN_DIRECT',     NULL, NULL, NULL, 'Cám nuôi lứa heo Khu B', ?, '2026-08-01'),
            (?, 'DEBT',    26000000, 'ADMIN_DIRECT',     NULL, NULL, NULL, 'Lấy cám đầu vụ', ?, '2026-10-20')
        """,
                cust1, confirmedDraftId, adminId,
                cust2, ord1,
                cust1, adminId,
                cust1, adminId,
                cust4, adminId,
                cust3, adminId
        );

        Long ledger1 = jdbc.queryForObject("SELECT ledger_id FROM main_ledgers WHERE draft_id = ?", Long.class, confirmedDraftId);
        jdbc.update("""
            INSERT INTO ledger_audit_logs (draft_id, ledger_id, admin_id, action, old_amount, new_amount, note)
            VALUES (?, ?, ?, 'CONFIRM', 13650000, 13650000, 'Duyệt phiếu nháp vào Sổ chính')
        """, confirmedDraftId, ledger1, adminId);

        // 9. Farm: Pens, Pig batches, Allocations, Health Reports, Feed Usages
        jdbc.update("""
            INSERT INTO pens (farm_id, pen_name) VALUES
            (?, 'Chuồng A-01'),
            (?, 'Chuồng A-02'),
            (?, 'Chuồng A-03'),
            (?, 'Chuồng B-01 (Heo nái)'),
            (?, 'Chuồng B-02 (Heo con)')
        """, farmAId, farmAId, farmAId, farmBId, farmBId);

        Long penA1 = jdbc.queryForObject("SELECT pen_id FROM pens WHERE pen_name = 'Chuồng A-01'", Long.class);
        Long penA2 = jdbc.queryForObject("SELECT pen_id FROM pens WHERE pen_name = 'Chuồng A-02'", Long.class);
        Long penB1 = jdbc.queryForObject("SELECT pen_id FROM pens WHERE pen_name = 'Chuồng B-01 (Heo nái)'", Long.class);

        jdbc.update("""
            INSERT INTO pig_import_batches (batch_code, import_date, source, pig_type, total_qty, purchase_cost, note, created_by) VALUES
            ('LOH-20260720-A', '2026-07-20', 'Trại giống CP Đồng Nai', 'FARM_PIG',   100, 162500000, 'Đàn heo thịt Khu A', ?),
            ('LOH-20260910-B', '2026-09-10', 'Trại giống Hòa Phong',   'NORMAL_PIG',  60,  93000000, 'Đàn heo Khu B', ?)
        """, adminId, adminId);

        Long pibA = jdbc.queryForObject("SELECT import_batch_id FROM pig_import_batches WHERE batch_code = 'LOH-20260720-A'", Long.class);
        Long pibB = jdbc.queryForObject("SELECT import_batch_id FROM pig_import_batches WHERE batch_code = 'LOH-20260910-B'", Long.class);

        jdbc.update("""
            INSERT INTO pig_batch_allocations (import_batch_id, pen_id, allocated_date, initial_qty, current_qty, status) VALUES
            (?, ?, '2026-07-20', 50, 49, 'RAISING'),
            (?, ?, '2026-07-20', 50, 48, 'RAISING'),
            (?, ?, '2026-09-10', 60, 60, 'RAISING')
        """, pibA, penA1, pibA, penA2, pibB, penB1);

        Long allocA1 = jdbc.queryForObject("SELECT allocation_id FROM pig_batch_allocations WHERE pen_id = ? LIMIT 1", Long.class, penA1);
        Long allocA2 = jdbc.queryForObject("SELECT allocation_id FROM pig_batch_allocations WHERE pen_id = ? LIMIT 1", Long.class, penA2);

        jdbc.update("""
            INSERT INTO pig_health_reports (allocation_id, report_date, sick_qty, symptoms, status, reported_by)
            VALUES (?, '2026-11-04', 4, 'Sốt nhẹ, ăn ít buổi sáng, đã tách riêng theo dõi', 'NEEDS_RESOLUTION', ?)
        """, allocA2, farmStaffId);

        jdbc.update("""
            INSERT INTO feed_usages (farm_id, pen_id, allocation_id, source, product_id, quantity, unit, unit_cost, usage_date, recorded_by)
            VALUES (?, ?, ?, 'WAREHOUSE', ?, 12, 'bao', 410000, '2026-11-04', ?)
        """, farmAId, penA1, allocA1, prodCP, farmStaffId);

        // 10. HR: Salary configs, Timesheets, Payrolls
        jdbc.update("""
            INSERT INTO salary_configs (user_id, salary_type, base_rate, overtime_multiplier, standard_hours_per_day, effective_from, created_by) VALUES
            (?, 'FIXED_DAILY', 320000, 1.50, 8.00, '2026-01-01', ?),
            (?, 'FIXED_DAILY', 300000, 1.50, 8.00, '2026-03-01', ?),
            (?, 'HOURLY',       35000, 1.50, 8.00, '2026-06-01', ?)
        """, seniorId, adminId, farmStaffId, adminId, companyStaffId, adminId);

        Long scSenior = jdbc.queryForObject("SELECT config_id FROM salary_configs WHERE user_id = ? LIMIT 1", Long.class, seniorId);
        Long scFarm = jdbc.queryForObject("SELECT config_id FROM salary_configs WHERE user_id = ? LIMIT 1", Long.class, farmStaffId);
        Long scComp = jdbc.queryForObject("SELECT config_id FROM salary_configs WHERE user_id = ? LIMIT 1", Long.class, companyStaffId);

        jdbc.update("""
            INSERT INTO timesheets (user_id, work_date, morning_worked, afternoon_worked, hours_worked, overtime_hours, farm_id, note, recorded_by) VALUES
            (?, '2026-11-04', TRUE, TRUE, 8.00, 2.00, ?, 'Phụ xuống xe cám buổi tối', ?),
            (?, '2026-11-04', TRUE, TRUE, 8.00, 0.00, NULL, 'Đủ ca bán hàng tại quầy', ?),
            (?, '2026-11-04', TRUE, FALSE, 4.00, 0.00, ?, 'Thiếu chấm buổi chiều', ?)
        """, farmStaffId, farmAId, adminId, seniorId, adminId, companyStaffId, farmAId, adminId);

        jdbc.update("""
            INSERT INTO payrolls (user_id, pay_year, pay_month, salary_config_id, total_work_days, total_hours, total_overtime_hours, calculated_amount, adjustment_amount, adjustment_note, status, finalized_by, finalized_at) VALUES
            (?, 2026, 11, ?, 26.0, 208.00, 12.00, 9040000,  500000, 'Thưởng chuyên cần & kiểm kho chuẩn', 'FINALIZED', ?, UTC_TIMESTAMP()),
            (?, 2026, 11, ?, 27.5, 220.00, 16.00, 9150000,  300000, 'Bồi dưỡng trực đêm khu nái',         'DRAFT', NULL, NULL),
            (?, 2026, 11, ?, 24.0, 192.00, 10.00, 7245000, -100000, 'Đi trễ ca sáng 19/10',               'DRAFT', NULL, NULL)
        """, seniorId, scSenior, adminId, farmStaffId, scFarm, companyStaffId, scComp);

        // 11. Notifications for Admin
        jdbc.update("""
            INSERT INTO notifications (user_id, type, title, ref_type, ref_id) VALUES
            (?, 'PIG_SICK', 'Chuồng A-02 báo 4 con heo sốt nhẹ cần kiểm tra thú y', 'PIG_HEALTH', 1),
            (?, 'DELIVERY_MISMATCH', 'Chuyến CH-0912 giao lệch 2 bao cho Nguyễn Thị Hoa', 'ORDER', ?),
            (?, 'ORDER_AWAITING_CONFIRM', 'Có 3 phiếu nháp đang chờ chủ đại lý duyệt vào Sổ chính', 'DRAFT', 2)
        """, adminId, adminId, ord2, adminId);

        log.info("Pigit database seeding completed successfully.");
    }

    private Long getUserIdByPhone(String phone) {
        return jdbc.queryForObject("SELECT user_id FROM users WHERE phone = ?", Long.class, phone);
    }

    private void ensureExtensionColumns() {
        addColumnIfMissing("users", "email", "VARCHAR(120) NULL AFTER phone");
        addColumnIfMissing("customers", "credit_limit", "BIGINT NOT NULL DEFAULT 80000000 AFTER address_text");
        addColumnIfMissing("customers", "tier", "VARCHAR(60) NOT NULL DEFAULT 'Hộ chăn nuôi lẻ' AFTER credit_limit");
    }

    private void addColumnIfMissing(String table, String column, String definition) {
        Integer exists = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?
                """,
                Integer.class, table, column
        );
        if (exists == null || exists == 0) {
            jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }
}
