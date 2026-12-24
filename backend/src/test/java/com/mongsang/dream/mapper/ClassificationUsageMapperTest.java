package com.mongsang.dream.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongsang.dream.domain.ClassificationSubject;
import com.mongsang.dream.domain.ClassificationUsage;
import com.mongsang.support.MapperTest;
import com.mongsang.support.TestMembers;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

@MapperTest
class ClassificationUsageMapperTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 21);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);

    @Autowired
    private ClassificationUsageMapper classificationUsageMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestMembers.insert(jdbcTemplate, 1L);
    }

    @Test
    @DisplayName("기록을 넣으면 id가 채워지고, 날짜별, IP별 비회원 기록만 셀 수 있다")
    void insertAndCount() {
        // given
        ClassificationUsage first = usage(DAY, ClassificationSubject.member(1L), "10.0.0.1");
        ClassificationUsage second = usage(DAY, ClassificationSubject.guest("g-1"), "10.0.0.1");
        ClassificationUsage otherIp = usage(DAY, ClassificationSubject.guest("g-2"), "10.0.0.2");
        ClassificationUsage otherDay = usage(DAY.minusDays(1), ClassificationSubject.member(1L), "10.0.0.1");

        // when
        classificationUsageMapper.insert(first);
        classificationUsageMapper.insert(second);
        classificationUsageMapper.insert(otherIp);
        classificationUsageMapper.insert(otherDay);

        // then
        assertThat(first.getId()).isNotNull();
        assertThat(classificationUsageMapper.countGuestsByDateAndClientIp(DAY, "10.0.0.1"))
                .isEqualTo(1);
        assertThat(classificationUsageMapper.countByDate(DAY)).isEqualTo(3);
    }

    @Test
    @DisplayName("같은 날 같은 사람의 같은 칸(slot) 기록은 DB가 거절한다")
    void duplicateSameDay() {
        // given
        classificationUsageMapper.insert(usage(DAY, ClassificationSubject.guest("g-1"), "10.0.0.1"));

        // when, then
        assertThatThrownBy(() ->
                        classificationUsageMapper.insert(usage(DAY, ClassificationSubject.guest("g-1"), "10.0.0.9")))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("같은 날 같은 사람이라도 다른 칸이면 들어가고, 사람별로 셀 수 있다")
    void otherSlotSameDay() {
        // given
        ClassificationSubject guest = ClassificationSubject.guest("g-1");

        // when
        classificationUsageMapper.insert(new ClassificationUsage(DAY, guest, 1, "10.0.0.1", NOW));
        classificationUsageMapper.insert(new ClassificationUsage(DAY, guest, 2, "10.0.0.1", NOW));
        classificationUsageMapper.insert(usage(DAY, ClassificationSubject.guest("g-2"), "10.0.0.1"));

        // then
        assertThat(classificationUsageMapper.countByDateAndSubject(DAY, guest.key()))
                .isEqualTo(2);
    }

    @Test
    @DisplayName("회원 1번과 비회원 쿠키 '1'은 서로 다른 사람으로 센다")
    void memberAndGuestKeysDoNotCollide() {
        // when
        classificationUsageMapper.insert(usage(DAY, ClassificationSubject.member(1L), "10.0.0.1"));
        classificationUsageMapper.insert(usage(DAY, ClassificationSubject.guest("1"), "10.0.0.1"));

        // then
        assertThat(classificationUsageMapper.countByDate(DAY)).isEqualTo(2);
    }

    @Test
    @DisplayName("기록을 지우면 같은 사람이 같은 날 다시 기록할 수 있다")
    void deleteThenInsertAgain() {
        // given
        ClassificationUsage usage = usage(DAY, ClassificationSubject.member(1L), "10.0.0.1");
        classificationUsageMapper.insert(usage);

        // when
        int deleted = classificationUsageMapper.deleteById(usage.getId());
        classificationUsageMapper.insert(usage(DAY, ClassificationSubject.member(1L), "10.0.0.1"));

        // then
        assertThat(deleted).isEqualTo(1);
        assertThat(classificationUsageMapper.countByDate(DAY)).isEqualTo(1);
    }

    private static ClassificationUsage usage(LocalDate day, ClassificationSubject subject, String ip) {
        return new ClassificationUsage(day, subject, 1, ip, NOW);
    }
}
