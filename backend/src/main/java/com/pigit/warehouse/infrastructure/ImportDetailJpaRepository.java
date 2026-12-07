package com.pigit.warehouse.infrastructure;

import com.pigit.warehouse.domain.ImportDetail;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportDetailJpaRepository extends JpaRepository<ImportDetail, Long> {
}
