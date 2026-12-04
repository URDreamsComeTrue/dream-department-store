package com.mongsang.wallet.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.StarlightPolicy;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.dto.AttendanceResponse;
import com.mongsang.wallet.mapper.AttendanceMapper;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceService {

    private final AttendanceMapper attendanceMapper;
    private final WalletService walletService;
    private final Clock clock;

    public AttendanceService(AttendanceMapper attendanceMapper, WalletService walletService, Clock clock) {
        this.attendanceMapper = attendanceMapper;
        this.walletService = walletService;
        this.clock = clock;
    }

    /**
     * 오늘 출석하고 별빛 10을 받는다.
     *
     * <p>"오늘 출석했는지 SELECT로 확인 -> 없으면 INSERT" 방식은 버튼이 동시에 두 번 눌리면 둘 다 통과한다. 그래서 확인 없이 바로
     * INSERT하고, DB의 UNIQUE 키가 두 번째 요청을 거절하게 한다.
     */
    @Transactional
    public AttendanceResponse attend(long memberId) {
        LocalDate today = LocalDate.now(clock);
        try {
            attendanceMapper.insertAttendance(memberId, today);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.ALREADY_ATTENDED);
        }
        int balance = walletService.earn(memberId, StarlightPolicy.ATTENDANCE_REWARD, StarlightReason.ATTENDANCE, null);
        return new AttendanceResponse(today, StarlightPolicy.ATTENDANCE_REWARD, balance);
    }
}
