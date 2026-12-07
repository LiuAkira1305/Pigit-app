package com.pigit.customer.application;

import com.pigit.customer.domain.Customer;
import com.pigit.customer.infrastructure.CustomerJpaRepository;
import com.pigit.customer.infrastructure.CustomerRepository;
import com.pigit.customer.web.dto.request.CreateCustomerRequest;
import com.pigit.customer.web.dto.response.CreateCustomerResponse;
import com.pigit.customer.web.dto.response.CustomerPortalResponse;
import com.pigit.customer.web.dto.response.CustomerSummaryResponse;
import com.pigit.customer.web.dto.response.PortalOrderResponse;
import com.pigit.customer.web.dto.response.PortalProfileResponse;
import com.pigit.customer.web.dto.response.PortalRepaymentResponse;
import com.pigit.customer.web.dto.response.UpdateCreditLimitResponse;
import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class CustomerService {

    private final CustomerJpaRepository customerJpaRepository;
    private final CustomerRepository customerRepository;
    private final IdentityApi identityApi;

    public CustomerService(
            CustomerJpaRepository customerJpaRepository,
            CustomerRepository customerRepository,
            IdentityApi identityApi
    ) {
        this.customerJpaRepository = customerJpaRepository;
        this.customerRepository = customerRepository;
        this.identityApi = identityApi;
    }

    @Transactional(readOnly = true)
    public List<CustomerSummaryResponse> listCustomers() {
        return customerRepository.listActiveWithBalances();
    }

    @Transactional
    public CreateCustomerResponse createCustomer(
            Long actorUserId,
            CreateCustomerRequest request,
            String ip
    ) {
        String name = request.name().trim();
        String phone = request.phone().trim();
        String address = request.address().trim();
        String tier = request.tier() != null && !request.tier().isBlank()
                ? request.tier().trim()
                : "Hộ chăn nuôi lẻ";
        long creditLimit = request.creditLimit() != null ? request.creditLimit() : 50_000_000L;
        String note = request.note() != null ? request.note().trim() : "";

        Customer saved = customerJpaRepository.save(
                new Customer(name, phone, address, creditLimit, tier, note)
        );
        Long id = saved.getCustomerId();
        identityApi.audit(actorUserId, "CREATE_CUSTOMER", "customers", id, ip);
        return new CreateCustomerResponse(id, "Đã thêm khách hàng " + name + " thành công.");
    }

    @Transactional
    public UpdateCreditLimitResponse updateCreditLimit(Long adminUserId, Long customerId, long limit, String ip) {
        if (limit < 0) {
            throw new IllegalArgumentException("Hạn mức không được âm.");
        }
        Customer customer = customerJpaRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy khách hàng."));
        customer.setCreditLimit(limit);
        customerJpaRepository.save(customer);

        identityApi.audit(adminUserId, "UPDATE_CREDIT_LIMIT", "customers", customerId, ip);
        return new UpdateCreditLimitResponse(customerId, limit, "Đã cập nhật hạn mức nợ thành công.");
    }

    @Transactional(readOnly = true)
    public CustomerPortalResponse portalFor(UserPrincipal principal) {
        Optional<PortalProfileResponse> profileOpt = "CUSTOMER".equals(principal.roleCode())
                ? customerRepository.findPortalProfileForCustomerUser(principal.userId())
                : customerRepository.findFirstLinkedPortalProfile();

        PortalProfileResponse baseProfile = profileOpt
                .orElseThrow(() -> new IllegalArgumentException("Tài khoản chưa được liên kết với hồ sơ khách hàng."));

        Long customerId = baseProfile.customerId();
        BigDecimal totalPurchased = customerRepository.sumCustomerDebtPurchases(customerId);
        PortalProfileResponse profile = baseProfile.withTotalPurchased(totalPurchased);

        List<PortalOrderResponse> orders = customerRepository.listCustomerOrders(customerId);
        List<PortalRepaymentResponse> repayments = customerRepository.listCustomerRepayments(customerId);
        return new CustomerPortalResponse(profile, orders, repayments);
    }
}
