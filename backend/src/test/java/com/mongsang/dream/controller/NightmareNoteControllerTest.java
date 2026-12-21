package com.mongsang.dream.controller;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.domain.NightmareNote;
import com.mongsang.dream.service.NightmareNoteService;
import com.mongsang.support.TestLogin;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(NightmareNoteController.class)
class NightmareNoteControllerTest {

    private static final String URL = "/api/me/nightmare-notes";
    private static final NightmareNote NOTE = new NightmareNote(5L, 1L, "쫓기는 꿈", LocalDateTime.of(2026, 12, 21, 9, 0));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NightmareNoteService nightmareNoteService;

    @Test
    @DisplayName("내 쪽지 목록을 notes로 돌려준다")
    void list() throws Exception {
        given(nightmareNoteService.findMine(1L)).willReturn(List.of(NOTE));

        mockMvc.perform(get(URL).with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes[0].id").value(5))
                .andExpect(jsonPath("$.notes[0].content").value("쫓기는 꿈"))
                .andExpect(jsonPath("$.notes[0].createdAt").value("2026-12-21T09:00:00+09:00"));
    }

    @Test
    @DisplayName("쪽지를 접으면 201, 옮기기는 옮긴 수를 돌려준다")
    void foldAndImport() throws Exception {
        given(nightmareNoteService.fold(1L, "쫓기는 꿈")).willReturn(NOTE);
        given(nightmareNoteService.foldAll(1L, List.of("첫 쪽지", "둘째 쪽지"))).willReturn(List.of(NOTE, NOTE));

        mockMvc.perform(post(URL)
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"쫓기는 꿈\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
        mockMvc.perform(post(URL + "/import")
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contents\":[\"첫 쪽지\",\"둘째 쪽지\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imported").value(2));
    }

    @Test
    @DisplayName("101장 넘게 옮기려 하거나 내용이 없으면 400이고 Service를 부르지 않는다")
    void invalidImport() throws Exception {
        String many = "[" + String.join(",", java.util.Collections.nCopies(101, "\"쪽지\"")) + "]";
        mockMvc.perform(post(URL + "/import")
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contents\":" + many + "}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(URL)
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        verify(nightmareNoteService, never()).foldAll(anyLong(), anyList());
    }

    @Test
    @DisplayName("태우면 204, 없는 쪽지는 404(N001), 로그인하지 않으면 401")
    void burn() throws Exception {
        willThrow(new BusinessException(ErrorCode.NOTE_NOT_FOUND))
                .given(nightmareNoteService)
                .burn(1L, 9L);

        mockMvc.perform(delete(URL + "/5").with(TestLogin.member(1L))).andExpect(status().isNoContent());
        verify(nightmareNoteService).burn(1L, 5L);
        mockMvc.perform(delete(URL + "/9").with(TestLogin.member(1L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("N001"));
        mockMvc.perform(delete(URL + "/5")).andExpect(status().isUnauthorized());
    }
}
