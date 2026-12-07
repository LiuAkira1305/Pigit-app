package com.pigit.customer.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả tạo mới khách hàng")
public record CreateCustomerResponse(
        @Schema(description = "ID khách hàng vừa tạo", example = "5")
        Long customerId,

        @Schema(description = "Thông báo kết quả", example = "Đã thêm khách hàng Nguyễn Văn A thành công.")
        String message
) {
}
