package com.mongsang.member.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.member.domain.SignupForm;
import com.mongsang.member.domain.VerificationPurpose;
import com.mongsang.member.mail.VerificationMailer;
import com.mongsang.member.service.AuthService;
import com.mongsang.member.service.EmailVerificationService;
import com.mongsang.support.ConcurrentExecutor;
import com.mongsang.support.ConcurrentExecutor.Outcome;
import com.mongsang.support.DatabaseCleaner;
import com.mongsang.support.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 진짜 MySQL에서 인증번호 -> 가입 -> 세션 -> 로그아웃 -> 로그인 흐름과, 동시에 같은 아이디로 가입하는 경우를 확인한다. */
@IntegrationTest
@AutoConfigureMockMvc
class AuthFlowTest {

    private static final String EMAIL = "dreamer@example.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmailVerificationService emailVerificationService;

    @Autowired
    private AuthService authService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private VerificationMailer verificationMailer;

    @MockitoBean
    private DreamClassifier dreamClassifier;

    @BeforeEach
    void setUp() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @AfterEach
    void tearDown() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @Test
    @DisplayName("인증번호를 받아 가입하면 바로 로그인되고 별빛 100을 받는다. 로그아웃 뒤에는 401, 다시 로그인하면 된다")
    void signupLoginLogout() throws Exception {
        mockMvc.perform(post("/api/auth/email-verifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"Dreamer@Example.com\",\"purpose\":\"SIGNUP\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$").doesNotExist());
        String code = sentCode(VerificationPurpose.SIGNUP);

        MvcResult confirmed = mockMvc.perform(post("/api/auth/email-verifications/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + EMAIL + "\",\"purpose\":\"SIGNUP\",\"code\":\"" + code + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String token = JsonPath.read(confirmed.getResponse().getContentAsString(), "$.verificationToken");

        MvcResult signedUp = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"별지기\",\"loginId\":\"Dreamer\",\"email\":\"" + EMAIL
                                + "\",\"password\":\"password1\",\"verificationToken\":\"" + token + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.member.loginId").value("dreamer"))
                .andExpect(jsonPath("$.member.balance").value(100))
                .andExpect(jsonPath("$.member.hasPassword").value(true))
                .andReturn();
        MockHttpSession session = (MockHttpSession) signedUp.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("별지기"));
        mockMvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginIdOrEmail\":\"" + EMAIL + "\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("A002"));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginIdOrEmail\":\"DREAMER\",\"password\":\"password1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.member.nickname").value("별지기"));

        // 같은 표로 다시 가입할 수 없다
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"별지기\",\"loginId\":\"other\",\"email\":\"" + EMAIL
                                + "\",\"password\":\"password1\",\"verificationToken\":\"" + token + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("A004"));
    }

    @Test
    @DisplayName("로그인하면 예전 세션은 버리고 새 세션을 만든다 (세션 고정 방지)")
    void newSessionOnLogin() throws Exception {
        signupDirectly("dreamer", EMAIL);
        MockHttpSession before = new MockHttpSession();

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .session(before)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginIdOrEmail\":\"dreamer\",\"password\":\"password1\"}"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(before.isInvalid()).isTrue();
        assertThat(result.getRequest().getSession(false)).isNotSameAs(before);
    }

    @Test
    @DisplayName("같은 아이디로 5명이 동시에 가입해도 한 명만 되고, 나머지는 409(A001)이며 표는 되살아난다")
    void concurrentSignup() throws InterruptedException {
        String[] tokens = new String[5];
        for (int i = 0; i < 5; i++) {
            tokens[i] = verifiedToken("user" + i + "@example.com");
        }

        List<Outcome<Long>> outcomes = ConcurrentExecutor.runAtOnce(
                5,
                i -> () -> authService
                        .signup(new SignupForm("별지기", "dreamer", "user" + i + "@example.com", "password1", tokens[i]))
                        .getId());

        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertThat(outcomes)
                .filteredOn(o -> !o.isSuccess())
                .allSatisfy(o -> assertThat(((BusinessException) o.error()).getErrorCode())
                        .isEqualTo(ErrorCode.DUPLICATE_ACCOUNT));
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM member", Integer.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM wallet", Integer.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM email_verification", Integer.class))
                .isEqualTo(4);
    }

    @Test
    @DisplayName("비밀번호를 잊으면 계정 찾기 인증 뒤 새 비밀번호로 바꾸고 로그인할 수 있다")
    void resetPassword() throws Exception {
        signupDirectly("dreamer", EMAIL);
        emailVerificationService.request(EMAIL, VerificationPurpose.RECOVER);
        String token = emailVerificationService.confirm(
                EMAIL, VerificationPurpose.RECOVER, sentCode(VerificationPurpose.RECOVER));

        mockMvc.perform(post("/api/auth/password-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginId\":\"dreamer\",\"newPassword\":\"new-password\",\"verificationToken\":\""
                                + token + "\"}"))
                .andExpect(status().isNoContent());

        assertThat(authService.login("dreamer", "new-password").getEmail()).isEqualTo(EMAIL);
    }

    private void signupDirectly(String loginId, String email) {
        String token = verifiedToken(email);
        authService.signup(new SignupForm("별지기", loginId, email, "password1", token));
    }

    private String verifiedToken(String email) {
        clearInvocations(verificationMailer);
        emailVerificationService.request(email, VerificationPurpose.SIGNUP);
        return emailVerificationService.confirm(
                email, VerificationPurpose.SIGNUP, sentCode(VerificationPurpose.SIGNUP));
    }

    private String sentCode(VerificationPurpose purpose) {
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(verificationMailer, atLeastOnce()).send(anyString(), eq(purpose), code.capture());
        clearInvocations(verificationMailer);
        return code.getValue();
    }
}
