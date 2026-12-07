package com.pigit.hr.infrastructure;

import com.pigit.hr.domain.Payroll;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollJpaRepository extends JpaRepository<Payroll, Long> {
}
