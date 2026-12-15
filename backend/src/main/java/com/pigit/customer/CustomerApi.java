package com.pigit.customer;

import java.util.List;
import java.util.Optional;

public interface CustomerApi {

    Optional<Long> findIdByUserId(Long userId);

    boolean exists(Long customerId);

    Optional<CustomerView> findById(Long customerId);

    List<CustomerView> listActive();

    long countActive();

    record CustomerView(
            Long customerId,
            String fullName,
            String phone,
            String address,
            Long userId,
            String tier,
            boolean active,
            String note
    ) {
    }
}
