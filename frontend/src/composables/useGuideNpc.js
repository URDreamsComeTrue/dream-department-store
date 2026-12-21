import { computed } from 'vue'
import { guideNpcOf } from '@/constants/guideNpcs'
import { useSessionStore } from '@/stores/session'

/** 지금 고른 안내 NPC(로그인 전에는 루나)를 돌려줍니다. */
export function useGuideNpc() {
  const session = useSessionStore()
  return computed(() => guideNpcOf(session.guideNpc))
}
