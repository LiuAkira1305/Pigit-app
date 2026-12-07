package com.pigit.ledger.application;

import com.pigit.ledger.infrastructure.LedgerAuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostManualDeliveryHandler {

    private final LedgerPostingService ledgerPostingService;
    private final LedgerAuditLogRepository auditLogRepository;

    public PostManualDeliveryHandler(LedgerPostingService ledgerPostingService, LedgerAuditLogRepository auditLogRepository) {
        this.ledgerPostingService = ledgerPostingService;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public Long handle(Long customerId, Long orderId, long amount, String note, Long adminId) {
        Long ledgerId = ledgerPostingService.postDeliveryMismatchManual(customerId, orderId, amount, note, adminId);
        auditLogRepository.logManualDelivery(ledgerId, adminId, amount, "Chốt số lượng thực nhận cho đơn #ORD-" + orderId);
        return ledgerId;
    }
}