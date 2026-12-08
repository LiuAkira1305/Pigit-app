package com.pigit.shipping.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

@Schema(description = "Thông tin chuyến xe giao hàng")
public record TripResponse(
        @JsonProperty("trip_id")
        @Schema(description = "ID chuyến xe", example = "5")
        Long tripId,

        @JsonProperty("trip_code")
        @Schema(description = "Mã chuyến xe", example = "CH-1234")
        String tripCode,

        @JsonProperty("shipper_id")
        @Schema(description = "ID tài xế", example = "4")
        Long shipperId,

        @JsonProperty("trip_date")
        @Schema(description = "Ngày chạy chuyến")
        LocalDate tripDate,

        @JsonProperty("trip_status")
        @Schema(description = "Trạng thái chuyến (ACTIVE, COMPLETED_LOCKED)", example = "ACTIVE")
        String tripStatus,

        @JsonProperty("payment_amount")
        @Schema(description = "Tiền công chuyến (VNĐ)", example = "450000")
        Long paymentAmount,

        @JsonProperty("payment_status")
        @Schema(description = "Trạng thái thanh toán (UNPAID, PAID)", example = "UNPAID")
        String paymentStatus,

        @JsonProperty("shipper_name")
        @Schema(description = "Tên tài xế", example = "Lê Văn C")
        String shipperName,

        @JsonProperty("shipper_phone")
        @Schema(description = "Số điện thoại tài xế", example = "0905999888")
        String shipperPhone,

        @Schema(description = "Danh sách các điểm dừng trong chuyến")
        List<TripStopResponse> stops
) {
}
