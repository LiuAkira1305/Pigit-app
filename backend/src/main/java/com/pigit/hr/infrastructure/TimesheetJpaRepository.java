package com.pigit.hr.infrastructure;

import com.pigit.hr.domain.Timesheet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface TimesheetJpaRepository extends JpaRepository<Timesheet, Long> {

    Optional<Timesheet> findByUserIdAndWorkDate(Long userId, LocalDate workDate);
}
