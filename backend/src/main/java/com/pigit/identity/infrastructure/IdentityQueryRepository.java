package com.pigit.identity.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class IdentityQueryRepository {

    private final JdbcTemplate jdbc;

    public IdentityQueryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean isDatabaseConnected() {
        Integer ok = jdbc.queryForObject("SELECT 1", Integer.class);
        return ok != null && ok == 1;
    }
}
