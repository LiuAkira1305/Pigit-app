package com.pigit.farm.web;

import com.pigit.farm.application.FarmService;
import com.pigit.farm.web.dto.FarmDtos.*;
import com.pigit.identity.UserPrincipal;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Farm", description = "Trang trại, đàn heo, cho ăn và xuất chuồng.")
@RestController
@RequestMapping("/api/farm")
public class FarmController {

    private final FarmService farmService;

    public FarmController(FarmService farmService) {
        this.farmService = farmService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','FARM_STAFF')")
    public FarmOverviewResponse overview(@AuthenticationPrincipal UserPrincipal principal) {
        return farmService.overview(principal);
    }

    @GetMapping("/farms")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public List<FarmSummaryRow> listFarms() {
        return farmService.listFarms();
    }

    @PostMapping("/farms")
    @PreAuthorize("hasRole('ADMIN')")
    public FarmIdMessageResponse createFarm(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody FarmRequest body,
            HttpServletRequest request
    ) {
        return farmService.createFarm(admin.userId(), body, request.getRemoteAddr());
    }

    @PutMapping("/farms/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public FarmIdMessageResponse updateFarm(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @Valid @RequestBody FarmRequest body,
            HttpServletRequest request
    ) {
        return farmService.updateFarm(admin.userId(), id, body, request.getRemoteAddr());
    }

    @DeleteMapping("/farms/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public FarmIdMessageResponse softDeleteFarm(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        return farmService.softDeleteFarm(admin.userId(), id, request.getRemoteAddr());
    }

    @GetMapping("/farms/{id}/employees")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public List<FarmEmployeeRow> listFarmEmployees(@PathVariable Long id) {
        return farmService.listFarmEmployees(id);
    }

    @PostMapping("/farms/{id}/employees")
    @PreAuthorize("hasRole('ADMIN')")
    public FarmEmployeeAssignmentResponse assignEmployee(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @Valid @RequestBody AssignEmployeeRequest body,
            HttpServletRequest request
    ) {
        return farmService.assignEmployee(admin.userId(), id, body.userId(), request.getRemoteAddr());
    }

    @DeleteMapping("/farms/{farmId}/employees/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public FarmEmployeeAssignmentResponse unassignEmployee(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long farmId,
            @PathVariable Long userId,
            HttpServletRequest request
    ) {
        return farmService.unassignEmployee(admin.userId(), farmId, userId, request.getRemoteAddr());
    }

    /** Replace all farm assignments for a user (owned by farm module / FarmApi). */
    @PutMapping("/users/{userId}/farms")
    @PreAuthorize("hasRole('ADMIN')")
    public ReplaceUserFarmsResponse replaceUserFarms(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long userId,
            @Valid @RequestBody ReplaceUserFarmsRequest body,
            HttpServletRequest request
    ) {
        return farmService.replaceUserFarms(admin.userId(), userId, body.farmIds(), request.getRemoteAddr());
    }

    @PostMapping("/pens")
    @PreAuthorize("hasRole('ADMIN')")
    public PenIdMessageResponse createPen(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody PenRequest body,
            HttpServletRequest request
    ) {
        return farmService.createPen(admin.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/pig-batches")
    @PreAuthorize("hasRole('ADMIN')")
    public PigImportBatchResponse createPigImportBatch(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody PigImportBatchRequest body,
            HttpServletRequest request
    ) {
        return farmService.createPigImportBatch(admin.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/pig-allocations")
    @PreAuthorize("hasRole('ADMIN')")
    public AllocatePigsResponse allocatePigs(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody PigAllocateRequest body,
            HttpServletRequest request
    ) {
        return farmService.allocatePigs(admin.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/feed-logs")
    @PreAuthorize("hasAnyRole('ADMIN','FARM_STAFF')")
    public FeedUsageResponse logWarehouseFeed(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody WarehouseFeedRequest body,
            HttpServletRequest request
    ) {
        return farmService.logWarehouseFeed(principal, body, request.getRemoteAddr());
    }

    @PostMapping("/feed-logs/manual")
    @PreAuthorize("hasAnyRole('ADMIN','FARM_STAFF')")
    public FeedUsageResponse logManualFeed(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ManualFeedRequest body,
            HttpServletRequest request
    ) {
        return farmService.logManualFeed(principal, body, request.getRemoteAddr());
    }

    @PostMapping("/health-reports")
    @PreAuthorize("hasAnyRole('ADMIN','FARM_STAFF')")
    public HealthReportResponse reportHealth(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody HealthReportRequest body,
            HttpServletRequest request
    ) {
        return farmService.reportHealth(principal, body, request.getRemoteAddr());
    }

    @PostMapping("/health-reports/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    public MessageOnlyResponse resolveHealth(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @Valid @RequestBody ResolveHealthRequest body,
            HttpServletRequest request
    ) {
        return farmService.resolveHealth(admin.userId(), id, body, request.getRemoteAddr());
    }

    @PostMapping("/harvest")
    @PreAuthorize("hasRole('ADMIN')")
    public HarvestResponse harvest(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody HarvestRequest body,
            HttpServletRequest request
    ) {
        return farmService.harvest(admin.userId(), body, request.getRemoteAddr());
    }
}