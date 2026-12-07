package com.pigit.farm.web;

import com.pigit.farm.application.FarmService;
import com.pigit.identity.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/farm")
public class FarmController {

    private final FarmService farmService;

    public FarmController(FarmService farmService) {
        this.farmService = farmService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','FARM_STAFF')")
    public Map<String, Object> overview(@AuthenticationPrincipal UserPrincipal principal) {
        return farmService.overview(principal);
    }

    @PostMapping("/pens")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> createPen(
            @AuthenticationPrincipal UserPrincipal admin,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long farmId = ((Number) body.get("farmId")).longValue();
        String penName = String.valueOf(body.getOrDefault("penName", "")).trim();
        return farmService.createPen(admin.userId(), farmId, penName, request.getRemoteAddr());
    }

    @PostMapping("/feed-logs")
    @PreAuthorize("hasAnyRole('ADMIN','FARM_STAFF')")
    public Map<String, Object> logFeed(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long allocationId = ((Number) body.get("allocationId")).longValue();
        Long productId = ((Number) body.get("productId")).longValue();
        int bags = ((Number) body.get("bags")).intValue();
        return farmService.logFeed(principal, allocationId, productId, bags, request.getRemoteAddr());
    }

    @PostMapping("/health-reports")
    @PreAuthorize("hasAnyRole('ADMIN','FARM_STAFF')")
    public Map<String, Object> reportHealth(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long allocationId = ((Number) body.get("allocationId")).longValue();
        int sickQty = body.get("sickQty") != null ? ((Number) body.get("sickQty")).intValue() : 0;
        int deadQty = body.get("deadQty") != null ? ((Number) body.get("deadQty")).intValue() : 0;
        String symptoms = String.valueOf(body.getOrDefault("symptoms", "")).trim();
        return farmService.reportHealth(principal, allocationId, sickQty, deadQty, symptoms, request.getRemoteAddr());
    }

    @PostMapping("/health-reports/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> resolveHealth(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        String note = String.valueOf(body.getOrDefault("treatmentNote", "")).trim();
        long cost = body.get("treatmentCost") != null ? ((Number) body.get("treatmentCost")).longValue() : 0L;
        return farmService.resolveHealth(admin.userId(), id, note, cost, request.getRemoteAddr());
    }

    @PostMapping("/harvest")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> harvest(
            @AuthenticationPrincipal UserPrincipal admin,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long allocationId = ((Number) body.get("allocationId")).longValue();
        int soldQty = ((Number) body.get("soldQty")).intValue();
        double totalWeightKg = ((Number) body.get("totalWeightKg")).doubleValue();
        long pricePerKg = ((Number) body.get("pricePerKg")).longValue();
        String buyer = String.valueOf(body.getOrDefault("buyer", "Thương lái")).trim();
        return farmService.harvest(
                admin.userId(), allocationId, soldQty, totalWeightKg, pricePerKg, buyer, request.getRemoteAddr()
        );
    }
}