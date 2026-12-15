package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.domain.LedgerAuditAction;
import com.pigit.ledger.domain.LedgerAuditLog;
import com.pigit.ledger.domain.TransactionType;
import com.pigit.ledger.infrastructure.LedgerAuditLogJpaRepository;
import com.pigit.ledger.infrastructure.MainLedgerReadRepository;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.time.BusinessClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class AdjustLedgerHandler {

    private final MainLedgerReadRepository mainLedgerReadRepository;
    private final LedgerPostingService ledgerPostingService;
    private final LedgerAuditLogJpaRepository auditLogRepository;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public AdjustLedgerHandler(
            MainLedgerReadRepository mainLedgerReadRepository,
            LedgerPostingService ledgerPostingService,
            LedgerAuditLogJpaRepository auditLogRepository,
            IdentityApi identityApi,
            BusinessClock clock
    ) {
        this.mainLedgerReadRepository = mainLedgerReadRepository;
        this.ledgerPostingService = ledgerPostingService;
        this.auditLogRepository = auditLogRepository;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Transactional
    public Long handle(Long adminId, long targetLedgerId, long signedAmount, String note, String ip) {
        if (signedAmount == 0) {
            throw new IllegalArgumentException("Số tiền điều chỉnh phải khác 0.");
        }
        Map<String, Object> orig = mainLedgerReadRepository.findSummaryById(targetLedgerId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy bút toán gốc #" + targetLedgerId));

        Long customerId = ((Number) orig.get("customer_id")).longValue();
        Long origAmount = ((Number) orig.get("amount")).longValue();
        TransactionType txType = signedAmount > 0 ? TransactionType.DEBT : TransactionType.PAYMENT;
        long absAmount = Math.abs(signedAmount);

        Long newLedgerId = ledgerPostingService.postAdminAdjustment(
                customerId, txType, absAmount, targetLedgerId, note, adminId
        );
        Instant now = clock.now();
        auditLogRepository.save(LedgerAuditLog.forLedgerAction(
                newLedgerId, adminId, LedgerAuditAction.LEDGER_ADJUSTMENT, origAmount, absAmount, note, now
        ));
        identityApi.audit(
                adminId,
                "LEDGER_ADJUSTMENT",
                "main_ledgers",
                newLedgerId,
                Map.of("adjustsLedgerId", targetLedgerId, "originalAmount", origAmount),
                Map.of("transactionType", txType.name(), "amount", absAmount),
                ip
        );
        return newLedgerId;
    }
}
