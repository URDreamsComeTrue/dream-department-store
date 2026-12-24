package com.mongsang.dream.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.DreamPolicy;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.dream.classifier.DreamClassifierException;
import com.mongsang.dream.domain.ClassificationOutcome;
import com.mongsang.dream.domain.ClassificationSubject;
import com.mongsang.dream.domain.ClassificationUsage;
import com.mongsang.dream.mapper.ClassificationUsageMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * 오늘의 꿈 분류 (F09). 한 사람 하루 횟수 제한(DreamPolicy.DAILY_CLASSIFICATION_LIMIT_PER_SUBJECT)을 지키면서 AI에게
 * 분류를 맡긴다.
 *
 * <p>순서: 1) 사용 기록을 먼저 넣어 빈 칸(slot)을 잡고 2) IP, 전체 상한을 세고 3) AI를 부른다. AI가 실패하면 넣었던 기록을 지워 횟수를
 * 돌려준다.
 *
 * <p>일부러 @Transactional을 붙이지 않는다. 기록 INSERT가 바로 커밋되어야 동시에 들어온 다른 요청이 그 기록을 보고 막힌다. 또
 * AI 호출은 수 초가 걸리는데, 그동안 DB 트랜잭션(커넥션)을 붙잡고 있으면 커넥션이 금방 바닥난다.
 */
@Service
public class DreamClassificationService {

    private static final Logger log = LoggerFactory.getLogger(DreamClassificationService.class);

    private final ClassificationUsageMapper classificationUsageMapper;
    private final DreamClassifier dreamClassifier;
    private final Clock clock;

    public DreamClassificationService(
            ClassificationUsageMapper classificationUsageMapper, DreamClassifier dreamClassifier, Clock clock) {
        this.classificationUsageMapper = classificationUsageMapper;
        this.dreamClassifier = dreamClassifier;
        this.clock = clock;
    }

    public ClassificationOutcome classify(String content, ClassificationSubject subject, String clientIp) {
        LocalDate today = LocalDate.now(clock);
        long usageId = reserveUsage(today, subject, clientIp);

        boolean classified = false;
        try {
            DreamClassification result = dreamClassifier.classify(content.strip());
            classified = true;
            int used = classificationUsageMapper.countByDateAndSubject(today, subject.key());
            int remaining = Math.max(0, DreamPolicy.DAILY_CLASSIFICATION_LIMIT_PER_SUBJECT - used);
            return new ClassificationOutcome(result, remaining);
        } catch (DreamClassifierException e) {
            log.warn("dream classification failed, usage refunded: reason={}", e.getMessage());
            throw new BusinessException(ErrorCode.CLASSIFICATION_UNAVAILABLE);
        } finally {
            if (!classified) {
                // AI 오류로 실패한 시도는 횟수에서 뺀다.
                classificationUsageMapper.deleteById(usageId);
            }
        }
    }

    /**
     * 오늘 사용 기록을 하나 넣고 id를 돌려준다.
     *
     * <p>같은 사람은 slot 1, 2, 3 칸 중 빈 칸에만 기록을 넣을 수 있다. 1번 칸부터 넣어 보고 UNIQUE 키에 막히면 다음 칸으로
     * 간다. 세 칸이 모두 차 있으면 오늘 횟수를 다 쓴 것이다. 요청이 동시에 와도 한 칸에는 한 요청만 들어가므로 하루 횟수보다 많이
     * 통과하지 않는다. AI 오류로 지운 칸은 다시 빈 칸이 된다.
     *
     * <p>IP 상한은 비회원에게만 적용한다. 회원은 계정으로 세므로, 같은 IP의 다른 사람이 많이 써도 막히지 않는다.
     *
     * <p>IP, 전체 상한은 "먼저 넣고 나서 센다". 상한에 걸리면 방금 넣은 기록을
     * 지운다. 이렇게 하면 요청이 동시에 몰려도 상한보다 많이 통과하지 않는다. (먼저 세고 나서 넣으면 동시에 들어온 요청이 모두
     * 같은 숫자를 보고 함께 통과할 수 있다.)
     */
    private long reserveUsage(LocalDate today, ClassificationSubject subject, String clientIp) {
        ClassificationUsage usage = insertIntoFreeSlot(today, subject, clientIp);

        boolean overIpLimit = subject.isGuest()
                && classificationUsageMapper.countGuestsByDateAndClientIp(today, clientIp)
                        > DreamPolicy.DAILY_CLASSIFICATION_LIMIT_PER_IP;
        boolean overTotalLimit = !overIpLimit
                && classificationUsageMapper.countByDate(today) > DreamPolicy.DAILY_CLASSIFICATION_LIMIT_TOTAL;
        if (overIpLimit || overTotalLimit) {
            classificationUsageMapper.deleteById(usage.getId());
            log.info("dream classification closed: overIpLimit={}, overTotalLimit={}", overIpLimit, overTotalLimit);
            throw new BusinessException(ErrorCode.CLASSIFICATION_CLOSED_TODAY);
        }
        return usage.getId();
    }

    private ClassificationUsage insertIntoFreeSlot(LocalDate today, ClassificationSubject subject, String clientIp) {
        for (int slot = 1; slot <= DreamPolicy.DAILY_CLASSIFICATION_LIMIT_PER_SUBJECT; slot++) {
            ClassificationUsage usage =
                    new ClassificationUsage(today, subject, slot, clientIp, LocalDateTime.now(clock));
            try {
                classificationUsageMapper.insert(usage);
                return usage;
            } catch (DuplicateKeyException e) {
                // 이 칸은 이미 찼다. 다음 칸을 본다.
            }
        }
        throw new BusinessException(ErrorCode.CLASSIFICATION_ALREADY_USED_TODAY);
    }
}
