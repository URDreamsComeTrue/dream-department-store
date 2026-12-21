import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

/**
 * 새로 데려온 방울이 헤더 꿈병으로 날아가는 연출의 순서를 정합니다.
 * 데려오기 창이 열려 있는 동안에는 연출이 가려지므로, 창을 닫은 뒤에(release) 헤더가 꺼내서 보여 줍니다.
 * 연출이 끝나기 전까지 헤더 꿈병은 새 방울을 뺀 모습(heldCount만큼 덜 찬 모습)으로 그립니다.
 */
export const useFlaskMotionStore = defineStore('flaskMotion', () => {
  /** 창이 닫히기를 기다리는 방울 기운 */
  const waiting = ref([])
  /** 헤더가 날려 보낼 차례인 방울 기운 */
  const ready = ref([])

  const heldCount = computed(() => waiting.value.length + ready.value.length)

  /** @param {string} tag 방금 데려온 방울 기운 */
  function queue(tag) {
    waiting.value = [...waiting.value, tag]
  }

  /** 데려오기 창을 닫았을 때 부릅니다. */
  function release() {
    if (!waiting.value.length) return
    ready.value = [...ready.value, ...waiting.value]
    waiting.value = []
  }

  /** 헤더가 연출을 하나 시작할 때 꺼냅니다. @returns {string | undefined} */
  function takeNext() {
    const [next, ...rest] = ready.value
    ready.value = rest
    return next
  }

  /** 로그아웃하거나 헤더 꿈병이 없을 때 남은 연출을 버립니다. */
  function reset() {
    waiting.value = []
    ready.value = []
  }

  return { waiting, ready, heldCount, queue, release, takeNext, reset }
})
