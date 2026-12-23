package com.mongsang.dream.domain;

import com.mongsang.dream.classifier.DreamClassification;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;

/**
 * dream 테이블 한 행. 내 꿈 보관함에 들어 있는 꿈이다.
 *
 * <p>보관한 꿈은 고칠 수 없다(이미 AI 판별이 끝난 꿈이라서). 그래서 만든 뒤에는 값이 바뀌지 않는다. MyBatis가 INSERT 후
 * 생성된 id를 넣어 주는 것만 예외다.
 */
public class Dream {

    private Long id;
    private Long memberId;
    private String content;
    private String contentHash;
    private Fortune fortune;
    private DreamTag tag;
    private String mood;
    private String reading;
    private String aiModel;
    private Integer score;
    private DreamStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** MyBatis가 조회 결과를 채울 때 쓴다. */
    protected Dream() {}

    /**
     * 분류 결과로 새 보관 꿈을 만든다. 흉몽은 보관할 수 없다.
     *
     * @throws IllegalArgumentException 흉몽이면
     */
    public static Dream keep(long memberId, String content, DreamClassification classification, LocalDateTime now) {
        Dream dream = new Dream();
        dream.memberId = memberId;
        dream.status = DreamStatus.KEPT;
        dream.createdAt = now;
        dream.updatedAt = now;
        dream.applyClassification(content, classification);
        return dream;
    }

    public boolean isKept() {
        return status == DreamStatus.KEPT;
    }

    /**
     * 맡긴 회원에게 꿈 이야기를 보여 줘도 되면 true. 누가 데려간 꿈(GIVEN)의 이야기는 데려간 회원의 것이라 보여 주지 않는다.
     *
     * <p>진열장에서 팔린 꿈도, 특별관에서 낙찰된 꿈도 모두 GIVEN이 되므로 상태 하나로 판단한다.
     */
    public boolean isStoryVisibleToSeller() {
        return status != DreamStatus.GIVEN;
    }

    /**
     * 같은 내용인지 비교하기 위한 값. 앞뒤 공백만 무시하고 SHA-256으로 바꾼다.
     *
     * <p>꿈 내용 자체를 UNIQUE 키로 쓰지 않고 해시를 쓰는 이유: MySQL은 TEXT 컬럼 전체에 UNIQUE 키를 걸 수 없다.
     */
    public static String hashOf(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content.strip().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256은 모든 자바 실행 환경이 반드시 제공하므로 여기 올 일은 없다.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private void applyClassification(String newContent, DreamClassification classification) {
        if (classification.fortune() == Fortune.BAD) {
            throw new IllegalArgumentException("BAD dream cannot be kept");
        }
        this.content = newContent.strip();
        this.contentHash = hashOf(this.content);
        this.fortune = classification.fortune();
        this.tag = classification.tag();
        this.mood = classification.mood();
        this.reading = classification.reading();
        this.aiModel = classification.model();
        this.score = classification.score();
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getContent() {
        return content;
    }

    public String getContentHash() {
        return contentHash;
    }

    public Fortune getFortune() {
        return fortune;
    }

    public DreamTag getTag() {
        return tag;
    }

    public String getMood() {
        return mood;
    }

    public String getReading() {
        return reading;
    }

    public String getAiModel() {
        return aiModel;
    }

    /** 길몽 점수 0~100 (특별관 별 등급용). 길몽이 아니면 null */
    public Integer getScore() {
        return score;
    }

    public DreamStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 꿈 내용이 로그에 남지 않도록 내용은 빼고 보여 준다. */
    @Override
    public String toString() {
        return "Dream[id=" + id + ", memberId=" + memberId + ", fortune=" + fortune + ", status=" + status + "]";
    }
}
