package com.mongsang.dream.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.DreamPolicy;
import com.mongsang.dream.domain.NightmareNote;
import com.mongsang.dream.mapper.NightmareNoteMapper;
import com.mongsang.wallet.service.WalletService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 꿈 벽난로의 흉몽 쪽지 (F26, F27). 로그인 회원의 쪽지만 DB에 둔다. 불에 던지면 DB에서 바로 지운다.
 *
 * <p>한 회원이 둘 수 있는 쪽지 수(100장)는 "세어 보고 넣기"라서, 같은 회원의 요청이 동시에 오면 둘 다 99장으로 보고 101장이 될
 * 수 있다. 그래서 넣기 전에 회원의 지갑 행을 잠가(WalletService.lockMine) 같은 회원의 요청을 한 줄로 세운다. 지갑 행은 회원마다
 * 하나뿐이라 "회원별 잠금"으로 쓰기 알맞다.
 */
@Service
public class NightmareNoteService {

    private final NightmareNoteMapper nightmareNoteMapper;
    private final WalletService walletService;
    private final Clock clock;

    public NightmareNoteService(NightmareNoteMapper nightmareNoteMapper, WalletService walletService, Clock clock) {
        this.nightmareNoteMapper = nightmareNoteMapper;
        this.walletService = walletService;
        this.clock = clock;
    }

    public List<NightmareNote> findMine(long memberId) {
        return nightmareNoteMapper.findByMemberId(memberId);
    }

    /** 쪽지 한 장을 접어 둔다 */
    @Transactional
    public NightmareNote fold(long memberId, String content) {
        return foldAll(memberId, List.of(content)).getFirst();
    }

    /**
     * 로그인 전에 브라우저에 접어 둔 쪽지들을 계정으로 옮긴다. 하나라도 길이가 맞지 않으면 아무것도 옮기지 않는다.
     *
     * @return 옮긴 쪽지 (최신순)
     */
    @Transactional
    public List<NightmareNote> foldAll(long memberId, List<String> contents) {
        if (contents.isEmpty()) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<NightmareNote> notes = contents.stream()
                .map(content -> new NightmareNote(null, memberId, normalize(content), now))
                .toList();

        walletService.lockMine(memberId);
        int count = nightmareNoteMapper.countByMemberId(memberId);
        if (count + notes.size() > DreamPolicy.NOTE_MAX_COUNT) {
            throw new BusinessException(ErrorCode.NOTE_TOO_MANY);
        }
        nightmareNoteMapper.insertAll(notes);
        return nightmareNoteMapper.findLatest(memberId, notes.size());
    }

    /** 쪽지를 불에 던진다. DB에서 실제로 지운다. 남의 쪽지면 없는 것처럼 404 */
    public void burn(long memberId, long noteId) {
        if (nightmareNoteMapper.delete(noteId, memberId) == 0) {
            throw new BusinessException(ErrorCode.NOTE_NOT_FOUND);
        }
    }

    private static String normalize(String content) {
        String text = content == null ? "" : content.strip();
        if (text.length() < DreamPolicy.NOTE_MIN_LENGTH || text.length() > DreamPolicy.NOTE_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return text;
    }
}
