package com.pigit.customer.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Thông tin đơn hàng trên cổng tra cứu khách hàng")
public record PortalOrderResponse(
        @JsonProperty("order_id")
        @Schema(description = "ID đơn hàng", example = "10")
        Long orderId,

        @JsonProperty("order_status")
        @Schema(description = "Trạng thái đơn hàng", example = "DELIVERED")
        String orderStatus,

        @JsonProperty("order_date")
        @Schema(description = "Ngày đặt hàng")
        LocalDateTime orderDate,

        @JsonProperty("total_amount")
        @Schema(description = "Tổng tiền đơn hàng (VNĐ)", example = "9600000")
        BigDecimal totalAmount,

        @JsonProperty("note")
        @Schema(description = "Ghi chú đơn hàng")
        String note,

        @JsonProperty("trip_code")
        @Schema(description = "Mã chuyến xe giao", example = "TRIP-001")
        String tripCode,

        @JsonProperty("shipper_name")
        @Schema(description = "Tên tài xế giao hàng")
        String shipperName,

        @JsonProperty("shipper_phone")
        @Schema(description = "Số điện thoại tài xế")
        String shipperPhone,

        @JsonProperty("items_summary")
        @Schema(description = "Tóm tắt mặt hàng trong đơn")
        String itemsSummary,

        @JsonProperty("ordered_qty")
        @Schema(description = "Tổng số lượng đặt", example = "20")
        BigDecimal orderedQty,

        @JsonProperty("delivered_qty")
        @Schema(description = "Tổng số lượng thực giao", example = "20")
        BigDecimal deliveredQty
) {
}
