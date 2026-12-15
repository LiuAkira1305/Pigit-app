package com.pigit.sales.application;

import com.pigit.ledger.LedgerApi;
import com.pigit.ledger.LedgerApi.PendingCounterSaleDraft;
import com.pigit.sales.application.CounterSaleExecutor.Line;
import com.pigit.sales.infrastructure.CounterSaleDraftRepository;
import com.pigit.sales.web.dto.SalesDtos.ConfirmCounterSaleDraftResponse;
import com.pigit.sales.web.dto.SalesDtos.CounterSaleResponse;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin duyệt nháp bán tại quầy → trừ kho + DEBT (+ PAYMENT) + đánh dấu draft CONFIRMED.
 */
@Service
public class ConfirmCounterSaleDraftHandler {

    private final LedgerApi ledgerApi;
    private final CounterSaleDraftRepository counterSaleDraftRepository;
    private final CounterSaleExecutor executor;

    public ConfirmCounterSaleDraftHandler(
            LedgerApi ledgerApi,
            CounterSaleDraftRepository counterSaleDraftRepository,
            CounterSaleExecutor executor
    ) {
        this.ledgerApi = ledgerApi;
        this.counterSaleDraftRepository = counterSaleDraftRepository;
        this.executor = executor;
    }

    @Transactional
    public ConfirmCounterSaleDraftResponse handle(Long adminId, long draftId, String ip) {
        // FOR UPDATE first — blocks concurrent confirm before any stock/ledger write
        PendingCounterSaleDraft draft = ledgerApi.claimPendingCounterSaleDraft(draftId);

        if (!counterSaleDraftRepository.exists(draftId)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Thiếu chi tiết mặt hàng của phiếu bán tại quầy #" + draftId + ".");
        }

        long cashAmount = counterSaleDraftRepository.findCashAmount(draftId).orElse(0L);
        List<Line> lines = new ArrayList<>();
        long itemsTotal = 0;
        for (CounterSaleDraftRepository.Item item : counterSaleDraftRepository.findItems(draftId)) {
            lines.add(new Line(item.productId(), item.qty(), item.unitPrice()));
            itemsTotal += (long) item.qty() * item.unitPrice();
        }
        if (itemsTotal != draft.amount()) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Tổng tiền mặt hàng (" + itemsTotal + ") lệch số tiền phiếu nháp (" + draft.amount() + ").");
        }

        // Apply stock + ledgers while draft row is locked; failure rolls back and keeps PENDING.
        CounterSaleResponse sale = executor.apply(
                adminId,
                draft.customerId(),
                cashAmount,
                draft.note(),
                lines,
                "CONFIRM_COUNTER_SALE_DRAFT",
                ip
        );

        ledgerApi.markCounterSaleDraftConfirmed(adminId, draftId);

        return ConfirmCounterSaleDraftResponse.from(
                sale,
                draftId,
                "Đã duyệt nháp #DN-" + draftId + " · " + sale.message()
        );
    }
}
