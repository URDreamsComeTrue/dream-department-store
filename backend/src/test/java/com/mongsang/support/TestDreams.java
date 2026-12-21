package com.mongsang.support;

import com.mongsang.dream.domain.Dream;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Objects;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

/** 테스트용 보관 꿈과 방울을 DB에 바로 넣는다. 회원은 {@link TestMembers}로 먼저 넣어 둔다. */
public final class TestDreams {

    private TestDreams() {}

    /** 보관 중(KEPT)인 길몽 하나. 기운은 "인연" */
    public static long insertKept(JdbcTemplate jdbcTemplate, long memberId, String content) {
        return insert(jdbcTemplate, memberId, content, "GOOD", "KEPT");
    }

    public static long insert(JdbcTemplate jdbcTemplate, long memberId, String content, String fortune, String status) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                connection -> {
                    PreparedStatement ps = connection.prepareStatement(
                            "INSERT INTO dream (member_id, content, content_hash, fortune, tag, mood, reading, ai_model,"
                                    + " status, created_at, updated_at)"
                                    + " VALUES (?, ?, ?, ?, '인연', '설렘', '좋은 꿈이에요.', 'test', ?, NOW(6), NOW(6))",
                            Statement.RETURN_GENERATED_KEYS);
                    ps.setLong(1, memberId);
                    ps.setString(2, content);
                    ps.setString(3, Dream.hashOf(content));
                    ps.setString(4, fortune);
                    ps.setString(5, status);
                    return ps;
                },
                keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    /** 꿈을 진열 중(SEALED)으로 바꾸고 진열 중인 방울을 만든다. @return 방울 id */
    public static long insertOnSaleBubble(JdbcTemplate jdbcTemplate, long sellerId, String content) {
        long dreamId = insert(jdbcTemplate, sellerId, content, "GOOD", "SEALED");
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                connection -> {
                    PreparedStatement ps = connection.prepareStatement(
                            "INSERT INTO bubble (dream_id, seller_id, tag, mood, price, message_to_buyer, status,"
                                    + " created_at) VALUES (?, ?, '인연', '설렘', 30, '좋은 날 되세요', 'ON_SALE', NOW(6))",
                            Statement.RETURN_GENERATED_KEYS);
                    ps.setLong(1, dreamId);
                    ps.setLong(2, sellerId);
                    return ps;
                },
                keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }
}
