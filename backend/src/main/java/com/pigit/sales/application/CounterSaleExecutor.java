package com.pigit.sales.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.LedgerApi;
import com.pigit.sales.domain.Order;
import com.pigit.sales.domain.PaymentStatus;
import com.pigit.sales.infrastructure.OrderJpaRepository;
import com.pigit.sales.web.dto.SalesDtos.CounterSaleResponse;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import com.pigit.warehouse.WarehouseApi;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared apply path: order DELIVERED + FIFO stock + DEBT (+ PAYMENT).
 */
@Service
public class CounterSaleExecutor {

    private final OrderJpaRepository orderRepo;
    private final WarehouseApi warehouseApi;
    private final LedgerApi ledgerApi;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public CounterSaleExecutor(
            OrderJpaRepository orderRepo,
            WarehouseApi warehouseApi,
            LedgerApi ledgerApi,
            IdentityApi identityApi,
            BusinessClock clock
    ) {
        this.orderRepo = orderRepo;
        this.warehouseApi = warehouseApi;
        this.ledgerApi = ledgerApi;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    public record Line(Long productId, int qty, long unitPrice) {
    }

    /**
     * Merge duplicate product lines (same unit price). Rejects same product with conflicting prices.
     */
    public static List<Line> mergeLines(List<Line> lines) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }
        Map<Long, Line> merged = new LinkedHashMap<>();
        for (Line line : lines) {
            if (line == null || line.productId() == null) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Thiếu mã sản phẩm.");
            }
            if (line.qty() <= 0) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Số lượng phải lớn hơn 0.");
            }
            if (line.unitPrice() < 0) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Đơn giá không được âm.");
            }
            Line existing = merged.get(line.productId());
            if (existing == null) {
                merged.put(line.productId(), line);
            } else if (existing.unitPrice() != line.unitPrice()) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                        "Sản phẩm #" + line.productId() + " bị trùng với 2 đơn giá khác nhau trong cùng đơn.");
            } else {
                merged.put(line.productId(), new Line(line.productId(), existing.qty() + line.qty(), line.unitPrice()));
            }
        }
        return new ArrayList<>(merged.values());
    }

    public CounterSaleResponse apply(
            Long actorUserId,
            Long customerId,
            long cashAmount,
            String note,
            List<Line> lines,
            String auditAction,
            String ip
    ) {
        if (customerId == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Vui lòng chọn khách hàng.");
        }
        if (cashAmount < 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Số tiền mặt không được âm.");
        }

        List<Line> merged = mergeLines(lines);
        if (merged.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Đơn bán tại quầy phải có ít nhất 1 mặt hàng.");
        }

        List<Order.LineSpec> orderLines = new ArrayList<>();
        List<WarehouseApi.SaleIssueLine> issueLines = new ArrayList<>();
        for (Line line : merged) {
            orderLines.add(new Order.LineSpec(line.productId(), line.qty(), line.unitPrice()));
            issueLines.add(new WarehouseApi.SaleIssueLine(line.productId(), line.qty()));
        }

        long totalAmount = orderLines.stream()
                .mapToLong(l -> (long) l.orderedQty() * l.unitPrice())
                .sum();
        if (totalAmount <= 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Tổng tiền đơn phải lớn hơn 0.");
        }
        if (cashAmount > totalAmount) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Số tiền mặt không được vượt quá tổng đơn (" + totalAmount + ").");
        }

        PaymentStatus paymentStatus = cashAmount >= totalAmount ? PaymentStatus.PAID : PaymentStatus.DEBT;
        String safeNote = note != null ? note.trim() : "";

        Order order = Order.createCounterSale(
                customerId,
                paymentStatus,
                clock.today(),
                safeNote,
                actorUserId,
                orderLines,
                clock.now()
        );
        Order saved = orderRepo.saveAndFlush(order);
        Long orderId = saved.getOrderId();

        warehouseApi.issueForSaleBatch(orderId, issueLines, actorUserId);

        String debtNote = "Bán tại quầy · Đơn #ORD-" + orderId
                + (safeNote.isEmpty() ? "" : " · " + safeNote);
        Long debtLedgerId = null;
        if (!ledgerApi.hasLedgerForOrder(orderId)) {
            debtLedgerId = ledgerApi.postDeliveryDebt(customerId, orderId, totalAmount, debtNote);
        }

        Long paymentLedgerId = null;
        if (cashAmount > 0) {
            String payNote = cashAmount >= totalAmount
                    ? "Thu tiền mặt đủ tại quầy · Đơn #ORD-" + orderId
                    : "Thu tiền mặt một phần tại quầy · Đơn #ORD-" + orderId;
            paymentLedgerId = ledgerApi.postAdminDirectPayment(customerId, cashAmount, payNote, actorUserId);
        }

        long remainingDebtAfter = ledgerApi.getCustomerBalance(customerId)
                .map(LedgerApi.CustomerBalance::currentDebt)
                .orElse(0L);

        identityApi.audit(
                actorUserId,
                auditAction,
                "orders",
                orderId,
                null,
                Map.of(
                        "customerId", customerId,
                        "totalAmount", totalAmount,
                        "cashAmount", cashAmount,
                        "paymentStatus", paymentStatus.name(),
                        "debtLedgerId", debtLedgerId != null ? debtLedgerId : 0,
                        "paymentLedgerId", paymentLedgerId != null ? paymentLedgerId : 0
                ),
                ip
        );

        String message;
        if (cashAmount <= 0) {
            message = "Đã bán tại quầy (ghi nợ) · trừ kho · còn nợ khách sau GD: " + remainingDebtAfter + "đ.";
        } else if (cashAmount >= totalAmount) {
            message = "Đã bán tại quầy (trả đủ tiền mặt) · trừ kho · còn nợ khách sau GD: " + remainingDebtAfter + "đ.";
        } else {
            message = "Đã bán tại quầy (trả một phần) · trừ kho · thu "
                    + cashAmount + "đ · còn nợ khách sau GD: " + remainingDebtAfter + "đ.";
        }

        return new CounterSaleResponse(
                orderId,
                debtLedgerId,
                paymentLedgerId,
                totalAmount,
                cashAmount,
                remainingDebtAfter,
                paymentStatus.name(),
                message
        );
    }
}
