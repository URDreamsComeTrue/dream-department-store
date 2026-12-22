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
                            "INSERT INTO dream (member_id, content, content_hash, fortune, tag, mood, reading, ai_model, score,"
                                    + " status, created_at, updated_at)"
                                    + " VALUES (?, ?, ?, ?, '인연', '설렘', '좋은 꿈이에요.', 'test', 85, ?, NOW(6), NOW(6))",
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

    /**
     * 판매자가 맡긴 꿈을 구매자가 데려간 상태를 만든다. (별빛은 움직이지 않는다)
     *
     * @param status purchase 상태 (KEPT, APPLIED, STAR)
     * @return purchase id
     */
    public static long insertPurchase(
            JdbcTemplate jdbcTemplate, long buyerId, long sellerId, String content, boolean opened, String status) {
        long bubbleId = insertOnSaleBubble(jdbcTemplate, sellerId, content);
        jdbcTemplate.update(
                "UPDATE bubble SET status = 'SOLD', buyer_id = ?, sold_at = NOW(6) WHERE id = ?", buyerId, bubbleId);
        jdbcTemplate.update(
                "UPDATE dream SET status = 'GIVEN' WHERE id = (SELECT dream_id FROM bubble WHERE id = ?)", bubbleId);
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                connection -> {
                    PreparedStatement ps = connection.prepareStatement(
                            "INSERT INTO purchase (bubble_id, buyer_id, seller_id, paid_amount, buyer_note, status,"
                                    + " purchased_at, opened_at) VALUES (?, ?, ?, 30, '면접', ?, NOW(6), "
                                    + (opened ? "NOW(6)" : "NULL")
                                    + ")",
                            Statement.RETURN_GENERATED_KEYS);
                    ps.setLong(1, bubbleId);
                    ps.setLong(2, buyerId);
                    ps.setLong(3, sellerId);
                    ps.setString(4, status);
                    return ps;
                },
                keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }
}
