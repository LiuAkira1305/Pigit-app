package com.pigit.farm.infrastructure;

import com.pigit.farm.domain.Pen;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PenJpaRepository extends JpaRepository<Pen, Long> {
}
