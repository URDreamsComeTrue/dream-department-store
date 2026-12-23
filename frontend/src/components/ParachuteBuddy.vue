<script setup>
import { onMounted, onScopeDispose, ref } from 'vue'
import BuddyCharacter from '@/components/BuddyCharacter.vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { prefersReducedMotion, useBuddy } from '@/composables/useBuddy'
import { useTimers } from '@/composables/useTimers'
import { CHUTE_PALETTE, CHUTE_SPRITE } from '@/constants/parachute'
import { buddyScale } from '@/utils/buddyPose'
import { fallAt, follow, seatAbove } from '@/utils/parachuteFlight'
import { rectScale } from '@/utils/rectScale'

/*
 * 특별관에 들어오면 낙하산을 타고 내려와 마우스를 졸졸 따라다니는 내 캐릭터.
 * - 버튼이나 입력 칸 위에서도 계속 따라다니되, 글씨를 가리지 않게 그 위쪽 끝에 올라섭니다. 클릭은 모두 통과시킵니다.
 * - 마우스가 없거나 화면이 좁으면 따라다니지 않고 제목 옆에 서 있습니다.
 * - 움직일 일이 있을 때만 requestAnimationFrame을 돌리고, 도착하면 멈춥니다.
 */
const props = defineProps({
  /** 서 있을 제목 요소 */
  anchor: { type: Object, default: null },
})

const FALL_MS = 2800
const CHUTE_FOLD_MS = 420
const STEP_EVERY_MS = 150
const PADDLE_MS = 1500
/** 이보다 가까우면 도착한 것으로 봅니다. */
const ARRIVED_PX = 0.5
/** 이보다 멀면 걷는 모습으로 그립니다. */
const WALKING_PX = 6
const NARROW_WIDTH = 760
const LEDGE_SELECTOR = 'button, a, input'

const timers = useTimers()
const buddy = useBuddy()
const scale = buddyScale(window.innerWidth, { small: true })
const chutePosition = { left: '0px', top: `${(9 - CHUTE_SPRITE.length) * scale}px` }

const character = ref(null)
/** @type {import('vue').Ref<'open' | 'folding' | 'gone'>} */
const chute = ref('gone')
const tilt = ref(0)

let pointer = null
/** 마우스가 올라가 있는 버튼이나 입력 칸 */
let ledge = null
let landed = false
let raisingPaddle = false
let paddleTimer = null
/** 휴대폰에서 입찰했을 때 잠깐 올라설 경매 카드 */
let bidCard = null
let frame = 0
let lastFrameAt = 0
let stepMs = 0

function viewport() {
  const k = rectScale()
  return { width: window.innerWidth / k, height: window.innerHeight / k }
}

function cssRect(element) {
  const rect = element?.getBoundingClientRect()
  if (!rect) return null
  const k = rectScale()
  return { left: rect.left / k, right: rect.right / k, top: rect.top / k, bottom: rect.bottom / k }
}

/** 제목 줄의 오른쪽 끝. 스크롤하면 제목과 함께 화면 밖으로 나갑니다. */
function seatByTitle(size) {
  const rect = cssRect(props.anchor)
  if (!rect) return { x: 0, y: 0 }
  return { x: rect.right - size.width, y: rect.bottom - size.height }
}

function seat() {
  const size = character.value.size()
  const card = cssRect(bidCard)
  if (card) return { x: card.left + 8, y: card.top + 8 }
  if (!pointer || window.innerWidth <= NARROW_WIDTH) return seatByTitle(size)
  return seatAbove(pointer, size, viewport(), ledge?.isConnected ? cssRect(ledge).top : null)
}

function showStep(elapsed, distance) {
  if (raisingPaddle) return
  if (distance <= WALKING_PX) {
    if (buddy.state.pose === 'step') buddy.pose('stand')
    return
  }
  stepMs += elapsed
  if (stepMs < STEP_EVERY_MS) return
  stepMs = 0
  buddy.pose(buddy.state.pose === 'step' ? 'stand' : 'step')
}

function chase(time) {
  frame = 0
  const elapsed = Math.min(50, time - lastFrameAt)
  lastFrameAt = time
  const target = seat()
  const from = { x: buddy.state.x, y: buddy.state.y }
  const distance = Math.hypot(target.x - from.x, target.y - from.y)
  showStep(elapsed, distance)
  if (distance <= ARRIVED_PX) {
    buddy.place(target.x, target.y)
    return
  }
  const next = follow(from, target, elapsed)
  buddy.place(next.x, next.y)
  frame = requestAnimationFrame(chase)
}

/** 자리가 달라졌을 수 있으니 따라가기를 다시 시작합니다. */
function wake() {
  if (!landed || frame) return
  if (prefersReducedMotion()) {
    const { x, y } = seat()
    buddy.place(x, y)
    return
  }
  lastFrameAt = performance.now()
  frame = requestAnimationFrame(chase)
}

function land() {
  landed = true
  tilt.value = 0
  chute.value = 'folding'
  timers.later(() => {
    chute.value = 'gone'
  }, CHUTE_FOLD_MS)
  buddy.pose('stand')
  buddy.react('land', 260)
  buddy.say('안착!', 1200)
  wake()
}

function fall() {
  const size = character.value.size()
  const { width } = viewport()
  const side = Math.random() < 0.5 ? -1 : 1
  const startX = seat().x + side * (160 + Math.random() * 200)
  const from = {
    x: Math.max(20, Math.min(width - size.width - 20, startX)),
    y: -size.height - 20,
  }
  const startedAt = performance.now()
  chute.value = 'open'
  buddy.pose('cheer')
  buddy.place(from.x, from.y)

  function drop(time) {
    frame = 0
    const progress = Math.max(0, Math.min(1, (time - startedAt) / FALL_MS))
    const next = fallAt(progress, from, seat())
    buddy.place(next.x, next.y)
    tilt.value = next.tilt
    if (progress < 1) frame = requestAnimationFrame(drop)
    else land()
  }
  frame = requestAnimationFrame(drop)
}

/**
 * 입찰했을 때 팻말을 번쩍 들고 금액을 외칩니다.
 * @param {number} amount
 * @param {HTMLElement | null} card 입찰한 경매 카드. 좁은 화면에서는 그 위에 잠깐 올라섭니다.
 */
function raisePaddle(amount, card) {
  if (!landed) return
  clearTimeout(paddleTimer)
  raisingPaddle = true
  if (card && window.innerWidth <= NARROW_WIDTH) {
    bidCard = card
    const { x, y } = seat()
    buddy.place(x, y)
  }
  buddy.pose('paddle')
  buddy.react('hop', 600)
  buddy.say(`${amount.toLocaleString()}!`, PADDLE_MS)
  paddleTimer = timers.later(lowerPaddle, PADDLE_MS)
}

/** 팻말을 내립니다. 입찰이 받아들여지지 않으면 부모가 바로 불러서 외치던 금액도 거둡니다. */
function lowerPaddle() {
  if (!raisingPaddle) return
  clearTimeout(paddleTimer)
  raisingPaddle = false
  buddy.hush()
  buddy.pose('stand')
  if (!bidCard) {
    // 입찰이 끝나면 버튼이 사라지기도 하므로 설 자리를 다시 잡습니다.
    wake()
    return
  }
  bidCard = null
  const { x, y } = seat()
  buddy.place(x, y)
}

function onPointerMove(event) {
  if (event.pointerType === 'touch') return
  const k = rectScale()
  pointer = { x: event.clientX / k, y: event.clientY / k }
  ledge = event.target.closest?.(LEDGE_SELECTOR) ?? null
  wake()
}

/** 제목 옆에 서 있을 때는 늦게 따라가지 않고 화면에 붙어서 함께 움직입니다. */
function onScroll() {
  if (!landed) return
  if (pointer && window.innerWidth > NARROW_WIDTH) {
    // 스크롤하면 버튼이 마우스 밑에서 벗어나므로 마우스 자리로 돌아갑니다.
    ledge = null
    wake()
    return
  }
  const { x, y } = seat()
  buddy.place(x, y)
}

onMounted(() => {
  document.addEventListener('pointermove', onPointerMove, { passive: true })
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('resize', wake)
  if (prefersReducedMotion()) {
    landed = true
    wake()
  } else {
    fall()
  }
})
onScopeDispose(() => {
  cancelAnimationFrame(frame)
  document.removeEventListener('pointermove', onPointerMove)
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('resize', wake)
})

defineExpose({ raisePaddle, lowerPaddle })
</script>

<template>
  <Teleport to="body">
    <div class="parachute-layer" aria-hidden="true">
      <BuddyCharacter
        ref="character"
        class="parachute-buddy"
        :buddy="buddy.state"
        :scale="scale"
        :style="{ transform: tilt ? `rotate(${tilt.toFixed(2)}deg)` : undefined }"
      >
        <div
          v-if="chute !== 'gone'"
          class="chute"
          :class="{ folding: chute === 'folding' }"
          :style="chutePosition"
          data-testid="chute"
        >
          <PixelSprite :rows="CHUTE_SPRITE" :palette="CHUTE_PALETTE" :scale="scale" />
        </div>
      </BuddyCharacter>
    </div>
  </Teleport>
</template>

<style scoped>
/* 헤더(20)보다 위, 창(50)보다 아래에 떠 있고 클릭은 모두 통과시킵니다. */
.parachute-layer {
  position: fixed;
  inset: 0;
  z-index: 25;
  overflow: hidden;
  pointer-events: none;
}

.parachute-buddy {
  pointer-events: none;
  transform-origin: 50% -60px;
}

.chute {
  position: absolute;
  width: 100%;
  display: flex;
  justify-content: center;
}

.chute :deep(svg) {
  display: block;
  flex: none;
  filter: drop-shadow(3px 4px 0 rgb(24 15 40 / 60%));
}

.chute.folding {
  animation: chute-fold 0.4s steps(4) forwards;
  transform-origin: 50% 100%;
}

@keyframes chute-fold {
  to {
    opacity: 0;
    transform: scale(0.3, 0.1) translateY(40px);
  }
}
</style>
