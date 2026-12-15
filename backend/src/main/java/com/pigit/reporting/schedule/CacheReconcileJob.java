package com.pigit.reporting.schedule;

import com.pigit.shared.events.InventoryDriftDetected;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Daily VN-time reconcile of inventory / pig quantity caches vs ledger views.
 */
@Component
public class CacheReconcileJob {

    private static final Logger log = LoggerFactory.getLogger(CacheReconcileJob.class);

    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher events;

    public CacheReconcileJob(JdbcTemplate jdbc, ApplicationEventPublisher events) {
        this.jdbc = jdbc;
        this.events = events;
    }

    @Transactional
    @Scheduled(cron = "0 30 7 * * *", zone = "Asia/Ho_Chi_Minh")
    public void reconcileCaches() {
        List<Map<String, Object>> stockDrift = jdbc.queryForList("""
                SELECT i.product_id, i.farm_id, i.quantity AS cached_qty,
                       COALESCE(v.quantity, 0) AS balance_qty
                FROM inventories i
                LEFT JOIN v_stock_balances v
                  ON v.product_id = i.product_id
                 AND ((i.farm_id IS NULL AND v.farm_id IS NULL) OR i.farm_id = v.farm_id)
                WHERE i.quantity <> COALESCE(v.quantity, 0)
                """);

        if (!stockDrift.isEmpty()) {
            String message = "Phát hiện " + stockDrift.size()
                    + " dòng lệch tồn kho (inventories vs v_stock_balances)";
            log.warn("INVENTORY_DRIFT: {} — sample={}", message, stockDrift.stream().limit(5).toList());
            events.publishEvent(new InventoryDriftDetected("INVENTORY", message, stockDrift.size()));
        } else {
            log.info("CacheReconcileJob: inventories vs v_stock_balances OK (0 drift)");
        }

        List<Map<String, Object>> pigDrift = jdbc.queryForList("""
                SELECT allocation_id, cached_current_qty, computed_current_qty
                FROM v_pig_allocation_stats
                WHERE cached_current_qty <> computed_current_qty
                """);

        if (!pigDrift.isEmpty()) {
            String message = "Phát hiện " + pigDrift.size()
                    + " đàn lệch số lượng heo (pig_batch_allocations vs v_pig_allocation_stats)";
            log.warn("PIG_QTY_DRIFT: {} — sample={}", message, pigDrift.stream().limit(5).toList());
            events.publishEvent(new InventoryDriftDetected("PIG_QTY", message, pigDrift.size()));
        } else {
            log.info("CacheReconcileJob: pig allocations vs v_pig_allocation_stats OK (0 drift)");
        }
    }
}
