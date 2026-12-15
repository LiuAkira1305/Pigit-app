package com.pigit.shipping.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public final class ShippingDtos {

    private ShippingDtos() {
    }

    public record DeliveryOrderItemRequest(
            @NotNull(message = "Thiếu mã sản phẩm.")
            Long productId,
            @NotNull @Positive(message = "Số lượng phải lớn hơn 0.")
            Integer qty,
            @NotNull @Min(value = 0, message = "Đơn giá không được âm.")
            Long unitPrice
    ) {
    }

    public record CreateDeliveryOrderRequest(
            @NotNull(message = "Thiếu mã khách hàng.")
            Long customerId,
            @Schema(description = "PAID | DEBT")
            String paymentStatus,
            LocalDate expectedReceiveDate,
            @Size(max = 500)
            String note,
            @NotEmpty(message = "Đơn hàng phải có ít nhất 1 mặt hàng.")
            @Valid
            List<DeliveryOrderItemRequest> items
    ) {
    }

    public record CreateTripRequest(
            @NotNull(message = "Thiếu mã tài xế.")
            Long shipperId,
            @Min(value = 0, message = "Tiền công chuyến không được âm.")
            Long paymentAmount,
            @NotEmpty(message = "Cần chọn ít nhất 1 đơn hàng để xếp chuyến.")
            List<Long> orderIds
    ) {
    }

    public record PayTripRequest(
            @Min(value = 0, message = "Tiền công chuyến không được âm.")
            Long paymentAmount
    ) {
    }

    public record StopMismatchItemRequest(
            @NotNull Long productId,
            @NotNull @Min(0) Integer deliveredQty
    ) {
    }

    public record UpdateStopStatusRequest(
            @NotBlank(message = "Thiếu trạng thái điểm giao.")
            String status,
            @Size(max = 500)
            String note,
            @Min(0)
            Integer deliveredQty,
            @Valid
            List<StopMismatchItemRequest> items,
            @Size(max = 500)
            String failReason
    ) {
    }

    public record OrderIdMessageResponse(
            Long orderId,
            String message
    ) {
    }

    public record StopDeliveredResponse(
            Long orderId,
            String paymentStatus,
            String message
    ) {
    }

    public record TripIdMessageResponse(
            Long tripId,
            String tripCode,
            String message
    ) {
    }

    public record CompleteTripResponse(
            Long tripId,
            String tripCode,
            String tripStatus,
            String message
    ) {
    }

    public record PayTripResponse(
            Long tripId,
            String tripCode,
            long paymentAmount,
            String paymentStatus,
            String message
    ) {
    }

    @Schema(description = "Tổng quan logistics (đơn chờ, chuyến xe, tài xế).")
    public record LogisticsOverviewResponse(
            List<Object> pendingOrders,
            List<Object> trips,
            List<Object> shippers
    ) {
    }

    public record ResolveMismatchResponse(
            Long orderId,
            Long ledgerId,
            long actualAmount,
            String message
    ) {
    }
}