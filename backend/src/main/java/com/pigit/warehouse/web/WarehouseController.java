package com.pigit.warehouse.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.warehouse.application.CreateProductService;
import com.pigit.warehouse.application.StockIntakeService;
import com.pigit.warehouse.application.StockTransferService;
import com.pigit.warehouse.application.WarehouseOverviewService;
import com.pigit.warehouse.web.dto.request.CreateProductRequest;
import com.pigit.warehouse.web.dto.request.StockIntakeRequest;
import com.pigit.warehouse.web.dto.request.StockTransferRequest;
import com.pigit.warehouse.web.dto.response.CreateProductResponse;
import com.pigit.warehouse.web.dto.response.StockIntakeResponse;
import com.pigit.warehouse.web.dto.response.WarehouseActionResponse;
import com.pigit.warehouse.web.dto.response.WarehouseOverviewResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Warehouse", description = "Quản lý danh mục cám, nhập kho từ nhà máy, tồn kho theo lô và điều chuyển kho")
public class WarehouseController {

    private final WarehouseOverviewService overviewService;
    private final CreateProductService createProductService;
    private final StockIntakeService stockIntakeService;
    private final StockTransferService stockTransferService;

    public WarehouseController(
            WarehouseOverviewService overviewService,
            CreateProductService createProductService,
            StockIntakeService stockIntakeService,
            StockTransferService stockTransferService
    ) {
        this.overviewService = overviewService;
        this.createProductService = createProductService;
        this.stockIntakeService = stockIntakeService;
        this.stockTransferService = stockTransferService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF')")
    @Operation(
            summary = "Lấy tổng quan kho hàng và lô nhập",
            description = "Trả về danh sách sản phẩm kèm tồn kho cửa hàng/trại, các lô còn tồn theo hạn sử dụng và dữ liệu danh mục."
    )
    public WarehouseOverviewResponse overview() {
        return overviewService.overview();
    }

    @PostMapping("/products")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Operation(
            summary = "Tạo mặt hàng cám mới",
            description = "Thêm sản phẩm cám mới vào danh mục và ghi nhận nhật ký kiểm toán."
    )
    public CreateProductResponse createProduct(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateProductRequest body,
            HttpServletRequest request
    ) {
        return createProductService.create(principal.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/intake")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Operation(
            summary = "Lập phiếu nhập kho từ nhà máy",
            description = "Ghi nhận phiếu nhập kho nhiều dòng hàng, cập nhật tồn kho và sổ cái chuyển động kho."
    )
    public StockIntakeResponse createIntake(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody StockIntakeRequest body,
            HttpServletRequest request
    ) {
        return stockIntakeService.intake(principal.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/transfer")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Operation(
            summary = "Chuyển cám từ kho cửa hàng về kho trại",
            description = "Điều chuyển số lượng bao cám từ kho cửa hàng sang kho của một trang trại cụ thể."
    )
    public WarehouseActionResponse transferToFarm(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody StockTransferRequest body,
            HttpServletRequest request
    ) {
        return stockTransferService.transfer(principal.userId(), body, request.getRemoteAddr());
    }
}
