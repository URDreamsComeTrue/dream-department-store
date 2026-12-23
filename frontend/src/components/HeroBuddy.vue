<script setup>
import { computed, onMounted, onScopeDispose, ref, watch } from 'vue'
import BuddyCharacter from '@/components/BuddyCharacter.vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { prefersReducedMotion, useBuddy } from '@/composables/useBuddy'
import { useTimers } from '@/composables/useTimers'
import { GUEST_DROP_LINE } from '@/constants/guestDrop'
import { useHeroMorningStore } from '@/stores/heroMorning'
import { useSessionStore } from '@/stores/session'
import { buddyLook, poseRows } from '@/utils/buddyPose'
import {
  BED_PALETTE,
  bedRows,
  DREAM_PALETTE,
  dreamBubbles,
  MATTRESS_TOP,
  QUILT_PALETTE,
  quiltRows,
} from '@/utils/heroBed'
import { rectScale } from '@/utils/rectScale'

/*
 * 첫 화면에서 안내 NPC 옆에 서 있는 내 캐릭터 (꿈백화점_1222 (47) 시안)
 * 로그인하면 침대에서 꿈방울을 띄우며 자다가, 방울이 터지면 이불을 걷고 일어나 기지개를 켜고 NPC에게 걸어갑니다.
 * 로그인 전에는 침대 없이 꿈방울이 서 있고, 이 화면에서 로그인하면 꿈방울이 터진 뒤 침대 장면이 이어집니다.
 */
const props = defineProps({
  /** 안내 NPC 그림 요소. 그 왼쪽에 섭니다. */
  keeper: { type: Object, default: null },
})
const emit = defineEmits(['awake'])

/** 장면이 시작된 뒤 각 동작이 일어나는 때(ms) */
const TIMELINE = Object.freeze({
  firstBubble: 400,
  bubbleEvery: 800,
  burst: 2800,
  kickQuilt: 3250,
  sitUp: 3650,
  stretch: 4250,
  jumpDown: 5200,
  walk: 5650,
})
const POP_MS = 220
const DROP_MS = 500
const DROP_COUNT = 8
/** 로그인한 순간 꿈방울이 떨다가 터지고, 이어서 침대 장면이 시작되는 때(ms) */
const GUEST_POP = Object.freeze({ shake: 500, burst: 1250, bed: 1800 })
const GUEST_POP_DROPS = 14
const WALK_MS = 1100
const JUMP_TRANSITION = 'left 0.35s steps(4), bottom 0.35s steps(4)'
const GREETINGS = ['안녕!', '오늘은 무슨 꿈을 꿨더라?', '♪']

const session = useSessionStore()
const morning = useHeroMorningStore()
const timers = useTimers()
const buddy = useBuddy()
const scale = window.innerWidth <= 760 ? 3 : 4

const stage = ref(null)
/** @type {import('vue').Ref<'guest-popping' | 'guest-popped' | 'sleeping' | 'sitting' | 'stretching' | 'jumping' | 'walking' | 'awake'>} */
const phase = ref('awake')
const bottom = ref(0)
const quiltKicked = ref(true)
const bubbles = ref([])
const popping = ref(false)
const drops = ref([])
/** 로그아웃 등으로 장면이 바뀌면 앞 장면의 걷기가 끝나도 무시하게 하는 번호 */
let sceneNo = 0
/** 이 화면에 꿈방울이 나와 있었는지 */
let dropShown = false

const memberId = computed(() => session.me?.id ?? null)
const body = computed(() => {
  const { rows } = buddyLook(session.me?.profile)
  return { columns: rows[0].length, lines: rows.length, rows }
})
/** 로그인은 했지만 아직 꿈방울이 터지는 중인지 */
const guestScene = computed(() => phase.value.startsWith('guest-'))
const bed = computed(() => bedRows(body.value.lines))
const quilt = computed(() => quiltRows(body.value.lines, body.value.columns))
const bedWidth = computed(() => bed.value[0].length * scale)
const quiltStyle = { right: `${2 + scale}px`, bottom: `${(MATTRESS_TOP - 3) * scale}px` }
const buddyStyle = computed(() => ({
  bottom: `${bottom.value}px`,
  ...(phase.value === 'jumping' ? { transition: JUMP_TRANSITION } : {}),
}))

function stageWidth() {
  return stage.value?.clientWidth ?? 0
}

function standX() {
  const keeper = props.keeper?.getBoundingClientRect()
  const area = stage.value?.getBoundingClientRect()
  if (!keeper || !area) return 0
  const left = (keeper.left - area.left) / rectScale()
  return Math.max(0, left - body.value.columns * scale - 10)
}

function clearScene() {
  sceneNo += 1
  timers.clearAll()
  bubbles.value = []
  drops.value = []
  popping.value = false
  buddy.hush()
}

function standStill() {
  clearScene()
  phase.value = 'awake'
  quiltKicked.value = true
  bottom.value = 0
  buddy.pose('stand')
  buddy.place(standX())
}

function layDown(bedLeft) {
  const width = body.value.columns * scale
  const height = body.value.lines * scale
  // 그림을 90도 돌려 눕히므로, 돌린 뒤의 머리가 베개에, 등이 매트리스에 닿게 옮깁니다.
  const turned = (height - width) / 2
  const left = bedLeft + 2 * scale + turned
  const base = (MATTRESS_TOP - 1) * scale - turned
  phase.value = 'sleeping'
  quiltKicked.value = false
  buddy.pose('blink')
  buddy.place(left)
  bottom.value = base

  const eyeRow = body.value.rows.findIndex((row) => row.includes('E'))
  return {
    x: left + width / 2 + (eyeRow + 2) * scale - height / 2,
    bottom: base + height / 2 + width / 2 - scale,
  }
}

function burstBubbles() {
  const big = bubbles.value.at(-1)
  popping.value = true
  timers.later(() => {
    bubbles.value = []
    popping.value = false
  }, POP_MS)
  if (!big) return
  drops.value = Array.from({ length: DROP_COUNT }, (_, index) => {
    const angle = (index / DROP_COUNT) * Math.PI * 2
    return {
      left: `${big.left + big.radius}px`,
      bottom: `${big.bottom + big.radius}px`,
      '--drop-x': `${Math.round(Math.cos(angle) * 40)}px`,
      '--drop-y': `${Math.round(-Math.sin(angle) * 30)}px`,
    }
  })
  timers.later(() => {
    drops.value = []
  }, DROP_MS)
}

async function walkToKeeper(no) {
  phase.value = 'walking'
  await buddy.walkTo({ x: standX() }, WALK_MS)
  if (no !== sceneNo) return
  phase.value = 'awake'
  buddy.pose('wave', 800)
  emit('awake')
}

function wakeUp() {
  clearScene()
  const no = sceneNo
  const bedLeft = stageWidth() - bedWidth.value - 2
  const head = layDown(bedLeft)
  dreamBubbles(head, scale, stageWidth()).forEach((bubble, index) => {
    timers.later(
      () => {
        bubbles.value = [...bubbles.value, bubble]
      },
      TIMELINE.firstBubble + index * TIMELINE.bubbleEvery,
    )
  })
  timers.later(burstBubbles, TIMELINE.burst)
  timers.later(() => {
    quiltKicked.value = true
  }, TIMELINE.kickQuilt)
  timers.later(() => {
    phase.value = 'sitting'
    buddy.pose('stand')
    buddy.place(bedLeft + 3 * scale)
    bottom.value = (MATTRESS_TOP - 1) * scale
  }, TIMELINE.sitUp)
  timers.later(() => {
    phase.value = 'stretching'
    buddy.pose('cheer')
    buddy.say('으라차~', 900)
  }, TIMELINE.stretch)
  timers.later(() => {
    phase.value = 'jumping'
    buddy.hush()
    buddy.pose('stand')
    buddy.react('hop', 450)
    buddy.place(bedLeft - body.value.columns * scale - 6)
    bottom.value = 0
  }, TIMELINE.jumpDown)
  timers.later(() => walkToKeeper(no), TIMELINE.walk)
}

/** 꿈방울이 톡 터지고 나면 내 캐릭터가 침대에서 깨어납니다. */
function popThenWake() {
  clearScene()
  phase.value = 'guest-popping'
  bottom.value = 0
  buddy.pose('stand')
  buddy.place(standX())
  timers.later(() => {
    buddy.pose('lookUp')
    buddy.react('shiver', 750)
  }, GUEST_POP.shake)
  timers.later(() => {
    phase.value = 'guest-popped'
    const centerX = buddy.state.x + (body.value.columns * scale) / 2
    drops.value = Array.from({ length: GUEST_POP_DROPS }, (_, index) => {
      const angle = (index / GUEST_POP_DROPS) * Math.PI * 2
      const reach = index % 2 ? 1 : 0.65
      return {
        left: `${centerX}px`,
        bottom: `${8 * scale}px`,
        '--drop-x': `${Math.round(Math.cos(angle) * 58 * reach)}px`,
        '--drop-y': `${Math.round(-Math.sin(angle) * 52 * reach)}px`,
      }
    })
  }, GUEST_POP.burst)
  timers.later(wakeUp, GUEST_POP.bed)
}

/** 기지개는 두 팔을 든 채 눈을 감은 모습입니다. */
function decorate(rows) {
  return phase.value === 'stretching' ? poseRows(rows, 'blink') : rows
}

function start() {
  if (!stage.value || !session.loaded) return
  const id = memberId.value
  const alreadyWoken = morning.wokenMemberId === id
  morning.remember(id)
  const wasDrop = dropShown
  dropShown = id === null
  if (id !== null && wasDrop && !prefersReducedMotion()) popThenWake()
  else if (id === null || alreadyWoken || prefersReducedMotion()) standStill()
  else wakeUp()
}

function onClick() {
  if (phase.value !== 'awake') return
  if (!session.isLoggedIn) {
    buddy.say(GUEST_DROP_LINE, 2200)
    return
  }
  buddy.pose('wave', 900)
  buddy.say(GREETINGS[Math.floor(Math.random() * GREETINGS.length)], 1400)
}

function onResize() {
  if (phase.value === 'awake') buddy.place(standX())
}

watch([memberId, () => session.loaded], start)
onMounted(() => {
  start()
  window.addEventListener('resize', onResize)
})
onScopeDispose(() => window.removeEventListener('resize', onResize))
</script>

<template>
  <div ref="stage" class="hero-stage">
    <template v-if="session.loaded">
      <template v-if="session.isLoggedIn && !guestScene">
        <div class="bed" data-testid="hero-bed" aria-hidden="true">
          <PixelSprite :rows="bed" :palette="BED_PALETTE" :scale="scale" />
        </div>
        <div class="quilt" :class="{ kicked: quiltKicked }" :style="quiltStyle" aria-hidden="true">
          <PixelSprite :rows="quilt" :palette="QUILT_PALETTE" :scale="scale" />
        </div>
      </template>
      <BuddyCharacter
        v-show="phase !== 'guest-popped'"
        :as-guest="phase === 'guest-popping'"
        class="hero-buddy"
        :class="phase"
        :style="buddyStyle"
        :buddy="buddy.state"
        :scale="scale"
        :decorate="decorate"
        :show-aura="false"
        @click="onClick"
      />
      <div
        v-for="bubble in bubbles"
        :key="bubble.left"
        class="dream-bubble"
        :class="{ big: bubble.big, popping }"
        :style="{ left: `${bubble.left}px`, bottom: `${bubble.bottom}px` }"
        aria-hidden="true"
      >
        <PixelSprite :rows="bubble.rows" :palette="DREAM_PALETTE" :scale="bubble.cell" />
      </div>
      <i v-for="(style, index) in drops" :key="index" class="dream-drop" :style="style"></i>
    </template>
  </div>
</template>

<style scoped>
/* NPC가 있는 장면 전체를 덮지만, 캐릭터 말고는 클릭을 통과시킵니다. */
.hero-stage {
  position: absolute;
  inset: 0;
  z-index: 2;
  pointer-events: none;
}

.hero-buddy {
  pointer-events: auto;
}

.bed {
  position: absolute;
  right: 2px;
  bottom: 0;
  z-index: 5;
}

.bed :deep(svg),
.quilt :deep(svg),
.dream-bubble :deep(svg) {
  display: block;
}

.bed :deep(svg) {
  filter: drop-shadow(3px 4px 0 #180f28);
}

.quilt {
  position: absolute;
  z-index: 7;
  transform-origin: 100% 100%;
  transition: transform 0.4s steps(4);
}

.quilt.kicked {
  transform: translateX(2px) scale(0.34, 0.42);
}

.quilt :deep(svg) {
  filter: drop-shadow(2px 3px 0 rgb(24 15 40 / 55%));
}

.hero-stage .hero-buddy.sleeping :deep(.buddy-body) {
  animation: none;
  transform: rotate(-90deg);
}

.hero-stage .hero-buddy.sitting :deep(.buddy-body) {
  animation: sit-up 0.45s steps(3) forwards;
  transform-origin: 50% 100%;
}

@keyframes sit-up {
  0% {
    transform: rotate(-90deg);
  }

  50% {
    transform: rotate(-40deg) translateY(-6px);
  }

  100% {
    transform: rotate(0);
  }
}

.dream-bubble {
  position: absolute;
  z-index: 8;
  transform-origin: 50% 100%;
  animation:
    bubble-in 0.32s steps(4) both,
    bubble-bob 1.4s steps(2) 0.32s infinite alternate;
}

.dream-bubble :deep(svg) {
  filter: drop-shadow(0 0 4px rgb(159 216 255 / 45%));
}

.dream-bubble.big {
  animation:
    bubble-in 0.4s steps(5) both,
    bubble-wobble 1.1s steps(4) 0.4s infinite;
}

.dream-bubble.big :deep(rect[fill='#f2c85b']) {
  animation: blink 1s steps(2) infinite;
}

.dream-bubble.popping {
  animation: bubble-pop 0.2s steps(2) forwards;
}

.dream-drop {
  position: absolute;
  z-index: 8;
  width: 4px;
  height: 4px;
  background: #cfeaff;
  animation: drop-out 0.45s steps(4) forwards;
}

@keyframes bubble-in {
  0% {
    transform: scale(0);
  }

  60% {
    transform: scale(1.2, 0.9);
  }

  80% {
    transform: scale(0.93, 1.08);
  }

  100% {
    transform: scale(1);
  }
}

@keyframes bubble-bob {
  to {
    transform: translateY(-2px);
  }
}

@keyframes bubble-wobble {
  0%,
  100% {
    transform: scale(1, 1);
  }

  25% {
    transform: scale(1.05, 0.96);
  }

  50% {
    transform: scale(0.97, 1.04) translateY(-2px);
  }

  75% {
    transform: scale(1.03, 0.98);
  }
}

@keyframes bubble-pop {
  to {
    opacity: 0;
    transform: scale(1.35);
  }
}

@keyframes drop-out {
  to {
    opacity: 0;
    transform: translate(var(--drop-x), var(--drop-y));
  }
}
</style>
