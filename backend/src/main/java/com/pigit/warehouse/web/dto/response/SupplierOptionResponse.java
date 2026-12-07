package com.pigit.warehouse.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Thông tin nhà cung cấp cho bộ lọc và phiếu nhập")
public record SupplierOptionResponse(
        @JsonProperty("supplier_id")
        @Schema(description = "ID nhà cung cấp", example = "1")
        Long supplierId,

        @JsonProperty("supplier_name")
        @Schema(description = "Tên nhà cung cấp", example = "CP Việt Nam")
        String supplierName
) {
}
