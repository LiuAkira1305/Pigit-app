package com.farm.management.dto.response;
import com.fasterxml.jackson.annotation.JsonProperty;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter 
@Setter 
@Builder 
@NoArgsConstructor
@AllArgsConstructor 
public class CustomerResponse {
    @JsonProperty("customer_id")
    @Schema(description = "ID khách hàng", example = "1")
    private Long customerId;

    @JsonProperty("full_name")
    @Schema(description = "Họ và tên khách hàng", example = "Nguyễn Văn A")
    private String fullName;

    @JsonProperty("phone")
    @Schema(description = "Số điện thoại khách hàng", example = "0901234567")
    private String phone;

    @JsonProperty("address_text")
    @Schema(description = "Địa chỉ khách hàng", example = "123 Đường ABC, Phường XYZ, Quận 1, TP.HCM")
    private String addressText;

    @JsonProperty("credit_limit")
    @Schema(description = "Hạn mức nợ của khách hàng", example = "50000000")
    private Long creditLimit;

    @JsonProperty("current_debt")
    @Schema(description = "Số nợ hiện tại của khách hàng", example = "10000000")
    private Long currentDebt;

    @JsonProperty("total_paid")
    @Schema(description = "Tổng số tiền khách hàng đã thanh toán", example = "40000000")
    private Long totalPaid;

    @JsonProperty("user_id")
    @Schema(description = "ID người dùng quản lý khách hàng", example = "1")
    private Long userId;

    @JsonProperty("is_active")
    @Schema(description = "Trạng thái hoạt động của khách hàng", example = "true")
    private boolean isActive;

    @JsonProperty("tier")
    @Schema(description = "Phân loại khách hàng", example = "Hộ chăn nuôi lẻ")
    private String tier;

    @JsonProperty("note")
    @Schema(description = "Ghi chú về khách hàng", example = "Khách hàng thân thiết, ưu tiên giao hàng nhanh")
    private String note;

    @Schema(description = "Tổng hợp sản lượng hàng hóa khách hàng đã mua")
    private List<PurchaseItem> purchases;

    @JsonProperty("recentLedgers")
    @Schema(description = "Danh sách các phiếu thu gần đây của khách hàng")
    private List<RecentLedgerItem> recentLedgers;

    public record PurchaseItem(
            @JsonProperty("product_code")
            @Schema(description = "Mã sản phẩm", example = "SP001")
            String productCode,

            @JsonProperty("product_name")
            @Schema (description = "Tên sản phẩm", example = "Thức ăn chăn nuôi A")
            String productName,

            @JsonProperty("total_qty") 
            @Schema(description = "Tổng số lượng (Bao)", example = "120")
            long totalQty,

            @JsonProperty("total_weight_kg")
            @Schema(description = "Tổng trọng lượng (kg)", example = "2400.0")
            BigDecimal totalWeightKg
    ) {}

    public record RecentLedgerItem(
            @JsonProperty("ledger_id")
            @Schema(description = "ID bút toán sổ cái", example = "45")
            Long ledgerId,

            @JsonProperty("transaction_type")
            @Schema(description = "Loại giao dịch", example = "DEBT")
            String transactionType,

            @Schema(description = "Số tiền giao dịch", example = "10000000")
            long amount,

            @JsonProperty("source_type")
            @Schema(description = "Loại nguồn giao dịch", example = "ADMIN_DIRECT")
            String sourceType,

            @Schema(description = "Ghi chú giao dịch", example = "Xuất cám đợt 1")
            String note,

            @JsonProperty("transaction_date")
            @Schema(description = "Ngày giao dịch", example = "2026-04-01")
            String transactionDate
    ) {}

}
