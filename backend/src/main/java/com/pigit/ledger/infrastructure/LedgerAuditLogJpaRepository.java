package com.pigit.ledger.infrastructure;

import com.pigit.ledger.domain.LedgerAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LedgerAuditLogJpaRepository extends JpaRepository<LedgerAuditLog, Long> {
}
