package com.pigit.warehouse.infrastructure;

import com.pigit.warehouse.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductJpaRepository extends JpaRepository<Product, Long> {
}
