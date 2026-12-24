package com.mongsang.dream.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.mongsang.common.config.ClockConfig;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.DreamPolicy;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.dream.classifier.DreamClassifierException;
import com.mongsang.dream.domain.ClassificationOutcome;
import com.mongsang.dream.domain.ClassificationSubject;
import com.mongsang.dream.domain.ClassificationUsage;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.dream.mapper.ClassificationUsageMapper;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

@ExtendWith(MockitoExtension.class)
class DreamClassificationServiceTest {

    private static final long USAGE_ID = 7L;
    private static final String IP = "203.0.113.1";
    /** 서울 2026-12-21 01:00 = UTC 2026-12-20 16:00. 날짜가 서울 기준으로 잡히는지 함께 확인한다. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-20T16:00:00Z"), ClockConfig.SERVICE_ZONE);

    private static final LocalDate SEOUL_TODAY = LocalDate.of(2026, 12, 21);
    private static final DreamClassification GOOD_RESULT =
            new DreamClassification(Fortune.GOOD, DreamTag.RELATIONSHIP, "설렘", "좋은 인연의 꿈이에요.", "test-model", 85);

    @Mock
    private ClassificationUsageMapper classificationUsageMapper;

    @Mock
    private DreamClassifier dreamClassifier;

    private DreamClassificationService service;

    @BeforeEach
    void setUp() {
        service = new DreamClassificationService(classificationUsageMapper, dreamClassifier, CLOCK);
    }

    @Test
    @DisplayName("성공하면 AI 결과와 오늘 남은 횟수를 돌려주고, 서울 날짜 1번 칸으로 사용 기록을 남긴다")
    void classifySuccess() {
        // given
        givenInsertAssignsId();
        given(dreamClassifier.classify("문이 열리는 꿈")).willReturn(GOOD_RESULT);
        given(classificationUsageMapper.countByDateAndSubject(SEOUL_TODAY, "guest:guest-1"))
                .willReturn(1);

        // when
        ClassificationOutcome result = service.classify("  문이 열리는 꿈  ", ClassificationSubject.guest("guest-1"), IP);

        // then
        assertThat(result.classification()).isEqualTo(GOOD_RESULT);
        assertThat(result.remainingToday()).isEqualTo(DreamPolicy.DAILY_CLASSIFICATION_LIMIT_PER_SUBJECT - 1);
        ArgumentCaptor<ClassificationUsage> captor = ArgumentCaptor.forClass(ClassificationUsage.class);
        verify(classificationUsageMapper).insert(captor.capture());
        assertThat(captor.getValue().getUsageDate()).isEqualTo(SEOUL_TODAY);
        assertThat(captor.getValue().getSubjectKey()).isEqualTo("guest:guest-1");
        assertThat(captor.getValue().getSlot()).isEqualTo(1);
        assertThat(captor.getValue().getMemberId()).isNull();
        verify(classificationUsageMapper, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("앞 칸이 차 있으면 다음 빈 칸에 기록한다")
    void nextFreeSlot() {
        // given
        willThrow(new DuplicateKeyException("slot 1"))
                .willAnswer(invocation -> {
                    assignId(invocation.getArgument(0));
                    return null;
                })
                .given(classificationUsageMapper)
                .insert(any());
        given(dreamClassifier.classify(anyString())).willReturn(GOOD_RESULT);
        given(classificationUsageMapper.countByDateAndSubject(SEOUL_TODAY, "member:1"))
                .willReturn(2);

        // when
        ClassificationOutcome result = service.classify("꿈 이야기", ClassificationSubject.member(1L), IP);

        // then
        ArgumentCaptor<ClassificationUsage> captor = ArgumentCaptor.forClass(ClassificationUsage.class);
        verify(classificationUsageMapper, times(2)).insert(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(ClassificationUsage::getSlot)
                .containsExactly(1, 2);
        assertThat(result.remainingToday()).isEqualTo(1);
    }

    @Test
    @DisplayName("오늘 칸을 다 썼으면 D001이고 AI를 부르지 않는다")
    void alreadyUsedToday() {
        // given
        willThrow(new DuplicateKeyException("duplicate"))
                .given(classificationUsageMapper)
                .insert(any());

        // when, then
        assertThatThrownBy(() -> service.classify("꿈 이야기", ClassificationSubject.member(1L), IP))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CLASSIFICATION_ALREADY_USED_TODAY);
        verify(classificationUsageMapper, times(DreamPolicy.DAILY_CLASSIFICATION_LIMIT_PER_SUBJECT))
                .insert(any());
        verify(dreamClassifier, never()).classify(anyString());
    }

    @Test
    @DisplayName("같은 IP의 오늘 분류가 상한을 넘으면 기록을 지우고 D002를 준다")
    void overIpLimit() {
        // given
        givenInsertAssignsId();
        given(classificationUsageMapper.countGuestsByDateAndClientIp(SEOUL_TODAY, IP))
                .willReturn(DreamPolicy.DAILY_CLASSIFICATION_LIMIT_PER_IP + 1);

        // when, then
        assertThatThrownBy(() -> service.classify("꿈 이야기", ClassificationSubject.guest("g"), IP))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CLASSIFICATION_CLOSED_TODAY);
        verify(classificationUsageMapper).deleteById(USAGE_ID);
        verify(dreamClassifier, never()).classify(anyString());
    }

    @Test
    @DisplayName("회원에게는 IP 상한을 적용하지 않는다")
    void memberIgnoresIpLimit() {
        // given
        givenInsertAssignsId();
        given(classificationUsageMapper.countByDate(SEOUL_TODAY)).willReturn(1);
        given(dreamClassifier.classify(anyString())).willReturn(GOOD_RESULT);

        // when
        ClassificationOutcome result = service.classify("꿈 이야기", ClassificationSubject.member(1L), IP);

        // then
        assertThat(result.classification()).isEqualTo(GOOD_RESULT);
        verify(classificationUsageMapper, never()).countGuestsByDateAndClientIp(any(), anyString());
    }

    @Test
    @DisplayName("회원도 서비스 전체 상한을 넘으면 기록을 지우고 D002를 준다")
    void memberOverTotalLimit() {
        // given
        givenInsertAssignsId();
        given(classificationUsageMapper.countByDate(SEOUL_TODAY))
                .willReturn(DreamPolicy.DAILY_CLASSIFICATION_LIMIT_TOTAL + 1);

        // when, then
        assertThatThrownBy(() -> service.classify("꿈 이야기", ClassificationSubject.member(1L), IP))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CLASSIFICATION_CLOSED_TODAY);
        verify(classificationUsageMapper).deleteById(USAGE_ID);
        verify(dreamClassifier, never()).classify(anyString());
    }

    @Test
    @DisplayName("서비스 전체 오늘 분류가 상한을 넘으면 기록을 지우고 D002를 준다")
    void overTotalLimit() {
        // given
        givenInsertAssignsId();
        given(classificationUsageMapper.countGuestsByDateAndClientIp(SEOUL_TODAY, IP))
                .willReturn(1);
        given(classificationUsageMapper.countByDate(SEOUL_TODAY))
                .willReturn(DreamPolicy.DAILY_CLASSIFICATION_LIMIT_TOTAL + 1);

        // when, then
        assertThatThrownBy(() -> service.classify("꿈 이야기", ClassificationSubject.guest("g"), IP))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CLASSIFICATION_CLOSED_TODAY);
        verify(classificationUsageMapper).deleteById(USAGE_ID);
    }

    @Test
    @DisplayName("상한에 딱 맞으면(넘지 않으면) 통과한다")
    void exactlyAtLimit() {
        // given
        givenInsertAssignsId();
        given(classificationUsageMapper.countGuestsByDateAndClientIp(SEOUL_TODAY, IP))
                .willReturn(DreamPolicy.DAILY_CLASSIFICATION_LIMIT_PER_IP);
        given(classificationUsageMapper.countByDate(SEOUL_TODAY))
                .willReturn(DreamPolicy.DAILY_CLASSIFICATION_LIMIT_TOTAL);
        given(dreamClassifier.classify(anyString())).willReturn(GOOD_RESULT);

        // when
        ClassificationOutcome result = service.classify("꿈 이야기", ClassificationSubject.guest("g"), IP);

        // then
        assertThat(result.classification()).isEqualTo(GOOD_RESULT);
    }

    @Test
    @DisplayName("AI가 실패하면 횟수를 돌려주고(기록 삭제) D003을 준다")
    void aiFailureRefunds() {
        // given
        givenInsertAssignsId();
        given(dreamClassifier.classify(anyString())).willThrow(new DreamClassifierException("timeout"));

        // when, then
        assertThatThrownBy(() -> service.classify("꿈 이야기", ClassificationSubject.member(1L), IP))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CLASSIFICATION_UNAVAILABLE);
        verify(classificationUsageMapper).deleteById(USAGE_ID);
    }

    @Test
    @DisplayName("AI 구현에서 예상하지 못한 예외가 나도 횟수는 돌려주고 예외는 그대로 올린다")
    void unexpectedFailureRefunds() {
        // given
        givenInsertAssignsId();
        given(dreamClassifier.classify(anyString())).willThrow(new IllegalStateException("bug"));

        // when, then
        assertThatThrownBy(() -> service.classify("꿈 이야기", ClassificationSubject.member(1L), IP))
                .isInstanceOf(IllegalStateException.class);
        verify(classificationUsageMapper).deleteById(USAGE_ID);
    }

    /** 실제 MyBatis처럼 INSERT 후 id를 채워 준다. */
    private void givenInsertAssignsId() {
        willAnswer(invocation -> {
                    assignId(invocation.getArgument(0));
                    return null;
                })
                .given(classificationUsageMapper)
                .insert(any());
    }

    private static void assignId(ClassificationUsage usage) throws ReflectiveOperationException {
        Field id = ClassificationUsage.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(usage, USAGE_ID);
    }
}
