package com.mongsang.dream.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamKeepResult;
import com.mongsang.dream.domain.DreamListFilter;
import com.mongsang.dream.domain.DreamSlice;
import com.mongsang.dream.domain.DreamStatus;
import com.mongsang.dream.domain.DreamStatusCount;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.dream.mapper.DreamMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

/** 보관함 규칙을 DB 없이 검사한다. Mapper는 가짜(Mock)로 바꾸고, 분류 표는 진짜 코덱을 쓴다. */
@ExtendWith(MockitoExtension.class)
class DreamServiceTest {

    private static final long MEMBER_ID = 1L;
    private static final long DREAM_ID = 10L;
    private static final String CONTENT = "문이 열리는 꿈을 꿨어요";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final LocalDateTime NOW = LocalDateTime.now(CLOCK);
    private static final DreamClassification GOOD =
            new DreamClassification(Fortune.GOOD, DreamTag.SUCCESS, "설렘", "좋은 꿈이에요.", "test-model", 85);
    private static final DreamClassification CALM =
            new DreamClassification(Fortune.CALM, DreamTag.HEALTH, "고요함", "잔잔한 꿈이에요.", "test-model", null);
    private static final DreamClassification BAD =
            new DreamClassification(Fortune.BAD, null, null, "무거운 꿈이었네요.", "test-model", null);

    @Mock
    private DreamMapper dreamMapper;

    private final ClassificationTokenCodec codec = new ClassificationTokenCodec("test-secret", CLOCK);

    private DreamService dreamService;

    @BeforeEach
    void setUp() {
        dreamService = new DreamService(dreamMapper, codec, CLOCK);
    }

    @Test
    @DisplayName("처음 보관하면 표에 담긴 분류 결과 그대로 보관 중(KEPT)으로 저장한다")
    void keepNew() {
        // given
        given(dreamMapper.findIdByMemberIdAndContentHash(MEMBER_ID, Dream.hashOf(CONTENT)))
                .willReturn(Optional.empty());

        // when
        DreamKeepResult result = dreamService.keep(MEMBER_ID, CONTENT, codec.issue(CONTENT, GOOD));

        // then
        assertThat(result.created()).isTrue();
        Dream dream = result.dream();
        assertThat(dream.getStatus()).isEqualTo(DreamStatus.KEPT);
        assertThat(dream.getFortune()).isEqualTo(Fortune.GOOD);
        assertThat(dream.getTag()).isEqualTo(DreamTag.SUCCESS);
        assertThat(dream.getReading()).isEqualTo("좋은 꿈이에요.");
        assertThat(dream.getCreatedAt()).isEqualTo(NOW);
        verify(dreamMapper).insert(dream);
    }

    @Test
    @DisplayName("같은 내용을 이미 보관했으면 새로 만들지 않고 기존 꿈을 돌려준다")
    void keepExisting() {
        // given
        Dream existing = keptDream(CONTENT, GOOD);
        given(dreamMapper.findIdByMemberIdAndContentHash(MEMBER_ID, Dream.hashOf(CONTENT)))
                .willReturn(Optional.of(DREAM_ID));
        given(dreamMapper.findByIdAndMemberId(DREAM_ID, MEMBER_ID)).willReturn(Optional.of(existing));

        // when
        DreamKeepResult result = dreamService.keep(MEMBER_ID, CONTENT, codec.issue(CONTENT, GOOD));

        // then
        assertThat(result.created()).isFalse();
        assertThat(result.dream()).isSameAs(existing);
        verify(dreamMapper, never()).insert(any());
    }

    @Test
    @DisplayName("동시에 같은 내용을 보관해 INSERT가 중복으로 거절되면, 먼저 들어간 꿈을 돌려준다")
    void keepRace() {
        // given
        Dream existing = keptDream(CONTENT, GOOD);
        given(dreamMapper.findIdByMemberIdAndContentHash(MEMBER_ID, Dream.hashOf(CONTENT)))
                .willReturn(Optional.empty(), Optional.of(DREAM_ID));
        given(dreamMapper.findByIdAndMemberId(DREAM_ID, MEMBER_ID)).willReturn(Optional.of(existing));
        willThrow(new DuplicateKeyException("dup")).given(dreamMapper).insert(any());

        // when
        DreamKeepResult result = dreamService.keep(MEMBER_ID, CONTENT, codec.issue(CONTENT, GOOD));

        // then
        assertThat(result.created()).isFalse();
        assertThat(result.dream()).isSameAs(existing);
    }

    @Test
    @DisplayName("표가 위조됐거나 다른 내용의 표면 D009로 거절한다")
    void keepWithInvalidToken() {
        String otherToken = codec.issue("다른 꿈 이야기예요", GOOD);

        assertThatThrownBy(() -> dreamService.keep(MEMBER_ID, CONTENT, otherToken))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CLASSIFICATION_TOKEN);
        assertThatThrownBy(() -> dreamService.keep(MEMBER_ID, CONTENT, "garbage"))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CLASSIFICATION_TOKEN);
        verify(dreamMapper, never()).insert(any());
    }

    @Test
    @DisplayName("흉몽에는 보관할 표가 나오지 않는다")
    void noTokenForBadDream() {
        assertThat(dreamService.issueClassificationToken(CONTENT, BAD)).isEmpty();
        assertThat(dreamService.issueClassificationToken(CONTENT, CALM)).isPresent();
    }

    @Test
    @DisplayName("목록은 한 개 더 읽어서 다음 페이지가 있는지 알려 준다")
    void findMyDreamsHasNext() {
        // given: size 2인데 3개가 읽힌다
        given(dreamMapper.findByMemberId(MEMBER_ID, DreamStatus.SEALED, 3, 4L))
                .willReturn(LongStream.range(0, 3)
                        .mapToObj(i -> keptDream("꿈 이야기 " + i, GOOD))
                        .toList());

        // when
        DreamSlice slice = dreamService.findMyDreams(MEMBER_ID, DreamListFilter.LISTED, 2, 2);

        // then
        assertThat(slice.dreams()).hasSize(2);
        assertThat(slice.hasNext()).isTrue();
    }

    @Test
    @DisplayName("마지막 페이지면 hasNext가 false다. 전체(ALL)는 상태로 거르지 않는다")
    void findMyDreamsLastPage() {
        given(dreamMapper.findByMemberId(MEMBER_ID, null, 21, 0L)).willReturn(List.of(keptDream(CONTENT, GOOD)));

        DreamSlice slice = dreamService.findMyDreams(MEMBER_ID, DreamListFilter.ALL, 0, 20);

        assertThat(slice.dreams()).hasSize(1);
        assertThat(slice.hasNext()).isFalse();
    }

    @Test
    @DisplayName("보관 중인 꿈을 지운다")
    void delete() {
        given(dreamMapper.deleteIfKept(DREAM_ID, MEMBER_ID)).willReturn(1);

        dreamService.delete(MEMBER_ID, DREAM_ID);

        verify(dreamMapper).deleteIfKept(DREAM_ID, MEMBER_ID);
    }

    @Test
    @DisplayName("지우지 못하면 이유에 따라 404(없거나 남의 꿈) 또는 409(보관 중 아님)다")
    void deleteFailures() {
        given(dreamMapper.deleteIfKept(anyLong(), eq(MEMBER_ID))).willReturn(0);

        given(dreamMapper.findByIdAndMemberId(DREAM_ID, MEMBER_ID)).willReturn(Optional.empty());
        assertThatThrownBy(() -> dreamService.delete(MEMBER_ID, DREAM_ID))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DREAM_NOT_FOUND);

        given(dreamMapper.findByIdAndMemberId(DREAM_ID, MEMBER_ID))
                .willReturn(Optional.of(dreamWithStatus(DreamStatus.GIVEN)));
        assertThatThrownBy(() -> dreamService.delete(MEMBER_ID, DREAM_ID))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DREAM_NOT_KEPT);
    }

    private static Dream keptDream(String content, DreamClassification classification) {
        return Dream.keep(MEMBER_ID, content, classification, NOW);
    }

    /** 보관 중이 아닌 꿈은 아직 만들 방법(진열 기능)이 없어서, 테스트 전용 하위 클래스로 상태만 바꿔 흉내 낸다. */
    private static Dream dreamWithStatus(DreamStatus status) {
        Dream kept = keptDream(CONTENT, GOOD);
        return new Dream() {
            @Override
            public DreamStatus getStatus() {
                return status;
            }

            @Override
            public boolean isKept() {
                return status == DreamStatus.KEPT;
            }

            @Override
            public String getContentHash() {
                return kept.getContentHash();
            }
        };
    }

    @Test
    @DisplayName("필터 칩 개수: ALL은 합계, LISTED는 진열 중(SEALED), 꿈이 없는 칩은 0")
    void countMyDreams() {
        given(dreamMapper.countByStatus(MEMBER_ID))
                .willReturn(List.of(
                        new DreamStatusCount(DreamStatus.KEPT, 2), new DreamStatusCount(DreamStatus.SEALED, 1)));

        assertThat(dreamService.countMyDreams(MEMBER_ID))
                .containsEntry(DreamListFilter.ALL, 3)
                .containsEntry(DreamListFilter.KEPT, 2)
                .containsEntry(DreamListFilter.LISTED, 1)
                .containsEntry(DreamListFilter.GIVEN, 0);
    }
}
