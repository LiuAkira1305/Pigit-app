package com.pigit.customer.web;

import com.pigit.customer.application.CustomerService;
import com.pigit.identity.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public List<Map<String, Object>> listCustomers() {
        return customerService.listCustomers();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Map<String, Object> createCustomer(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        String name = String.valueOf(body.getOrDefault("name", "")).trim();
        String phone = String.valueOf(body.getOrDefault("phone", "")).trim();
        String address = String.valueOf(body.getOrDefault("address", "")).trim();
        String tier = String.valueOf(body.getOrDefault("tier", "Hộ chăn nuôi lẻ")).trim();
        long creditLimit = body.get("creditLimit") != null ? ((Number) body.get("creditLimit")).longValue() : 50_000_000L;
        String note = String.valueOf(body.getOrDefault("note", "")).trim();
        return customerService.createCustomer(
                principal.userId(), name, phone, address, creditLimit, tier, note, request.getRemoteAddr()
        );
    }

    @PatchMapping("/{id}/credit-limit")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> updateCreditLimit(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        long limit = ((Number) body.get("creditLimit")).longValue();
        return customerService.updateCreditLimit(admin.userId(), id, limit, request.getRemoteAddr());
    }
}