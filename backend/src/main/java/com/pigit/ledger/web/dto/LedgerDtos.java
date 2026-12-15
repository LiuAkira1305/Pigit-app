package com.pigit.ledger.web.dto;

import com.pigit.shared.jdbc.JdbcRowValues;
import com.pigit.shared.time.DualDate;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class LedgerDtos {

    private LedgerDtos() {
    }

    public record CreateDraftRequest(
            @NotNull(message = "Vui lòng chọn khách hàng.")
            Long customerId,
            String transactionType,
            @NotNull(message = "Số tiền không được để trống.")
            @Positive(message = "Số tiền phải lớn hơn 0.")
            Long amount,
            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
            String note
    ) {
        public String resolvedTransactionType() {
            return (transactionType == null || transactionType.isBlank()) ? "DEBT" : transactionType.trim().toUpperCase();
        }
    }

    public record UpdateDraftRequest(
            @NotNull(message = "Vui lòng chọn khách hàng.")
            Long customerId,
            String transactionType,
            @NotNull(message = "Số tiền không được để trống.")
            @Positive(message = "Số tiền phải lớn hơn 0.")
            Long amount,
            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
            String note
    ) {
        public String resolvedTransactionType() {
            return (transactionType == null || transactionType.isBlank()) ? "DEBT" : transactionType.trim().toUpperCase();
        }
    }

    public record AdjustDraftRequest(
            @NotNull(message = "Số tiền chốt sổ không được để trống.")
            @Positive(message = "Số tiền chốt sổ phải lớn hơn 0.")
            Long newAmount,
            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
            String note
    ) {
    }

    public record CancelDraftRequest(
            @Size(max = 500, message = "Lý do hủy tối đa 500 ký tự.")
            String reason
    ) {
    }

    public record AdjustLedgerRequest(
            @NotNull(message = "Thiếu mã bút toán gốc cần điều chỉnh.")
            Long ledgerId,
            @NotNull(message = "Số tiền điều chỉnh không được để trống.")
            Long amount,
            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
            String note
    ) {
    }

    public record DirectEntryRequest(
            @NotNull(message = "Vui lòng chọn khách hàng.")
            Long customerId,
            @NotNull(message = "Số tiền không được để trống.")
            @Positive(message = "Số tiền phải lớn hơn 0.")
            Long amount,
            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
            String note
    ) {
    }

    public record LedgerIdMessageResponse(Long ledgerId, String message) {
    }

    public record DraftIdMessageResponse(Long draftId, String message) {
    }

    public record RecordPaymentResponse(
            Long ledgerId,
            long amountPaid,
            long previousDebt,
            long remainingDebt,
            String message
    ) {
    }

    public record LedgerSummaryResponse(
            long totalDebt,
            long totalDebit,
            long totalPaid,
            long adjustCount,
            long customerCount
    ) {
    }

    public record LedgerEntryResponse(
            Long ledgerId,
            Long customerId,
            String transactionType,
            long amount,
            String sourceType,
            Long draftId,
            Long orderId,
            Long adjustsLedgerId,
            String note,
            LocalDate transactionDate,
            DualDate transactionDualDate,
            Instant createdAt,
            Long createdBy,
            String customerName,
            String customerPhone,
            String customerAddress,
            String creatorName
    ) {
        public static LedgerEntryResponse fromMap(Map<String, Object> row) {
            return new LedgerEntryResponse(
                    JdbcRowValues.longObj(row, "ledger_id"),
                    JdbcRowValues.longObj(row, "customer_id"),
                    JdbcRowValues.str(row, "transaction_type"),
                    JdbcRowValues.longVal(row, "amount"),
                    JdbcRowValues.str(row, "source_type"),
                    JdbcRowValues.longObj(row, "draft_id"),
                    JdbcRowValues.longObj(row, "order_id"),
                    JdbcRowValues.longObj(row, "adjusts_ledger_id"),
                    JdbcRowValues.str(row, "note"),
                    JdbcRowValues.localDate(row, "transaction_date"),
                    row.get("transaction_dual_date") instanceof DualDate dd ? dd : null,
                    JdbcRowValues.instant(row, "created_at"),
                    JdbcRowValues.longObj(row, "created_by"),
                    JdbcRowValues.str(row, "customer_name"),
                    JdbcRowValues.str(row, "customer_phone"),
                    JdbcRowValues.str(row, "customer_address"),
                    JdbcRowValues.str(row, "creator_name")
            );
        }
    }

    public record LedgerListResponse(
            LedgerSummaryResponse summary,
            List<LedgerEntryResponse> entries,
            boolean hasMore,
            Long nextCursor,
            int limit
    ) {
    }

    public record LedgerAuditLogResponse(
            Long logId,
            Long draftId,
            Long ledgerId,
            String action,
            Long oldAmount,
            Long newAmount,
            String note,
            Instant actionTime,
            Long adminId,
            String adminName
    ) {
        public static LedgerAuditLogResponse fromMap(Map<String, Object> row) {
            return new LedgerAuditLogResponse(
                    JdbcRowValues.longObj(row, "log_id"),
                    JdbcRowValues.longObj(row, "draft_id"),
                    JdbcRowValues.longObj(row, "ledger_id"),
                    JdbcRowValues.str(row, "action"),
                    JdbcRowValues.longObj(row, "old_amount"),
                    JdbcRowValues.longObj(row, "new_amount"),
                    JdbcRowValues.str(row, "note"),
                    JdbcRowValues.instant(row, "action_time"),
                    JdbcRowValues.longObj(row, "admin_id"),
                    JdbcRowValues.str(row, "admin_name")
            );
        }
    }

    public record DraftLedgerResponse(
            Long draftId,
            Long customerId,
            String transactionType,
            long amount,
            String note,
            String draftKind,
            LocalDate transactionDate,
            DualDate transactionDualDate,
            String status,
            Instant processedAt,
            String cancelReason,
            Instant createdAt,
            Long createdBy,
            Long processedBy,
            Long mainLedgerId,
            long cashAmount,
            String customerName,
            String customerPhone,
            String customerAddress,
            long currentDebt,
            boolean isCounterSale,
            String createdByName,
            String processedByName
    ) {
        public static DraftLedgerResponse fromMap(Map<String, Object> row) {
            return new DraftLedgerResponse(
                    JdbcRowValues.longObj(row, "draft_id"),
                    JdbcRowValues.longObj(row, "customer_id"),
                    JdbcRowValues.str(row, "transaction_type"),
                    JdbcRowValues.longVal(row, "amount"),
                    JdbcRowValues.str(row, "note"),
                    JdbcRowValues.str(row, "draft_kind"),
                    JdbcRowValues.localDate(row, "transaction_date"),
                    row.get("transaction_dual_date") instanceof DualDate dd ? dd : null,
                    JdbcRowValues.str(row, "status"),
                    JdbcRowValues.instant(row, "processed_at"),
                    JdbcRowValues.str(row, "cancel_reason"),
                    JdbcRowValues.instant(row, "created_at"),
                    JdbcRowValues.longObj(row, "created_by"),
                    JdbcRowValues.longObj(row, "processed_by"),
                    JdbcRowValues.longObj(row, "main_ledger_id"),
                    JdbcRowValues.longVal(row, "cash_amount"),
                    JdbcRowValues.str(row, "customer_name"),
                    JdbcRowValues.str(row, "customer_phone"),
                    JdbcRowValues.str(row, "customer_address"),
                    JdbcRowValues.longVal(row, "current_debt"),
                    row.get("is_counter_sale") instanceof Boolean b ? b : JdbcRowValues.bool(row, "is_counter_sale"),
                    JdbcRowValues.str(row, "created_by_name"),
                    JdbcRowValues.str(row, "processed_by_name")
            );
        }
    }

    @Schema(description = "Tổng hợp công nợ và lợi nhuận trại (đọc từ báo cáo).")
    public record DebtFinanceResponse(
            List<Object> agingDebts,
            List<Object> farmProfit
    ) {
    }
}
