package com.pigit.warehouse.infrastructure;

import com.pigit.warehouse.domain.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupplierJpaRepository extends JpaRepository<Supplier, Long> {

    List<Supplier> findAllByOrderBySupplierIdAsc();

    boolean existsBySupplierNameIgnoreCase(String supplierName);
}
