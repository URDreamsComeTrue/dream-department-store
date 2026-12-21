package com.mongsang.support;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 테스트용 회원과 지갑을 DB에 바로 넣는다.
 *
 * <p>dream, wallet 같은 테이블은 member를 FK로 참조하므로, 테스트에서 쓰는 회원 ID가 member 테이블에 먼저 있어야 한다.
 */
public final class TestMembers {

    private TestMembers() {}

    /** id를 정해서 회원과 잔액 balance인 지갑을 만든다. */
    public static void insert(JdbcTemplate jdbcTemplate, long id, int balance) {
        jdbcTemplate.update(
                "INSERT INTO member (id, login_id, email, password_hash, nickname, created_at)"
                        + " VALUES (?, ?, ?, NULL, ?, NOW(6))",
                id,
                "member" + id,
                "member" + id + "@test.com",
                "회원" + id);
        jdbcTemplate.update("INSERT INTO wallet (member_id, balance, updated_at) VALUES (?, ?, NOW(6))", id, balance);
    }

    /** 잔액 0인 회원들을 만든다. */
    public static void insert(JdbcTemplate jdbcTemplate, long... ids) {
        for (long id : ids) {
            insert(jdbcTemplate, id, 0);
        }
    }

    public static int balanceOf(JdbcTemplate jdbcTemplate, long id) {
        Integer balance =
                jdbcTemplate.queryForObject("SELECT balance FROM wallet WHERE member_id = ?", Integer.class, id);
        return balance == null ? 0 : balance;
    }
}
