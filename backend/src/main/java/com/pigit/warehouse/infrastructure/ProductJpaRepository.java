package com.pigit.warehouse.infrastructure;

import com.pigit.warehouse.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductJpaRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByProductIdAndActiveTrue(Long productId);

    boolean existsByProductCodeIgnoreCase(String productCode);

    boolean existsByCategoryIdAndActiveTrue(Long categoryId);

    boolean existsBySupplierIdAndActiveTrue(Long supplierId);
}
