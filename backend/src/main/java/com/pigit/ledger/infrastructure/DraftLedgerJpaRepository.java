package com.pigit.ledger.infrastructure;

import com.pigit.ledger.domain.DraftLedger;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DraftLedgerJpaRepository extends JpaRepository<DraftLedger, Long> {
}
