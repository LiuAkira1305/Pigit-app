package com.pigit.customer.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Dữ liệu cổng tra cứu dành cho khách hàng")
public record CustomerPortalResponse(
        @Schema(description = "Hồ sơ và tổng hợp công nợ")
        PortalProfileResponse profile,

        @Schema(description = "Danh sách đơn hàng")
        List<PortalOrderResponse> orders,

        @Schema(description = "Lịch sử thanh toán")
        List<PortalRepaymentResponse> repayments
) {
}
