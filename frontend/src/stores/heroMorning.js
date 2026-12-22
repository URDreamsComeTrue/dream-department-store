import { ref } from 'vue'
import { defineStore } from 'pinia'

/**
 * 첫 화면에서 "자다가 일어나는" 장면을 이미 본 회원을 기억합니다.
 * 로그인하거나 새로 고친 뒤 한 번만 보여 주고, 다른 화면에 갔다 오면 서 있는 모습으로 나옵니다.
 */
export const useHeroMorningStore = defineStore('heroMorning', () => {
  const wokenMemberId = ref(null)

  /** @param {number | null} memberId 로그아웃하면 null */
  function remember(memberId) {
    wokenMemberId.value = memberId
  }

  return { wokenMemberId, remember }
})
