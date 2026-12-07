package com.pigit.warehouse.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Thông tin danh mục sản phẩm cho bộ lọc")
public record CategoryOptionResponse(
        @JsonProperty("category_id")
        @Schema(description = "ID danh mục", example = "1")
        Long categoryId,

        @JsonProperty("category_name")
        @Schema(description = "Tên danh mục", example = "Cám heo")
        String categoryName
) {
}
