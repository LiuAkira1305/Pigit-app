package com.pigit.shipping.infrastructure;

import com.pigit.shipping.domain.Trip;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripJpaRepository extends JpaRepository<Trip, Long> {
}
