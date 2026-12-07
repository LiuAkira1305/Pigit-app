package com.pigit.farm.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu thêm mới ô chuồng vào trang trại")
public record CreatePenRequest(
        @NotNull(message = "Mã trang trại là bắt buộc.")
        @Schema(description = "ID trang trại", example = "1")
        Long farmId,

        @NotBlank(message = "Tên ô chuồng không được để trống.")
        @Schema(description = "Tên ô chuồng", example = "Chuồng A5")
        String penName
) {
}
