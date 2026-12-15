package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.LedgerApi;
import com.pigit.ledger.domain.LedgerAuditAction;
import com.pigit.ledger.domain.LedgerAuditLog;
import com.pigit.ledger.infrastructure.LedgerAuditLogJpaRepository;
import com.pigit.shared.time.BusinessClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pigit.ledger.web.dto.LedgerDtos.RecordPaymentResponse;

import java.util.Map;

@Service
public class RecordPaymentHandler {

    private final LedgerPostingService ledgerPostingService;
    private final LedgerAuditLogJpaRepository auditLogRepository;
    private final LedgerApi ledgerApi;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public RecordPaymentHandler(
            LedgerPostingService ledgerPostingService,
            LedgerAuditLogJpaRepository auditLogRepository,
            LedgerApi ledgerApi,
            IdentityApi identityApi,
            BusinessClock clock
    ) {
        this.ledgerPostingService = ledgerPostingService;
        this.auditLogRepository = auditLogRepository;
        this.ledgerApi = ledgerApi;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Transactional
    public RecordPaymentResponse handle(Long adminId, Long customerId, long amount, String note, String ip) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Số tiền thanh toán phải lớn hơn 0.");
        }

        long previousDebt = ledgerApi.getCustomerBalance(customerId)
                .map(LedgerApi.CustomerBalance::currentDebt)
                .orElse(0L);

        Long ledgerId = ledgerPostingService.postAdminDirectPayment(customerId, amount, note, adminId);
        auditLogRepository.save(LedgerAuditLog.forLedgerAction(
                ledgerId, adminId, LedgerAuditAction.DIRECT_ENTRY, null, amount, note, clock.now()
        ));
        identityApi.audit(
                adminId,
                "RECORD_PAYMENT",
                "main_ledgers",
                ledgerId,
                null,
                Map.of("customerId", customerId, "transactionType", "PAYMENT", "amount", amount),
                ip
        );

        long remainingDebt = ledgerApi.getCustomerBalance(customerId)
                .map(LedgerApi.CustomerBalance::currentDebt)
                .orElse(Math.max(0L, previousDebt - amount));

        String message = "Đã ghi nhận thu nợ " + amount + "đ (#SC-" + ledgerId
                + "). Nợ trước: " + previousDebt + "đ · Còn nợ: " + remainingDebt + "đ.";
        return new RecordPaymentResponse(ledgerId, amount, previousDebt, remainingDebt, message);
    }
}
