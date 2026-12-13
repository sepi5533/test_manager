package com.example.vacct.notify;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcAuditWriter implements AuditWriter {

    private final JdbcTemplate jdbcTemplate;

    public JdbcAuditWriter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void write(String action, String key) {
        jdbcTemplate.update("INSERT INTO TB_AUDIT (ACTION, TARGET) VALUES (?, ?)", action, key);
    }
}
