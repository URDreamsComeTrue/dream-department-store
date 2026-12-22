<script setup>
import { computed, reactive, ref, watch } from 'vue'
import * as authApi from '@/api/authApi'
import { errorMessage } from '@/api/ApiError'
import { isMockApi } from '@/api/apiMode'
import { SOCIAL_PROVIDERS, startSocialLogin } from '@/api/socialAuth'
import PixelModal from '@/components/PixelModal.vue'
import {
  LOGIN_ID_PATTERN,
  NICKNAME_MAX_LENGTH,
  NICKNAME_MIN_LENGTH,
  PASSWORD_MIN_LENGTH,
  SIGNUP_GIFT,
} from '@/constants/policy'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'

// 로그인, 회원가입, 아이디/비밀번호 찾기 모달 (S02, F03~F06)
const dialog = useAuthDialogStore()
const session = useSessionStore()
const toast = useToastStore()

const SIGNUP_STATUS = '이메일 인증 후 가입할 수 있어요.'
const RECOVER_STATUS = '가입한 이메일을 인증해 주세요.'

const pending = ref(false)
const error = ref('')
/** @type {import('vue').Ref<'id' | 'password'>} */
const recoverMode = ref('id')

const loginForm = reactive({ loginIdOrEmail: '', password: '' })
const signupForm = reactive({
  nickname: '',
  loginId: '',
  email: '',
  code: '',
  password: '',
  passwordAgain: '',
})
const recoverForm = reactive({ email: '', code: '', loginId: '', newPassword: '' })
const verification = reactive({
  signup: { token: '', email: '', status: SIGNUP_STATUS },
  recover: { token: '', email: '', status: RECOVER_STATUS },
})

const title = computed(() => {
  if (dialog.mode === 'signup') return '꿈백화점 회원가입'
  if (dialog.mode === 'recover') return recoverMode.value === 'id' ? '아이디 찾기' : '비밀번호 찾기'
  return '꿈백화점에 입장하기'
})

watch(
  () => [dialog.isOpen, dialog.mode],
  () => {
    error.value = ''
  },
)

watch(
  () => signupForm.email,
  () => resetVerification('signup'),
)
watch(
  () => recoverForm.email,
  () => resetVerification('recover'),
)

function resetVerification(target) {
  verification[target].token = ''
  verification[target].status = target === 'signup' ? SIGNUP_STATUS : RECOVER_STATUS
}

function setMode(mode) {
  dialog.open(mode, dialog.reason)
}

function openRecover(mode) {
  recoverMode.value = mode
  resetVerification('recover')
  setMode('recover')
}

function setRecoverMode(mode) {
  recoverMode.value = mode
  error.value = ''
  resetVerification('recover')
}

/** 요청 하나가 끝날 때까지 버튼을 막아서 두 번 보내지 않게 합니다. */
async function run(task) {
  if (pending.value) return
  pending.value = true
  error.value = ''
  try {
    await task()
  } catch (caught) {
    error.value = errorMessage(caught)
  } finally {
    pending.value = false
  }
}

function sendCode(target) {
  const email = (target === 'signup' ? signupForm.email : recoverForm.email).trim()
  if (!email) {
    error.value = '이메일을 입력해 주세요.'
    return
  }
  return run(async () => {
    // 실제 서버는 본문 없이 202만 돌려줍니다. 목업 서버만 화면 확인용 mockCode를 줍니다.
    const result = await authApi.sendEmailVerification({
      email,
      purpose: target === 'signup' ? 'SIGNUP' : 'RECOVER',
    })
    const mockCode = result?.mockCode
    verification[target].status = mockCode
      ? `목업 인증번호 ${mockCode} · 10분 안에 입력해 주세요. 실제 메일은 보내지 않아요.`
      : '인증번호를 메일로 보냈어요. 10분 안에 입력해 주세요.'
  })
}

function confirmCode(target) {
  const form = target === 'signup' ? signupForm : recoverForm
  return run(async () => {
    const email = form.email.trim()
    const { verificationToken } = await authApi.confirmEmailVerification({
      email,
      purpose: target === 'signup' ? 'SIGNUP' : 'RECOVER',
      code: form.code.trim(),
    })
    verification[target].token = verificationToken
    verification[target].email = email
    verification[target].status = '이메일 인증이 완료됐어요.'
  })
}

function finishLogin(member, message) {
  dialog.close()
  loginForm.password = ''
  signupForm.password = ''
  signupForm.passwordAgain = ''
  toast.show(message ?? `어서 오세요, ${member.nickname} 님`)
}

function submitLogin() {
  return run(async () => {
    const member = await session.login({
      loginIdOrEmail: loginForm.loginIdOrEmail.trim(),
      password: loginForm.password,
    })
    finishLogin(member)
  })
}

function validateSignup() {
  const nickname = signupForm.nickname.trim()
  if (nickname.length < NICKNAME_MIN_LENGTH || nickname.length > NICKNAME_MAX_LENGTH) {
    return `닉네임은 ${NICKNAME_MIN_LENGTH}~${NICKNAME_MAX_LENGTH}자로 입력해 주세요.`
  }
  if (!LOGIN_ID_PATTERN.test(signupForm.loginId.trim().toLowerCase())) {
    return '아이디는 영문 소문자, 숫자, 밑줄 4~16자로 입력해 주세요.'
  }
  if (!verification.signup.token) {
    return '이메일 인증을 먼저 완료해 주세요.'
  }
  if (signupForm.password.length < PASSWORD_MIN_LENGTH) {
    return `비밀번호는 ${PASSWORD_MIN_LENGTH}자 이상 입력해 주세요.`
  }
  if (signupForm.password !== signupForm.passwordAgain) {
    return '비밀번호 확인이 일치하지 않아요.'
  }
  return ''
}

function submitSignup() {
  const problem = validateSignup()
  if (problem) {
    error.value = problem
    return
  }
  return run(async () => {
    const member = await session.signup({
      nickname: signupForm.nickname.trim(),
      loginId: signupForm.loginId.trim().toLowerCase(),
      email: verification.signup.email,
      password: signupForm.password,
      verificationToken: verification.signup.token,
    })
    resetVerification('signup')
    finishLogin(member, `가입을 환영해요! 가입 선물 ${SIGNUP_GIFT} 별빛을 받았어요`)
  })
}

function submitRecover() {
  if (!verification.recover.token) {
    error.value = '이메일 인증을 먼저 완료해 주세요.'
    return
  }
  if (recoverMode.value === 'password' && recoverForm.newPassword.length < PASSWORD_MIN_LENGTH) {
    error.value = `새 비밀번호는 ${PASSWORD_MIN_LENGTH}자 이상 입력해 주세요.`
    return
  }
  return run(async () => {
    const token = verification.recover.token
    // 인증 표는 한 번 쓰면 사라지므로, 성공이든 실패든 다시 인증받게 합니다.
    resetVerification('recover')
    if (recoverMode.value === 'id') {
      const { loginId } = await authApi.recoverId({ verificationToken: token })
      verification.recover.status = `가입한 아이디는 ${loginId} 이에요.`
      return
    }
    await authApi.resetPassword({
      loginId: recoverForm.loginId.trim().toLowerCase(),
      newPassword: recoverForm.newPassword,
      verificationToken: token,
    })
    loginForm.loginIdOrEmail = recoverForm.loginId.trim().toLowerCase()
    recoverForm.newPassword = ''
    setMode('login')
    toast.show('비밀번호를 바꿨어요. 새 비밀번호로 로그인해 주세요')
  })
}

/** @param {{ path: string, label: string }} provider */
function socialLogin(provider) {
  if (isMockApi) {
    error.value = `목업에서는 ${provider.label} 로그인을 쓸 수 없어요. 테스트 계정으로 로그인해 주세요.`
    return
  }
  startSocialLogin(provider.path)
}
</script>

<template>
  <PixelModal
    :open="dialog.isOpen"
    :busy="pending"
    label="꿈백화점 로그인"
    variant="auth"
    @close="dialog.close()"
  >
    <button
      v-if="dialog.mode === 'recover'"
      class="link-btn"
      type="button"
      @click="setMode('login')"
    >
      ← 로그인으로 돌아가기
    </button>
    <div class="eyebrow">DREAM DEPARTMENT STORE</div>
    <h2 class="auth-title">{{ title }}</h2>
    <p v-if="dialog.reason" class="auth-reason">{{ dialog.reason }}</p>

    <div v-if="dialog.mode !== 'recover'" class="auth-tabs" role="tablist" aria-label="계정 선택">
      <button
        type="button"
        role="tab"
        :aria-selected="dialog.mode === 'login'"
        @click="setMode('login')"
      >
        로그인
      </button>
      <button
        type="button"
        role="tab"
        :aria-selected="dialog.mode === 'signup'"
        @click="setMode('signup')"
      >
        회원가입
      </button>
    </div>

    <form v-if="dialog.mode === 'login'" class="auth-form" @submit.prevent="submitLogin">
      <label>
        아이디 또는 이메일
        <input
          v-model="loginForm.loginIdOrEmail"
          name="loginIdOrEmail"
          type="text"
          autocomplete="username"
          required
        />
      </label>
      <label>
        비밀번호
        <input
          v-model="loginForm.password"
          name="password"
          type="password"
          autocomplete="current-password"
          required
        />
      </label>
      <p class="auth-error" role="status" aria-live="polite">{{ error }}</p>
      <button class="pbtn" type="submit" :disabled="pending">로그인하기</button>
    </form>

    <div v-if="dialog.mode === 'login'" class="auth-links">
      <button type="button" @click="openRecover('id')">아이디 찾기</button>
      <span aria-hidden="true">|</span>
      <button type="button" @click="openRecover('password')">비밀번호 찾기</button>
    </div>

    <form v-if="dialog.mode === 'signup'" class="auth-form" @submit.prevent="submitSignup">
      <label>
        닉네임
        <input
          v-model="signupForm.nickname"
          name="nickname"
          type="text"
          :maxlength="NICKNAME_MAX_LENGTH"
          autocomplete="nickname"
          required
        />
      </label>
      <label>
        아이디
        <input
          v-model="signupForm.loginId"
          name="loginId"
          type="text"
          minlength="4"
          maxlength="16"
          autocomplete="username"
          title="영문, 숫자, 밑줄을 사용해 4~16자로 입력해 주세요."
          required
        />
      </label>
      <div class="auth-inline">
        <label>
          이메일
          <input
            v-model="signupForm.email"
            name="email"
            type="email"
            autocomplete="email"
            required
          />
        </label>
        <button class="pbtn ghost" type="button" :disabled="pending" @click="sendCode('signup')">
          인증번호 받기
        </button>
      </div>
      <div class="auth-inline">
        <label>
          인증번호
          <input
            v-model="signupForm.code"
            name="code"
            type="text"
            inputmode="numeric"
            maxlength="6"
            placeholder="6자리"
          />
        </label>
        <button class="pbtn ghost" type="button" :disabled="pending" @click="confirmCode('signup')">
          인증 확인
        </button>
      </div>
      <p class="verification-note" data-testid="signup-verify-status">
        {{ verification.signup.status }}
      </p>
      <label>
        비밀번호
        <input
          v-model="signupForm.password"
          name="password"
          type="password"
          :minlength="PASSWORD_MIN_LENGTH"
          autocomplete="new-password"
          required
        />
      </label>
      <label>
        비밀번호 확인
        <input
          v-model="signupForm.passwordAgain"
          name="passwordAgain"
          type="password"
          :minlength="PASSWORD_MIN_LENGTH"
          autocomplete="new-password"
          required
        />
      </label>
      <p class="auth-error" role="status" aria-live="polite">{{ error }}</p>
      <button class="pbtn" type="submit" :disabled="pending">회원가입하고 입장하기</button>
    </form>

    <div v-if="dialog.mode === 'recover'" class="auth-form">
      <div class="auth-tabs" role="tablist" aria-label="계정 찾기">
        <button
          type="button"
          role="tab"
          :aria-selected="recoverMode === 'id'"
          @click="setRecoverMode('id')"
        >
          아이디 찾기
        </button>
        <button
          type="button"
          role="tab"
          :aria-selected="recoverMode === 'password'"
          @click="setRecoverMode('password')"
        >
          비밀번호 찾기
        </button>
      </div>
      <label v-if="recoverMode === 'password'">
        아이디
        <input
          v-model="recoverForm.loginId"
          name="recoverLoginId"
          type="text"
          autocomplete="username"
        />
      </label>
      <div class="auth-inline">
        <label>
          가입한 이메일
          <input
            v-model="recoverForm.email"
            name="recoverEmail"
            type="email"
            autocomplete="email"
          />
        </label>
        <button class="pbtn ghost" type="button" :disabled="pending" @click="sendCode('recover')">
          인증번호 받기
        </button>
      </div>
      <div class="auth-inline">
        <label>
          인증번호
          <input
            v-model="recoverForm.code"
            name="recoverCode"
            type="text"
            inputmode="numeric"
            maxlength="6"
            placeholder="6자리"
          />
        </label>
        <button
          class="pbtn ghost"
          type="button"
          :disabled="pending"
          @click="confirmCode('recover')"
        >
          인증 확인
        </button>
      </div>
      <label v-if="recoverMode === 'password'">
        새 비밀번호
        <input
          v-model="recoverForm.newPassword"
          name="newPassword"
          type="password"
          :minlength="PASSWORD_MIN_LENGTH"
          autocomplete="new-password"
        />
      </label>
      <p class="auth-error" role="status" aria-live="polite">{{ error }}</p>
      <button class="pbtn" type="button" :disabled="pending" @click="submitRecover">
        {{ recoverMode === 'id' ? '아이디 확인하기' : '비밀번호 변경하기' }}
      </button>
      <p class="verification-note" data-testid="recover-verify-status">
        {{ verification.recover.status }}
      </p>
    </div>

    <div v-if="dialog.mode !== 'recover'" class="social-logins">
      <button
        v-for="provider in SOCIAL_PROVIDERS"
        :key="provider.path"
        :class="provider.className"
        type="button"
        :disabled="pending"
        @click="socialLogin(provider)"
      >
        {{ provider.label }}로 계속하기
      </button>
    </div>
    <p v-if="isMockApi && dialog.mode !== 'login'" class="auth-note">
      지금은 서버 없이 브라우저 안의 목업으로 동작해요. 실제로 쓰는 비밀번호는 입력하지 마세요.
    </p>
  </PixelModal>
</template>

<style scoped>
.auth-title {
  margin-bottom: 14px;
}

.auth-reason {
  margin: -6px 0 8px;
  color: var(--gold);
  font-size: 13px;
}

.auth-tabs {
  display: flex;
  gap: 8px;
  margin: 12px 0 18px;
}

.auth-tabs button {
  flex: 1;
  font: inherit;
  cursor: pointer;
  padding: 8px;
  color: var(--ink);
  background: var(--box-lo);
  border: 3px solid var(--edge);
  white-space: nowrap;
}

.auth-tabs button[aria-selected='true'] {
  background: var(--gold);
  color: var(--edge);
}

.auth-form {
  display: grid;
  gap: 12px;
}

.auth-form label {
  display: grid;
  gap: 5px;
  font-size: 12px;
  margin: 0;
}

.auth-form input {
  width: 100%;
  padding: 10px;
  font: inherit;
  color: var(--ink);
  background: var(--box-lo);
  border: 3px solid var(--edge);
}

.auth-form .pbtn {
  margin-top: 4px;
}

.auth-inline {
  display: flex;
  align-items: end;
  gap: 8px;
}

.auth-inline label {
  flex: 1;
  min-width: 0;
}

.auth-inline .pbtn {
  padding: 9px;
  font-size: 11px;
  white-space: nowrap;
}

.social-logins {
  display: grid;
  gap: 7px;
  margin-top: 17px;
  padding-top: 15px;
  border-top: 2px dashed var(--gold-lo);
}

.social-logins button {
  font: inherit;
  cursor: pointer;
  padding: 9px;
  border: 2px solid var(--edge);
  color: #2e283a;
}

.social-logins .google {
  background: #fff;
}

.social-logins .kakao {
  background: #fee500;
}

.social-logins .naver {
  background: #2dbb65;
  color: #fff;
}

.verification-note {
  font-size: 11px;
  color: var(--muted);
  margin: 0;
}

.auth-error {
  margin: 2px 0 4px;
  color: #ffb2bc;
  font-size: 12px;
}

.auth-error:empty {
  display: none;
}

.auth-note {
  margin: 12px 0 0;
  color: var(--muted);
  font-size: 11px;
}

.link-btn {
  font: inherit;
  font-size: 12px;
  background: none;
  border: 0;
  color: var(--gold);
  cursor: pointer;
  padding: 0;
  margin: 0 0 10px;
}

.auth-links {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
  margin-top: 14px;
  color: var(--muted);
  font-size: 12px;
}

.auth-links button {
  font: inherit;
  font-size: 12px;
  background: none;
  border: 0;
  padding: 0;
  color: var(--gold);
  cursor: pointer;
  text-decoration: underline;
  text-underline-offset: 3px;
}
</style>
