package com.mongsang;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 애플리케이션이 실제 MySQL(Testcontainers)과 함께 뜨는지 확인하는 기본 테스트.
 *
 * <p>도메인 코드가 하나도 없어도 schema.sql 실행, MyBatis 설정, 테스트 도우미(IntegrationTest, MysqlTestContainer)가 깨지지
 * 않았는지 CI에서 매번 검사한다.
 */
@IntegrationTest
class MongsangApplicationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("애플리케이션 컨텍스트가 뜨고 DB에 연결된다")
    void contextLoads() {
        // when
        Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);

        // then
        assertThat(one).isEqualTo(1);
    }
}
