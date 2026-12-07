package com.pigit.customer.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Bút toán sổ cái gần đây của khách hàng")
public record CustomerLedgerItemResponse(
        @JsonProperty("ledger_id")
        @Schema(description = "ID bút toán", example = "101")
        Long ledgerId,

        @JsonProperty("transaction_type")
        @Schema(description = "Loại giao dịch (DEBT / PAYMENT)", example = "DEBT")
        String transactionType,

        @JsonProperty("amount")
        @Schema(description = "Số tiền (VNĐ)", example = "4800000")
        BigDecimal amount,

        @JsonProperty("source_type")
        @Schema(description = "Nguồn bút toán", example = "DELIVERY_SUCCESS")
        String sourceType,

        @JsonProperty("note")
        @Schema(description = "Ghi chú", example = "Giao 10 bao CP 551")
        String note,

        @JsonProperty("transaction_date")
        @Schema(description = "Thời gian giao dịch")
        LocalDateTime transactionDate
) {
}
