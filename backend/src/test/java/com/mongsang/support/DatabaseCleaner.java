package com.mongsang.support;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 통합 테스트 사이에 남은 데이터를 지운다. 외래 키 순서를 신경 쓰지 않도록 잠시 FK 검사를 끈다.
 *
 * <p>지울 테이블 목록을 코드에 적어 두지 않고, 현재 DB에 있는 테이블을 information_schema에서 읽어 온다. 그래서
 * schema.sql에 테이블을 추가해도 여기는 고칠 필요가 없다.
 */
public class DatabaseCleaner {

    private static final String FIND_TABLES_SQL = "SELECT table_name FROM information_schema.tables"
            + " WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'";

    private final JdbcTemplate jdbcTemplate;

    public DatabaseCleaner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void clean() {
        List<String> tables = jdbcTemplate.queryForList(FIND_TABLES_SQL, String.class);
        jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 0");
        try {
            // 테이블 이름은 사용자 입력이 아니라 DB가 돌려준 값이다. 백틱으로 감싸 예약어와 겹쳐도 동작하게 한다.
            tables.forEach(table -> jdbcTemplate.execute("TRUNCATE TABLE `" + table + "`"));
        } finally {
            jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }
}
