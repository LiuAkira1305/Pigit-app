package com.pigit.warehouse.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class WarehouseDtos {

    private WarehouseDtos() {
    }

    public record CategoryRequest(
            @NotBlank(message = "Tên danh mục không được để trống.")
            @Size(max = 100, message = "Tên danh mục tối đa 100 ký tự.")
            String name
    ) {
    }

    public record SupplierRequest(
            @NotBlank(message = "Tên nhà cung cấp không được để trống.")
            @Size(max = 150, message = "Tên nhà cung cấp tối đa 150 ký tự.")
            String name,
            @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự.")
            String phone
    ) {
    }

    public record CreateProductRequest(
            @NotBlank(message = "Mã sản phẩm không được để trống.")
            @Size(max = 30, message = "Mã sản phẩm tối đa 30 ký tự.")
            String code,
            @NotBlank(message = "Tên sản phẩm không được để trống.")
            @Size(max = 150, message = "Tên sản phẩm tối đa 150 ký tự.")
            String name,
            @NotNull(message = "Danh mục sản phẩm là bắt buộc.")
            Long categoryId,
            @NotNull(message = "Nhà cung cấp là bắt buộc.")
            Long supplierId,
            @Size(max = 20, message = "Đơn vị tối đa 20 ký tự.")
            String unit,
            @DecimalMin(value = "0.01", message = "Khối lượng đơn vị phải lớn hơn 0.")
            BigDecimal weightKg,
            @Min(value = 0, message = "Giá nhập không được âm.")
            Long importPrice,
            @Min(value = 0, message = "Giá bán không được âm.")
            Long salePrice,
            @Min(value = 0, message = "Ngưỡng cảnh báo tồn không được âm.")
            Integer minStockAlert
    ) {
    }

    public record UpdateProductRequest(
            @NotBlank(message = "Tên sản phẩm không được để trống.")
            @Size(max = 150, message = "Tên sản phẩm tối đa 150 ký tự.")
            String name,
            @NotNull(message = "Danh mục sản phẩm là bắt buộc.")
            Long categoryId,
            @NotNull(message = "Nhà cung cấp là bắt buộc.")
            Long supplierId,
            @Size(max = 20, message = "Đơn vị tối đa 20 ký tự.")
            String unit,
            @NotNull(message = "Khối lượng đơn vị là bắt buộc.")
            @DecimalMin(value = "0.01", message = "Khối lượng đơn vị phải lớn hơn 0.")
            BigDecimal weightKg,
            @NotNull(message = "Giá nhập là bắt buộc.")
            @Min(value = 0, message = "Giá nhập không được âm.")
            Long importPrice,
            @NotNull(message = "Giá bán là bắt buộc.")
            @Min(value = 0, message = "Giá bán không được âm.")
            Long salePrice,
            @NotNull(message = "Ngưỡng cảnh báo tồn là bắt buộc.")
            @Min(value = 0, message = "Ngưỡng cảnh báo tồn không được âm.")
            Integer minStockAlert
    ) {
    }

    public record StockIntakeLineRequest(
            @NotNull(message = "Thiếu mã sản phẩm.")
            Long productId,
            @NotNull(message = "Số lượng nhập là bắt buộc.")
            @Positive(message = "Số lượng nhập phải lớn hơn 0.")
            Integer qty,
            @NotNull(message = "Đơn giá nhập là bắt buộc.")
            @Min(value = 0, message = "Đơn giá nhập không được âm.")
            Long unitCost,
            Long farmId,
            LocalDate mfgDate
    ) {
    }

    public record StockIntakeRequest(
            @NotNull(message = "Nhà cung cấp là bắt buộc.")
            Long supplierId,
            LocalDate importDate,
            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
            String note,
            @NotEmpty(message = "Phiếu nhập phải có ít nhất 1 dòng hàng.")
            @Valid
            List<StockIntakeLineRequest> lines
    ) {
    }

    public record StockTransferRequest(
            @NotNull(message = "Thiếu mã sản phẩm.")
            Long productId,
            @NotNull(message = "Thiếu trang trại nhận.")
            Long farmId,
            @NotNull(message = "Số bao chuyển là bắt buộc.")
            @Positive(message = "Số bao chuyển phải lớn hơn 0.")
            Integer qty
    ) {
    }

    public record StockAdjustmentRequest(
            @NotNull(message = "Thiếu mã sản phẩm.")
            Long productId,
            Long farmId,
            @NotNull(message = "Số lượng điều chỉnh là bắt buộc.")
            Integer qtyDelta,
            @Size(max = 255, message = "Ghi chú tối đa 255 ký tự.")
            String note
    ) {
    }

    @Schema(description = "Dòng sản phẩm trong tổng quan kho.")
    public record OverviewProductRow(
            Long productId,
            String productCode,
            String productName,
            String unit,
            BigDecimal unitWeightKg,
            Long importPrice,
            Long salePrice,
            Integer minStockAlert,
            String categoryName,
            String supplierName,
            Integer homeStock,
            Integer farmStock
    ) {
    }

    public record OverviewLotRow(
            Long detailId,
            Long batchId,
            Long productId,
            Long destinationFarmId,
            LocalDate manufactureDate,
            LocalDate expiryDate,
            Integer qtyRemaining,
            Integer daysLeft,
            Integer initialQty,
            Long unitCost,
            String productCode,
            String productName,
            BigDecimal unitWeightKg,
            String supplierName,
            String locationName
    ) {
    }

    public record OverviewCategoryRow(Long categoryId, String categoryName) {
    }

    public record OverviewSupplierRow(Long supplierId, String supplierName) {
    }

    @Schema(description = "Tổng quan kho: sản phẩm, lô, danh mục, NCC.")
    public record WarehouseOverviewResponse(
            List<OverviewProductRow> products,
            List<OverviewLotRow> lots,
            List<OverviewCategoryRow> categories,
            List<OverviewSupplierRow> suppliers
    ) {
    }

    public record ProductCreateResponse(Long productId, String productCode, String message) {
    }

    public record ProductIdMessageResponse(Long productId, String message) {
    }

    public record StockIntakeResponse(Long batchId, Integer totalBags, String message) {
    }

    public record StockTransferResponse(String message) {
    }

    public record StockAdjustmentResponse(Long productId, Integer qtyDelta, String message) {
    }
}
