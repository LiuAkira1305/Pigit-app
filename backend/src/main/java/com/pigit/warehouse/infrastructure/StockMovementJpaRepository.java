package com.pigit.warehouse.infrastructure;

import com.pigit.warehouse.domain.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementJpaRepository extends JpaRepository<StockMovement, Long> {
}
