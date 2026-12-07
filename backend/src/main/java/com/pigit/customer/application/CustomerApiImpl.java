package com.pigit.customer.application;

import com.pigit.customer.CustomerApi;
import com.pigit.customer.infrastructure.CustomerJpaRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class CustomerApiImpl implements CustomerApi {

    private final CustomerJpaRepository customerJpaRepository;

    public CustomerApiImpl(CustomerJpaRepository customerJpaRepository) {
        this.customerJpaRepository = customerJpaRepository;
    }

    @Override
    public Optional<Long> findIdByUserId(Long userId) {
        return customerJpaRepository.findIdByUserId(userId);
    }

    @Override
    public boolean exists(Long customerId) {
        return customerJpaRepository.existsByCustomerIdAndIsActiveTrue(customerId);
    }
}
