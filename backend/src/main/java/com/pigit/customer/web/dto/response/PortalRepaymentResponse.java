package com.pigit.customer.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Lịch sử thanh toán công nợ trên cổng tra cứu khách hàng")
public record PortalRepaymentResponse(
        @JsonProperty("ledger_id")
        @Schema(description = "ID bút toán", example = "205")
        Long ledgerId,

        @JsonProperty("amount")
        @Schema(description = "Số tiền thanh toán (VNĐ)", example = "5000000")
        BigDecimal amount,

        @JsonProperty("note")
        @Schema(description = "Ghi chú thanh toán")
        String note,

        @JsonProperty("transaction_date")
        @Schema(description = "Ngày thanh toán")
        LocalDateTime transactionDate,

        @JsonProperty("source_type")
        @Schema(description = "Nguồn thu", example = "ADMIN_DIRECT")
        String sourceType,

        @JsonProperty("collector_name")
        @Schema(description = "Người thu tiền", example = "Hệ thống")
        String collectorName
) {
}
