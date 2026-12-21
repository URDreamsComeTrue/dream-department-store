package com.mongsang.dream.controller;

import com.mongsang.common.web.LoginMember;
import com.mongsang.dream.dto.NightmareNoteCreateRequest;
import com.mongsang.dream.dto.NightmareNoteImportRequest;
import com.mongsang.dream.dto.NightmareNoteImportResponse;
import com.mongsang.dream.dto.NightmareNoteListResponse;
import com.mongsang.dream.dto.NightmareNoteResponse;
import com.mongsang.dream.service.NightmareNoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 꿈 벽난로의 흉몽 쪽지. 로그인 회원만 서버에 저장한다 */
@RestController
@RequestMapping("/api/me/nightmare-notes")
public class NightmareNoteController {

    private final NightmareNoteService nightmareNoteService;

    public NightmareNoteController(NightmareNoteService nightmareNoteService) {
        this.nightmareNoteService = nightmareNoteService;
    }

    @GetMapping
    public NightmareNoteListResponse findMine(@LoginMember long memberId) {
        return NightmareNoteListResponse.from(nightmareNoteService.findMine(memberId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NightmareNoteResponse fold(
            @LoginMember long memberId, @Valid @RequestBody NightmareNoteCreateRequest request) {
        return NightmareNoteResponse.from(nightmareNoteService.fold(memberId, request.content()));
    }

    /** 로그인 전에 브라우저에 접어 둔 쪽지를 계정으로 옮긴다 */
    @PostMapping("/import")
    @ResponseStatus(HttpStatus.CREATED)
    public NightmareNoteImportResponse importNotes(
            @LoginMember long memberId, @Valid @RequestBody NightmareNoteImportRequest request) {
        return new NightmareNoteImportResponse(
                nightmareNoteService.foldAll(memberId, request.contents()).size());
    }

    /** 불에 던진다. DB에서 실제로 지운다 */
    @DeleteMapping("/{noteId}")
    public ResponseEntity<Void> burn(@LoginMember long memberId, @PathVariable long noteId) {
        nightmareNoteService.burn(memberId, noteId);
        return ResponseEntity.noContent().build();
    }
}
