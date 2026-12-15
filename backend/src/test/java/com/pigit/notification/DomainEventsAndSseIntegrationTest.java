package com.pigit.notification;

import com.pigit.farm.PigSick;
import com.pigit.ledger.LedgerEntryPosted;
import com.pigit.notification.application.SseHub;
import com.pigit.notification.schedule.SseHeartbeatJob;
import com.pigit.sales.OrderAwaitingConfirmation;
import com.pigit.shared.events.InventoryDriftDetected;
import com.pigit.shipping.events.DeliveryFailedEvent;
import com.pigit.shipping.events.DeliveryMismatchEvent;
import com.pigit.warehouse.ExpiringLotDetected;
import com.pigit.warehouse.LowStockDetected;
import com.pigit.warehouse.schedule.StockAlertJob;
import com.pigit.hr.schedule.MonthlyPayrollDraftJob;
import com.pigit.reporting.schedule.CacheReconcileJob;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
class DomainEventsAndSseIntegrationTest {

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SseHub sseHub;

    @Autowired
    private StockAlertJob stockAlertJob;

    @Autowired
    private CacheReconcileJob cacheReconcileJob;

    @Autowired
    private MonthlyPayrollDraftJob monthlyPayrollDraftJob;

    @Autowired
    private SseHeartbeatJob sseHeartbeatJob;

    @BeforeEach
    void setUp() {
        transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Test
    void contextWiresScheduledJobsAndSseHub() {
        assertThat(stockAlertJob).isNotNull();
        assertThat(cacheReconcileJob).isNotNull();
        assertThat(monthlyPayrollDraftJob).isNotNull();
        assertThat(sseHeartbeatJob).isNotNull();
        assertThat(sseHub.connectionCount()).isGreaterThanOrEqualTo(0);
    }

    @Test
    void domainEvents_persistNotifications_afterCommit_viaModuleListeners() throws Exception {
        Long adminId = jdbc.queryForObject(
                "SELECT u.user_id FROM users u JOIN roles r ON r.role_id = u.role_id WHERE r.role_code = 'ADMIN' AND u.is_active = TRUE LIMIT 1",
                Long.class
        );
        assertThat(adminId).isNotNull();

        int before = countNotifications(adminId, "ORDER_AWAITING_CONFIRMATION");

        transactionTemplate.executeWithoutResult(status -> {
            events.publishEvent(new OrderAwaitingConfirmation(999_001L, 1L, 1_000_000L, "DEBT"));
            events.publishEvent(new DeliveryMismatchEvent(1L, 1L, 999_002L, 1L, "lệch", adminId));
            events.publishEvent(new DeliveryFailedEvent(1L, 1L, 999_003L, 1L, "không liên lạc được", adminId));
            events.publishEvent(new PigSick(1L, 1L, 1L, "Chuồng A", 2, "sốt"));
            events.publishEvent(new LedgerEntryPosted(1L, 1L, 500_000L, "PAYMENT"));
            events.publishEvent(new LowStockDetected(1L, "P-TEST", "Thức ăn test", 5L, 50));
            events.publishEvent(new ExpiringLotDetected(1L, 1L, "P-TEST", "Thức ăn test", LocalDate.now().plusDays(5), 10L, 5));
            events.publishEvent(new InventoryDriftDetected("INVENTORY", "test drift", 1));
        });

        assertEventually(() -> countNotifications(adminId, "ORDER_AWAITING_CONFIRMATION") > before);

        assertThat(countNotifications(adminId, "DELIVERY_MISMATCH")).isGreaterThan(0);
        assertThat(countNotifications(adminId, "DELIVERY_FAILED")).isGreaterThan(0);
        assertThat(countNotifications(adminId, "PIG_SICK")).isGreaterThan(0);
        assertThat(countNotifications(adminId, "LEDGER_POSTED")).isGreaterThan(0);
        assertThat(countNotifications(adminId, "LOW_STOCK")).isGreaterThan(0);
        assertThat(countNotifications(adminId, "EXPIRING_LOT")).isGreaterThan(0);
        assertThat(countNotifications(adminId, "INVENTORY_DRIFT")).isGreaterThan(0);
    }

    @Test
    void sseHub_subscribeAndSend() {
        Long userId = 1L;
        SseEmitter emitter = sseHub.subscribe(userId);
        assertThat(sseHub.connectionCount()).isGreaterThanOrEqualTo(1);
        sseHub.sendToUser(userId, "notification", Map.of("title", "hello"));
        emitter.complete();
        assertThat(emitter).isNotNull();
    }

    @Test
    void oncePerDay_doesNotDuplicateLowStockForSameRef() throws Exception {
        Long adminId = jdbc.queryForObject(
                "SELECT u.user_id FROM users u JOIN roles r ON r.role_id = u.role_id WHERE r.role_code = 'ADMIN' AND u.is_active = TRUE LIMIT 1",
                Long.class
        );
        // Unique ref per run so prior test leftovers do not trip once-per-day
        Long productId = System.nanoTime() % 1_000_000_000L + 90_000_000L;
        int before = countNotificationsForRef(adminId, "LOW_STOCK", "PRODUCT", productId);
        assertThat(before).isZero();

        transactionTemplate.executeWithoutResult(status ->
                events.publishEvent(new LowStockDetected(productId, "DUP", "Dup product", 1L, 10))
        );
        assertEventually(() -> countNotificationsForRef(adminId, "LOW_STOCK", "PRODUCT", productId) == 1);

        transactionTemplate.executeWithoutResult(status ->
                events.publishEvent(new LowStockDetected(productId, "DUP", "Dup product", 1L, 10))
        );
        Thread.sleep(1000);
        assertThat(countNotificationsForRef(adminId, "LOW_STOCK", "PRODUCT", productId)).isEqualTo(1);
    }

    private void assertEventually(Check check) throws Exception {
        AssertionError last = null;
        for (int i = 0; i < 50; i++) {
            try {
                if (check.ok()) {
                    return;
                }
            } catch (AssertionError e) {
                last = e;
            }
            Thread.sleep(100);
        }
        if (last != null) {
            throw last;
        }
        throw new AssertionError("Condition not met within timeout");
    }

    @FunctionalInterface
    private interface Check {
        boolean ok();
    }

    private int countNotifications(Long userId, String type) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND type = ?",
                Integer.class, userId, type
        );
        return count != null ? count : 0;
    }

    private int countNotificationsForRef(Long userId, String type, String refType, Long refId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND type = ? AND ref_type = ? AND ref_id = ?",
                Integer.class, userId, type, refType, refId
        );
        return count != null ? count : 0;
    }
}
