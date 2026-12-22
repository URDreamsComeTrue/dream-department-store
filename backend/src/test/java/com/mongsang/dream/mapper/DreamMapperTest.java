package com.mongsang.dream.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamStatus;
import com.mongsang.dream.domain.DreamStatusCount;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.support.MapperTest;
import com.mongsang.support.TestMembers;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

@MapperTest
class DreamMapperTest {

    private static final long MEMBER_ID = 1L;
    private static final long OTHER_MEMBER_ID = 2L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final DreamClassification GOOD =
            new DreamClassification(Fortune.GOOD, DreamTag.SUCCESS, "설렘", "좋은 꿈이에요.", "test-model", 85);
    private static final DreamClassification CALM =
            new DreamClassification(Fortune.CALM, DreamTag.HEALTH, "고요함", "잔잔한 꿈이에요.", "test-model", null);

    @Autowired
    private DreamMapper dreamMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestMembers.insert(jdbcTemplate, MEMBER_ID, OTHER_MEMBER_ID);
    }

    @Test
    @DisplayName("넣은 꿈을 그대로 읽고, 기운은 DB에 한국어 이름으로 저장된다")
    void insertAndFind() {
        // given
        Dream dream = Dream.keep(MEMBER_ID, "문이 열리는 꿈을 꿨어요", GOOD, NOW);

        // when
        dreamMapper.insert(dream);

        // then
        assertThat(dream.getId()).isNotNull();
        Dream found = dreamMapper.findByIdAndMemberId(dream.getId(), MEMBER_ID).orElseThrow();
        assertThat(found.getContent()).isEqualTo("문이 열리는 꿈을 꿨어요");
        assertThat(found.getFortune()).isEqualTo(Fortune.GOOD);
        assertThat(found.getTag()).isEqualTo(DreamTag.SUCCESS);
        assertThat(found.getMood()).isEqualTo("설렘");
        assertThat(found.getReading()).isEqualTo("좋은 꿈이에요.");
        assertThat(found.getAiModel()).isEqualTo("test-model");
        assertThat(found.getStatus()).isEqualTo(DreamStatus.KEPT);
        assertThat(found.getCreatedAt()).isEqualTo(NOW);
        assertThat(jdbcTemplate.queryForObject("SELECT tag FROM dream WHERE id = ?", String.class, dream.getId()))
                .isEqualTo("합격 응원");
    }

    @Test
    @DisplayName("남의 꿈은 ID를 알아도 읽히지 않는다")
    void otherMembersDreamIsHidden() {
        Dream dream = insert(MEMBER_ID, "문이 열리는 꿈을 꿨어요", GOOD);

        assertThat(dreamMapper.findByIdAndMemberId(dream.getId(), OTHER_MEMBER_ID))
                .isEmpty();
    }

    @Test
    @DisplayName("같은 회원이 같은 내용을 두 번 넣으면 UNIQUE 키가 막고, 다른 회원은 같은 내용을 넣을 수 있다")
    void sameContentIsUniquePerMember() {
        // given
        insert(MEMBER_ID, "문이 열리는 꿈을 꿨어요", GOOD);

        // when, then
        assertThatThrownBy(() -> insert(MEMBER_ID, "  문이 열리는 꿈을 꿨어요  ", GOOD))
                .isInstanceOf(DuplicateKeyException.class);
        Dream others = insert(OTHER_MEMBER_ID, "문이 열리는 꿈을 꿨어요", GOOD);
        assertThat(dreamMapper.findIdByMemberIdAndContentHash(OTHER_MEMBER_ID, Dream.hashOf("문이 열리는 꿈을 꿨어요")))
                .contains(others.getId());
    }

    @Test
    @DisplayName("목록은 최신순이고, 상태로 거르고, 페이지로 나눈다")
    void findByMemberId() {
        // given
        Dream first = insert(MEMBER_ID, "첫 번째 꿈 이야기", GOOD);
        Dream second = insert(MEMBER_ID, "두 번째 꿈 이야기", CALM);
        Dream third = insert(MEMBER_ID, "세 번째 꿈 이야기", GOOD);
        insert(OTHER_MEMBER_ID, "남의 꿈 이야기예요", GOOD);
        setStatus(second.getId(), DreamStatus.SEALED);

        // when
        List<Dream> all = dreamMapper.findByMemberId(MEMBER_ID, null, 10, 0);
        List<Dream> kept = dreamMapper.findByMemberId(MEMBER_ID, DreamStatus.KEPT, 10, 0);
        List<Dream> secondPage = dreamMapper.findByMemberId(MEMBER_ID, null, 2, 2);

        // then
        assertThat(all).extracting(Dream::getId).containsExactly(third.getId(), second.getId(), first.getId());
        assertThat(kept).extracting(Dream::getId).containsExactly(third.getId(), first.getId());
        assertThat(secondPage).extracting(Dream::getId).containsExactly(first.getId());
    }

    @Test
    @DisplayName("보관 중인 내 꿈만 지워진다")
    void deleteIfKept() {
        // given
        Dream kept = insert(MEMBER_ID, "지울 꿈 이야기예요", GOOD);
        Dream sealed = insert(MEMBER_ID, "진열 중인 꿈이에요", GOOD);
        setStatus(sealed.getId(), DreamStatus.SEALED);

        // when, then
        assertThat(dreamMapper.deleteIfKept(kept.getId(), OTHER_MEMBER_ID)).isZero();
        assertThat(dreamMapper.deleteIfKept(sealed.getId(), MEMBER_ID)).isZero();
        assertThat(dreamMapper.deleteIfKept(kept.getId(), MEMBER_ID)).isEqualTo(1);
        assertThat(dreamMapper.findByIdAndMemberId(kept.getId(), MEMBER_ID)).isEmpty();
    }

    @Test
    @DisplayName("상태별 내 꿈 개수를 센다. 꿈이 없는 상태는 빠진다")
    void countByStatus() {
        insert(MEMBER_ID, "보관한 꿈 하나예요", GOOD);
        insert(MEMBER_ID, "보관한 꿈 둘이에요", GOOD);
        setStatus(insert(MEMBER_ID, "진열 중인 꿈이에요", GOOD).getId(), DreamStatus.SEALED);
        insert(OTHER_MEMBER_ID, "다른 회원의 꿈이에요", GOOD);

        assertThat(dreamMapper.countByStatus(MEMBER_ID))
                .containsExactlyInAnyOrder(
                        new DreamStatusCount(DreamStatus.KEPT, 2), new DreamStatusCount(DreamStatus.SEALED, 1));
    }

    private Dream insert(long memberId, String content, DreamClassification classification) {
        Dream dream = Dream.keep(memberId, content, classification, NOW);
        dreamMapper.insert(dream);
        return dream;
    }

    /** 진열 기능이 아직 없어서, 진열 중 상태는 SQL로 직접 만든다. */
    private void setStatus(long dreamId, DreamStatus status) {
        jdbcTemplate.update("UPDATE dream SET status = ? WHERE id = ?", status.name(), dreamId);
    }
}
