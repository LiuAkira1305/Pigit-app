package com.pigit.customer.web;

import com.pigit.customer.application.CustomerService;
import com.pigit.customer.web.dto.request.CreateCustomerRequest;
import com.pigit.customer.web.dto.request.UpdateCreditLimitRequest;
import com.pigit.customer.web.dto.response.CreateCustomerResponse;
import com.pigit.customer.web.dto.response.CustomerSummaryResponse;
import com.pigit.customer.web.dto.response.UpdateCreditLimitResponse;
import com.pigit.identity.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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
@Tag(name = "Customers", description = "Quản lý danh sách khách hàng và hạn mức công nợ")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    @Operation(
            summary = "Lấy danh sách khách hàng",
            description = "Trả về toàn bộ khách hàng đang hoạt động kèm công nợ hiện tại, tổng đã trả, 5 bút toán gần nhất và thống kê mua hàng."
    )
    public List<CustomerSummaryResponse> listCustomers() {
        return customerService.listCustomers();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Operation(
            summary = "Tạo mới khách hàng",
            description = "Thêm hồ sơ khách hàng mới vào hệ thống và ghi nhật ký kiểm toán."
    )
    public CreateCustomerResponse createCustomer(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateCustomerRequest body,
            HttpServletRequest request
    ) {
        return customerService.createCustomer(principal.userId(), body, request.getRemoteAddr());
    }

    @PatchMapping("/{id}/credit-limit")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Cập nhật hạn mức công nợ",
            description = "Chỉ Admin được phép điều chỉnh hạn mức công nợ tối đa cho khách hàng."
    )
    public UpdateCreditLimitResponse updateCreditLimit(
            @AuthenticationPrincipal UserPrincipal admin,
            @Parameter(description = "ID khách hàng", example = "1") @PathVariable Long id,
            @Valid @RequestBody UpdateCreditLimitRequest body,
            HttpServletRequest request
    ) {
        return customerService.updateCreditLimit(admin.userId(), id, body.creditLimit(), request.getRemoteAddr());
    }
}
