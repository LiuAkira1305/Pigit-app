package com.pigit.customer.web;

import com.pigit.customer.application.CustomerService;
import com.pigit.customer.web.dto.CustomerDtos.*;
import com.pigit.identity.UserPrincipal;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Customers", description = "Quản lý khách hàng và công nợ.")
@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public List<CustomerWithBalanceResponse> listCustomers() {
        return customerService.listCustomers();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public CustomerDetailResponse getCustomer(@PathVariable Long id) {
        return customerService.getCustomer(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public CustomerIdMessageResponse createCustomer(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateCustomerRequest body,
            HttpServletRequest request
    ) {
        return customerService.createCustomer(principal.userId(), body, request.getRemoteAddr());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public CustomerIdMessageResponse updateCustomer(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateCustomerRequest body,
            HttpServletRequest request
    ) {
        return customerService.updateCustomer(principal.userId(), id, body, request.getRemoteAddr());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CustomerIdMessageResponse softDeleteCustomer(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        return customerService.softDeleteCustomer(admin.userId(), id, request.getRemoteAddr());
    }

    @PutMapping("/{id}/user")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public CustomerUserLinkResponse linkUser(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody LinkUserRequest body,
            HttpServletRequest request
    ) {
        return customerService.linkUser(principal.userId(), id, body.userId(), request.getRemoteAddr());
    }

    @DeleteMapping("/{id}/user")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public CustomerIdMessageResponse unlinkUser(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        return customerService.unlinkUser(principal.userId(), id, request.getRemoteAddr());
    }

}