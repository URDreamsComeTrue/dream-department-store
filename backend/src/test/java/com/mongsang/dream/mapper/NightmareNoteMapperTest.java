package com.mongsang.dream.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.dream.domain.NightmareNote;
import com.mongsang.support.MapperTest;
import com.mongsang.support.TestMembers;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@MapperTest
class NightmareNoteMapperTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);

    @Autowired
    private NightmareNoteMapper nightmareNoteMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestMembers.insert(jdbcTemplate, 1L, 2L);
    }

    @Test
    @DisplayName("여러 장을 한 번에 넣고, 내 쪽지만 최신순으로 읽는다")
    void insertAllAndFind() {
        nightmareNoteMapper.insertAll(List.of(note(1L, "첫 쪽지"), note(1L, "둘째 쪽지")));
        nightmareNoteMapper.insertAll(List.of(note(2L, "남의 쪽지")));

        assertThat(nightmareNoteMapper.findByMemberId(1L))
                .extracting(NightmareNote::content)
                .containsExactly("둘째 쪽지", "첫 쪽지");
        assertThat(nightmareNoteMapper.findLatest(1L, 1))
                .extracting(NightmareNote::content)
                .containsExactly("둘째 쪽지");
        assertThat(nightmareNoteMapper.countByMemberId(1L)).isEqualTo(2);
    }

    @Test
    @DisplayName("남의 쪽지는 지워지지 않고, 내 쪽지는 실제로 지워진다")
    void delete() {
        nightmareNoteMapper.insertAll(List.of(note(1L, "태울 쪽지")));
        long id = nightmareNoteMapper.findByMemberId(1L).getFirst().id();

        assertThat(nightmareNoteMapper.delete(id, 2L)).isZero();
        assertThat(nightmareNoteMapper.delete(id, 1L)).isEqualTo(1);
        assertThat(nightmareNoteMapper.countByMemberId(1L)).isZero();
    }

    private static NightmareNote note(long memberId, String content) {
        return new NightmareNote(null, memberId, content, NOW);
    }
}
