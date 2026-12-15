package com.pigit.customer.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public final class CustomerDtos {

    private CustomerDtos() {
    }

    public record CreateCustomerRequest(
            @NotBlank(message = "Tên khách hàng không được để trống.")
            @Size(max = 100)
            String name,
            @NotBlank(message = "Số điện thoại không được để trống.")
            @Size(max = 20)
            String phone,
            @NotBlank(message = "Địa chỉ không được để trống.")
            @Size(max = 500)
            String address,
            @Size(max = 60)
            String tier,
            @Size(max = 500)
            String note,
            Long userId
    ) {
    }

    public record UpdateCustomerRequest(
            @NotBlank(message = "Tên khách hàng không được để trống.")
            @Size(max = 100)
            String name,
            @NotBlank(message = "Số điện thoại không được để trống.")
            @Size(max = 20)
            String phone,
            @NotBlank(message = "Địa chỉ không được để trống.")
            @Size(max = 500)
            String address,
            @Size(max = 60)
            String tier,
            @Size(max = 500)
            String note
    ) {
    }

    public record LinkUserRequest(
            @NotNull(message = "Thiếu mã tài khoản khách hàng.")
            Long userId
    ) {
    }

    /**
     * Portal DTO (mục 1.9.3) — không lộ created_by / draft_id / order_id / source_type.
     */
    public record PortalProfile(
            Long customerId,
            String fullName,
            String phone,
            String address,
            String tier,
            long currentDebt,
            long totalPaid,
            long totalPurchased
    ) {
    }

    public record PortalOrderItem(
            String productName,
            int orderedQty,
            Integer deliveredQty
    ) {
    }

    public record PortalOrder(
            String orderCode,
            String orderStatus,
            LocalDate orderDate,
            long totalAmount,
            String note,
            String tripCode,
            String shipperName,
            String shipperPhone,
            String itemsSummary,
            List<PortalOrderItem> items
    ) {
    }

    public record PortalRepayment(
            String repaymentCode,
            long amount,
            String note,
            LocalDate transactionDate,
            String collectorName
    ) {
    }

    public record PortalDebtEntry(
            String entryCode,
            String transactionType,
            long amount,
            String note,
            LocalDate transactionDate
    ) {
    }

    public record PortalMeResponse(
            PortalProfile profile,
            List<PortalOrder> orders,
            List<PortalRepayment> repayments,
            List<PortalDebtEntry> debtHistory
    ) {
    }

    public record CustomerDetailResponse(
            Long customerId,
            String fullName,
            String phone,
            String addressText,
            Long userId,
            String tier,
            Boolean isActive,
            String note
    ) {
    }

    public record CustomerLedgerSnippet(
            Long ledgerId,
            String transactionType,
            Long amount,
            String sourceType,
            String note,
            LocalDate transactionDate
    ) {
    }

    public record CustomerPurchaseSnippet(
            String productCode,
            String productName,
            Integer totalQty,
            Double totalWeightKg
    ) {
    }

    @Schema(description = "Khách hàng kèm công nợ và lịch sử gần đây.")
    public record CustomerWithBalanceResponse(
            Long customerId,
            String fullName,
            String phone,
            String addressText,
            Long userId,
            String tier,
            Boolean isActive,
            String note,
            Long currentDebt,
            Long totalPaid,
            List<CustomerLedgerSnippet> recentLedgers,
            List<CustomerPurchaseSnippet> purchases
    ) {
    }

    public record CustomerIdMessageResponse(Long customerId, String message) {
    }

    public record CustomerUserLinkResponse(Long customerId, Long userId, String message) {
    }
}
