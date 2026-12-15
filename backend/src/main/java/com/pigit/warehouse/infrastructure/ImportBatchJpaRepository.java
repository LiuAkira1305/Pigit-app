package com.pigit.warehouse.infrastructure;

import com.pigit.warehouse.domain.ImportBatch;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportBatchJpaRepository extends JpaRepository<ImportBatch, Long> {
}
