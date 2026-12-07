package com.pigit.customer.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Thông tin chi tiết khách hàng kèm công nợ và lịch sử mua hàng")
public record CustomerSummaryResponse(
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

        @JsonProperty("user_id")
        @Schema(description = "ID tài khoản portal liên kết (null nếu chưa có)")
        Long userId,

        @JsonProperty("credit_limit")
        @Schema(description = "Hạn mức công nợ (VNĐ)", example = "80000000")
        Long creditLimit,

        @JsonProperty("tier")
        @Schema(description = "Phân loại khách hàng", example = "Đại lý cấp 1")
        String tier,

        @JsonProperty("is_active")
        @Schema(description = "Trạng thái hoạt động", example = "true")
        Boolean isActive,

        @JsonProperty("note")
        @Schema(description = "Ghi chú")
        String note,

        @JsonProperty("current_debt")
        @Schema(description = "Công nợ hiện tại (VNĐ)", example = "12500000")
        BigDecimal currentDebt,

        @JsonProperty("total_paid")
        @Schema(description = "Tổng tiền đã thanh toán (VNĐ)", example = "45000000")
        BigDecimal totalPaid,

        @JsonProperty("recentLedgers")
        @Schema(description = "5 bút toán sổ cái gần nhất")
        List<CustomerLedgerItemResponse> recentLedgers,

        @JsonProperty("purchases")
        @Schema(description = "Thống kê sản phẩm đã mua")
        List<CustomerPurchaseItemResponse> purchases
) {
}
