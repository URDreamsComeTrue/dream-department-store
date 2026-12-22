<script setup>
import { onScopeDispose, ref, watch } from 'vue'
import BuddyCharacter from '@/components/BuddyCharacter.vue'
import { prefersReducedMotion, useBuddy } from '@/composables/useBuddy'
import { buddyScale } from '@/utils/buddyPose'
import { drawDeskMemo, PEN_MAX, PEN_MIN } from '@/utils/deskMemo'

/*
 * 오늘의 꿈 입력 칸 위에 앉아서, 꿈을 적는 동안 메모지에 받아 적는 내 캐릭터.
 * 결과가 나오면 부모가 celebrate(fortune)를 불러 길몽, 흉몽, 잔잔한 꿈에 맞는 반응을 보여 줍니다.
 */
const props = defineProps({
  /** 지금까지 적은 꿈 */
  text: { type: String, required: true },
})

const PEN_MS = 120
/** 입력을 멈추고 이만큼 지나면 펜을 내려놓습니다. */
const PAUSE_MS = 700
const TALK_EVERY_MS = 4000
const REACTION_MS = 1600
const REACTIONS = Object.freeze({
  GOOD: { pose: 'cheer', motion: 'hop', motionMs: 600, line: '야호! 길몽이다' },
  BAD: { pose: 'blink', motion: 'shiver', motionMs: 900, line: '으으… 무서웠어' },
  CALM: { pose: 'blink', line: '하암~ 잔잔한 꿈이네' },
})

const buddy = useBuddy()
const scale = buddyScale(window.innerWidth, { small: true })
/** 쓰는 동안의 펜 위치. 쉬고 있으면 null */
const penX = ref(null)
let penStep = 1
let penTimer = null
let pauseTimer = null
let lastTalkAt = 0

function movePen() {
  if (penX.value + penStep > PEN_MAX || penX.value + penStep < PEN_MIN) penStep = -penStep
  penX.value += penStep
}

function stopWriting() {
  clearInterval(penTimer)
  clearTimeout(pauseTimer)
  penTimer = null
  penX.value = null
}

function write() {
  if (prefersReducedMotion()) return
  const now = Date.now()
  if (!penTimer || now - lastTalkAt > TALK_EVERY_MS) {
    buddy.say('끄적끄적…', 1300)
    lastTalkAt = now
  }
  if (!penTimer) {
    buddy.pose('stand')
    penX.value = PEN_MIN
    penTimer = setInterval(movePen, PEN_MS)
  }
  clearTimeout(pauseTimer)
  pauseTimer = setTimeout(stopWriting, PAUSE_MS)
}

/** @param {'GOOD' | 'BAD' | 'CALM'} fortune */
function celebrate(fortune) {
  const reaction = REACTIONS[fortune]
  if (!reaction) return
  stopWriting()
  buddy.pose(reaction.pose, REACTION_MS)
  if (reaction.motion) buddy.react(reaction.motion, reaction.motionMs)
  buddy.say(reaction.line, 1800)
}

function onClick() {
  stopWriting()
  buddy.pose('wave', 900)
  buddy.say('천천히 떠올려 봐', 1500)
}

function decorate(rows) {
  return drawDeskMemo(rows, { textLength: props.text.length, penX: penX.value })
}

watch(
  () => props.text,
  (text) => (text ? write() : stopWriting()),
)
onScopeDispose(stopWriting)

defineExpose({ celebrate })
</script>

<template>
  <div class="desk-buddy-spot">
    <BuddyCharacter
      class="desk-buddy"
      :buddy="buddy.state"
      :scale="scale"
      :decorate="decorate"
      @click="onClick"
    />
  </div>
</template>

<style scoped>
/* 입력 칸의 오른쪽 위 모서리에 발을 딛고 섭니다. */
.desk-buddy-spot {
  position: absolute;
  right: 10px;
  top: 31px;
  width: 1px;
  height: 0;
  z-index: 3;
}

.desk-buddy {
  right: 0;
  bottom: 0;
}
</style>
