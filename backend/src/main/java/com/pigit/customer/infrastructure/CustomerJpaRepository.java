package com.pigit.customer.infrastructure;

import com.pigit.customer.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomerJpaRepository extends JpaRepository<Customer, Long> {

    @Query("SELECT c.customerId FROM Customer c WHERE c.userId = :userId")
    Optional<Long> findIdByUserId(@Param("userId") Long userId);

    boolean existsByCustomerIdAndIsActiveTrue(Long customerId);
}
