package com.pigit.ledger.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "Thông tin chi tiết phiếu nháp công nợ")
public record DraftLedgerItemResponse(
        @JsonProperty("draft_id")
        @Schema(description = "ID phiếu nháp", example = "15")
        Long draftId,

        @JsonProperty("customer_id")
        @Schema(description = "ID khách hàng", example = "1")
        Long customerId,

        @JsonProperty("transaction_type")
        @Schema(description = "Loại giao dịch (DEBT hoặc PAYMENT)", example = "DEBT")
        String transactionType,

        @JsonProperty("amount")
        @Schema(description = "Số tiền (VNĐ)", example = "2500000")
        Long amount,

        @JsonProperty("note")
        @Schema(description = "Ghi chú phiếu nháp", example = "Bán 10 bao cám")
        String note,

        @JsonProperty("transaction_date")
        @Schema(description = "Ngày giao dịch", example = "2026-12-08")
        LocalDate transactionDate,

        @JsonProperty("status")
        @Schema(description = "Trạng thái phiếu nháp", example = "PENDING")
        String status,

        @JsonProperty("processed_at")
        @Schema(description = "Thời điểm xử lý")
        LocalDateTime processedAt,

        @JsonProperty("cancel_reason")
        @Schema(description = "Lý do hủy (nếu bị hủy)", example = "Chủ đại lý hủy phiếu nháp")
        String cancelReason,

        @JsonProperty("created_at")
        @Schema(description = "Thời điểm tạo phiếu nháp")
        LocalDateTime createdAt,

        @JsonProperty("created_by")
        @Schema(description = "ID người tạo", example = "2")
        Long createdBy,

        @JsonProperty("customer_name")
        @Schema(description = "Tên khách hàng", example = "Nguyễn Văn A")
        String customerName,

        @JsonProperty("customer_phone")
        @Schema(description = "Số điện thoại khách hàng", example = "0905123456")
        String customerPhone,

        @JsonProperty("customer_address")
        @Schema(description = "Địa chỉ khách hàng", example = "Hòa Phong, Hòa Vang")
        String customerAddress,

        @JsonProperty("credit_limit")
        @Schema(description = "Hạn mức công nợ của khách (VNĐ)", example = "50000000")
        Long creditLimit,

        @JsonProperty("current_debt")
        @Schema(description = "Dư nợ hiện tại của khách (VNĐ)", example = "12000000")
        Long currentDebt,

        @JsonProperty("created_by_name")
        @Schema(description = "Tên nhân viên lập phiếu", example = "Nhân viên bán hàng")
        String createdByName,

        @JsonProperty("processed_by_name")
        @Schema(description = "Tên quản trị viên xử lý", example = "Admin")
        String processedByName,

        @JsonProperty("main_ledger_id")
        @Schema(description = "ID bút toán Sổ chính tương ứng (nếu đã duyệt)", example = "101")
        Long mainLedgerId
) {
}
