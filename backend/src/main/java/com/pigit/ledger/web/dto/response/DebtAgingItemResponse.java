package com.pigit.ledger.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Chi tiết công nợ và tuổi nợ theo khách hàng")
public record DebtAgingItemResponse(
        @JsonProperty("customer_id")
        @Schema(description = "ID khách hàng", example = "1")
        Long customerId,

        @JsonProperty("full_name")
        @Schema(description = "Họ và tên khách hàng", example = "Nguyễn Văn A")
        String fullName,

        @JsonProperty("phone")
        @Schema(description = "Số điện thoại", example = "0905123456")
        String phone,

        @JsonProperty("address_text")
        @Schema(description = "Địa chỉ khách hàng", example = "Hòa Phong, Hòa Vang")
        String addressText,

        @JsonProperty("credit_limit")
        @Schema(description = "Hạn mức công nợ (VNĐ)", example = "50000000")
        Long creditLimit,

        @JsonProperty("note")
        @Schema(description = "Ghi chú khách hàng")
        String note,

        @JsonProperty("total_debt")
        @Schema(description = "Tổng dư nợ hiện tại (VNĐ)", example = "15000000")
        Long totalDebt,

        @JsonProperty("total_paid")
        @Schema(description = "Tổng đã thanh toán (VNĐ)", example = "30000000")
        Long totalPaid,

        @JsonProperty("bucket_0_30")
        @Schema(description = "Nợ trong hạn 0-30 ngày (VNĐ)", example = "5000000")
        Long bucket0To30,

        @JsonProperty("bucket_31_60")
        @Schema(description = "Nợ 31-60 ngày (VNĐ)", example = "5000000")
        Long bucket31To60,

        @JsonProperty("bucket_61_90")
        @Schema(description = "Nợ 61-90 ngày (VNĐ)", example = "5000000")
        Long bucket61To90,

        @JsonProperty("bucket_over_90")
        @Schema(description = "Nợ quá hạn trên 90 ngày (VNĐ)", example = "0")
        Long bucketOver90
) {
}
