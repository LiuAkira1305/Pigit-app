package com.pigit.farm.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu ghi nhận cho ăn theo đàn phân bổ")
public record LogFeedRequest(
        @NotNull(message = "Mã đàn phân bổ là bắt buộc.")
        @Schema(description = "ID phân bổ đàn heo", example = "1")
        Long allocationId,

        @NotNull(message = "Mã sản phẩm cám là bắt buộc.")
        @Schema(description = "ID sản phẩm cám trong kho", example = "2")
        Long productId,

        @NotNull(message = "Số bao cám là bắt buộc.")
        @Min(value = 1, message = "Số bao cám phải lớn hơn 0.")
        @Schema(description = "Số lượng bao cám cho ăn", example = "4")
        Integer bags
) {
}
