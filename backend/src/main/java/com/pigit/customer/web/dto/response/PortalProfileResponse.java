package com.pigit.customer.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Hồ sơ khách hàng trên cổng tra cứu")
public record PortalProfileResponse(
        @JsonProperty("customer_id")
        @Schema(description = "ID khách hàng", example = "1")
        Long customerId,

        @JsonProperty("full_name")
        @Schema(description = "Họ và tên khách hàng", example = "Trại heo Ba Hùng")
        String fullName,

        @JsonProperty("phone")
        @Schema(description = "Số điện thoại", example = "0905888111")
        String phone,

        @JsonProperty("address_text")
        @Schema(description = "Địa chỉ", example = "Hòa Phong, Hòa Vang")
        String addressText,

        @JsonProperty("credit_limit")
        @Schema(description = "Hạn mức công nợ (VNĐ)", example = "80000000")
        Long creditLimit,

        @JsonProperty("tier")
        @Schema(description = "Phân loại khách hàng", example = "Đại lý cấp 1")
        String tier,

        @JsonProperty("is_active")
        @Schema(description = "Trạng thái hoạt động", example = "true")
        Boolean isActive,

        @JsonProperty("current_debt")
        @Schema(description = "Công nợ hiện tại (VNĐ)", example = "12500000")
        BigDecimal currentDebt,

        @JsonProperty("total_paid")
        @Schema(description = "Tổng tiền đã trả (VNĐ)", example = "45000000")
        BigDecimal totalPaid,

        @JsonProperty("total_purchased")
        @Schema(description = "Tổng giá trị hàng đã mua ghi nợ (VNĐ)", example = "57500000")
        BigDecimal totalPurchased
) {
    public PortalProfileResponse withTotalPurchased(BigDecimal totalPurchased) {
        return new PortalProfileResponse(
                customerId, fullName, phone, addressText, creditLimit, tier, isActive,
                currentDebt, totalPaid, totalPurchased
        );
    }
}
