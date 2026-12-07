package com.pigit.customer.application;

import com.pigit.customer.CustomerApi;
import com.pigit.customer.infrastructure.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class CustomerApiImpl implements CustomerApi {

    private final CustomerRepository customerRepository;

    public CustomerApiImpl(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    public Optional<Long> findIdByUserId(Long userId) {
        return customerRepository.findIdByUserId(userId);
    }

    @Override
    public boolean exists(Long customerId) {
        return customerRepository.exists(customerId);
    }
}