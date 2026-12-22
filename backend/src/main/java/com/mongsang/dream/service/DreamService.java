package com.mongsang.dream.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamKeepResult;
import com.mongsang.dream.domain.DreamListFilter;
import com.mongsang.dream.domain.DreamSlice;
import com.mongsang.dream.domain.DreamStatus;
import com.mongsang.dream.domain.DreamStatusCount;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.dream.mapper.DreamMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * 내 꿈 보관함 (F11 보관, F12 목록, F13 삭제). 보관한 꿈은 이미 AI 판별이 끝난 꿈이라 고칠 수 없다.
 *
 * <p>@Transactional을 붙이지 않는다. 각 메서드가 바꾸는 행은 하나이고 SQL 한 문장으로 끝난다. 대신 "보관 중일 때만" 같은
 * 조건은 DELETE의 WHERE 절에 넣어서, 그사이 다른 요청이 꿈을 진열해도 꼬이지 않게 한다. (조건부 DELETE)
 */
@Service
public class DreamService {

    private final DreamMapper dreamMapper;
    private final ClassificationTokenCodec classificationTokenCodec;
    private final Clock clock;

    public DreamService(DreamMapper dreamMapper, ClassificationTokenCodec classificationTokenCodec, Clock clock) {
        this.dreamMapper = dreamMapper;
        this.classificationTokenCodec = classificationTokenCodec;
        this.clock = clock;
    }

    /** 분류 결과를 보관할 때 돌려받을 표를 만든다. 흉몽은 보관할 수 없으므로 빈 값이다. */
    public Optional<String> issueClassificationToken(String content, DreamClassification classification) {
        if (classification.fortune() == Fortune.BAD) {
            return Optional.empty();
        }
        return Optional.of(classificationTokenCodec.issue(content, classification));
    }

    /** 같은 내용을 이미 보관했으면 그 꿈 ID. 오늘의 꿈 결과에서 "보관됨"을 보여 줄 때 쓴다. */
    public Optional<Long> findKeptDreamId(long memberId, String content) {
        return dreamMapper.findIdByMemberIdAndContentHash(memberId, Dream.hashOf(content));
    }

    /**
     * 분류 결과 표를 확인하고 꿈을 보관한다. 같은 내용을 이미 보관했으면 새로 만들지 않고 기존 꿈을 돌려준다.
     *
     * <p>같은 내용으로 두 요청이 동시에 와도 UNIQUE(member_id, content_hash)가 하나만 넣게 한다. 늦은 쪽은
     * DuplicateKeyException을 받고 먼저 들어간 꿈을 다시 읽어 돌려준다.
     */
    public DreamKeepResult keep(long memberId, String content, String classificationToken) {
        DreamClassification classification = classificationTokenCodec
                .verify(classificationToken, content)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CLASSIFICATION_TOKEN));
        if (classification.fortune() == Fortune.BAD) {
            throw new BusinessException(ErrorCode.BAD_DREAM_NOT_KEEPABLE);
        }

        Optional<Dream> existing = findByContent(memberId, content);
        if (existing.isPresent()) {
            return new DreamKeepResult(existing.get(), false);
        }

        Dream dream = Dream.keep(memberId, content, classification, LocalDateTime.now(clock));
        try {
            dreamMapper.insert(dream);
            return new DreamKeepResult(dream, true);
        } catch (DuplicateKeyException e) {
            Dream kept = findByContent(memberId, content)
                    .orElseThrow(() -> new IllegalStateException("duplicate dream disappeared", e));
            return new DreamKeepResult(kept, false);
        }
    }

    /** 내 꿈 보관함 목록을 최신순으로 읽는다. page는 0부터. */
    public DreamSlice findMyDreams(long memberId, DreamListFilter filter, int page, int size) {
        long offset = (long) page * size;
        // 한 개 더 읽어 보고, 더 있으면 다음 페이지가 있다고 알려 준다.
        List<Dream> dreams = dreamMapper.findByMemberId(memberId, filter.getStatus(), size + 1, offset);
        boolean hasNext = dreams.size() > size;
        return new DreamSlice(hasNext ? dreams.subList(0, size) : dreams, hasNext);
    }

    /** 보관함 필터 칩마다의 꿈 개수. ALL은 모든 상태의 합이고, 꿈이 없는 칩은 0 */
    public Map<DreamListFilter, Integer> countMyDreams(long memberId) {
        Map<DreamListFilter, Integer> counts = new EnumMap<>(DreamListFilter.class);
        for (DreamListFilter filter : DreamListFilter.values()) {
            counts.put(filter, 0);
        }
        for (DreamStatusCount row : dreamMapper.countByStatus(memberId)) {
            counts.merge(DreamListFilter.ALL, row.count(), Integer::sum);
            for (DreamListFilter filter : DreamListFilter.values()) {
                if (filter.getStatus() == row.status()) {
                    counts.put(filter, row.count());
                }
            }
        }
        return counts;
    }

    /** 보관 중인 꿈을 DB에서 실제로 지운다. 진열 중이거나 데려간 꿈은 지울 수 없다. */
    public void delete(long memberId, long dreamId) {
        int deleted = dreamMapper.deleteIfKept(dreamId, memberId);
        if (deleted == 0) {
            throw failureReason(memberId, dreamId);
        }
    }

    /** 내 꿈 하나. 남의 꿈이거나 없으면 404(D004) */
    public Dream getMine(long memberId, long dreamId) {
        return dreamMapper
                .findByIdAndMemberId(dreamId, memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DREAM_NOT_FOUND));
    }

    /** 꿈 하나 (주인 상관없이). 데려온 꿈의 이야기를 구매자에게 보여 줄 때 쓴다 */
    public Optional<Dream> findById(long dreamId) {
        return dreamMapper.findById(dreamId);
    }

    /**
     * 내 보관 꿈을 진열 중(SEALED)으로 바꾼다. 이미 진열 중이거나 데려간 꿈이면 409(B003).
     *
     * <p>KEPT일 때만 바뀌는 조건부 UPDATE라서, 같은 꿈을 동시에 두 번 맡겨도 하나만 성공한다.
     */
    public void seal(long memberId, long dreamId) {
        if (dreamMapper.changeStatus(dreamId, memberId, DreamStatus.KEPT, DreamStatus.SEALED, now()) == 0) {
            throw new BusinessException(ErrorCode.DREAM_ALREADY_LISTED);
        }
    }

    /** 진열을 취소한 꿈을 보관함으로 돌려놓는다 (SEALED -> KEPT) */
    public void unseal(long dreamId) {
        requireChanged(dreamMapper.changeStatus(dreamId, null, DreamStatus.SEALED, DreamStatus.KEPT, now()), dreamId);
    }

    /** 누가 데려간 꿈으로 바꾼다 (SEALED -> GIVEN) */
    public void markGiven(long dreamId) {
        requireChanged(dreamMapper.changeStatus(dreamId, null, DreamStatus.SEALED, DreamStatus.GIVEN, now()), dreamId);
    }

    /** 내 보관 꿈을 경매 중(AUCTIONED)으로 바꾼다. 이미 진열 중이거나 경매 중이거나 데려간 꿈이면 409(B003) */
    public void putOnAuction(long memberId, long dreamId) {
        if (dreamMapper.changeStatus(dreamId, memberId, DreamStatus.KEPT, DreamStatus.AUCTIONED, now()) == 0) {
            throw new BusinessException(ErrorCode.DREAM_ALREADY_LISTED);
        }
    }

    /** 내리거나 유찰된 경매의 꿈을 보관함으로 돌려놓는다 (AUCTIONED -> KEPT) */
    public void returnFromAuction(long dreamId) {
        requireChanged(
                dreamMapper.changeStatus(dreamId, null, DreamStatus.AUCTIONED, DreamStatus.KEPT, now()), dreamId);
    }

    /** 낙찰된 경매의 꿈을 데려간 꿈으로 바꾼다 (AUCTIONED -> GIVEN) */
    public void markWon(long dreamId) {
        requireChanged(
                dreamMapper.changeStatus(dreamId, null, DreamStatus.AUCTIONED, DreamStatus.GIVEN, now()), dreamId);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    /** 방울 상태와 꿈 상태가 어긋났다면 코드 실수다. 트랜잭션을 되돌리도록 예외를 던진다 */
    private static void requireChanged(int changed, long dreamId) {
        if (changed == 0) {
            throw new IllegalStateException("dream status out of sync: dreamId=" + dreamId);
        }
    }

    private Optional<Dream> findByContent(long memberId, String content) {
        return dreamMapper
                .findIdByMemberIdAndContentHash(memberId, Dream.hashOf(content))
                .flatMap(id -> dreamMapper.findByIdAndMemberId(id, memberId));
    }

    /** 조건부 DELETE가 0행이었을 때 이유를 찾는다: 없는(또는 남의) 꿈인지, 보관 중이 아닌 꿈인지. */
    private BusinessException failureReason(long memberId, long dreamId) {
        boolean exists = dreamMapper.findByIdAndMemberId(dreamId, memberId).isPresent();
        return new BusinessException(exists ? ErrorCode.DREAM_NOT_KEPT : ErrorCode.DREAM_NOT_FOUND);
    }

    /** 탈퇴: 데려가지 않은 꿈은 지우고, 다른 분이 데려간 꿈은 남기되 회원 연결만 끊는다. 탈퇴 트랜잭션 안에서 부른다 */
    public void removeForWithdrawal(long memberId) {
        dreamMapper.deleteNotGivenByMemberId(memberId);
        dreamMapper.detachMember(memberId);
    }
}
