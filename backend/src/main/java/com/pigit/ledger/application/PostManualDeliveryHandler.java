package com.pigit.ledger.application;

import com.pigit.ledger.domain.LedgerAuditAction;
import com.pigit.ledger.domain.LedgerAuditLog;
import com.pigit.ledger.infrastructure.LedgerAuditLogJpaRepository;
import com.pigit.shared.time.BusinessClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostManualDeliveryHandler {

    private final LedgerPostingService ledgerPostingService;
    private final LedgerAuditLogJpaRepository auditLogRepository;
    private final BusinessClock clock;

    public PostManualDeliveryHandler(
            LedgerPostingService ledgerPostingService,
            LedgerAuditLogJpaRepository auditLogRepository,
            BusinessClock clock
    ) {
        this.ledgerPostingService = ledgerPostingService;
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
    }

    @Transactional
    public Long handle(Long customerId, Long orderId, long amount, String note, Long adminId) {
        Long ledgerId = ledgerPostingService.postDeliveryMismatchManual(customerId, orderId, amount, note, adminId);
        auditLogRepository.save(LedgerAuditLog.forLedgerAction(
                ledgerId, adminId, LedgerAuditAction.MANUAL_DELIVERY_ENTRY,
                null, amount, "Chốt số lượng thực nhận cho đơn #ORD-" + orderId, clock.now()
        ));
        return ledgerId;
    }
}
