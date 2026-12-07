package com.pigit.farm.infrastructure;

import com.pigit.farm.domain.PigDeath;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PigDeathJpaRepository extends JpaRepository<PigDeath, Long> {
}
