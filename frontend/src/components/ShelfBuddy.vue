<script setup>
import { computed, onMounted, onScopeDispose, ref } from 'vue'
import BuddyCharacter from '@/components/BuddyCharacter.vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { prefersReducedMotion, useBuddy } from '@/composables/useBuddy'
import { useDreamEffect } from '@/composables/useDreamEffect'
import { useTimers } from '@/composables/useTimers'
import { auraColor } from '@/constants/avatar'
import { useSessionStore } from '@/stores/session'
import { buddyLook, buddyScale } from '@/utils/buddyPose'
import { rectScale } from '@/utils/rectScale'

/*
 * 방울 진열장에서 내가 보는 방울 앞으로 따라다니는 내 캐릭터.
 * 진열장 전체를 덮는 투명한 층 위에서 움직이고, 클릭은 모두 아래 카드로 통과시킵니다.
 * 어느 카드로 갈지는 부모(BubbleShowcaseView)가 goTo, goHome, sendOff로 정합니다.
 */
const MS_PER_PIXEL = 2.2
const WALK_MIN_MS = 250
const WALK_MAX_MS = 1500
const TRAIL_EVERY_MS = 110
const GHOST_MS = 380
const DUST_MS = 1100
/** 진열대 바닥 그림자에 발을 맞추는 여백 */
const STAGE_LEFT = 2
const STAGE_BOTTOM = 18

const session = useSessionStore()
const timers = useTimers()
const buddy = useBuddy()
const scale = buddyScale(window.innerWidth, { small: true })

const layer = ref(null)
const character = ref(null)
/** 지나온 자리에 잠깐 남는 잔상 { id, x, y } */
const ghosts = ref([])
/** 발밑에 튀는 별가루 { id, x, y, drift } */
const dusts = ref([])
const look = computed(() => buddyLook(session.me?.profile))
const effect = useDreamEffect()
/** 꿈 기운이 적용 중이면 잔상과 별가루도 기운 색으로 빛납니다. 없으면 원래 금빛 */
const trailStyle = computed(() =>
  effect.tag.value ? { '--trail': auraColor(effect.tag.value).main } : undefined,
)

/** 지금 서 있거나 가고 있는 카드 */
let currentCard = null
let currentId = null
/** 방울을 배웅하는 동안에는 다른 카드로 가지 않습니다. */
let seeingOff = false
let trailTimer = null
let trailId = 0

function spotOf(card) {
  const area = layer.value.getBoundingClientRect()
  const stage = (card.querySelector('.stage') ?? card).getBoundingClientRect()
  const k = rectScale()
  return {
    x: (stage.left - area.left) / k + STAGE_LEFT,
    y: (stage.bottom - area.top) / k - character.value.size().height - STAGE_BOTTOM,
  }
}

/** 걷는 중이면 도착할 자리가 아니라 지금 보이는 자리 */
function currentSpot() {
  const area = layer.value.getBoundingClientRect()
  const body = character.value.bodyRect()
  const k = rectScale()
  return { x: (body.left - area.left) / k, y: (body.top - area.top) / k }
}

function removeLater(list, id, ms) {
  timers.later(() => {
    list.value = list.value.filter((item) => item.id !== id)
  }, ms)
}

function dropTrail() {
  const { x, y } = currentSpot()
  const { width, height } = character.value.size()
  trailId += 1
  const id = trailId
  ghosts.value = [...ghosts.value, { id, x, y }]
  removeLater(ghosts, id, GHOST_MS)
  if (id % 2 === 0) return
  const dust = {
    id,
    x: x + width * (0.25 + Math.random() * 0.5),
    y: y + height - 4,
    drift: Math.round((Math.random() - 0.5) * 18),
  }
  dusts.value = [...dusts.value, dust]
  removeLater(dusts, id, DUST_MS)
}

function stopTrail() {
  clearInterval(trailTimer)
  trailTimer = null
}

function standAt(card) {
  stopTrail()
  const { x, y } = spotOf(card)
  buddy.place(x, y)
  buddy.pose('stand')
}

/** 카드 앞까지 잔상을 남기며 갑니다. 도중에 다른 곳으로 가게 되면 끝나지 않습니다. */
async function walkToCard(card) {
  if (prefersReducedMotion()) {
    standAt(card)
    return
  }
  const from = currentSpot()
  const to = spotOf(card)
  const distance = Math.hypot(to.x - from.x, to.y - from.y)
  const ms = Math.max(WALK_MIN_MS, Math.min(WALK_MAX_MS, distance * MS_PER_PIXEL))
  stopTrail()
  trailTimer = setInterval(dropTrail, TRAIL_EVERY_MS)
  await buddy.walkTo(to, ms)
  stopTrail()
}

function remark({ tag, mood }) {
  const lines = [`오~ ${tag} 꿈이다`, `${mood} 느낌이야`, '이 방울 예쁘다']
  return lines[Math.floor(Math.random() * lines.length)]
}

/**
 * 보고 있는 방울 앞으로 가서 올려다보고 한마디 합니다.
 * @param {HTMLElement} card
 * @param {{ id: number, tag: string, mood: string }} bubble
 */
async function goTo(card, bubble) {
  if (seeingOff || currentId === bubble.id) return
  currentCard = card
  currentId = bubble.id
  buddy.hush()
  await walkToCard(card)
  buddy.pose('lookUp')
  buddy.say(remark(bubble), 1500)
}

/** 맨 앞 카드로 돌아갑니다. 처음 나올 때는 걷지 않고 바로 섭니다. @param {HTMLElement} firstCard */
function goHome(firstCard) {
  seeingOff = false
  currentCard = firstCard
  currentId = null
  buddy.hush()
  if (buddy.state.x === null) standAt(firstCard)
  else walkToCard(firstCard)
}

/** 데려온 방울이 떠나는 카드 옆에서 두 팔을 들고 배웅합니다. @param {HTMLElement} card */
function sendOff(card) {
  seeingOff = true
  currentCard = card
  standAt(card)
  buddy.pose('cheer')
  buddy.react('hop', 500)
  buddy.say('잘 부탁해!', 1300)
  timers.later(() => {
    if (seeingOff) buddy.pose('wave', 800)
  }, 700)
}

// 창 크기가 바뀌면 카드 자리도 바뀌므로 다시 맞춥니다.
function onResize() {
  if (currentCard?.isConnected) standAt(currentCard)
}

onMounted(() => window.addEventListener('resize', onResize))
onScopeDispose(() => {
  stopTrail()
  window.removeEventListener('resize', onResize)
})

defineExpose({ goTo, goHome, sendOff })
</script>

<template>
  <div ref="layer" class="shelf-buddy-layer" :style="trailStyle" aria-hidden="true">
    <div
      v-for="ghost in ghosts"
      :key="`ghost-${ghost.id}`"
      class="buddy-ghost"
      :style="{ left: `${ghost.x}px`, top: `${ghost.y}px` }"
    >
      <PixelSprite :rows="look.rows" :palette="look.palette" :scale="scale" />
    </div>
    <i
      v-for="dust in dusts"
      :key="`dust-${dust.id}`"
      class="buddy-dust"
      :style="{ left: `${dust.x}px`, top: `${dust.y}px`, '--drift': `${dust.drift}px` }"
    ></i>
    <BuddyCharacter ref="character" class="shelf-buddy" :buddy="buddy.state" :scale="scale" />
  </div>
</template>

<style scoped>
.shelf-buddy-layer {
  position: absolute;
  inset: 0;
  z-index: 7;
  pointer-events: none;
}

.shelf-buddy {
  pointer-events: none;
}

.buddy-ghost {
  position: absolute;
  animation: ghost-fade 0.38s ease-out forwards;
}

.buddy-ghost :deep(svg) {
  display: block;
  filter: drop-shadow(0 0 5px var(--trail, rgb(255 233 168 / 80%)));
}

.buddy-dust {
  position: absolute;
  z-index: 8;
  width: 4px;
  height: 4px;
  background: #fff6c2;
  box-shadow:
    4px 0 0 var(--trail, #ffe28a),
    -4px 0 0 var(--trail, #ffe28a),
    0 4px 0 var(--trail, #ffe28a),
    0 -4px 0 var(--trail, #ffe28a),
    0 0 8px 2px var(--trail, rgb(255 226 138 / 70%));
  animation: dust-fade 1.1s steps(8) forwards;
}

@keyframes ghost-fade {
  from {
    opacity: 0.42;
  }

  to {
    opacity: 0;
    transform: translateY(-3px) scale(0.97);
  }
}

@keyframes dust-fade {
  0% {
    opacity: 1;
    transform: translate(0, 0) scale(1);
  }

  30% {
    opacity: 1;
    transform: translate(calc(var(--drift) * 0.5), -10px) scale(1);
  }

  100% {
    opacity: 0;
    transform: translate(var(--drift), -18px) scale(0.5);
  }
}
</style>
