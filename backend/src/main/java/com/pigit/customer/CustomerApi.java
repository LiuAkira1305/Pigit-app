package com.pigit.customer;

import java.util.Optional;

public interface CustomerApi {

    Optional<Long> findIdByUserId(Long userId);

    boolean exists(Long customerId);
}