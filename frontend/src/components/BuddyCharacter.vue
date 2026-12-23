<script setup>
import { computed, ref } from 'vue'
import BuddyAura from '@/components/BuddyAura.vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { prefersReducedMotion } from '@/composables/useBuddy'
import { useDreamEffect } from '@/composables/useDreamEffect'
import { useInterval } from '@/composables/useInterval'
import { useTimers } from '@/composables/useTimers'
import { auraColor } from '@/constants/avatar'
import { useSessionStore } from '@/stores/session'
import { buddyLook, poseRows } from '@/utils/buddyPose'

/*
 * 화면에 나와 움직이는 내 캐릭터(버디). 마이페이지에서 꾸민 모습 그대로 나오고, 로그인 전에는 꿈방울입니다.
 * 동작은 useBuddy()가 정하고 여기서는 그리기만 합니다. 기본 자리는 화면마다 class로 정합니다.
 */
const props = defineProps({
  /** useBuddy()가 돌려준 state */
  buddy: { type: Object, required: true },
  scale: { type: Number, required: true },
  /** 포즈를 입힌 그림에 물건(메모지 등)을 더 그리는 함수 (rows) => rows */
  decorate: { type: Function, default: null },
  /** 적용 중인 꿈 기운을 두를지. 첫 화면의 캐릭터만 끕니다. */
  showAura: { type: Boolean, default: true },
  /** 로그인했어도 손님(꿈방울)으로 그릴지. 첫 화면에서 꿈방울이 터지기 전까지 씁니다. */
  asGuest: { type: Boolean, default: false },
})
defineEmits(['click'])

/** 로그인 전 꿈방울이 눈을 깜빡이는 간격과 감고 있는 시간 */
const BLINK_EVERY_MS = 3300
const BLINK_MS = 160

const session = useSessionStore()
const timers = useTimers()
const root = ref(null)
const body = ref(null)
const effect = useDreamEffect()
const auraTag = computed(() => (props.showAura ? effect.tag.value : ''))

const look = computed(() => buddyLook(props.asGuest ? null : session.me?.profile))
/** 꿈방울은 가만히 있어도 가끔 눈을 깜빡입니다. */
const blinking = ref(false)
useInterval(() => {
  if (!look.value.guest || prefersReducedMotion()) return
  blinking.value = true
  timers.later(() => {
    blinking.value = false
  }, BLINK_MS)
}, BLINK_EVERY_MS)
const rows = computed(() => {
  const pose = blinking.value && props.buddy.pose === 'stand' ? 'blink' : props.buddy.pose
  const base = poseRows(look.value.rows, pose)
  const posed = props.buddy.carrying ? poseRows(base, 'hold') : base
  return props.decorate ? props.decorate(posed) : posed
})
const glowStyle = computed(() =>
  auraTag.value ? { '--effect': auraColor(auraTag.value).main } : undefined,
)
const position = computed(() => {
  const { x, y, moveMs } = props.buddy
  return {
    left: x === null ? undefined : `${x}px`,
    top: y === null ? undefined : `${y}px`,
    transition: moveMs ? `left ${moveMs}ms linear, top ${moveMs}ms linear` : 'none',
  }
})
/** 소품은 캐릭터 머리 가운데에 맞춥니다. 물건을 들어 그림이 넓어져도 움직이지 않습니다. */
const accessory = computed(() => {
  const item = look.value.accessory
  if (!item) return null
  const scale = Math.max(2, Math.round(props.scale * 0.62))
  return {
    ...item,
    scale,
    style: {
      left: `${(look.value.rows[0].length * props.scale) / 2}px`,
      top: `${-item.rows.length * scale * 0.55 + props.scale * 0.6}px`,
    },
  }
})

/** 부모가 자리를 계산할 때 쓰는 몸 크기(CSS px). 든 물건은 빼고 셉니다. */
function size() {
  return {
    width: look.value.rows[0].length * props.scale,
    height: look.value.rows.length * props.scale,
  }
}

defineExpose({
  size,
  /** 지금 화면에 보이는 몸의 위치 */
  bodyRect: () => body.value?.getBoundingClientRect() ?? null,
  el: () => root.value,
})
</script>

<template>
  <div
    ref="root"
    class="buddy"
    :class="[{ walking: buddy.walking, guest: look.guest }, buddy.reaction]"
    :style="position"
    :data-pose="buddy.pose"
    aria-hidden="true"
    data-testid="buddy"
    @click="$emit('click')"
  >
    <slot></slot>
    <div ref="body" class="buddy-body" :class="{ glowing: auraTag }" :style="glowStyle">
      <BuddyAura v-if="auraTag" :tag="auraTag" :scale="scale" />
      <div v-if="accessory" class="buddy-accessory" :style="accessory.style">
        <PixelSprite :rows="accessory.rows" :palette="accessory.palette" :scale="accessory.scale" />
      </div>
      <PixelSprite class="buddy-sprite" :rows="rows" :palette="look.palette" :scale="scale" />
    </div>
    <div v-if="buddy.bubble" :key="buddy.bubbleId" class="buddy-bubble">
      {{ buddy.bubble }}
    </div>
  </div>
</template>

<style scoped>
.buddy {
  position: absolute;
  z-index: 6;
  cursor: pointer;
  user-select: none;
}

.buddy-body {
  position: relative;
}

.buddy-sprite {
  display: block;
  filter: drop-shadow(4px 5px 0 #180f28);
}

.glowing .buddy-sprite {
  filter: drop-shadow(4px 5px 0 #180f28) drop-shadow(0 0 3px var(--effect))
    drop-shadow(0 0 14px var(--effect));
}

.buddy-accessory {
  position: absolute;
  z-index: 2;
  transform: translateX(-50%);
  pointer-events: none;
}

.buddy-accessory :deep(svg) {
  display: block;
}

.buddy:not(.walking) .buddy-body {
  animation: buddy-idle 1.8s steps(2) infinite;
}

.buddy.walking .buddy-body {
  animation: buddy-step 0.34s steps(2) infinite;
}

.buddy.hop .buddy-body {
  animation: buddy-hop 0.5s steps(4);
}

.buddy.land .buddy-body {
  animation: buddy-land 0.26s steps(3);
  transform-origin: 50% 100%;
}

.buddy.shiver .buddy-body {
  animation: buddy-shiver 0.12s steps(2) 6;
}

.buddy-bubble {
  position: absolute;
  bottom: calc(100% + 8px);
  left: 50%;
  padding: 4px 9px;
  white-space: nowrap;
  font-size: 12px;
  color: #2a1a2e;
  background: #fff4da;
  border: 3px solid var(--edge);
  box-shadow: 2px 2px 0 var(--edge);
  transform: translateX(-50%);
  pointer-events: none;
  animation: buddy-bubble-pop 0.25s steps(3);
}

.buddy-bubble::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: -9px;
  width: 6px;
  height: 6px;
  margin-left: -4px;
  background: #fff4da;
  border-right: 3px solid var(--edge);
  border-bottom: 3px solid var(--edge);
  transform: rotate(45deg);
}

/* 발이 없는 꿈방울은 말랑하게 눌렸다 늘어나고, 걸을 때는 통통 튑니다. */
.guest .buddy-body {
  transform-origin: 50% 100%;
}

.buddy.guest:not(.walking, .hop, .land, .shiver) .buddy-body {
  animation: drop-idle 2.4s steps(1) infinite;
}

.buddy.guest.walking .buddy-body,
.buddy.guest[data-pose='step'] .buddy-body {
  animation: drop-bounce 0.42s steps(1) infinite;
}

@keyframes drop-idle {
  0%,
  100% {
    transform: scale(1, 1);
  }

  25% {
    transform: scale(1.03, 0.97);
  }

  50% {
    transform: scale(1.05, 0.94);
  }

  75% {
    transform: scale(0.98, 1.03);
  }
}

@keyframes drop-bounce {
  0% {
    transform: scale(1.1, 0.88);
  }

  25% {
    transform: translateY(-5px) scale(0.95, 1.06);
  }

  50% {
    transform: translateY(-8px);
  }

  75% {
    transform: translateY(-4px) scale(0.97, 1.04);
  }
}

@keyframes buddy-idle {
  50% {
    transform: translateY(-2px);
  }
}

@keyframes buddy-step {
  50% {
    transform: translateY(-3px);
  }
}

@keyframes buddy-hop {
  40% {
    transform: translateY(-14px);
  }
}

@keyframes buddy-land {
  0% {
    transform: scale(1.18, 0.8);
  }

  50% {
    transform: scale(0.94, 1.08);
  }

  100% {
    transform: scale(1, 1);
  }
}

@keyframes buddy-shiver {
  50% {
    transform: translateX(-2px);
  }
}

@keyframes buddy-bubble-pop {
  from {
    transform: translateX(-50%) scale(0.6);
  }
}

@media (prefers-reduced-motion: reduce) {
  .buddy .buddy-body {
    animation: none !important;
  }
}
</style>
