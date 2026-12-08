package com.pigit.ledger.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Nhật ký kiểm toán thao tác trên Sổ nháp và Sổ chính")
public record LedgerAuditLogResponse(
        @JsonProperty("log_id")
        @Schema(description = "ID nhật ký", example = "1")
        Long logId,

        @JsonProperty("draft_id")
        @Schema(description = "ID phiếu nháp (nếu có)", example = "15")
        Long draftId,

        @JsonProperty("ledger_id")
        @Schema(description = "ID bút toán sổ chính (nếu có)", example = "101")
        Long ledgerId,

        @JsonProperty("action")
        @Schema(description = "Hành động kiểm toán", example = "CONFIRM")
        String action,

        @JsonProperty("old_amount")
        @Schema(description = "Số tiền ban đầu (VNĐ)", example = "2500000")
        Long oldAmount,

        @JsonProperty("new_amount")
        @Schema(description = "Số tiền sau xử lý (VNĐ)", example = "2300000")
        Long newAmount,

        @JsonProperty("note")
        @Schema(description = "Ghi chú hành động", example = "Duyệt phiếu nháp vào Sổ chính")
        String note,

        @JsonProperty("action_time")
        @Schema(description = "Thời điểm thực hiện")
        LocalDateTime actionTime,

        @JsonProperty("admin_name")
        @Schema(description = "Tên quản trị viên thực hiện", example = "Admin")
        String adminName
) {
}
