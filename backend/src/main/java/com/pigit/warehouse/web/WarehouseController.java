package com.pigit.warehouse.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.warehouse.application.CreateProductService;
import com.pigit.warehouse.application.StockIntakeService;
import com.pigit.warehouse.application.StockTransferService;
import com.pigit.warehouse.application.WarehouseOverviewService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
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
    public Map<String, Object> overview() {
        return overviewService.overview();
    }

    @PostMapping("/products")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Map<String, Object> createProduct(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        return createProductService.create(principal.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/intake")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Map<String, Object> createIntake(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        return stockIntakeService.intake(principal.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/transfer")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Map<String, Object> transferToFarm(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        return stockTransferService.transfer(principal.userId(), body, request.getRemoteAddr());
    }
}