<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { errorMessage } from '@/api/ApiError'
import { isMockApi } from '@/api/apiMode'
import { SOCIAL_PROVIDERS, startSocialLogin } from '@/api/socialAuth'
import PixelModal from '@/components/PixelModal.vue'
import {
  EMAIL_MAX_LENGTH,
  EMAIL_PATTERN,
  LOGIN_ID_PATTERN,
  NICKNAME_MAX_LENGTH,
  NICKNAME_MIN_LENGTH,
  PASSWORD_MIN_LENGTH,
  SIGNUP_GIFT,
} from '@/constants/policy'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'

// 로그인, 회원가입 모달 (S02, F03, F04, F06)
const dialog = useAuthDialogStore()
const session = useSessionStore()
const toast = useToastStore()

const pending = ref(false)
const error = ref('')

const loginForm = reactive({ loginIdOrEmail: '', password: '' })
const signupForm = reactive({
  nickname: '',
  loginId: '',
  email: '',
  password: '',
  passwordAgain: '',
})

const title = computed(() =>
  dialog.mode === 'signup' ? '꿈백화점 회원가입' : '꿈백화점에 입장하기',
)

watch(
  () => [dialog.isOpen, dialog.mode],
  () => {
    error.value = ''
  },
)

function setMode(mode) {
  dialog.open(mode, dialog.reason)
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
  const email = signupForm.email.trim()
  if (email.length > EMAIL_MAX_LENGTH || !EMAIL_PATTERN.test(email)) {
    return '이메일 형식을 확인해 주세요.'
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
      email: signupForm.email.trim(),
      password: signupForm.password,
    })
    finishLogin(member, `가입을 환영해요! 가입 선물 ${SIGNUP_GIFT} 별빛을 받았어요`)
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
    <div class="eyebrow">DREAM DEPARTMENT STORE</div>
    <h2 class="auth-title">{{ title }}</h2>
    <p v-if="dialog.reason" class="auth-reason">{{ dialog.reason }}</p>

    <div class="auth-tabs" role="tablist" aria-label="계정 선택">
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
      <label>
        이메일
        <input
          v-model="signupForm.email"
          name="email"
          type="email"
          :maxlength="EMAIL_MAX_LENGTH"
          autocomplete="email"
          required
        />
      </label>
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

    <div class="social-logins">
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
</style>
