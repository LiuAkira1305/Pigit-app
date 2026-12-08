package com.pigit.sales.infrastructure;

import com.pigit.sales.domain.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderJpaRepository extends JpaRepository<Order, Long> {
}
