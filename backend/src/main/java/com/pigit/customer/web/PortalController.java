package com.pigit.customer.web;

import com.pigit.customer.application.CustomerService;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.pigit.customer.web.dto.CustomerDtos.PortalDebtEntry;
import com.pigit.customer.web.dto.CustomerDtos.PortalMeResponse;
import com.pigit.identity.UserPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Customer portal", description = "Ứng dụng khách hàng (hồ sơ, đơn hàng, công nợ).")
@RestController
@RequestMapping("/api/portal")
public class PortalController {

    private final CustomerService customerService;

    public PortalController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public PortalMeResponse myPortal(@AuthenticationPrincipal UserPrincipal principal) {
        return customerService.portalFor(principal);
    }

    @GetMapping("/me/debt-history")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<PortalDebtEntry> myDebtHistory(@AuthenticationPrincipal UserPrincipal principal) {
        return customerService.debtHistoryFor(principal);
    }
}
