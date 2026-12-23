package com.mongsang.bubble.service;

import com.mongsang.bubble.domain.ActiveEffect;
import com.mongsang.bubble.domain.ConstellationStar;
import com.mongsang.bubble.domain.PurchaseDetail;
import com.mongsang.bubble.domain.PurchaseStatus;
import com.mongsang.bubble.domain.PurchaseView;
import com.mongsang.bubble.domain.StarRelease;
import com.mongsang.bubble.mapper.ConstellationStarMapper;
import com.mongsang.bubble.mapper.PurchaseMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.BubblePolicy;
import com.mongsang.common.policy.ConstellationPolicy;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.service.DreamService;
import com.mongsang.wallet.service.WalletService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 데려온 꿈 (F18 목록, F19 봉인 열기, F20 꿈 효과, F21 별로 놓아주기).
 *
 * <p>상태는 KEPT(데려옴)와 APPLIED(효과 중)를 오가다가 STAR(별이 됨)로 끝난다. 효과 중인 꿈은 늘 하나이고, 24시간은 꿈마다 처음
 * 적용한 때부터 센다(적용이 풀려도 계속 흐른다). 상태를 바꿀 때는 "지금 상태가 이것일
 * 때만" 조건부 UPDATE를 써서, 같은 요청이 동시에 두 번 와도 별이 두 개 생기지 않는다. (UNIQUE purchase_id도 한 번 더 막는다)
 *
 * <p>효과 24시간이 지난 꿈은 따로 예약 작업을 돌리지 않고, 목록이나 프로필을 볼 때 그 자리에서 별로 바꾼다.
 */
@Service
public class PurchaseService {

    /** 판매자가 지운 적 없는 꿈이지만, 만에 하나 이야기가 없을 때 보여 줄 문구 */
    private static final String MISSING_CONTENT = "기록이 남아 있지 않은 꿈이에요.";

    private final PurchaseMapper purchaseMapper;
    private final ConstellationStarMapper constellationStarMapper;
    private final DreamService dreamService;
    private final WalletService walletService;
    private final Clock clock;

    public PurchaseService(
            PurchaseMapper purchaseMapper,
            ConstellationStarMapper constellationStarMapper,
            DreamService dreamService,
            WalletService walletService,
            Clock clock) {
        this.purchaseMapper = purchaseMapper;
        this.constellationStarMapper = constellationStarMapper;
        this.dreamService = dreamService;
        this.walletService = walletService;
        this.clock = clock;
    }

    /** 데려온 꿈 목록 (최신순). 효과가 끝난 꿈은 먼저 별로 바꾼다 */
    @Transactional
    public List<PurchaseView> findMine(long buyerId) {
        settleExpiredEffects(buyerId);
        return purchaseMapper.findViewsByBuyerId(buyerId);
    }

    /** 봉인 속 꿈 이야기. 구매자에게만 보여 준다 */
    public PurchaseDetail getDetail(long buyerId, long purchaseId) {
        PurchaseView view = getMine(buyerId, purchaseId);
        Optional<Dream> dream = dreamService.findById(view.dreamId());
        return new PurchaseDetail(
                view,
                dream.map(Dream::getContent).orElse(MISSING_CONTENT),
                dream.map(Dream::getReading).orElse(""));
    }

    /** 봉인을 연 시각을 남긴다. 처음 한 번만 남고, 다시 열어도 오류가 아니다 */
    public void open(long buyerId, long purchaseId) {
        if (purchaseMapper.markOpened(purchaseId, buyerId, now()) == 0) {
            getMine(buyerId, purchaseId);
        }
    }

    /**
     * 꿈 효과를 적용한다. 효과는 한 번에 하나라서, 다른 꿈이 효과 중이면 그 꿈의 적용을 먼저 푼다.
     *
     * <p>24시간은 처음 적용할 때 정해지고 다시 적용해도 늘어나지 않는다. 24시간 안에는 몇 번이든 바꿔 가며 적용할 수 있고, 이미 효과
     * 중인 꿈을 또 적용하면 아무것도 바꾸지 않는다.
     *
     * <p>"이전 꿈 풀기 -> 새 꿈 적용하기"는 두 꿈을 동시에 적용하면 둘 다 효과 중으로 남을 수 있어서, 내 지갑 행을 잠가 같은 회원의
     * 요청을 한 줄로 세운다.
     *
     * @return 효과가 끝나는 시각
     */
    @Transactional
    public LocalDateTime applyEffect(long buyerId, long purchaseId) {
        walletService.lockMine(buyerId);
        settleExpiredEffects(buyerId);
        PurchaseView view = getMine(buyerId, purchaseId);
        if (!view.isOpened()) {
            throw new BusinessException(ErrorCode.PURCHASE_NOT_OPENED);
        }
        if (view.status() == PurchaseStatus.APPLIED) {
            return view.effectUntil();
        }
        if (view.status() == PurchaseStatus.STAR) {
            throw new BusinessException(ErrorCode.EFFECT_ALREADY_USED);
        }
        LocalDateTime now = now();
        purchaseMapper
                .findActiveEffect(buyerId, now)
                .ifPresent(active -> purchaseMapper.clearEffect(active.id(), buyerId));
        LocalDateTime effectUntil =
                view.effectUntil() != null ? view.effectUntil() : now.plus(BubblePolicy.EFFECT_DURATION);
        if (purchaseMapper.applyEffect(purchaseId, buyerId, effectUntil) == 0) {
            throw new BusinessException(ErrorCode.EFFECT_ALREADY_USED);
        }
        return effectUntil;
    }

    /** 효과 중인 꿈을 별로 놓아준다. 별자리에 별 하나가 생긴다 */
    @Transactional
    public StarRelease release(long buyerId, long purchaseId) {
        PurchaseView view = getMine(buyerId, purchaseId);
        LocalDateTime now = now();
        if (purchaseMapper.markStar(purchaseId, buyerId, now) == 0) {
            throw new BusinessException(ErrorCode.EFFECT_NOT_ACTIVE);
        }
        insertStar(buyerId, view, now);
        int starCount = constellationStarMapper.countByMemberIdAndTag(buyerId, view.tag());
        int needed = ConstellationPolicy.starsNeeded(view.tag());
        long starId = constellationStarMapper.findIdByPurchaseId(purchaseId);
        return new StarRelease(starId, view.tag(), starCount, needed, starCount >= needed);
    }

    /** 지금 캐릭터 주변에 나타나는 꿈 효과. 끝난 효과는 먼저 별로 바꾼다 */
    @Transactional
    public Optional<ActiveEffect> findActiveEffect(long buyerId) {
        settleExpiredEffects(buyerId);
        return purchaseMapper
                .findActiveEffect(buyerId, now())
                .map(view -> new ActiveEffect(view.id(), view.tag(), view.effectUntil()));
    }

    /** 내 별 전부 (오래된 순). 끝난 효과는 먼저 별로 바꾼다 */
    @Transactional
    public List<ConstellationStar> findMyStars(long memberId) {
        settleExpiredEffects(memberId);
        return constellationStarMapper.findByMemberId(memberId);
    }

    /** 내가 데려온 꿈 하나. 끝난 효과는 먼저 별로 바꾼다. 남의 것이면 404(P001). 고마운 마음 보내기가 쓴다 */
    @Transactional
    public PurchaseView getMineSettled(long buyerId, long purchaseId) {
        settleExpiredEffects(buyerId);
        return getMine(buyerId, purchaseId);
    }

    /** 꿈병에 쌓인 방울 기운 (데려온 순서, 오래된 것부터) */
    public List<DreamTag> findFlaskTags(long buyerId) {
        return purchaseMapper.findTagsByBuyerId(buyerId);
    }

    /** 24시간이 지난 꿈을 별로 바꾼다. 적용이 풀려 있던 꿈도 마찬가지다. 같은 회원의 조회가 동시에 와도 조건부 UPDATE라 별은 한 번만 생긴다 */
    private void settleExpiredEffects(long buyerId) {
        LocalDateTime now = now();
        for (long purchaseId : purchaseMapper.findExpiredEffectIds(buyerId, now)) {
            if (purchaseMapper.markExpiredStar(purchaseId, buyerId, now) == 1) {
                insertStar(buyerId, getMine(buyerId, purchaseId), now);
            }
        }
    }

    private void insertStar(long buyerId, PurchaseView view, LocalDateTime now) {
        constellationStarMapper.insert(new ConstellationStar(null, buyerId, view.id(), view.tag(), view.mood(), now));
    }

    /** 내가 데려온 꿈 하나를 그대로 읽는다(끝난 효과를 별로 바꾸지 않는다). 남의 것이면 404(P001) */
    public PurchaseView getMine(long buyerId, long purchaseId) {
        return purchaseMapper
                .findViewByIdAndBuyerId(purchaseId, buyerId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PURCHASE_NOT_FOUND));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
