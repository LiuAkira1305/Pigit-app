package com.pigit.ledger.application;

import com.pigit.ledger.LedgerApi;
import com.pigit.ledger.domain.TransactionType;
import com.pigit.ledger.infrastructure.LedgerReadRepository;
import com.pigit.ledger.infrastructure.MainLedgerReadRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class LedgerApiImpl implements LedgerApi {

    private final LedgerPostingService ledgerPostingService;
    private final MainLedgerReadRepository mainLedgerReadRepository;
    private final LedgerReadRepository ledgerReadRepository;
    private final PostManualDeliveryHandler postManualDeliveryHandler;
    private final CounterSaleDraftLedgerService counterSaleDraftLedgerService;

    public LedgerApiImpl(
            LedgerPostingService ledgerPostingService,
            MainLedgerReadRepository mainLedgerReadRepository,
            LedgerReadRepository ledgerReadRepository,
            PostManualDeliveryHandler postManualDeliveryHandler,
            CounterSaleDraftLedgerService counterSaleDraftLedgerService
    ) {
        this.ledgerPostingService = ledgerPostingService;
        this.mainLedgerReadRepository = mainLedgerReadRepository;
        this.ledgerReadRepository = ledgerReadRepository;
        this.postManualDeliveryHandler = postManualDeliveryHandler;
        this.counterSaleDraftLedgerService = counterSaleDraftLedgerService;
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
    public Long postAdminDirectPayment(Long customerId, long amount, String note, Long adminId) {
        return ledgerPostingService.postAdminDirectPayment(customerId, amount, note, adminId);
    }

    @Override
    public Long createCounterSaleDraft(Long actorUserId, Long customerId, long amount, String note, String ip) {
        return counterSaleDraftLedgerService.create(actorUserId, customerId, amount, note, ip);
    }

    @Override
    public Optional<PendingCounterSaleDraft> findPendingCounterSaleDraft(long draftId) {
        return counterSaleDraftLedgerService.findPending(draftId);
    }

    @Override
    public PendingCounterSaleDraft claimPendingCounterSaleDraft(long draftId) {
        return counterSaleDraftLedgerService.claimPending(draftId);
    }

    @Override
    public void markCounterSaleDraftConfirmed(Long adminId, long draftId) {
        counterSaleDraftLedgerService.markConfirmed(adminId, draftId);
    }

    @Override
    public Long postDraftApproved(Long customerId, String transactionType, long amount, Long draftId, String note, Long adminId) {
        return ledgerPostingService.postDraftApproved(
                customerId, TransactionType.from(transactionType), amount, draftId, note, adminId
        );
    }

    @Override
    public boolean hasLedgerForOrder(Long orderId) {
        return mainLedgerReadRepository.existsByOrderId(orderId);
    }

    @Override
    public Long postManualDeliveryMismatch(Long customerId, Long orderId, long amount, String note, Long adminId) {
        return postManualDeliveryHandler.handle(customerId, orderId, amount, note, adminId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CustomerBalance> getCustomerBalance(Long customerId) {
        return ledgerReadRepository.findCustomerBalance(customerId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, CustomerBalance> getBalancesForCustomers(Collection<Long> customerIds) {
        return ledgerReadRepository.findBalancesForCustomers(customerIds);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LedgerHistoryEntry> listCustomerLedgerHistory(Long customerId) {
        return ledgerReadRepository.listCustomerLedgerHistory(customerId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LedgerHistoryEntry> listCustomerRepayments(Long customerId) {
        return ledgerReadRepository.listCustomerRepayments(customerId);
    }

    @Override
    @Transactional(readOnly = true)
    public long sumDebtPurchases(Long customerId) {
        return ledgerReadRepository.sumDebtPurchases(customerId);
    }

    @Override
    @Transactional(readOnly = true)
    public long sumTotalDebt() {
        return ledgerReadRepository.sumTotalDebt();
    }

    @Override
    @Transactional(readOnly = true)
    public long sumTotalDebit() {
        return ledgerReadRepository.sumTotalDebit();
    }

    @Override
    @Transactional(readOnly = true)
    public long sumTotalPaidExcludingAdjustments() {
        return ledgerReadRepository.sumTotalPaidExcludingAdjustments();
    }

    @Override
    @Transactional(readOnly = true)
    public long countAdjustments() {
        return ledgerReadRepository.countAdjustments();
    }
}