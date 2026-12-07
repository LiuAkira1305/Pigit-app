package com.pigit.farm.infrastructure;

import com.pigit.farm.domain.PigSale;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PigSaleJpaRepository extends JpaRepository<PigSale, Long> {
}
