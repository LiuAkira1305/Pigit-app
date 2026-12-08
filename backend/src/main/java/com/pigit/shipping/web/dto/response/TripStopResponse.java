package com.pigit.shipping.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Điểm dừng giao hàng trong chuyến xe")
public record TripStopResponse(
        @JsonProperty("stop_id")
        @Schema(description = "ID điểm dừng", example = "15")
        Long stopId,

        @JsonProperty("trip_id")
        @Schema(description = "ID chuyến xe", example = "5")
        Long tripId,

        @JsonProperty("order_id")
        @Schema(description = "ID đơn hàng", example = "101")
        Long orderId,

        @JsonProperty("stop_order")
        @Schema(description = "Thứ tự điểm dừng", example = "1")
        Integer stopOrder,

        @JsonProperty("stop_status")
        @Schema(description = "Trạng thái điểm giao (PENDING, DELIVERED, MISMATCH_QTY, FAILED)", example = "PENDING")
        String stopStatus,

        @JsonProperty("fail_reason")
        @Schema(description = "Lý do giao thất bại / hẹn lại")
        String failReason,

        @JsonProperty("delivered_at")
        @Schema(description = "Thời điểm giao hàng (UTC)")
        LocalDateTime deliveredAt,

        @JsonProperty("total_amount")
        @Schema(description = "Tổng tiền đơn hàng theo đặt (VNĐ)", example = "5700000")
        Long totalAmount,

        @JsonProperty("order_note")
        @Schema(description = "Ghi chú đơn hàng")
        String orderNote,

        @JsonProperty("customer_name")
        @Schema(description = "Tên khách hàng", example = "Trại anh Ba")
        String customerName,

        @JsonProperty("customer_phone")
        @Schema(description = "Số điện thoại khách hàng", example = "0905123456")
        String customerPhone,

        @JsonProperty("address_text")
        @Schema(description = "Địa chỉ giao hàng", example = "Hòa Phong, Hòa Vang")
        String addressText,

        @JsonProperty("ordered_qty")
        @Schema(description = "Số bao đặt", example = "20")
        Long orderedQty,

        @JsonProperty("delivered_qty")
        @Schema(description = "Số bao thực giao", example = "20")
        Long deliveredQty,

        @JsonProperty("actual_amount")
        @Schema(description = "Thành tiền theo số bao thực giao (VNĐ)", example = "5700000")
        Long actualAmount,

        @JsonProperty("product_summary")
        @Schema(description = "Tóm tắt sản phẩm giao", example = "Cám heo con (20 bao)")
        String productSummary
) {
}
