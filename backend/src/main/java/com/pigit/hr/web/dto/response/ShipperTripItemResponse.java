package com.pigit.hr.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Thông tin tiền chuyến giao hàng của tài xế")
public record ShipperTripItemResponse(
        @JsonProperty("trip_id")
        @Schema(description = "ID chuyến giao hàng", example = "5")
        Long tripId,

        @JsonProperty("trip_code")
        @Schema(description = "Mã chuyến giao hàng", example = "TRIP-20261108-01")
        String tripCode,

        @JsonProperty("trip_date")
        @Schema(description = "Ngày giao hàng")
        LocalDate tripDate,

        @JsonProperty("trip_status")
        @Schema(description = "Trạng thái chuyến", example = "COMPLETED")
        String tripStatus,

        @JsonProperty("payment_amount")
        @Schema(description = "Tiền công chuyến (VNĐ)", example = "250000")
        Long paymentAmount,

        @JsonProperty("payment_status")
        @Schema(description = "Trạng thái thanh toán (UNPAID, PAID)", example = "UNPAID")
        String paymentStatus,

        @JsonProperty("shipper_name")
        @Schema(description = "Tên tài xế", example = "Lê Văn C")
        String shipperName,

        @JsonProperty("stop_count")
        @Schema(description = "Số điểm giao hàng trong chuyến", example = "3")
        Long stopCount
) {
}
