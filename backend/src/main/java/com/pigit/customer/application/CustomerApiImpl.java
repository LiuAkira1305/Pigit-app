package com.pigit.customer.application;

import com.pigit.customer.CustomerApi;
import com.pigit.customer.infrastructure.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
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

    @Override
    public Optional<CustomerView> findById(Long customerId) {
        return customerRepository.findById(customerId).map(CustomerApiImpl::toView);
    }

    @Override
    public List<CustomerView> listActive() {
        return customerRepository.listActiveBasic().stream()
                .map(CustomerApiImpl::toView)
                .toList();
    }

    @Override
    public long countActive() {
        return customerRepository.countActive();
    }

    private static CustomerView toView(Map<String, Object> row) {
        Object active = row.get("is_active");
        boolean ok = active instanceof Boolean b ? b : active != null && ((Number) active).intValue() == 1;
        return new CustomerView(
                ((Number) row.get("customer_id")).longValue(),
                (String) row.get("full_name"),
                (String) row.get("phone"),
                (String) row.get("address_text"),
                row.get("user_id") != null ? ((Number) row.get("user_id")).longValue() : null,
                (String) row.get("tier"),
                ok,
                (String) row.get("note")
        );
    }
}
