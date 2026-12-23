import { computed, ref, watch } from 'vue'
import { useTimers } from '@/composables/useTimers'
import { useSessionStore } from '@/stores/session'

/**
 * 지금 내 캐릭터에 적용 중인 꿈 기운.
 * 서버가 준 프로필의 effect를 그대로 따르고, 화면을 켜 둔 채 24시간이 끝나면 그 시각에 스스로 사라집니다.
 * @returns {{ tag: import('vue').ComputedRef<string> }} 적용 중이 아니면 빈 문자열
 */
export function useDreamEffect() {
  const session = useSessionStore()
  const timers = useTimers()
  const now = ref(Date.now())

  const effect = computed(() => session.me?.profile?.effect ?? null)
  const until = computed(() => (effect.value ? Date.parse(effect.value.effectUntil) : 0))
  const tag = computed(() => (until.value > now.value ? effect.value.tag : ''))

  watch(
    until,
    (end) => {
      timers.clearAll()
      now.value = Date.now()
      if (end > now.value) {
        timers.later(() => {
          now.value = Date.now()
        }, end - now.value)
      }
    },
    { immediate: true },
  )

  return { tag }
}
