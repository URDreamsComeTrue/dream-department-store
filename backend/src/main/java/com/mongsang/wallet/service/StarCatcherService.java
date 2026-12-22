package com.mongsang.wallet.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.StarlightPolicy;
import com.mongsang.wallet.domain.StarCatcherPlay;
import com.mongsang.wallet.domain.StarCatcherResult;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.mapper.StarCatcherPlayMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 별빛 잡기 미니게임 (F37). 하루 3판, 한 판 최대 20 별빛. 끝까지 한 판만 서버에 보낸다.
 *
 * <p>"오늘 몇 판 했는지 세고, 3판 미만이면 넣기"는 두 요청이 동시에 세면 둘 다 2판으로 보고 4판째가 들어갈 수 있다. 그래서 먼저 내
 * 지갑 행을 잠가(SELECT ... FOR UPDATE) 같은 회원의 요청을 한 줄로 세운 뒤 센다.
 *
 * <p>점수는 브라우저가 계산하므로 완전한 부정 방지는 어렵다. 한 판 상한과 하루 판 수를 서버가 지키는 것으로 시작한다.
 */
@Service
public class StarCatcherService {

    private final StarCatcherPlayMapper starCatcherPlayMapper;
    private final WalletService walletService;
    private final Clock clock;

    public StarCatcherService(StarCatcherPlayMapper starCatcherPlayMapper, WalletService walletService, Clock clock) {
        this.starCatcherPlayMapper = starCatcherPlayMapper;
        this.walletService = walletService;
        this.clock = clock;
    }

    /** 오늘 남은 판 수 */
    public int remainingPlaysToday(long memberId) {
        int used = starCatcherPlayMapper.countByMemberIdAndDate(memberId, LocalDate.now(clock));
        return Math.max(0, StarlightPolicy.STAR_CATCHER_PLAYS_PER_DAY - used);
    }

    @Transactional
    public StarCatcherResult finishPlay(long memberId, int caughtStars) {
        walletService.lockMine(memberId);
        LocalDateTime now = LocalDateTime.now(clock);
        int used = starCatcherPlayMapper.countByMemberIdAndDate(memberId, now.toLocalDate());
        if (used >= StarlightPolicy.STAR_CATCHER_PLAYS_PER_DAY) {
            throw new BusinessException(ErrorCode.STAR_CATCHER_DAILY_LIMIT);
        }

        int reward = StarlightPolicy.starCatcherReward(caughtStars);
        starCatcherPlayMapper.insert(new StarCatcherPlay(null, memberId, now.toLocalDate(), caughtStars, reward, now));
        int balance = reward > 0
                ? walletService.earn(memberId, reward, StarlightReason.STAR_CATCHER, "별빛 잡기", null)
                : walletService.getBalance(memberId);
        int remaining = StarlightPolicy.STAR_CATCHER_PLAYS_PER_DAY - used - 1;
        return new StarCatcherResult(reward, remaining, balance);
    }
}
