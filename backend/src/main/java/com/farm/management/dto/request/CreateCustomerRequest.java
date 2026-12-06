package com.farm.management.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateCustomerRequest {
    @NotBlank(message = "Tên khách hàng là bắt buộc.")
    @Schema(description = "Họ và tên khách hàng", example = "Nguyễn Văn A")
    private String name;

    @NotBlank(message = "Số điện thoại khách hàng là bắt buộc.")
    @Schema(description = "Số điện thoại khách hàng", example = "0901234567")
    private String phone;

    @NotBlank(message = "Địa chỉ khách hàng là bắt buộc.")
    @Schema(description = "Địa chỉ khách hàng", example = "123 Đường ABC, Phường XYZ, Quận 1, TP.HCM")
    private String address;

    @Schema(description = "Phân loại khách hàng", example = "Hộ chăn nuôi lẻ")
    private String tier = "Hộ chăn nuôi lẻ";

    @Min(value = 0, message = "Hạn mức nợ không được âm.")
    @Schema(description = "Hạn mức nợ của khách hàng", example = "50000000")
    private long creditLimit = 50000000L;

    private String note = "";
}
