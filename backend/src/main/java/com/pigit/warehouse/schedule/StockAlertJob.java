package com.pigit.warehouse.schedule;

import com.pigit.warehouse.ExpiringLotDetected;
import com.pigit.warehouse.LowStockDetected;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Daily VN-time scan of low-stock / near-expiry views. Publishes domain events;
 * notification module listeners persist + SSE with once-per-day anti-spam.
 */
@Component
public class StockAlertJob {

    private static final Logger log = LoggerFactory.getLogger(StockAlertJob.class);

    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher events;

    public StockAlertJob(JdbcTemplate jdbc, ApplicationEventPublisher events) {
        this.jdbc = jdbc;
        this.events = events;
    }

    @Transactional
    @Scheduled(cron = "0 0 7 * * *", zone = "Asia/Ho_Chi_Minh")
    public void scanStockAlerts() {
        List<Map<String, Object>> lowStock = jdbc.queryForList("SELECT * FROM v_low_stock");
        for (Map<String, Object> row : lowStock) {
            events.publishEvent(new LowStockDetected(
                    ((Number) row.get("product_id")).longValue(),
                    String.valueOf(row.get("product_code")),
                    String.valueOf(row.get("product_name")),
                    ((Number) row.get("home_stock")).longValue(),
                    ((Number) row.get("min_stock_alert")).intValue()
            ));
        }

        List<Map<String, Object>> expiring = jdbc.queryForList("""
                SELECT e.detail_id, e.product_id, p.product_code, p.product_name,
                       e.expiry_date, e.qty_remaining,
                       DATEDIFF(e.expiry_date, CURDATE()) AS days_left
                FROM v_expiring_lots e
                JOIN products p ON p.product_id = e.product_id
                """);
        for (Map<String, Object> row : expiring) {
            LocalDate expiry = ((Date) row.get("expiry_date")).toLocalDate();
            events.publishEvent(new ExpiringLotDetected(
                    ((Number) row.get("detail_id")).longValue(),
                    ((Number) row.get("product_id")).longValue(),
                    String.valueOf(row.get("product_code")),
                    String.valueOf(row.get("product_name")),
                    expiry,
                    ((Number) row.get("qty_remaining")).longValue(),
                    ((Number) row.get("days_left")).intValue()
            ));
        }

        log.info("StockAlertJob published {} low-stock and {} expiring-lot events",
                lowStock.size(), expiring.size());
    }
}
