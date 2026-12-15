package com.pigit.farm.web.dto;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public final class FarmDtos {

    private FarmDtos() {
    }

    public record FarmRequest(
            @NotBlank(message = "Tên trang trại không được để trống.")
            @Size(max = 100)
            String farmName,
            @Size(max = 500)
            String address
    ) {
    }

    public record AssignEmployeeRequest(
            @NotNull(message = "Thiếu mã nhân viên.")
            Long userId
    ) {
    }

    public record ReplaceUserFarmsRequest(
            @NotNull(message = "Danh sách trang trại không được để trống.")
            List<Long> farmIds
    ) {
    }

    public record ReplaceUserFarmsResponse(Long userId, List<Long> farmIds, String message) {
    }

    public record PenRequest(
            @NotNull(message = "Thiếu mã trang trại.")
            Long farmId,
            @NotBlank(message = "Tên ô chuồng không được để trống.")
            @Size(max = 50)
            String penName
    ) {
    }

    public record PigImportBatchRequest(
            @NotBlank(message = "Mã lô heo không được để trống.")
            @Size(max = 50)
            String batchCode,
            LocalDate importDate,
            @NotBlank(message = "Nguồn heo không được để trống.")
            @Size(max = 200)
            String source,
            @NotBlank(message = "Loại heo là bắt buộc.")
            String pigType,
            @NotNull @Positive(message = "Tổng số heo phải lớn hơn 0.")
            Integer totalQty,
            @NotNull @Min(value = 0, message = "Chi phí nhập không được âm.")
            Long purchaseCost,
            @Size(max = 2000)
            String note
    ) {
    }

    public record PigAllocationLineRequest(
            @NotNull(message = "Thiếu mã ô chuồng.")
            Long penId,
            @NotNull @Positive(message = "Số heo phân bổ phải lớn hơn 0.")
            Integer initialQty
    ) {
    }

    public record PigAllocateRequest(
            @NotNull(message = "Thiếu mã lô heo.")
            Long importBatchId,
            LocalDate allocatedDate,
            @NotEmpty(message = "Cần ít nhất 1 dòng phân bổ.")
            @Valid
            List<PigAllocationLineRequest> lines
    ) {
    }

    public record WarehouseFeedRequest(
            @NotNull Long allocationId,
            @NotNull Long productId,
            @NotNull @Positive Integer bags
    ) {
    }

    public record ManualFeedRequest(
            @NotNull Long allocationId,
            @NotBlank @Size(max = 150) String feedName,
            @NotNull @Positive Integer quantity,
            @Size(max = 20) String unit,
            @Min(0) Long unitCost
    ) {
    }

    public record HealthReportRequest(
            @NotNull Long allocationId,
            @Min(0) Integer sickQty,
            @Min(0) Integer deadQty,
            @Size(max = 500) String symptoms
    ) {
    }

    public record ResolveHealthRequest(
            @Size(max = 500) String treatmentNote,
            @Min(0) Long treatmentCost
    ) {
    }

    public record HarvestRequest(
            @NotNull Long allocationId,
            @NotNull @Positive Integer soldQty,
            @NotNull @DecimalMin("0.01") Double totalWeightKg,
            @NotNull @Min(0) Long pricePerKg,
            @Size(max = 200) String buyer
    ) {
    }

    @Schema(description = "Tổng quan trang trại (chuồng, đàn heo, cho ăn, sức khỏe).")
    public record FarmOverviewResponse(
            List<JsonNode> farms,
            List<JsonNode> pens,
            List<JsonNode> allocations,
            List<JsonNode> healthReports,
            List<JsonNode> feedLogs,
            List<JsonNode> pigBatches
    ) {
    }

    public record FarmSummaryRow(
            Long farmId,
            String farmName,
            String address,
            Boolean isActive
    ) {
    }

    public record FarmEmployeeRow(
            Long userId,
            String fullName,
            String phone,
            String roleCode,
            String roleName
    ) {
    }

    public record FarmIdMessageResponse(Long farmId, String message) {
    }

    public record FarmEmployeeAssignmentResponse(Long farmId, Long userId, String message) {
    }

    public record PenIdMessageResponse(Long penId, String message) {
    }

    public record PigImportBatchResponse(Long importBatchId, String batchCode, String message) {
    }

    public record AllocatePigsResponse(Long importBatchId, List<Long> allocationIds, String message) {
    }

    public record FeedUsageResponse(Long usageId, String message) {
    }

    public record HealthReportResponse(Long healthId, String message) {
    }

    public record HarvestResponse(Long saleId, Long revenue, String message) {
    }

    public record MessageOnlyResponse(String message) {
    }
}
