package com.farm.management.service;

import com.farm.management.dto.request.CreateCustomerRequest;
import com.farm.management.dto.request.UpdateCreditLimitRequest;
import com.farm.management.dto.response.CustomerActionResponse;
import com.farm.management.dto.response.CustomerResponse;
import com.farm.management.security.UserPrincipal;

import java.util.List;

public interface CustomerService {
    List<CustomerResponse> listCustomers();

    CustomerActionResponse createCustomer(UserPrincipal principal, CreateCustomerRequest request, String ipAddress);

    CustomerActionResponse updateCreditLimit(UserPrincipal admin, Long id, UpdateCreditLimitRequest request, String ipAddress);
}
