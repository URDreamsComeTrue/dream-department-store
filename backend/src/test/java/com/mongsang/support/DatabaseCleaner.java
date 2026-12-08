package com.mongsang.support;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

/** 통합 테스트 사이에 남은 데이터를 지운다. 외래 키 순서를 신경 쓰지 않도록 잠시 FK 검사를 끈다. */
public class DatabaseCleaner {

    private static final List<String> TABLES =
            List.of("review", "purchase", "bubble", "dream", "attendance", "starlight_history", "wallet", "member");

    private final JdbcTemplate jdbcTemplate;

    public DatabaseCleaner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void clean() {
        jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 0");
        try {
            TABLES.forEach(table -> jdbcTemplate.execute("TRUNCATE TABLE " + table));
        } finally {
            jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }
}
