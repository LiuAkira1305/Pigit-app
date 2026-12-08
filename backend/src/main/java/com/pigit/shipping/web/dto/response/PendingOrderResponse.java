package com.pigit.shipping.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Đơn hàng chờ xếp chuyến giao xe tải")
public record PendingOrderResponse(
        @JsonProperty("order_id")
        @Schema(description = "ID đơn hàng", example = "101")
        Long orderId,

        @JsonProperty("customer_id")
        @Schema(description = "ID khách hàng", example = "12")
        Long customerId,

        @JsonProperty("order_status")
        @Schema(description = "Trạng thái đơn hàng", example = "PENDING")
        String orderStatus,

        @JsonProperty("order_date")
        @Schema(description = "Ngày đặt hàng")
        LocalDate orderDate,

        @JsonProperty("total_amount")
        @Schema(description = "Tổng tiền đơn hàng (VNĐ)", example = "5700000")
        Long totalAmount,

        @Schema(description = "Ghi chú đơn hàng")
        String note,

        @JsonProperty("customer_name")
        @Schema(description = "Tên khách hàng", example = "Trại anh Ba")
        String customerName,

        @JsonProperty("customer_phone")
        @Schema(description = "Số điện thoại khách hàng", example = "0905123456")
        String customerPhone,

        @JsonProperty("address_text")
        @Schema(description = "Địa chỉ giao hàng", example = "Hòa Phong, Hòa Vang")
        String addressText,

        @JsonProperty("total_bags")
        @Schema(description = "Tổng số bao đặt", example = "20")
        Long totalBags,

        @JsonProperty("total_weight_kg")
        @Schema(description = "Tổng khối lượng (kg)", example = "500")
        BigDecimal totalWeightKg,

        @JsonProperty("items_summary")
        @Schema(description = "Tóm tắt mặt hàng", example = "20 bao CAM-01")
        String itemsSummary
) {
}
