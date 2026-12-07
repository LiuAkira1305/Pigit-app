package com.pigit.farm.infrastructure;

import com.pigit.farm.domain.PigHealthReport;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PigHealthReportJpaRepository extends JpaRepository<PigHealthReport, Long> {
}
