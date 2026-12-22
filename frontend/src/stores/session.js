import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import * as authApi from '@/api/authApi'

/**
 * 로그인한 회원 정보(GET /auth/me)를 들고 있는 스토어입니다.
 * 헤더의 별빛 잔액, 출석 점, 소식 점, 안내 NPC가 모두 여기서 나옵니다.
 * 잔액은 화면에서 계산하지 않고, 서버 응답의 balance로만 바꿉니다.
 */
export const useSessionStore = defineStore('session', () => {
  const me = ref(null)
  const loaded = ref(false)
  let loading = null

  const isLoggedIn = computed(() => me.value !== null)
  const guideNpc = computed(() => me.value?.profile?.guideNpc ?? 'luna')

  /** 서버에 현재 로그인 상태를 물어봅니다. 동시에 여러 번 불려도 요청은 한 번만 보냅니다. */
  function load() {
    if (!loading) {
      loading = authApi
        .fetchMe()
        .then((member) => {
          me.value = member
        })
        .catch((error) => {
          if (error?.status !== 401) {
            throw error
          }
          me.value = null
        })
        .finally(() => {
          loaded.value = true
          loading = null
        })
    }
    return loading
  }

  async function login(payload) {
    const { member } = await authApi.login(payload)
    me.value = member
    return member
  }

  async function signup(payload) {
    const { member } = await authApi.signup(payload)
    me.value = member
    return member
  }

  async function logout() {
    try {
      await authApi.logout()
    } catch (error) {
      // 서버에서 이미 로그인이 풀렸으면(401) 로그아웃은 이미 된 것입니다.
      if (error?.status !== 401) {
        throw error
      }
    } finally {
      me.value = null
    }
  }

  /** 서버가 로그인이 풀렸다고 하면(401) 화면도 비로그인으로 바꿉니다. */
  function forgetMe() {
    me.value = null
  }

  /** @param {Partial<{ balance: number, checkedInToday: boolean, hasSellerNews: boolean, nickname: string, profile: object }>} partial */
  function patch(partial) {
    if (me.value) {
      me.value = { ...me.value, ...partial }
    }
  }

  /** @param {number} balance 서버가 돌려준 잔액 */
  function setBalance(balance) {
    patch({ balance })
  }

  return {
    me,
    loaded,
    isLoggedIn,
    guideNpc,
    load,
    login,
    signup,
    logout,
    forgetMe,
    patch,
    setBalance,
  }
})
