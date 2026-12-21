package com.mongsang.wallet.controller;

import com.mongsang.common.web.LoginMember;
import com.mongsang.wallet.dto.StarCatcherPlayRequest;
import com.mongsang.wallet.dto.StarCatcherPlayResponse;
import com.mongsang.wallet.dto.StarCatcherTodayResponse;
import com.mongsang.wallet.service.StarCatcherService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 별빛 잡기 미니게임 (별빛 수첩) */
@RestController
@RequestMapping("/api/me/star-catcher")
public class StarCatcherController {

    private final StarCatcherService starCatcherService;

    public StarCatcherController(StarCatcherService starCatcherService) {
        this.starCatcherService = starCatcherService;
    }

    @GetMapping("/today")
    public StarCatcherTodayResponse today(@LoginMember long memberId) {
        return new StarCatcherTodayResponse(starCatcherService.remainingPlaysToday(memberId));
    }

    /** 끝까지 한 판만 보낸다. 하루 3판을 넘으면 409(W002) */
    @PostMapping("/plays")
    @ResponseStatus(HttpStatus.CREATED)
    public StarCatcherPlayResponse finishPlay(
            @LoginMember long memberId, @Valid @RequestBody StarCatcherPlayRequest request) {
        return StarCatcherPlayResponse.from(starCatcherService.finishPlay(memberId, request.caughtStars()));
    }
}
