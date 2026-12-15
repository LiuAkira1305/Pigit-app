package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.domain.LedgerAuditAction;
import com.pigit.ledger.domain.LedgerAuditLog;
import com.pigit.ledger.infrastructure.LedgerAuditLogJpaRepository;
import com.pigit.shared.time.BusinessClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class RecordDirectDebtHandler {

    private final LedgerPostingService ledgerPostingService;
    private final LedgerAuditLogJpaRepository auditLogRepository;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public RecordDirectDebtHandler(
            LedgerPostingService ledgerPostingService,
            LedgerAuditLogJpaRepository auditLogRepository,
            IdentityApi identityApi,
            BusinessClock clock
    ) {
        this.ledgerPostingService = ledgerPostingService;
        this.auditLogRepository = auditLogRepository;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Transactional
    public Long handle(Long adminId, Long customerId, long amount, String note, String ip) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Số tiền ghi nợ phải lớn hơn 0.");
        }
        Long ledgerId = ledgerPostingService.postAdminDirectDebt(customerId, amount, note, adminId);
        auditLogRepository.save(LedgerAuditLog.forLedgerAction(
                ledgerId, adminId, LedgerAuditAction.DIRECT_ENTRY, null, amount, note, clock.now()
        ));
        identityApi.audit(
                adminId,
                "RECORD_DIRECT_DEBT",
                "main_ledgers",
                ledgerId,
                null,
                Map.of("customerId", customerId, "transactionType", "DEBT", "amount", amount),
                ip
        );
        return ledgerId;
    }
}
