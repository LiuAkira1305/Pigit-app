package com.pigit.warehouse.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.shared.web.dto.MessageResponse;
import com.pigit.warehouse.application.*;
import com.pigit.warehouse.domain.Category;
import com.pigit.warehouse.domain.Supplier;
import com.pigit.warehouse.web.dto.WarehouseDtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Warehouse", description = "Kho hàng, danh mục sản phẩm và nhập/xuất tồn.")
@RestController
@RequestMapping("/api/inventory")
public class WarehouseController {

    private final WarehouseOverviewService overviewService;
    private final ProductCatalogService catalogService;
    private final StockIntakeService stockIntakeService;
    private final StockTransferService stockTransferService;
    private final StockAdjustmentService stockAdjustmentService;

    public WarehouseController(
            WarehouseOverviewService overviewService,
            ProductCatalogService catalogService,
            StockIntakeService stockIntakeService,
            StockTransferService stockTransferService,
            StockAdjustmentService stockAdjustmentService
    ) {
        this.overviewService = overviewService;
        this.catalogService = catalogService;
        this.stockIntakeService = stockIntakeService;
        this.stockTransferService = stockTransferService;
        this.stockAdjustmentService = stockAdjustmentService;
    }

    @Operation(summary = "Tổng quan kho (sản phẩm, lô, danh mục, NCC)")
    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF')")
    public WarehouseOverviewResponse overview() {
        return overviewService.overview();
    }

    // ---- Categories CRUD ----

    @GetMapping("/categories")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF')")
    public List<Category> listCategories() {
        return catalogService.listCategories();
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Category createCategory(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CategoryRequest body,
            HttpServletRequest request
    ) {
        return catalogService.createCategory(principal.userId(), body, request.getRemoteAddr());
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Category updateCategory(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest body,
            HttpServletRequest request
    ) {
        return catalogService.updateCategory(principal.userId(), id, body, request.getRemoteAddr());
    }

    @DeleteMapping("/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public MessageResponse deleteCategory(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        catalogService.deleteCategory(admin.userId(), id, request.getRemoteAddr());
        return new MessageResponse("Đã xóa danh mục thành công.");
    }

    // ---- Suppliers CRUD ----

    @GetMapping("/suppliers")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF')")
    public List<Supplier> listSuppliers() {
        return catalogService.listSuppliers();
    }

    @PostMapping("/suppliers")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Supplier createSupplier(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SupplierRequest body,
            HttpServletRequest request
    ) {
        return catalogService.createSupplier(principal.userId(), body, request.getRemoteAddr());
    }

    @PutMapping("/suppliers/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Supplier updateSupplier(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody SupplierRequest body,
            HttpServletRequest request
    ) {
        return catalogService.updateSupplier(principal.userId(), id, body, request.getRemoteAddr());
    }

    @DeleteMapping("/suppliers/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public MessageResponse deleteSupplier(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        catalogService.deleteSupplier(admin.userId(), id, request.getRemoteAddr());
        return new MessageResponse("Đã xóa nhà cung cấp thành công.");
    }

    // ---- Products CRUD ----

    @PostMapping("/products")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public ProductCreateResponse createProduct(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateProductRequest body,
            HttpServletRequest request
    ) {
        return catalogService.createProduct(principal.userId(), body, request.getRemoteAddr());
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public ProductIdMessageResponse updateProduct(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductRequest body,
            HttpServletRequest request
    ) {
        return catalogService.updateProduct(principal.userId(), id, body, request.getRemoteAddr());
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductIdMessageResponse softDeleteProduct(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        return catalogService.softDeleteProduct(admin.userId(), id, request.getRemoteAddr());
    }

    // ---- Stock Operations ----

    @PostMapping("/intake")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public StockIntakeResponse createIntake(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody StockIntakeRequest body,
            HttpServletRequest request
    ) {
        return stockIntakeService.intake(principal.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/transfer")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public StockTransferResponse transferToFarm(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody StockTransferRequest body,
            HttpServletRequest request
    ) {
        return stockTransferService.transfer(principal.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/adjustments")
    @PreAuthorize("hasRole('ADMIN')")
    public StockAdjustmentResponse adjustStock(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody StockAdjustmentRequest body,
            HttpServletRequest request
    ) {
        return stockAdjustmentService.adjust(admin.userId(), body, request.getRemoteAddr());
    }
}