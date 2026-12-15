package com.pigit.ledger.infrastructure;

import com.pigit.ledger.domain.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Sole write repository for {@code main_ledgers}.
 * Enforced by {@code LedgerPostingArchTest}: ONLY {@code LedgerPostingService} may depend on this repository.
 */
public interface MainLedgerWriteRepository extends JpaRepository<LedgerEntry, Long> {
}
