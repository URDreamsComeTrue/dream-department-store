import { ref } from 'vue'
import { defineStore } from 'pinia'

/**
 * 로그인/회원가입 모달(S02)을 어디서든 열 수 있게 하는 스토어입니다.
 * 로그인이 필요한 버튼은 open('login', '로그인하면 꿈을 보관할 수 있어요')처럼 부릅니다.
 */
export const useAuthDialogStore = defineStore('authDialog', () => {
  const isOpen = ref(false)
  /** @type {import('vue').Ref<'login' | 'signup' | 'recover'>} */
  const mode = ref('login')
  const reason = ref('')

  /**
   * @param {'login' | 'signup' | 'recover'} [nextMode]
   * @param {string} [nextReason] 왜 로그인이 필요한지 안내 문구
   */
  function open(nextMode = 'login', nextReason = '') {
    mode.value = nextMode
    reason.value = nextReason
    isOpen.value = true
  }

  function close() {
    isOpen.value = false
    reason.value = ''
  }

  return { isOpen, mode, reason, open, close }
})
