package com.pigit.ledger.infrastructure;

import com.pigit.ledger.domain.DraftEntry;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DraftLedgerJpaRepository extends JpaRepository<DraftEntry, Long> {

    /**
     * Acquires a row-level lock (SELECT ... FOR UPDATE) to prevent duplicate draft processing.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DraftEntry d WHERE d.draftId = :id")
    Optional<DraftEntry> findByIdForUpdate(@Param("id") Long id);
}
