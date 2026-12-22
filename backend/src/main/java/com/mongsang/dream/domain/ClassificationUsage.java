package com.mongsang.dream.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * classification_usage 테이블 한 행. "누가 어느 날 몇 번째 칸(slot)으로 꿈 분류를 한 번 썼다"는 기록이다.
 *
 * <p>꿈 내용은 저장하지 않는다. MyBatis가 INSERT 후 생성된 id를 넣어 주므로 id만 바뀔 수 있다.
 */
public class ClassificationUsage {

    private Long id;
    private LocalDate usageDate;
    private String subjectKey;
    private int slot;
    private Long memberId;
    private String clientIp;
    private LocalDateTime createdAt;

    protected ClassificationUsage() {}

    public ClassificationUsage(
            LocalDate usageDate, ClassificationSubject subject, int slot, String clientIp, LocalDateTime createdAt) {
        this.usageDate = usageDate;
        this.subjectKey = subject.key();
        this.slot = slot;
        this.memberId = subject.memberId();
        this.clientIp = clientIp;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getUsageDate() {
        return usageDate;
    }

    public String getSubjectKey() {
        return subjectKey;
    }

    public int getSlot() {
        return slot;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getClientIp() {
        return clientIp;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
