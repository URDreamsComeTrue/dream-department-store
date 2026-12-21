package com.mongsang.dream.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.DreamPolicy;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.dream.classifier.DreamClassifierException;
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
 * 오늘의 꿈 분류 (F09). 하루 1번 제한을 지키면서 AI에게 분류를 맡긴다.
 *
 * <p>순서: 1) 사용 기록을 먼저 넣어 자리를 잡고 2) IP, 전체 상한을 세고 3) AI를 부른다. AI가 실패하면 넣었던 기록을 지워 횟수를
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

    public DreamClassification classify(String content, ClassificationSubject subject, String clientIp) {
        long usageId = reserveUsage(subject, clientIp);

        boolean classified = false;
        try {
            DreamClassification result = dreamClassifier.classify(content.strip());
            classified = true;
            return result;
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
     * <p>같은 사람의 두 번째 요청은 UNIQUE 키가 막는다. IP, 전체 상한은 "먼저 넣고 나서 센다". 상한에 걸리면 방금 넣은 기록을
     * 지운다. 이렇게 하면 요청이 동시에 몰려도 상한보다 많이 통과하지 않는다. (먼저 세고 나서 넣으면 동시에 들어온 요청이 모두
     * 같은 숫자를 보고 함께 통과할 수 있다.)
     */
    private long reserveUsage(ClassificationSubject subject, String clientIp) {
        LocalDate today = LocalDate.now(clock);
        ClassificationUsage usage = new ClassificationUsage(today, subject, clientIp, LocalDateTime.now(clock));
        try {
            classificationUsageMapper.insert(usage);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.CLASSIFICATION_ALREADY_USED_TODAY);
        }

        boolean overIpLimit = classificationUsageMapper.countByDateAndClientIp(today, clientIp)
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
}
