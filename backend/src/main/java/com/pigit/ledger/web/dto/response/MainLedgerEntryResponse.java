package com.pigit.ledger.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "Chi tiết một bút toán trên Sổ chính")
public record MainLedgerEntryResponse(
        @JsonProperty("ledger_id")
        @Schema(description = "ID bút toán sổ chính", example = "101")
        Long ledgerId,

        @JsonProperty("customer_id")
        @Schema(description = "ID khách hàng", example = "1")
        Long customerId,

        @JsonProperty("transaction_type")
        @Schema(description = "Loại giao dịch (DEBT hoặc PAYMENT)", example = "DEBT")
        String transactionType,

        @JsonProperty("amount")
        @Schema(description = "Số tiền giao dịch (VNĐ)", example = "5000000")
        Long amount,

        @JsonProperty("source_type")
        @Schema(description = "Nguồn phát sinh bút toán", example = "DRAFT_APPROVED")
        String sourceType,

        @JsonProperty("draft_id")
        @Schema(description = "ID phiếu nháp liên kết (nếu có)", example = "15")
        Long draftId,

        @JsonProperty("order_id")
        @Schema(description = "ID đơn hàng liên kết (nếu có)", example = "42")
        Long orderId,

        @JsonProperty("adjusts_ledger_id")
        @Schema(description = "ID bút toán gốc được điều chỉnh (nếu có)", example = "98")
        Long adjustsLedgerId,

        @JsonProperty("note")
        @Schema(description = "Ghi chú bút toán", example = "Bán 20 bao cám")
        String note,

        @JsonProperty("transaction_date")
        @Schema(description = "Ngày giao dịch", example = "2026-12-08")
        LocalDate transactionDate,

        @JsonProperty("created_at")
        @Schema(description = "Thời điểm tạo bút toán")
        LocalDateTime createdAt,

        @JsonProperty("customer_name")
        @Schema(description = "Tên khách hàng", example = "Nguyễn Văn A")
        String customerName,

        @JsonProperty("customer_phone")
        @Schema(description = "Số điện thoại khách hàng", example = "0905123456")
        String customerPhone,

        @JsonProperty("customer_address")
        @Schema(description = "Địa chỉ khách hàng", example = "Hòa Phong, Hòa Vang")
        String customerAddress,

        @JsonProperty("creator_name")
        @Schema(description = "Tên người tạo bút toán", example = "Admin")
        String creatorName
) {
}
