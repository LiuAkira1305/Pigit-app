package com.farm.management.service.impl;

import com.farm.management.dto.request.CreateCustomerRequest;
import com.farm.management.dto.request.UpdateCreditLimitRequest;
import com.farm.management.dto.response.CustomerActionResponse;
import com.farm.management.dto.response.CustomerResponse;
import com.farm.management.exception.ResourceNotFoundException;
import com.farm.management.repository.CustomerJdbcRepository;
import com.farm.management.security.UserPrincipal;
import com.farm.management.service.AuditService;
import com.farm.management.service.CustomerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

import java.util.List;

@Service 
@RequiredArgsConstructor 
public class CustomerServiceImpl implements CustomerService{
    private final CustomerJdbcRepository customerJdbcRepository;
    private final AuditService auditService;

    @Override
    @Transactional(readOnly = true)
    public List<CustomerResponse> listCustomers() {
        return customerJdbcRepository.findAllActiveCustomers();
    }

    @Override
    @Transactional
    public CustomerActionResponse createCustomer(
            UserPrincipal principal,
            CreateCustomerRequest request,
            String ipAddress
    ) {
        Long id = customerJdbcRepository.insertCustomer(request);
        auditService.log(principal.userId(), "CREATE_CUSTOMER", "customers", id, ipAddress);

        return CustomerActionResponse.builder()
                .customerId(id)
                .message("Đã thêm khách hàng " + request.getName().trim() + " thành công.")
                .build();
    }

    @Override
    @Transactional
    public CustomerActionResponse updateCreditLimit(
            UserPrincipal admin,
            Long id,
            UpdateCreditLimitRequest request,
            String ipAddress
    ) {
        long limit = request.getCreditLimit();
        int updated = customerJdbcRepository.updateCreditLimit(id, limit);
        if (updated == 0) {
            throw new ResourceNotFoundException("Khách hàng", "customerId", id);
        }

        auditService.log(admin.userId(), "UPDATE_CREDIT_LIMIT", "customers", id, ipAddress);

        return CustomerActionResponse.builder()
                .customerId(id)
                .creditLimit(limit)
                .message("Đã cập nhật hạn mức nợ thành công.")
                .build();
    }
}
