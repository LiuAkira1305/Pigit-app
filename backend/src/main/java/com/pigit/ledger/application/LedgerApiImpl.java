package com.pigit.ledger.application;

import com.pigit.ledger.LedgerApi;
import com.pigit.ledger.infrastructure.MainLedgerRepository;
import org.springframework.stereotype.Service;

@Service
public class LedgerApiImpl implements LedgerApi {

    private final LedgerPostingService ledgerPostingService;
    private final MainLedgerRepository mainLedgerRepository;
    private final PostManualDeliveryHandler postManualDeliveryHandler;

    public LedgerApiImpl(
            LedgerPostingService ledgerPostingService,
            MainLedgerRepository mainLedgerRepository,
            PostManualDeliveryHandler postManualDeliveryHandler
    ) {
        this.ledgerPostingService = ledgerPostingService;
        this.mainLedgerRepository = mainLedgerRepository;
        this.postManualDeliveryHandler = postManualDeliveryHandler;
    }

    @Override
    public Long postDeliveryDebt(Long customerId, Long orderId, long amount, String note) {
        return ledgerPostingService.postDeliveryDebt(customerId, orderId, amount, note);
    }

    @Override
    public Long postDeliveryMismatchManual(Long customerId, Long orderId, long amount, String note, Long adminId) {
        return ledgerPostingService.postDeliveryMismatchManual(customerId, orderId, amount, note, adminId);
    }

    @Override
    public Long postDraftApproved(Long customerId, String transactionType, long amount, Long draftId, String note, Long adminId) {
        return ledgerPostingService.postDraftApproved(customerId, transactionType, amount, draftId, note, adminId);
    }

    @Override
    public boolean hasLedgerForOrder(Long orderId) {
        return mainLedgerRepository.countByOrderId(orderId) > 0;
    }

    @Override
    public Long postManualDeliveryMismatch(Long customerId, Long orderId, long amount, String note, Long adminId) {
        return postManualDeliveryHandler.handle(customerId, orderId, amount, note, adminId);
    }
}