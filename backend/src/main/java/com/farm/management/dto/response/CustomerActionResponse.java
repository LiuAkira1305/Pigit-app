package com.farm.management.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Builder
@Getter 
@Setter
@NoArgsConstructor
@AllArgsConstructor 
public class CustomerActionResponse {
    @Schema(description = "ID khách hàng", example = "1")
    private Long customerId;

    @Schema(description = "Hạn mức nợ của khách hàng", example = "50000000")
    private Long creditLimit;

    @Schema(description = "Thông báo kết quả thao tác", example = "Cập nhật hạn mức nợ thành công.")
    private String message;
}
