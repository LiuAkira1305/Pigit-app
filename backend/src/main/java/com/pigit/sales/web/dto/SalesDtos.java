package com.pigit.sales.web.dto;

import com.pigit.sales.domain.PaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public final class SalesDtos {

    private SalesDtos() {
    }

    public record OrderItemRequest(
            @NotNull(message = "Thiếu mã sản phẩm.")
            Long productId,
            @NotNull(message = "Số lượng đặt là bắt buộc.")
            @Positive(message = "Số lượng đặt phải lớn hơn 0.")
            Integer qty,
            @NotNull(message = "Đơn giá là bắt buộc.")
            @Min(value = 0, message = "Đơn giá không được âm.")
            Long unitPrice
    ) {
    }

    public record CreateAppOrderRequest(
            Long customerId,
            PaymentStatus paymentStatus,
            LocalDate expectedReceiveDate,
            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
            String note,
            @NotEmpty(message = "Đơn hàng phải có ít nhất 1 mặt hàng.")
            @Valid
            List<OrderItemRequest> items
    ) {
    }

    public record CreatePhoneOrderRequest(
            @NotNull(message = "Thiếu mã khách hàng.")
            Long customerId,
            PaymentStatus paymentStatus,
            LocalDate expectedReceiveDate,
            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
            String note,
            @NotEmpty(message = "Đơn hàng phải có ít nhất 1 mặt hàng.")
            @Valid
            List<OrderItemRequest> items
    ) {
    }

    public record CancelOrderRequest(
            @Size(max = 500, message = "Lý do hủy tối đa 500 ký tự.")
            String reason
    ) {
    }

    public record CounterSaleRequest(
            @NotNull(message = "Thiếu mã khách hàng.")
            Long customerId,
            @NotNull(message = "Số tiền mặt không được để trống.")
            @Min(value = 0, message = "Số tiền mặt không được âm.")
            Long cashAmount,
            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
            String note,
            @NotEmpty(message = "Đơn bán tại quầy phải có ít nhất 1 mặt hàng.")
            @Valid
            List<OrderItemRequest> items
    ) {
    }

    public record CounterSaleResponse(
            Long orderId,
            Long debtLedgerId,
            Long paymentLedgerId,
            long totalAmount,
            long cashAmount,
            long remainingDebtAfter,
            String paymentStatus,
            String message
    ) {
    }

    public record OrderLineResponse(
            Long orderDetailId,
            Long productId,
            int orderedQty,
            Integer deliveredQty,
            long unitPrice
    ) {
    }

    public record OrderResponse(
            Long orderId,
            Long customerId,
            String orderSource,
            String orderStatus,
            String paymentStatus,
            LocalDate orderDate,
            LocalDate expectedReceiveDate,
            long totalAmount,
            String note,
            Long createdBy,
            Long confirmedBy,
            List<OrderLineResponse> lines
    ) {
    }

    @Schema(description = "Trang danh sách đơn hàng (phân trang).")
    public record OrderPageResponse(
            List<OrderResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }

    @Schema(description = "Kết quả lưu nháp bán tại quầy (chưa trừ kho).")
    public record CounterSaleDraftCreatedResponse(
            Long draftId,
            long totalAmount,
            long cashAmount,
            String message
    ) {
    }

    @Schema(description = "Kết quả Admin duyệt nháp bán tại quầy.")
    public record ConfirmCounterSaleDraftResponse(
            Long draftId,
            Long orderId,
            Long debtLedgerId,
            Long paymentLedgerId,
            long totalAmount,
            long cashAmount,
            long remainingDebtAfter,
            String paymentStatus,
            String message
    ) {
        public static ConfirmCounterSaleDraftResponse from(CounterSaleResponse sale, long draftId, String message) {
            return new ConfirmCounterSaleDraftResponse(
                    draftId,
                    sale.orderId(),
                    sale.debtLedgerId(),
                    sale.paymentLedgerId(),
                    sale.totalAmount(),
                    sale.cashAmount(),
                    sale.remainingDebtAfter(),
                    sale.paymentStatus(),
                    message
            );
        }
    }

    public record CounterSaleDraftItemResponse(
            Long productId,
            int qty,
            long unitPrice
    ) {
    }

    @Schema(description = "Chi tiết mặt hàng trong phiếu nháp bán tại quầy.")
    public record CounterSaleDraftItemsResponse(
            Long draftId,
            long cashAmount,
            List<CounterSaleDraftItemResponse> items
    ) {
    }
}
