package com.pigit.customer.web;

import com.pigit.customer.application.CustomerService;
import com.pigit.identity.UserPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/portal")
public class PortalController {

    private final CustomerService customerService;

    public PortalController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public Map<String, Object> myPortal(@AuthenticationPrincipal UserPrincipal principal) {
        return customerService.portalFor(principal);
    }
}