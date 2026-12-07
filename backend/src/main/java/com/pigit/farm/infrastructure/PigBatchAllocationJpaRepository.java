package com.pigit.farm.infrastructure;

import com.pigit.farm.domain.PigBatchAllocation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PigBatchAllocationJpaRepository extends JpaRepository<PigBatchAllocation, Long> {
}
