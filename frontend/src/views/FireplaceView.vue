<script setup>
import { nextTick, onMounted, ref } from 'vue'
import BuddyCharacter from '@/components/BuddyCharacter.vue'
import BurningNote from '@/components/BurningNote.vue'
import HearthScene from '@/components/HearthScene.vue'
import PageGuide from '@/components/PageGuide.vue'
import PhraseText from '@/components/PhraseText.vue'
import { prefersReducedMotion, useBuddy } from '@/composables/useBuddy'
import { useTimers } from '@/composables/useTimers'
import { GUEST_DROP_LINE } from '@/constants/guestDrop'
import { NOTE_MAX_LENGTH, NOTE_MIN_LENGTH } from '@/constants/policy'
import { useFireplaceStore } from '@/stores/fireplace'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'
import { buddyScale } from '@/utils/buddyPose'
import { rectScale } from '@/utils/rectScale'

/*
 * 꿈 벽난로 (S07, F26 쪽지 쓰기, F27 불에 던지기)
 * 쪽지는 서버에도 브라우저에도 저장하지 않습니다. 던지면 내 캐릭터가 받아서 불 앞까지 걸어가 던지고, 타서 사라집니다.
 */
const MESSAGES = {
  idle: '흉몽을 쪽지에 적고 불꽃 한가운데로 던져 보세요.',
  flying: '쪽지가 불꽃 한가운데로 날아가고 있어요...',
  burning: '화르륵! 쪽지가 타들어 가요.',
  fading: '쪽지가 불티가 되어 날아가요...',
  done: '이 꿈은 여기 두고, 다음 아침으로 가요.',
}
/** 오늘의 꿈에서 넘어왔을 때 화면이 자리 잡기를 기다리는 시간 */
const ARRIVE_MS = 350
const HAND_OVER_MS = 650
const TALK_MS = 350
const SWING_MS = 260
const WARM_MS = 1900
/** 캐릭터가 쉬는 자리: 벽난로 왼쪽 끝에서 3% */
const HOME_RATIO = 0.03

const fireplace = useFireplaceStore()
const session = useSessionStore()
const toast = useToastStore()
const timers = useTimers()
const buddy = useBuddy()
const scale = buddyScale(window.innerWidth)

const draft = ref('')
const busy = ref(false)
const message = ref(MESSAGES.idle)
const textarea = ref(null)
const hearth = ref(null)
const character = ref(null)
/** 캐릭터 손으로 날아가는 접힌 쪽지 { x, y, arrived } */
const folded = ref(null)
/** 불로 던진 쪽지 { text, from, to } */
const thrown = ref(null)

function centerOf(rect, yRatio = 0.5) {
  const k = rectScale()
  return { x: (rect.left + rect.width / 2) / k, y: (rect.top + rect.height * yRatio) / k }
}

/** 쓰던 칸의 가운데. 화면 밖이면 화면 아래쪽 끝에서 출발합니다. */
function deskPoint() {
  const rect = textarea.value?.getBoundingClientRect()
  if (!rect) return null
  const { x, y } = centerOf(rect)
  return { x, y: Math.min(y, window.innerHeight / rectScale() - 50) }
}

function handPoint() {
  const rect = character.value?.bodyRect()
  if (!rect?.width) return null
  const k = rectScale()
  return { x: (rect.left + rect.width * 0.95) / k, y: (rect.top + rect.height * 0.45) / k }
}

function homeX() {
  return Math.round(((hearth.value?.rect()?.width ?? 0) / rectScale()) * HOME_RATIO)
}

/** 불 바로 앞이 아니라 왼쪽 기둥 앞까지만 다가갑니다. */
function nearFireX() {
  const column = hearth.value?.columnRect()
  const area = hearth.value?.rect()
  if (!column || !area) return homeX()
  const center = (column.left + column.width / 2 - area.left) / rectScale()
  return Math.max(homeX(), Math.round(center - scale * 3))
}

/** 쪽지를 손에 받아 들고 불 앞까지 걸어갑니다. */
async function carryToFire() {
  const start = deskPoint()
  const hand = handPoint()
  if (start && hand) {
    folded.value = { ...start, arrived: false }
    await nextTick()
    timers.later(() => {
      if (folded.value) folded.value = { ...hand, arrived: true }
    }, 30)
    await timers.wait(HAND_OVER_MS)
    folded.value = null
  }
  buddy.state.carrying = true
  buddy.say('이거 태워 버리자', 1200)
  await timers.wait(TALK_MS)
  const target = nearFireX()
  const distance = target - (buddy.state.x ?? homeX())
  await buddy.walkTo({ x: target }, Math.max(500, Math.min(1300, Math.abs(distance) * 4)))
  await timers.wait(SWING_MS)
  buddy.state.carrying = false
  buddy.pose('wave', 600)
}

async function toss(text) {
  if (busy.value) return
  busy.value = true
  buddy.hush()
  hearth.value?.bringIntoView()
  let from = deskPoint()
  if (!prefersReducedMotion()) {
    await carryToFire()
    from = handPoint() ?? from
  }
  const flame = hearth.value?.flameRect()
  message.value = MESSAGES.flying
  thrown.value = { text, from: from ?? { x: 0, y: 0 }, to: flame ? centerOf(flame, 0.55) : from }
}

function onLit() {
  hearth.value?.blaze()
  message.value = MESSAGES.burning
}

function onBurnt() {
  thrown.value = null
  busy.value = false
  message.value = MESSAGES.done
  buddy.pose('warm')
  buddy.say('후— 이제 괜찮아', 1800)
  timers.later(() => {
    if (busy.value) return
    buddy.pose('stand')
    if (!prefersReducedMotion()) buddy.walkTo({ x: homeX() }, 900)
  }, WARM_MS)
}

function onToss() {
  const text = draft.value.trim()
  if (text.length < NOTE_MIN_LENGTH) {
    toast.show('꿈 이야기를 조금만 적어 주세요')
    textarea.value?.focus()
    return
  }
  if (busy.value) return
  draft.value = ''
  toss(text)
}

function onBuddyClick() {
  if (busy.value) return
  buddy.pose('warm', 1200)
  buddy.say(session.isLoggedIn ? '따뜻하다…' : GUEST_DROP_LINE, 1800)
}

onMounted(() => {
  buddy.place(homeX())
  const queued = fireplace.takePendingBurn()
  if (queued) timers.later(() => toss(queued), ARRIVE_MS)
})
</script>

<template>
  <section class="wrap fireplace">
    <div class="eyebrow">LEAVE THE NIGHT · 무거운 밤을 보낸 사람</div>
    <h2>꿈 벽난로</h2>
    <PageGuide
      text="무거운 꿈은 쪽지로 적어 불꽃 가운데로 보내세요. 제가 끝까지 지켜보고 있을게요."
    />
    <p class="lead lead-lines">
      흉몽은 팔지도, 보관하지도 않아요. 쪽지에 적어 불꽃 한가운데로 던지면<br />
      화르륵 타서 사라져요. 로그인하지 않아도 쓸 수 있어요.
    </p>
    <HearthScene ref="hearth">
      <BuddyCharacter
        ref="character"
        class="fire-buddy"
        :buddy="buddy.state"
        :scale="scale"
        @click="onBuddyClick"
      />
    </HearthScene>
    <div class="after-msg" role="status" aria-live="polite"><PhraseText :text="message" /></div>

    <div class="pbox panel note-desk">
      <h3>흉몽 쪽지 쓰기</h3>
      <label for="nightmare">꿈에서 기억나는 장면</label>
      <textarea
        id="nightmare"
        ref="textarea"
        v-model="draft"
        rows="4"
        :maxlength="NOTE_MAX_LENGTH"
        placeholder="오늘 밤 내려놓고 싶은 꿈을 적어 주세요."
      ></textarea>
      <p class="hint">쪽지는 어디에도 저장되지 않아요. 던지면 바로 불꽃 속에서 타서 사라져요.</p>
      <div class="btns">
        <button class="pbtn toss-btn" type="button" :disabled="busy" @click="onToss">
          불에 던지기 ↗
        </button>
      </div>
    </div>

    <div
      v-if="folded"
      class="mini-note"
      :class="{ arrived: folded.arrived }"
      :style="{ left: `${folded.x - 14}px`, top: `${folded.y - 10}px` }"
      aria-hidden="true"
    ></div>
    <BurningNote
      v-if="thrown"
      :text="thrown.text"
      :from="thrown.from"
      :to="thrown.to"
      @lit="onLit"
      @fading="message = MESSAGES.fading"
      @done="onBurnt"
    />
  </section>
</template>

<style scoped>
.fire-buddy {
  bottom: 4px;
}

.after-msg {
  text-align: center;
  color: var(--gold);
  min-height: 26px;
  margin-top: 12px;
}

.note-desk {
  width: 96%;
  max-width: 816px;
  margin: 24px auto 0;
}

.note-desk h3 {
  color: var(--gold);
  font-size: 18px;
}

.mini-note {
  position: fixed;
  z-index: 60;
  width: 28px;
  height: 20px;
  pointer-events: none;
  background: repeating-linear-gradient(0deg, #fff4da 0 5px, rgb(74 90 154 / 45%) 5px 6px) #fff4da;
  border: 2px solid var(--edge);
  box-shadow: 2px 2px 0 var(--edge);
  transition:
    left 0.62s cubic-bezier(0.3, 0.6, 0.4, 1),
    top 0.62s cubic-bezier(0.2, -0.3, 0.5, 1),
    transform 0.62s;
}

.mini-note.arrived {
  transform: rotate(-12deg) scale(0.7);
}
</style>
