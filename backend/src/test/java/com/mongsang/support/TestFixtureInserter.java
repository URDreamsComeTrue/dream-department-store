package com.mongsang.support;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

/** 테스트에 필요한 행을 간단히 넣는 도우미. 운영 코드가 아닌 테스트 준비용이라 JdbcTemplate을 직접 쓴다. */
public class TestFixtureInserter {

    private final JdbcTemplate jdbcTemplate;

    public TestFixtureInserter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 회원과 지갑을 함께 만들고 회원 id를 돌려준다.
     *
     * <p>email, nickname은 UNIQUE라서, 다른 테스트가 남긴 데이터와 겹치지 않도록 뒤에 임의 문자열을 붙인다.
     */
    public long insertMemberWithWallet(String name, int balance) {
        String nickname = name + "_" + UUID.randomUUID().toString().substring(0, 8);
        long memberId = insertAndGetId(
                "INSERT INTO member (email, password_hash, nickname, created_at) VALUES (?, 'hash', ?, NOW())",
                nickname + "@test.com",
                nickname);
        jdbcTemplate.update(
                "INSERT INTO wallet (member_id, balance, updated_at) VALUES (?, ?, NOW())", memberId, balance);
        return memberId;
    }

    /** 판매 중인 꿈 방울을 만들고 방울 id를 돌려준다. */
    public long insertBubbleOnSale(long sellerId, int price) {
        long dreamId = insertAndGetId(
                "INSERT INTO dream (member_id, content, fortune, status, created_at)"
                        + " VALUES (?, '하늘을 나는 꿈', 'GOOD', 'SEALED', NOW())",
                sellerId);
        return insertAndGetId(
                "INSERT INTO bubble (dream_id, seller_id, tag, color, price, status, created_at)"
                        + " VALUES (?, ?, '큰 행운', 'GOLD', ?, 'ON_SALE', NOW())",
                dreamId,
                sellerId,
                price);
    }

    public int balanceOf(long memberId) {
        return jdbcTemplate.queryForObject("SELECT balance FROM wallet WHERE member_id = ?", Integer.class, memberId);
    }

    private long insertAndGetId(String sql, Object... args) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                connection -> {
                    var statement = connection.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS);
                    for (int i = 0; i < args.length; i++) {
                        statement.setObject(i + 1, args[i]);
                    }
                    return statement;
                },
                keyHolder);
        return keyHolder.getKey().longValue();
    }
}
