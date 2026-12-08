package com.pigit.reporting.infrastructure;

import com.pigit.reporting.DebtAgingReport;
import com.pigit.reporting.FarmProfitReport;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class ReportingRepository {

    private final JdbcTemplate jdbc;

    public ReportingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<DebtAgingReport> findDebtAging() {
        return jdbc.query("""
                SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.credit_limit, c.note,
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
                GROUP BY c.customer_id, c.full_name, c.phone, c.address_text, c.credit_limit, c.note, vb.current_debt, vb.total_paid
                ORDER BY total_debt DESC
                """, (rs, rowNum) -> mapDebtAging(rs));
    }

    public List<FarmProfitReport> findFarmProfit() {
        return jdbc.query("""
                SELECT vc.allocation_id, p.pen_name, f.farm_name, ib.batch_code, a.initial_qty, a.current_qty, a.status,
                       vc.revenue, vc.seed_cost, vc.feed_cost, vc.medicine_cost,
                       COALESCE((SELECT SUM(flc.labor_cost) FROM v_farm_labor_cost flc WHERE flc.farm_id = f.farm_id), 0) AS labor_cost
                FROM v_allocation_costs vc
                JOIN pig_batch_allocations a ON a.allocation_id = vc.allocation_id
                JOIN pens p ON p.pen_id = vc.pen_id
                JOIN farms f ON f.farm_id = p.farm_id
                JOIN pig_import_batches ib ON ib.import_batch_id = vc.import_batch_id
                ORDER BY vc.allocation_id ASC
                """, (rs, rowNum) -> mapFarmProfit(rs));
    }

    private DebtAgingReport mapDebtAging(ResultSet rs) throws SQLException {
        return new DebtAgingReport(
                rs.getLong("customer_id"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getString("address_text"),
                rs.getObject("credit_limit") != null ? rs.getLong("credit_limit") : null,
                rs.getString("note"),
                rs.getLong("total_debt"),
                rs.getLong("total_paid"),
                rs.getLong("bucket_0_30"),
                rs.getLong("bucket_31_60"),
                rs.getLong("bucket_61_90"),
                rs.getLong("bucket_over_90")
        );
    }

    private FarmProfitReport mapFarmProfit(ResultSet rs) throws SQLException {
        return new FarmProfitReport(
                rs.getLong("allocation_id"),
                rs.getString("pen_name"),
                rs.getString("farm_name"),
                rs.getString("batch_code"),
                rs.getInt("initial_qty"),
                rs.getInt("current_qty"),
                rs.getString("status"),
                rs.getLong("revenue"),
                rs.getLong("seed_cost"),
                rs.getLong("feed_cost"),
                rs.getLong("medicine_cost"),
                rs.getLong("labor_cost")
        );
    }
}
