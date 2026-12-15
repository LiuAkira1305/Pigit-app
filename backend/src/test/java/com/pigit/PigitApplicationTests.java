package com.pigit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class PigitApplicationTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void contextLoadsWithFlywayAndTriggersEnforceLedgerImmutability() {
        Integer flywayCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 1", Integer.class);
        assertThat(flywayCount).isGreaterThanOrEqualTo(4);

        Integer triggerCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TRIGGERS WHERE TRIGGER_SCHEMA = DATABASE()", Integer.class);
        assertThat(triggerCount).isEqualTo(10);

        // Verify Layer 2 defense (MySQL trigger SQLSTATE 45000) blocks UPDATE/DELETE on main_ledgers
        Long ledgerId = jdbc.queryForObject("SELECT ledger_id FROM main_ledgers LIMIT 1", Long.class);
        assertThat(ledgerId).isNotNull();
        assertThatThrownBy(() -> jdbc.update("UPDATE main_ledgers SET amount = 1 WHERE ledger_id = ?", ledgerId))
                .hasMessageContaining("main_ledgers is append-only");
        assertThatThrownBy(() -> jdbc.update("DELETE FROM main_ledgers WHERE ledger_id = ?", ledgerId))
                .hasMessageContaining("main_ledgers is append-only");
    }
}
