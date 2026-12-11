package com.mongsang;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.support.DatabaseCleaner;
import com.mongsang.support.IntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 애플리케이션이 실제 MySQL(Testcontainers)과 함께 뜨는지 확인하는 기본 테스트.
 *
 * <p>도메인 코드가 하나도 없어도 schema.sql 실행, MyBatis 설정, 테스트 도우미(IntegrationTest, DatabaseCleaner)가 깨지지
 * 않았는지 CI에서 매번 검사한다.
 */
@IntegrationTest
class MongsangApplicationTest {

    private static final String TEMP_TABLE = "cleaner_check";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void dropTempTable() {
        jdbcTemplate.execute("DROP TABLE IF EXISTS " + TEMP_TABLE);
    }

    @Test
    @DisplayName("애플리케이션 컨텍스트가 뜨고 DB에 연결된다")
    void contextLoads() {
        // when
        Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);

        // then
        assertThat(one).isEqualTo(1);
    }

    @Test
    @DisplayName("DatabaseCleaner는 DB에 있는 테이블의 데이터를 모두 지운다")
    void databaseCleanerTruncatesAllTables() {
        // given
        jdbcTemplate.execute("CREATE TABLE " + TEMP_TABLE + " (id BIGINT NOT NULL AUTO_INCREMENT, PRIMARY KEY (id))");
        jdbcTemplate.update("INSERT INTO " + TEMP_TABLE + " VALUES (NULL)");

        // when
        new DatabaseCleaner(jdbcTemplate).clean();

        // then
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + TEMP_TABLE, Integer.class);
        assertThat(count).isZero();
    }
}
