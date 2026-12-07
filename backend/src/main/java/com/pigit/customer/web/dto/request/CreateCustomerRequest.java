package com.pigit.customer.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Yêu cầu tạo mới khách hàng")
public record CreateCustomerRequest(
        @NotBlank(message = "Tên khách hàng là bắt buộc.")
        @Schema(description = "Họ và tên khách hàng", example = "Nguyễn Văn A")
        String name,

        @NotBlank(message = "Số điện thoại là bắt buộc.")
        @Schema(description = "Số điện thoại liên hệ", example = "0905123456")
        String phone,

        @NotBlank(message = "Địa chỉ là bắt buộc.")
        @Schema(description = "Địa chỉ giao hàng", example = "Hòa Phong, Hòa Vang")
        String address,

        @Schema(description = "Phân loại khách hàng", example = "Hộ chăn nuôi lẻ")
        String tier,

        @Min(value = 0, message = "Hạn mức công nợ không được âm.")
        @Schema(description = "Hạn mức công nợ (VNĐ)", example = "50000000")
        Long creditLimit,

        @Schema(description = "Ghi chú thêm", example = "Khách quen lấy cám định kỳ")
        String note
) {
}
