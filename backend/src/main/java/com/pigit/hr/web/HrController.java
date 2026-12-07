package com.pigit.hr.web;

import com.pigit.hr.application.HrService;
import com.pigit.identity.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/hr")
public class HrController {

    private final HrService hrService;

    public HrController(HrService hrService) {
        this.hrService = hrService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF','SHIPPER')")
    public Map<String, Object> overview(@AuthenticationPrincipal UserPrincipal principal) {
        return hrService.overview(principal);
    }

    @PostMapping("/timesheets")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF')")
    public Map<String, Object> recordTimesheet(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long targetUserId = "ADMIN".equals(principal.roleCode()) && body.get("userId") != null
                ? ((Number) body.get("userId")).longValue()
                : principal.userId();
        boolean morning = Boolean.TRUE.equals(body.get("morning"));
        boolean afternoon = Boolean.TRUE.equals(body.get("afternoon"));
        double otHours = body.get("otHours") != null ? ((Number) body.get("otHours")).doubleValue() : 0.0;
        Long farmId = body.get("farmId") != null && !String.valueOf(body.get("farmId")).isBlank()
                ? ((Number) body.get("farmId")).longValue()
                : null;
        String note = String.valueOf(body.getOrDefault("note", "")).trim();
        return hrService.recordTimesheet(principal, targetUserId, morning, afternoon, otHours, farmId, note, request.getRemoteAddr());
    }

    @PostMapping("/payrolls/{id}/finalize")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> finalizePayroll(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        return hrService.finalizePayroll(admin.userId(), id, request.getRemoteAddr());
    }

    @PostMapping("/trips/{tripId}/pay")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> payShipperTrip(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long tripId,
            HttpServletRequest request
    ) {
        return hrService.payShipperTrip(admin.userId(), tripId, request.getRemoteAddr());
    }
}