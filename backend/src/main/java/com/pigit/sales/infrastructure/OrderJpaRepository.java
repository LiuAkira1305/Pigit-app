package com.pigit.sales.infrastructure;

import com.pigit.sales.domain.Order;
import com.pigit.sales.domain.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderJpaRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = "details")
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.orderId = :orderId")
    Optional<Order> findByIdForUpdate(@Param("orderId") Long orderId);

    @EntityGraph(attributePaths = "details")
    @Query("SELECT o FROM Order o WHERE o.orderId = :orderId")
    Optional<Order> findByIdWithDetails(@Param("orderId") Long orderId);

    @EntityGraph(attributePaths = "details")
    Page<Order> findByCustomerIdOrderByOrderIdDesc(Long customerId, Pageable pageable);

    @EntityGraph(attributePaths = "details")
    Page<Order> findByCustomerIdAndOrderStatusOrderByOrderIdDesc(
            Long customerId,
            OrderStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "details")
    Page<Order> findByOrderStatusOrderByOrderIdDesc(OrderStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "details")
    Page<Order> findAllByOrderByOrderIdDesc(Pageable pageable);

    /** Internal/shipping reads — bounded by status filter, still join-fetch details once. */
    @EntityGraph(attributePaths = "details")
    List<Order> findByOrderStatusInOrderByOrderIdDesc(List<OrderStatus> statuses);

    @EntityGraph(attributePaths = "details")
    List<Order> findByCustomerIdOrderByOrderIdDesc(Long customerId);
}
