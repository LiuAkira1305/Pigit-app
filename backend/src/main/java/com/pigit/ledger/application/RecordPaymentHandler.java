package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.infrastructure.LedgerAuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecordPaymentHandler {

    private final LedgerPostingService ledgerPostingService;
    private final LedgerAuditLogRepository auditLogRepository;
    private final IdentityApi identityApi;

    public RecordPaymentHandler(
            LedgerPostingService ledgerPostingService,
            LedgerAuditLogRepository auditLogRepository,
            IdentityApi identityApi
    ) {
        this.ledgerPostingService = ledgerPostingService;
        this.auditLogRepository = auditLogRepository;
        this.identityApi = identityApi;
    }

    @Transactional
    public Long handle(Long adminId, Long customerId, long amount, String note, String ip) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Số tiền thanh toán phải lớn hơn 0.");
        }
        Long ledgerId = ledgerPostingService.postAdminDirectPayment(customerId, amount, note, adminId);
        auditLogRepository.logDirectEntry(ledgerId, adminId, amount, note);
        identityApi.audit(adminId, "RECORD_PAYMENT", "main_ledgers", ledgerId, ip);
        return ledgerId;
    }
}