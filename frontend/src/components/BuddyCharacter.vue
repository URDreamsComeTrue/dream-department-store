<script setup>
import { computed, ref } from 'vue'
import BuddyAura from '@/components/BuddyAura.vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { useDreamEffect } from '@/composables/useDreamEffect'
import { auraColor } from '@/constants/avatar'
import { useSessionStore } from '@/stores/session'
import { buddyLook, poseRows } from '@/utils/buddyPose'

/*
 * 화면에 나와 움직이는 내 캐릭터(버디). 마이페이지에서 꾸민 모습 그대로 나오고, 로그인 전에는 실루엣입니다.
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
})
defineEmits(['click'])

const session = useSessionStore()
const root = ref(null)
const body = ref(null)
const effect = useDreamEffect()
const auraTag = computed(() => (props.showAura ? effect.tag.value : ''))

const look = computed(() => buddyLook(session.me?.profile))
const rows = computed(() => {
  const base = poseRows(look.value.rows, props.buddy.pose)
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

.buddy.guest {
  opacity: 0.92;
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
