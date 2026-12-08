package com.pigit.shipping.infrastructure;

import com.pigit.shipping.domain.TripStop;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripStopJpaRepository extends JpaRepository<TripStop, Long> {
}
