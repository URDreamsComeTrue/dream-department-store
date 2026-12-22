<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import DreamFlask from '@/components/DreamFlask.vue'
import DropSprite from '@/components/DropSprite.vue'
import { useTimers } from '@/composables/useTimers'
import { tagColor } from '@/constants/bubbleTags'
import { FLASK_FLY_MS, FLASK_LIFT_MS, useFlaskMotionStore } from '@/stores/flaskMotion'
import { useSessionStore } from '@/stores/session'
import { rectScale } from '@/utils/rectScale'

/*
 * 헤더의 작은 꿈병 (시안 miniFlask)
 * - 로그인한 뒤 처음 보이면 빈 병에서 끝까지 한 번에 차오릅니다.
 * - 방울을 데려오고 창을 닫으면, 방울이 화면 가운데에서 꿈병으로 날아가 한 칸 차오르고
 *   (진열장에 있으면 그 방울의 카드에서 떠올라 날아갑니다.)
 *   꿈병이 통통 튀며 "+1 방울"과 반짝이가 나옵니다.
 * 타이머는 useTimers로 걸어서 헤더가 사라지면 함께 정리됩니다.
 */
const SCALE = 1.8
const INTRO_DELAY_MS = 350
const RISE_MS = 900
const POP_MS = 1700
const SPARKLE_COUNT = 8
/** 방울 그림 크기. 진열장 카드의 방울은 카드와 같은 크기로 출발합니다. */
const DROP_SCALE = 5
const SHELF_DROP_SCALE = 7

const session = useSessionStore()
const motion = useFlaskMotionStore()
const timers = useTimers()

const root = ref(null)
const renderKey = ref(0)
const rise = ref({ from: 0, ms: 0, delay: 0, layout: 0 })
const flying = ref(null)
const popping = ref(null)
/** 날아가는 중인 방울 수 (꿈병에 닿기 전까지 숨김) */
const inFlight = ref(0)
let busy = false
let introducedFor = null

const allTags = computed(() => session.me?.flask ?? [])
const shownTags = computed(() => {
  const hidden = motion.heldCount + inFlight.value
  return hidden ? allTags.value.slice(0, Math.max(0, allTags.value.length - hidden)) : allTags.value
})
const sparkles = Array.from({ length: SPARKLE_COUNT }, (_, index) => {
  const angle = (index / SPARKLE_COUNT) * Math.PI * 2
  return {
    '--sx': `${Math.round(Math.cos(angle) * 26)}px`,
    '--sy': `${Math.round(Math.sin(angle) * 22)}px`,
  }
})

function restart(next) {
  rise.value = next
  renderKey.value += 1
}

// 로그인한 회원마다 한 번, 처음 보일 때 빈 병부터 차오릅니다.
watch(
  () => session.me?.id ?? null,
  (memberId) => {
    if (memberId === null) {
      introducedFor = null
      motion.reset()
      return
    }
    if (introducedFor === memberId) return
    introducedFor = memberId
    const total = allTags.value.length
    if (!total) return
    restart({ from: 0, ms: Math.min(2600, 1300 + total * 120), delay: INTRO_DELAY_MS, layout: 0 })
  },
  { immediate: true },
)

async function playNext() {
  if (busy || !motion.ready.length) return
  busy = true
  inFlight.value += 1
  const { tag, origin } = motion.takeNext()
  const target = root.value?.$el?.getBoundingClientRect?.()
  const k = rectScale()
  if (target) {
    // 카드나 화면 가운데에서 출발해 다음 화면 그리기 때 꿈병 위치로 옮겨서 transition으로 날아가게 합니다.
    flying.value = {
      tag,
      scale: origin ? SHELF_DROP_SCALE : DROP_SCALE,
      lifting: origin !== null,
      style: {
        left: `${origin?.left ?? window.innerWidth / 2 / k - 20}px`,
        top: `${origin?.top ?? (window.innerHeight * 0.45) / k}px`,
        '--pop': tagColor(tag),
      },
    }
    await nextTick()
    if (origin) await timers.wait(FLASK_LIFT_MS)
    timers.later(() => {
      if (!flying.value) return
      flying.value = {
        ...flying.value,
        lifting: false,
        style: {
          ...flying.value.style,
          left: `${(target.left + target.width / 2) / k - 20}px`,
          top: `${(target.top + target.height / 2) / k - 26}px`,
          transform: 'scale(0.35)',
        },
      }
    }, 30)
    await timers.wait(FLASK_FLY_MS)
  }
  flying.value = null
  // 숨겨 두었던 방울을 보여 주며 그 칸만 차오르게 합니다.
  const before = shownTags.value.length
  inFlight.value -= 1
  restart({ from: before, ms: RISE_MS, delay: 0, layout: before + 1 })
  popping.value = { color: tagColor(tag), id: renderKey.value }
  await timers.wait(POP_MS)
  popping.value = null
  busy = false
  playNext()
}

watch(() => motion.ready.length, playNext)
</script>

<template>
  <RouterLink
    ref="root"
    class="mini-flask"
    :class="{ 'flask-pop': popping }"
    :style="popping ? { '--pop': popping.color } : undefined"
    :to="{ name: 'my-page' }"
    :title="`내 꿈병 ${allTags.length}방울 · 마이페이지에서 보기`"
    :aria-label="`내 꿈병 ${allTags.length}방울, 마이페이지로 이동`"
    data-testid="mini-flask"
  >
    <DreamFlask
      :key="renderKey"
      :tags="shownTags"
      :scale="SCALE"
      :rise-from="rise.from"
      :rise-ms="rise.ms"
      :rise-delay-ms="rise.delay"
      :layout="rise.layout"
    />
    <template v-if="popping">
      <span class="flask-plus" data-testid="flask-plus">+1 방울</span>
      <i v-for="(style, index) in sparkles" :key="index" class="flask-sparkle" :style="style"></i>
    </template>
  </RouterLink>
  <span
    v-if="flying"
    class="fly-drop"
    :class="{ lifting: flying.lifting }"
    :style="flying.style"
    aria-hidden="true"
  >
    <DropSprite :tag="flying.tag" :scale="flying.scale" />
  </span>
</template>

<style scoped>
.mini-flask {
  position: relative;
  display: flex;
  align-items: center;
  margin-right: 6px;
}

.mini-flask.flask-pop :deep(svg) {
  animation: flask-pop 1.1s steps(10) both;
}

@keyframes flask-pop {
  0% {
    transform: translateY(0) scale(1);
    filter: none;
  }

  18% {
    transform: translateY(3px) scale(1.15, 0.85);
    filter: drop-shadow(0 0 0 var(--pop, #fff));
  }

  38% {
    transform: translateY(-10px) scale(1.4);
    filter: drop-shadow(0 0 8px var(--pop, #fff));
  }

  58% {
    transform: translateY(0) scale(0.92, 1.08);
    filter: drop-shadow(0 0 10px var(--pop, #fff));
  }

  76% {
    transform: translateY(-4px) scale(1.12);
    filter: drop-shadow(0 0 6px var(--pop, #fff));
  }

  100% {
    transform: translateY(0) scale(1);
    filter: none;
  }
}

.fly-drop {
  position: fixed;
  z-index: 60;
  pointer-events: none;
  transform: scale(1);
  filter: drop-shadow(0 0 8px var(--pop, #fff));
  transition:
    left 0.8s cubic-bezier(0.55, 0, 0.75, 0.6),
    top 0.8s cubic-bezier(0.2, 0.7, 0.4, 1),
    transform 0.8s ease-in;
}

.fly-drop.lifting {
  animation: drop-lift 0.7s ease-out forwards;
}

@keyframes drop-lift {
  60% {
    transform: translateY(-18px);
  }

  100% {
    transform: translateY(-14px);
  }
}

.flask-plus {
  position: absolute;
  left: 50%;
  top: -4px;
  transform: translateX(-50%);
  font-size: 12px;
  color: var(--pop, var(--gold));
  white-space: nowrap;
  text-shadow: 1px 1px 0 var(--edge);
  pointer-events: none;
  animation: plus-up 1.6s steps(12) forwards;
}

@keyframes plus-up {
  0% {
    opacity: 0;
    transform: translate(-50%, 6px);
  }

  20% {
    opacity: 1;
  }

  70% {
    opacity: 1;
  }

  100% {
    opacity: 0;
    transform: translate(-50%, -20px);
  }
}

.flask-sparkle {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 4px;
  height: 4px;
  background: var(--pop, #fff);
  pointer-events: none;
  animation: spark-out 0.7s steps(6) forwards;
}

@keyframes spark-out {
  from {
    opacity: 1;
    transform: translate(0, 0);
  }

  to {
    opacity: 0;
    transform: translate(var(--sx), var(--sy));
  }
}

@media (prefers-reduced-motion: reduce) {
  .mini-flask.flask-pop :deep(svg),
  .flask-plus,
  .flask-sparkle {
    animation: none;
  }

  .fly-drop {
    transition: none;
  }
}
</style>
