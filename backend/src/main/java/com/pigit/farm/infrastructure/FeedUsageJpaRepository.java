package com.pigit.farm.infrastructure;

import com.pigit.farm.domain.FeedUsage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedUsageJpaRepository extends JpaRepository<FeedUsage, Long> {
}
