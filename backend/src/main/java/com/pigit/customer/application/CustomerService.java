package com.pigit.customer.application;

import com.pigit.customer.infrastructure.CustomerRepository;
import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final IdentityApi identityApi;

    public CustomerService(CustomerRepository customerRepository, IdentityApi identityApi) {
        this.customerRepository = customerRepository;
        this.identityApi = identityApi;
    }

    public List<Map<String, Object>> listCustomers() {
        return customerRepository.listActiveWithBalances();
    }

    public Map<String, Object> createCustomer(
            Long actorUserId,
            String name,
            String phone,
            String address,
            long creditLimit,
            String tier,
            String note,
            String ip
    ) {
        if (name.isEmpty() || phone.isEmpty() || address.isEmpty()) {
            throw new IllegalArgumentException("Tên, số điện thoại và địa chỉ khách hàng là bắt buộc.");
        }
        Long id = customerRepository.insertCustomer(name, phone, address, creditLimit, tier, note);
        identityApi.audit(actorUserId, "CREATE_CUSTOMER", "customers", id, ip);
        return Map.of("customerId", id, "message", "Đã thêm khách hàng " + name + " thành công.");
    }

    public Map<String, Object> updateCreditLimit(Long adminUserId, Long customerId, long limit, String ip) {
        if (limit < 0) {
            throw new IllegalArgumentException("Hạn mức không được âm.");
        }
        customerRepository.updateCreditLimit(customerId, limit);
        identityApi.audit(adminUserId, "UPDATE_CREDIT_LIMIT", "customers", customerId, ip);
        return Map.of("customerId", customerId, "creditLimit", limit, "message", "Đã cập nhật hạn mức nợ thành công.");
    }

    public Map<String, Object> portalFor(UserPrincipal principal) {
        List<Map<String, Object>> custRows = "CUSTOMER".equals(principal.roleCode())
                ? customerRepository.findPortalProfileForCustomerUser(principal.userId())
                : customerRepository.findFirstLinkedPortalProfile();

        if (custRows.isEmpty()) {
            throw new IllegalArgumentException("Tài khoản chưa được liên kết với hồ sơ khách hàng.");
        }

        Map<String, Object> profile = custRows.get(0);
        Long customerId = ((Number) profile.get("customer_id")).longValue();
        profile.put("total_purchased", customerRepository.sumCustomerDebtPurchases(customerId));

        List<Map<String, Object>> orders = customerRepository.listCustomerOrders(customerId);
        List<Map<String, Object>> repayments = customerRepository.listCustomerRepayments(customerId);
        return Map.of("profile", profile, "orders", orders, "repayments", repayments);
    }
}