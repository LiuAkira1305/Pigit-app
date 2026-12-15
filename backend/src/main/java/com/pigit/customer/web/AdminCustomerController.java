package com.pigit.customer.web;

import com.pigit.customer.application.CustomerService;
import com.pigit.customer.web.dto.CustomerDtos.PortalMeResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin customers", description = "Admin xem hồ sơ / công nợ / đơn hàng của một khách hàng theo ID.")
@RestController
@RequestMapping("/api/admin/customers")
public class AdminCustomerController {

    private final CustomerService customerService;

    public AdminCustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/{customerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public PortalMeResponse getCustomerPortalView(@PathVariable Long customerId) {
        return customerService.portalForCustomerAsAdmin(customerId);
    }
}
