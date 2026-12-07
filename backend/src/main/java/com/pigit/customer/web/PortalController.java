package com.pigit.customer.web;

import com.pigit.customer.application.CustomerService;
import com.pigit.customer.web.dto.response.CustomerPortalResponse;
import com.pigit.identity.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portal")
@Tag(name = "Customer Portal", description = "Cổng tự tra cứu công nợ, đơn hàng và lịch sử thanh toán của khách hàng")
public class PortalController {

    private final CustomerService customerService;

    public PortalController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    @Operation(
            summary = "Xem thông tin cổng tra cứu khách hàng",
            description = "Trả về hồ sơ khách hàng, tổng hợp công nợ, danh sách đơn hàng và lịch sử thanh toán của tài khoản đang đăng nhập."
    )
    public CustomerPortalResponse myPortal(@AuthenticationPrincipal UserPrincipal principal) {
        return customerService.portalFor(principal);
    }
}
