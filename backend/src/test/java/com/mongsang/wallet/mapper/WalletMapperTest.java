package com.mongsang.wallet.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.support.MapperTest;
import com.mongsang.support.TestFixtureInserter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@MapperTest
class WalletMapperTest {

    @Autowired
    private WalletMapper walletMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private TestFixtureInserter fixture;

    @BeforeEach
    void setUp() {
        fixture = new TestFixtureInserter(jdbcTemplate);
    }

    @Test
    @DisplayName("잔액이 충분하면 차감하고 1행이 바뀐다")
    void decreaseWhenEnough() {
        // given
        long memberId = fixture.insertMemberWithWallet("luna", 30);

        // when
        int updated = walletMapper.decreaseBalanceIfEnough(memberId, 30);

        // then
        assertThat(updated).isEqualTo(1);
        assertThat(walletMapper.findBalance(memberId)).contains(0);
    }

    @Test
    @DisplayName("잔액이 부족하면 차감하지 않고 0행이 바뀐다")
    void doNotDecreaseWhenInsufficient() {
        // given
        long memberId = fixture.insertMemberWithWallet("luna", 29);

        // when
        int updated = walletMapper.decreaseBalanceIfEnough(memberId, 30);

        // then
        assertThat(updated).isZero();
        assertThat(walletMapper.findBalance(memberId)).contains(29);
    }

    @Test
    @DisplayName("지갑이 없는 회원은 빈 Optional을 돌려준다")
    void findBalanceOfUnknownMember() {
        assertThat(walletMapper.findBalance(999_999L)).isEmpty();
    }
}
