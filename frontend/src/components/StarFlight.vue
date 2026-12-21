<script setup>
import { onBeforeUnmount, ref } from 'vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { useTimers } from '@/composables/useTimers'
import { PIXEL_PALETTE, STAR_SPRITE } from '@/constants/sprites'
import { planStarFlight, STAR_FLIGHT_MS } from '@/utils/starFlight'
import { rectScale } from '@/utils/rectScale'

/*
 * 꿈값을 치를 때 헤더 지갑에서 별빛이 방울 쪽으로 날아가는 연출입니다.
 * fly(from, to)를 부르면 별이 모두 도착한 뒤(약 1.3초) 끝나는 Promise를 돌려줍니다.
 * 화면이 사라지면 타이머를 모두 지우고, 기다리던 Promise는 바로 끝내서 뒤의 처리(잔액 반영)가 멈추지 않게 합니다.
 */
const TRAVEL_MS = 1000

const timers = useTimers()
const stars = ref([])
const pending = new Set()
let nextId = 0

onBeforeUnmount(() => {
  pending.forEach((resolve) => resolve())
  pending.clear()
})

/**
 * @param {Element | null | undefined} fromEl 출발 요소(헤더 지갑)
 * @param {Element | null | undefined} toEl 도착 요소(창 안의 방울)
 * @returns {Promise<void>}
 */
function fly(fromEl, toEl) {
  if (!toEl) return Promise.resolve()
  const to = toEl.getBoundingClientRect()
  const from = fromEl ? fromEl.getBoundingClientRect() : { left: 0, top: 0, width: 0, height: 0 }
  const plan = planStarFlight(from, to, rectScale())
  plan.forEach((step) => {
    const star = { id: nextId++, left: step.start.left, top: step.start.top, arrived: false }
    stars.value.push(star)
    timers.later(() => {
      const target = stars.value.find((item) => item.id === star.id)
      if (!target) return
      target.left = step.end.left
      target.top = step.end.top
      target.arrived = true
    }, step.delay)
    timers.later(
      () => {
        stars.value = stars.value.filter((item) => item.id !== star.id)
      },
      step.delay + TRAVEL_MS + 270,
    )
  })
  return new Promise((resolve) => {
    pending.add(resolve)
    timers.later(() => {
      pending.delete(resolve)
      resolve()
    }, STAR_FLIGHT_MS)
  })
}

defineExpose({ fly })
</script>

<template>
  <Teleport to="body">
    <span
      v-for="star in stars"
      :key="star.id"
      class="fly-star"
      :class="{ arrived: star.arrived }"
      :style="{ left: `${star.left}px`, top: `${star.top}px` }"
      aria-hidden="true"
    >
      <PixelSprite :rows="STAR_SPRITE" :palette="PIXEL_PALETTE" :scale="3" />
    </span>
  </Teleport>
</template>

<style scoped>
.fly-star {
  position: fixed;
  z-index: 60;
  pointer-events: none;
  transition: all 1s steps(10);
}

.fly-star.arrived {
  opacity: 0;
}

@media (prefers-reduced-motion: reduce) {
  .fly-star {
    transition: none;
  }
}
</style>
