package com.pigit.sales.application;

import com.pigit.ledger.LedgerApi;
import com.pigit.sales.application.CounterSaleExecutor.Line;
import com.pigit.sales.infrastructure.CounterSaleDraftRepository;
import com.pigit.sales.web.dto.SalesDtos.CounterSaleDraftCreatedResponse;
import com.pigit.sales.web.dto.SalesDtos.CounterSaleRequest;
import com.pigit.sales.web.dto.SalesDtos.OrderItemRequest;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Senior (Admin đi vắng): lưu nháp bán tại quầy — chưa trừ kho, chờ Admin duyệt.
 */
@Service
public class CreateCounterSaleDraftHandler {

    private final LedgerApi ledgerApi;
    private final CounterSaleDraftRepository counterSaleDraftRepository;
    private final CounterSaleExecutor counterSaleExecutor;

    public CreateCounterSaleDraftHandler(
            LedgerApi ledgerApi,
            CounterSaleDraftRepository counterSaleDraftRepository,
            CounterSaleExecutor counterSaleExecutor
    ) {
        this.ledgerApi = ledgerApi;
        this.counterSaleDraftRepository = counterSaleDraftRepository;
        this.counterSaleExecutor = counterSaleExecutor;
    }

    @Transactional
    public CounterSaleDraftCreatedResponse handle(Long actorUserId, CounterSaleRequest req, String ip) {
        if (req.customerId() == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Vui lòng chọn khách hàng.");
        }
        if (req.items() == null || req.items().isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Đơn bán tại quầy phải có ít nhất 1 mặt hàng.");
        }

        long cashAmount = req.cashAmount() != null ? req.cashAmount() : 0L;
        if (cashAmount < 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Số tiền mặt không được âm.");
        }

        List<Line> raw = new ArrayList<>();
        for (OrderItemRequest item : req.items()) {
            raw.add(new Line(item.productId(), item.qty(), item.unitPrice()));
        }
        List<Line> merged = CounterSaleExecutor.mergeLines(raw);

        long totalAmount = merged.stream().mapToLong(l -> (long) l.qty() * l.unitPrice()).sum();
        if (totalAmount <= 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Tổng tiền đơn phải lớn hơn 0.");
        }
        if (cashAmount > totalAmount) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Số tiền mặt không được vượt quá tổng đơn (" + totalAmount + ").");
        }

        List<CounterSaleDraftRepository.Item> items = merged.stream()
                .map(l -> new CounterSaleDraftRepository.Item(l.productId(), l.qty(), l.unitPrice()))
                .toList();

        String summary = merged.stream()
                .map(i -> i.qty() + "×SP#" + i.productId())
                .reduce((a, b) -> a + " · " + b)
                .orElse("");
        String note = req.note() != null && !req.note().isBlank()
                ? req.note().trim()
                : summary;
        if (!note.startsWith("Bán tại quầy")) {
            note = "Bán tại quầy · " + note;
        }

        Long draftId = ledgerApi.createCounterSaleDraft(
                actorUserId, req.customerId(), totalAmount, note, ip
        );
        counterSaleDraftRepository.save(draftId, cashAmount, items);

        return new CounterSaleDraftCreatedResponse(
                draftId,
                totalAmount,
                cashAmount,
                "Đã lưu nháp bán tại quầy #DN-" + draftId
                        + " (chưa trừ kho). Chờ Admin duyệt để trừ kho + ghi sổ."
        );
    }
}
