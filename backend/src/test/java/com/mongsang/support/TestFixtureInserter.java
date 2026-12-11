package com.mongsang.support;

import java.sql.PreparedStatement;
import java.sql.Statement;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

/**
 * 테스트에 필요한 행을 간단히 넣는 도우미. 운영 코드가 아닌 테스트 준비용이라 JdbcTemplate을 직접 쓴다.
 *
 * <p>도메인 테이블이 생기면 그 테이블용 메서드를 여기에 추가한다. 예를 들어 회원 테이블이 생기면:
 *
 * <pre>{@code
 * public long insertMember(String nickname) {
 *     return insertAndGetId(
 *             "INSERT INTO member (email, nickname, created_at) VALUES (?, ?, NOW())",
 *             nickname + "@test.com",
 *             nickname);
 * }
 * }</pre>
 *
 * <p>UNIQUE 컬럼(email, nickname 등)은 다른 테스트가 남긴 데이터와 겹치지 않도록 뒤에 UUID 일부를 붙여 만든다.
 */
public class TestFixtureInserter {

    private final JdbcTemplate jdbcTemplate;

    public TestFixtureInserter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** INSERT 문을 실행하고 AUTO_INCREMENT로 만들어진 id를 돌려준다. */
    public long insertAndGetId(String sql, Object... args) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                connection -> {
                    PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                    for (int i = 0; i < args.length; i++) {
                        statement.setObject(i + 1, args[i]);
                    }
                    return statement;
                },
                keyHolder);
        return keyHolder.getKey().longValue();
    }
}
