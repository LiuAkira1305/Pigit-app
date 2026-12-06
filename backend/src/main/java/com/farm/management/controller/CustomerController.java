package com.farm.management.controller;

import com.farm.management.dto.request.CreateCustomerRequest;
import com.farm.management.dto.request.UpdateCreditLimitRequest;
import com.farm.management.dto.response.CustomerActionResponse;
import com.farm.management.dto.response.CustomerResponse;
import com.farm.management.security.UserPrincipal;
import com.farm.management.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customers", description = "Quản lý khách hàng, sản lượng mua hàng và hạn mức công nợ")
public class CustomerController {
    private final CustomerService customerService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    @Operation(
            summary = "Danh sách khách hàng đang hoạt động",
            description = "Trả về danh sách khách hàng đang hoạt động kèm công nợ, tổng hợp sản lượng mua hàng và 5 bút toán sổ cái gần nhất"
    )
    public List<CustomerResponse> listCustomers() {
        return customerService.listCustomers();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Operation(
            summary = "Tạo khách hàng mới",
            description = "Thêm khách hàng mới vào hệ thống và ghi nhận audit log"
    )
    public CustomerActionResponse createCustomer(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateCustomerRequest request,
            HttpServletRequest httpRequest
    ) {
        return customerService.createCustomer(principal, request, httpRequest.getRemoteAddr());
    }

    @PatchMapping("/{id}/credit-limit")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Cập nhật hạn mức nợ khách hàng",
            description = "Cập nhật hạn mức công nợ cho khách hàng theo ID và ghi nhận audit log"
    )
    public CustomerActionResponse updateCreditLimit(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @Valid @RequestBody UpdateCreditLimitRequest request,
            HttpServletRequest httpRequest
    ) {
        return customerService.updateCreditLimit(admin, id, request, httpRequest.getRemoteAddr());
    }
}
