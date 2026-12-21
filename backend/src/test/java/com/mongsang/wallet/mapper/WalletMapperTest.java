package com.mongsang.wallet.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongsang.support.MapperTest;
import com.mongsang.support.TestMembers;
import com.mongsang.wallet.domain.StarlightHistory;
import com.mongsang.wallet.domain.StarlightReason;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

@MapperTest
class WalletMapperTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);

    @Autowired
    private WalletMapper walletMapper;

    @Autowired
    private StarlightHistoryMapper starlightHistoryMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestMembers.insert(jdbcTemplate, 1L, 50);
        TestMembers.insert(jdbcTemplate, 2L, 0);
    }

    @Test
    @DisplayName("잔액이 충분할 때만 줄고, 모자라면 0행이 바뀌어 잔액이 그대로다")
    void decreaseIfEnough() {
        assertThat(walletMapper.decreaseIfEnough(1L, 30, NOW)).isEqualTo(1);
        assertThat(walletMapper.decreaseIfEnough(1L, 30, NOW)).isZero();
        assertThat(walletMapper.findBalance(1L)).contains(20);
    }

    @Test
    @DisplayName("잔액을 늘리고, 없는 지갑은 0행이다")
    void increase() {
        assertThat(walletMapper.increase(2L, 10, NOW)).isEqualTo(1);
        assertThat(walletMapper.increase(99L, 10, NOW)).isZero();
        assertThat(walletMapper.findBalance(2L)).contains(10);
        assertThat(walletMapper.findBalance(99L)).isEmpty();
    }

    @Test
    @DisplayName("여러 지갑을 member_id 순서로 잠그고, 없는 지갑은 빠진다")
    void lockInOrder() {
        assertThat(walletMapper.lockInOrder(List.of(2L, 1L, 99L))).containsExactly(1L, 2L);
    }

    @Test
    @DisplayName("내역은 최신순으로 원하는 개수만 읽고, 남의 내역은 섞이지 않는다")
    void historyRecent() {
        // given
        starlightHistoryMapper.insert(new StarlightHistory(null, 1L, 10, StarlightReason.ATTENDANCE, "출석", null, NOW));
        starlightHistoryMapper.insert(
                new StarlightHistory(null, 1L, -30, StarlightReason.PURCHASE, "꿈값 · 인연 방울", 3L, NOW));
        starlightHistoryMapper.insert(
                new StarlightHistory(null, 1L, 5, StarlightReason.STAR_CATCHER, "별빛 잡기", null, NOW));
        starlightHistoryMapper.insert(new StarlightHistory(null, 2L, 10, StarlightReason.ATTENDANCE, "출석", null, NOW));

        // when
        List<StarlightHistory> recent = starlightHistoryMapper.findRecent(1L, 2);

        // then
        assertThat(recent)
                .extracting(StarlightHistory::reason)
                .containsExactly(StarlightReason.STAR_CATCHER, StarlightReason.PURCHASE);
        assertThat(recent.get(1).amount()).isEqualTo(-30);
        assertThat(recent.get(1).referenceId()).isEqualTo(3L);
        assertThat(recent.get(1).createdAt()).isEqualTo(NOW);
    }

    @Test
    @DisplayName("DB CHECK 제약이 잔액 음수를 마지막으로 막는다")
    void balanceCheckConstraint() {
        assertThatThrownBy(() -> jdbcTemplate.update("UPDATE wallet SET balance = -1 WHERE member_id = 1"))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("ck_wallet_balance");
    }
}
