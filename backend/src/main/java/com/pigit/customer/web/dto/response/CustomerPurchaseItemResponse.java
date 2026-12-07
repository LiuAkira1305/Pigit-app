package com.pigit.customer.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Tổng hợp sản phẩm khách hàng đã mua")
public record CustomerPurchaseItemResponse(
        @JsonProperty("product_code")
        @Schema(description = "Mã sản phẩm", example = "CP-551")
        String productCode,

        @JsonProperty("product_name")
        @Schema(description = "Tên sản phẩm", example = "Cám heo thịt CP 551")
        String productName,

        @JsonProperty("total_qty")
        @Schema(description = "Tổng số bao đã mua", example = "120")
        BigDecimal totalQty,

        @JsonProperty("total_weight_kg")
        @Schema(description = "Tổng khối lượng (kg)", example = "3000")
        BigDecimal totalWeightKg
) {
}
