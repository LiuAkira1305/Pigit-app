package com.pigit.reporting.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.pigit.reporting.web.dto.ReportingDtos.*;
import com.pigit.shared.web.jdbc.JdbcRows;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only reporting queries. May join across module-owned tables (CQRS read side).
 * Never writes.
 */
@Service
public class ReportingService {

    private final JdbcTemplate jdbc;

    public ReportingService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public DashboardResponse dashboard() {
        List<Map<String, Object>> lowStock = jdbc.queryForList(
                "SELECT * FROM v_low_stock ORDER BY home_stock ASC LIMIT 10"
        );
        List<Map<String, Object>> expiringLots = jdbc.queryForList(
                "SELECT * FROM v_expiring_lots ORDER BY expiry_date ASC LIMIT 10"
        );
        return new DashboardResponse(
                scalarLong("SELECT COALESCE(SUM(current_debt), 0) FROM v_customer_balances"),
                scalarLong("SELECT COUNT(*) FROM customers WHERE is_active = TRUE"),
                scalarLong("SELECT COUNT(*) FROM orders WHERE order_status IN ('PENDING','AWAITING_CONFIRMATION','DELIVERING')"),
                scalarLong("SELECT COUNT(*) FROM trips WHERE trip_status = 'ACTIVE'"),
                scalarLong("SELECT COUNT(*) FROM v_low_stock"),
                scalarLong("SELECT COUNT(*) FROM pig_batch_allocations WHERE status = 'RAISING'"),
                scalarLong("SELECT COUNT(*) FROM pig_health_reports WHERE status = 'NEEDS_RESOLUTION'"),
                scalarLong("SELECT COUNT(*) FROM payrolls WHERE status = 'DRAFT'"),
                debtAging(),
                farmProfit(),
                JdbcRows.asJsonNodes(lowStock),
                JdbcRows.asJsonNodes(expiringLots)
        );
    }

    public List<JsonNode> debtAging() {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.note,
                       COALESCE(vb.current_debt, 0) AS total_debt,
                       COALESCE(vb.total_paid, 0) AS total_paid,
                       COALESCE(SUM(CASE WHEN l.transaction_type = 'DEBT' AND DATEDIFF(CURDATE(), l.transaction_date) <= 30 THEN l.amount ELSE 0 END), 0) AS bucket_0_30,
                       COALESCE(SUM(CASE WHEN l.transaction_type = 'DEBT' AND DATEDIFF(CURDATE(), l.transaction_date) BETWEEN 31 AND 60 THEN l.amount ELSE 0 END), 0) AS bucket_31_60,
                       COALESCE(SUM(CASE WHEN l.transaction_type = 'DEBT' AND DATEDIFF(CURDATE(), l.transaction_date) BETWEEN 61 AND 90 THEN l.amount ELSE 0 END), 0) AS bucket_61_90,
                       COALESCE(SUM(CASE WHEN l.transaction_type = 'DEBT' AND DATEDIFF(CURDATE(), l.transaction_date) > 90 THEN l.amount ELSE 0 END), 0) AS bucket_over_90
                FROM customers c
                LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
                LEFT JOIN main_ledgers l ON l.customer_id = c.customer_id
                WHERE c.is_active = TRUE
                GROUP BY c.customer_id, c.full_name, c.phone, c.address_text, c.note, vb.current_debt, vb.total_paid
                ORDER BY total_debt DESC
                """);
        return JdbcRows.asJsonNodes(rows);
    }

    /**
     * Labor cost is allocated by raising-month overlap with {@code v_farm_labor_cost},
     * then split proportionally by {@code initial_qty} among herds active at the same farm
     * in that month — never duplicated per pen.
     */
    public List<FarmProfitRow> farmProfit() {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                WITH alloc_base AS (
                    SELECT a.allocation_id, a.initial_qty, a.current_qty, a.status,
                           a.allocated_date AS start_date,
                           COALESCE(a.actual_export_date, CURDATE()) AS end_date,
                           p.pen_id, p.pen_name, f.farm_id, f.farm_name,
                           ib.batch_code, ib.import_batch_id,
                           vc.revenue, vc.seed_cost, vc.feed_cost, vc.medicine_cost
                    FROM pig_batch_allocations a
                    JOIN pens p ON p.pen_id = a.pen_id
                    JOIN farms f ON f.farm_id = p.farm_id
                    JOIN pig_import_batches ib ON ib.import_batch_id = a.import_batch_id
                    JOIN v_allocation_costs vc ON vc.allocation_id = a.allocation_id
                ),
                alloc_months AS (
                    SELECT ab.*,
                           flc.pay_year,
                           flc.pay_month,
                           flc.labor_cost AS farm_month_labor
                    FROM alloc_base ab
                    JOIN v_farm_labor_cost flc ON flc.farm_id = ab.farm_id
                    WHERE DATE(CONCAT(flc.pay_year, '-', LPAD(flc.pay_month, 2, '0'), '-01'))
                              <= LAST_DAY(ab.end_date)
                      AND LAST_DAY(DATE(CONCAT(flc.pay_year, '-', LPAD(flc.pay_month, 2, '0'), '-01')))
                              >= ab.start_date
                ),
                month_weights AS (
                    SELECT farm_id, pay_year, pay_month, SUM(initial_qty) AS total_qty
                    FROM alloc_months
                    GROUP BY farm_id, pay_year, pay_month
                ),
                labor_by_alloc AS (
                    SELECT am.allocation_id,
                           COALESCE(SUM(
                               am.farm_month_labor * (am.initial_qty / NULLIF(mw.total_qty, 0))
                           ), 0) AS labor_cost
                    FROM alloc_months am
                    JOIN month_weights mw
                      ON mw.farm_id = am.farm_id
                     AND mw.pay_year = am.pay_year
                     AND mw.pay_month = am.pay_month
                    GROUP BY am.allocation_id
                )
                SELECT ab.allocation_id, ab.pen_name, ab.farm_name, ab.batch_code,
                       ab.initial_qty, ab.current_qty, ab.status,
                       ab.revenue, ab.seed_cost, ab.feed_cost, ab.medicine_cost,
                       COALESCE(lba.labor_cost, 0) AS labor_cost,
                       (ab.revenue - ab.seed_cost - ab.feed_cost - ab.medicine_cost - COALESCE(lba.labor_cost, 0)) AS profit
                FROM alloc_base ab
                LEFT JOIN labor_by_alloc lba ON lba.allocation_id = ab.allocation_id
                ORDER BY ab.allocation_id ASC
                """);
        return JdbcRows.many(rows, FarmProfitRow.class);
    }

    public List<CustomerPurchaseRow> customerPurchases() {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT c.customer_id, c.full_name, c.phone,
                       p.product_id, p.product_code, p.product_name,
                       vp.total_qty, vp.total_weight_kg
                FROM v_customer_purchases vp
                JOIN customers c ON c.customer_id = vp.customer_id
                JOIN products p ON p.product_id = vp.product_id
                WHERE c.is_active = TRUE
                ORDER BY c.customer_id ASC, vp.total_qty DESC
                """);
        return JdbcRows.many(rows, CustomerPurchaseRow.class);
    }

    public List<Map<String, Object>> customersWithBalances() {
        List<Map<String, Object>> customers = jdbc.queryForList("""
                SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.user_id,
                       c.tier, c.is_active, c.note,
                       COALESCE(vb.current_debt, 0) AS current_debt,
                       COALESCE(vb.total_paid, 0) AS total_paid
                FROM customers c
                LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
                WHERE c.is_active = TRUE
                ORDER BY c.customer_id ASC
                """);
        for (Map<String, Object> c : customers) {
            Long cid = ((Number) c.get("customer_id")).longValue();
            c.put("recentLedgers", jdbc.queryForList("""
                    SELECT ledger_id, transaction_type, amount, source_type, note, transaction_date
                    FROM main_ledgers
                    WHERE customer_id = ?
                    ORDER BY ledger_id DESC
                    LIMIT 5
                    """, cid));
            c.put("purchases", jdbc.queryForList("""
                    SELECT p.product_code, p.product_name, vp.total_qty, vp.total_weight_kg
                    FROM v_customer_purchases vp
                    JOIN products p ON p.product_id = vp.product_id
                    WHERE vp.customer_id = ?
                    """, cid));
        }
        return customers;
    }

    /**
     * Portal read-model (mục 1.9.3) — display codes only, no created_by / draft_id / order_id / source_type fields.
     */
    public Map<String, Object> portalForCustomer(Long customerId) {
        List<Map<String, Object>> profiles = jdbc.queryForList("""
                SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.tier,
                       COALESCE(vb.current_debt, 0) AS current_debt,
                       COALESCE(vb.total_paid, 0) AS total_paid
                FROM customers c
                LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
                WHERE c.customer_id = ?
                LIMIT 1
                """, customerId);
        if (profiles.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy hồ sơ khách hàng #" + customerId);
        }
        Map<String, Object> raw = profiles.get(0);
        long totalPurchased = scalarLong(
                "SELECT COALESCE(SUM(amount), 0) FROM main_ledgers WHERE customer_id = ? AND transaction_type = 'DEBT'",
                customerId
        );

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("customerId", ((Number) raw.get("customer_id")).longValue());
        profile.put("fullName", raw.get("full_name"));
        profile.put("phone", raw.get("phone"));
        profile.put("address", raw.get("address_text"));
        profile.put("tier", raw.get("tier"));
        profile.put("currentDebt", ((Number) raw.get("current_debt")).longValue());
        profile.put("totalPaid", ((Number) raw.get("total_paid")).longValue());
        profile.put("totalPurchased", totalPurchased);

        List<Map<String, Object>> orderRows = jdbc.queryForList("""
                SELECT o.order_id, o.order_status, o.order_date, o.total_amount, o.note,
                       t.trip_code, u.full_name AS shipper_name, u.phone AS shipper_phone,
                       GROUP_CONCAT(CONCAT(p.product_name, ' (', od.ordered_qty, ' bao)') SEPARATOR ' · ') AS items_summary
                FROM orders o
                LEFT JOIN order_details od ON od.order_id = o.order_id
                LEFT JOIN products p ON p.product_id = od.product_id
                LEFT JOIN trip_stops ts ON ts.order_id = o.order_id
                LEFT JOIN trips t ON t.trip_id = ts.trip_id
                LEFT JOIN users u ON u.user_id = t.shipper_id
                WHERE o.customer_id = ?
                GROUP BY o.order_id, o.order_status, o.order_date, o.total_amount, o.note, t.trip_code, u.full_name, u.phone
                ORDER BY o.order_id DESC
                """, customerId);

        List<Map<String, Object>> orders = new ArrayList<>();
        for (Map<String, Object> o : orderRows) {
            Long orderId = ((Number) o.get("order_id")).longValue();
            List<Map<String, Object>> items = jdbc.queryForList("""
                    SELECT p.product_name AS productName, od.ordered_qty AS orderedQty, od.delivered_qty AS deliveredQty
                    FROM order_details od
                    JOIN products p ON p.product_id = od.product_id
                    WHERE od.order_id = ?
                    ORDER BY od.product_id ASC
                    """, orderId);
            Map<String, Object> order = new LinkedHashMap<>();
            order.put("orderCode", "ORD-" + orderId);
            order.put("orderStatus", o.get("order_status"));
            order.put("orderDate", o.get("order_date"));
            order.put("totalAmount", o.get("total_amount"));
            order.put("note", o.get("note"));
            order.put("tripCode", o.get("trip_code"));
            order.put("shipperName", o.get("shipper_name"));
            order.put("shipperPhone", o.get("shipper_phone"));
            order.put("itemsSummary", o.get("items_summary"));
            order.put("items", items);
            orders.add(order);
        }

        List<Map<String, Object>> repayments = new ArrayList<>();
        for (Map<String, Object> r : jdbc.queryForList("""
                SELECT l.ledger_id, l.amount, l.note, l.transaction_date,
                       COALESCE(u.full_name, 'Hệ thống') AS collector_name
                FROM main_ledgers l
                LEFT JOIN users u ON u.user_id = l.created_by
                WHERE l.customer_id = ? AND l.transaction_type = 'PAYMENT'
                ORDER BY l.ledger_id DESC
                """, customerId)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("repaymentCode", "TT-" + ((Number) r.get("ledger_id")).longValue());
            row.put("amount", r.get("amount"));
            row.put("note", r.get("note"));
            row.put("transactionDate", r.get("transaction_date"));
            row.put("collectorName", r.get("collector_name"));
            repayments.add(row);
        }

        List<Map<String, Object>> debtHistory = new ArrayList<>();
        for (Map<String, Object> d : jdbc.queryForList("""
                SELECT ledger_id, transaction_type, amount, note, transaction_date
                FROM main_ledgers
                WHERE customer_id = ?
                ORDER BY ledger_id DESC
                """, customerId)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("entryCode", "SC-" + ((Number) d.get("ledger_id")).longValue());
            row.put("transactionType", d.get("transaction_type"));
            row.put("amount", d.get("amount"));
            row.put("note", d.get("note"));
            row.put("transactionDate", d.get("transaction_date"));
            debtHistory.add(row);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("profile", profile);
        result.put("orders", orders);
        result.put("repayments", repayments);
        result.put("debtHistory", debtHistory);
        return result;
    }

    public HrReportOverviewResponse hrOverview() {
        List<Map<String, Object>> payrolls = jdbc.queryForList("""
                SELECT p.payroll_id, p.user_id, p.pay_year, p.pay_month,
                       p.total_work_days, p.total_hours, p.total_overtime_hours,
                       p.calculated_amount, p.adjustment_amount, p.adjustment_note, p.final_amount, p.status,
                       u.full_name, u.phone, r.role_name,
                       sc.salary_type, sc.base_rate, sc.effective_from,
                       (SELECT COUNT(*) FROM employee_farms ef WHERE ef.user_id = u.user_id) AS farm_count,
                       (SELECT GROUP_CONCAT(f.farm_name SEPARATOR ', ')
                        FROM employee_farms ef JOIN farms f ON f.farm_id = ef.farm_id
                        WHERE ef.user_id = u.user_id) AS assigned_farms
                FROM payrolls p
                JOIN users u ON u.user_id = p.user_id
                JOIN roles r ON r.role_id = u.role_id
                JOIN salary_configs sc ON sc.config_id = p.salary_config_id
                ORDER BY p.payroll_id ASC
                """);
        List<Map<String, Object>> timesheets = jdbc.queryForList("""
                SELECT ts.timesheet_id, ts.user_id, ts.work_date, ts.morning_worked, ts.afternoon_worked,
                       ts.hours_worked, ts.overtime_hours, ts.note,
                       u.full_name AS emp_name, COALESCE(f.farm_name, 'Cửa hàng chính') AS farm_name
                FROM timesheets ts
                JOIN users u ON u.user_id = ts.user_id
                LEFT JOIN farms f ON f.farm_id = ts.farm_id
                ORDER BY ts.work_date DESC, ts.timesheet_id DESC
                LIMIT 30
                """);
        List<Map<String, Object>> shipperTrips = jdbc.queryForList("""
                SELECT t.trip_id, t.trip_code, t.trip_date, t.trip_status, t.payment_amount, t.payment_status,
                       u.full_name AS shipper_name,
                       (SELECT COUNT(*) FROM trip_stops ts WHERE ts.trip_id = t.trip_id) AS stop_count
                FROM trips t JOIN users u ON u.user_id = t.shipper_id
                ORDER BY t.trip_id DESC
                """);
        List<Map<String, Object>> salaryConfigs = jdbc.queryForList("""
                SELECT sc.config_id, sc.user_id, sc.salary_type, sc.base_rate,
                       sc.overtime_multiplier, sc.standard_hours_per_day,
                       sc.effective_from, sc.effective_to,
                       u.full_name, r.role_code, r.role_name
                FROM salary_configs sc
                JOIN users u ON u.user_id = sc.user_id
                JOIN roles r ON r.role_id = u.role_id
                ORDER BY sc.user_id ASC, sc.effective_from DESC
                """);
        return new HrReportOverviewResponse(
                JdbcRows.asJsonNodes(payrolls),
                JdbcRows.asJsonNodes(timesheets),
                JdbcRows.asJsonNodes(shipperTrips),
                JdbcRows.asJsonNodes(salaryConfigs)
        );
    }

    /** Active farms for warehouse transfer dropdowns (cross-module read). */
    public List<ActiveFarmRow> activeFarms() {
        return JdbcRows.many(jdbc.queryForList(
                "SELECT farm_id, farm_name, address FROM farms WHERE is_active = TRUE ORDER BY farm_id"
        ), ActiveFarmRow.class);
    }

    public LogisticsReportOverviewResponse logisticsOverview() {
        List<Map<String, Object>> pendingOrders = jdbc.queryForList("""
                SELECT o.order_id, o.customer_id, o.order_status, o.order_date, o.total_amount, o.note,
                       c.full_name AS customer_name, c.phone AS customer_phone, c.address_text,
                       COALESCE(SUM(od.ordered_qty), 0) AS total_bags,
                       COALESCE(SUM(od.ordered_qty * p.unit_weight_kg), 0) AS total_weight_kg,
                       GROUP_CONCAT(CONCAT(od.ordered_qty, ' bao ', p.product_code) SEPARATOR ' · ') AS items_summary
                FROM orders o
                JOIN customers c ON c.customer_id = o.customer_id
                LEFT JOIN order_details od ON od.order_id = o.order_id
                LEFT JOIN products p ON p.product_id = od.product_id
                WHERE o.order_status IN ('PENDING', 'AWAITING_CONFIRMATION')
                GROUP BY o.order_id, o.customer_id, o.order_status, o.order_date, o.total_amount, o.note,
                         c.full_name, c.phone, c.address_text
                ORDER BY o.order_id DESC
                """);

        List<Map<String, Object>> trips = jdbc.queryForList("""
                SELECT t.trip_id, t.trip_code, t.shipper_id, t.trip_date, t.trip_status,
                       t.payment_amount, t.payment_status,
                       u.full_name AS shipper_name, u.phone AS shipper_phone
                FROM trips t JOIN users u ON u.user_id = t.shipper_id
                ORDER BY t.trip_id DESC
                """);
        for (Map<String, Object> trip : trips) {
            Long tripId = ((Number) trip.get("trip_id")).longValue();
            trip.put("stops", jdbc.queryForList("""
                    SELECT ts.stop_id, ts.trip_id, ts.order_id, ts.stop_order, ts.stop_status, ts.fail_reason, ts.delivered_at,
                           o.total_amount, o.note AS order_note,
                           c.full_name AS customer_name, c.phone AS customer_phone, c.address_text,
                           COALESCE(SUM(od.ordered_qty), 0) AS ordered_qty,
                           COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty)), 0) AS delivered_qty,
                           COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty) * od.unit_price), 0) AS actual_amount,
                           GROUP_CONCAT(CONCAT(p.product_name, ' (', od.ordered_qty, ' bao)') SEPARATOR ' · ') AS product_summary
                    FROM trip_stops ts
                    JOIN orders o ON o.order_id = ts.order_id
                    JOIN customers c ON c.customer_id = o.customer_id
                    LEFT JOIN order_details od ON od.order_id = o.order_id
                    LEFT JOIN products p ON p.product_id = od.product_id
                    WHERE ts.trip_id = ?
                    GROUP BY ts.stop_id, ts.trip_id, ts.order_id, ts.stop_order, ts.stop_status, ts.fail_reason, ts.delivered_at,
                             o.total_amount, o.note, c.full_name, c.phone, c.address_text
                    ORDER BY ts.stop_order ASC
                    """, tripId));
        }

        List<Map<String, Object>> shippers = jdbc.queryForList("""
                SELECT u.user_id, u.full_name, u.phone
                FROM users u JOIN roles r ON r.role_id = u.role_id
                WHERE r.role_code = 'SHIPPER' AND u.is_active = TRUE
                """);

        return new LogisticsReportOverviewResponse(
                JdbcRows.asJsonNodes(pendingOrders),
                JdbcRows.asJsonNodes(trips),
                JdbcRows.asJsonNodes(shippers)
        );
    }

    public LogisticsReportOverviewResponse logisticsOverviewForShipper(Long shipperId) {
        List<Map<String, Object>> trips = jdbc.queryForList("""
                SELECT t.trip_id, t.trip_code, t.shipper_id, t.trip_date, t.trip_status,
                       t.payment_amount, t.payment_status,
                       u.full_name AS shipper_name, u.phone AS shipper_phone
                FROM trips t JOIN users u ON u.user_id = t.shipper_id
                WHERE t.shipper_id = ?
                ORDER BY t.trip_id DESC
                """, shipperId);
        for (Map<String, Object> trip : trips) {
            Long tripId = ((Number) trip.get("trip_id")).longValue();
            trip.put("stops", jdbc.queryForList("""
                    SELECT ts.stop_id, ts.trip_id, ts.order_id, ts.stop_order, ts.stop_status, ts.fail_reason, ts.delivered_at,
                           o.total_amount, o.note AS order_note,
                           c.full_name AS customer_name, c.phone AS customer_phone, c.address_text,
                           COALESCE(SUM(od.ordered_qty), 0) AS ordered_qty,
                           COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty)), 0) AS delivered_qty,
                           COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty) * od.unit_price), 0) AS actual_amount,
                           GROUP_CONCAT(CONCAT(p.product_name, ' (', od.ordered_qty, ' bao)') SEPARATOR ' · ') AS product_summary
                    FROM trip_stops ts
                    JOIN orders o ON o.order_id = ts.order_id
                    JOIN customers c ON c.customer_id = o.customer_id
                    LEFT JOIN order_details od ON od.order_id = o.order_id
                    LEFT JOIN products p ON p.product_id = od.product_id
                    WHERE ts.trip_id = ?
                    GROUP BY ts.stop_id, ts.trip_id, ts.order_id, ts.stop_order, ts.stop_status, ts.fail_reason, ts.delivered_at,
                             o.total_amount, o.note, c.full_name, c.phone, c.address_text
                    ORDER BY ts.stop_order ASC
                    """, tripId));
        }
        return new LogisticsReportOverviewResponse(List.of(), JdbcRows.asJsonNodes(trips), List.of());
    }

    private long scalarLong(String sql, Object... args) {
        Long value = args.length == 0
                ? jdbc.queryForObject(sql, Long.class)
                : jdbc.queryForObject(sql, Long.class, args);
        return value != null ? value : 0L;
    }
}
