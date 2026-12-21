<script setup>
import PhraseText from '@/components/PhraseText.vue'
import { onMounted, ref, watch } from 'vue'
import { errorMessage } from '@/api/ApiError'
import HearthScene from '@/components/HearthScene.vue'
import PageGuide from '@/components/PageGuide.vue'
import { useTimers } from '@/composables/useTimers'
import { NOTE_MAX_LENGTH, NOTE_MIN_LENGTH } from '@/constants/policy'
import { useFireplaceStore } from '@/stores/fireplace'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'
import { rectScale } from '@/utils/rectScale'

// 꿈 벽난로 (S07, F26 쪽지 접기, F27 불에 던지기)
const FLIGHT_MS = 1050
const BURN_MS = 850
const MESSAGES = {
  idle: '흉몽 쪽지를 골라 불꽃 한가운데로 던져 보세요.',
  ready: '쪽지가 준비됐어요. 불꽃 한가운데로 던져 보세요.',
  flying: '쪽지가 불꽃 한가운데로 날아가고 있어요...',
  burning: '화르륵! 쪽지가 불꽃 속에서 타고 있어요.',
  done: '이 꿈은 여기 두고, 다음 아침으로 가요.',
}

const fireplace = useFireplaceStore()
const session = useSessionStore()
const toast = useToastStore()
const timers = useTimers()

const draft = ref('')
const folding = ref(false)
const busy = ref(false)
const message = ref(MESSAGES.idle)
const hearth = ref(null)
/** 날아가는 쪽지: { text, left, top, dx, dy, burning } */
const flyer = ref(null)
const sendingKey = ref('')
const cardButtons = new Map()

function bindButton(key, el) {
  if (el) cardButtons.set(key, el)
  else cardButtons.delete(key)
}

async function reload() {
  try {
    const moved = await fireplace.load()
    if (moved) {
      toast.show(`로그인 전에 접어 둔 흉몽 쪽지 ${moved}장을 내 쪽지함으로 옮겼어요`)
    }
  } catch (error) {
    toast.show(errorMessage(error, '쪽지함을 불러오지 못했어요.'))
  }
}

async function fold() {
  const text = draft.value.trim()
  if (text.length < NOTE_MIN_LENGTH) {
    toast.show('꿈 이야기를 조금만 적어 주세요')
    return
  }
  if (folding.value) return
  folding.value = true
  try {
    await fireplace.fold(text)
    draft.value = ''
    message.value = MESSAGES.ready
  } catch (error) {
    toast.show(errorMessage(error))
  } finally {
    folding.value = false
  }
}

/** 쪽지를 서버에서 지우고(로그인 회원), 카드 자리에서 불꽃 한가운데로 날려 태웁니다. */
async function burn(note) {
  if (busy.value) return
  busy.value = true
  sendingKey.value = note.key
  // 카드가 목록에서 빠지기 전에 출발점과 도착점 좌표를 먼저 잽니다.
  const target = hearth.value?.flameRect()
  const from = cardButtons.get(note.key)?.closest('.nightmare-card')?.getBoundingClientRect()
  try {
    await fireplace.remove(note)
  } catch (error) {
    busy.value = false
    sendingKey.value = ''
    toast.show(errorMessage(error, '쪽지를 태우지 못했어요. 다시 시도해 주세요.'))
    return
  }
  if (from && target) {
    const k = rectScale()
    const vh = window.innerHeight / k
    const originX = (from.left + from.width / 2) / k
    const originY = Math.min((from.top + from.height / 2) / k, vh - 50)
    const targetX = (target.left + target.width / 2) / k
    const targetY = (target.top + target.height * 0.55) / k
    flyer.value = {
      text: note.content,
      left: originX - 70,
      top: originY - 47,
      dx: targetX - originX,
      dy: targetY - originY,
      burning: false,
    }
  }
  message.value = MESSAGES.flying
  await timers.wait(FLIGHT_MS)
  if (flyer.value) flyer.value = { ...flyer.value, burning: true }
  hearth.value?.blaze()
  message.value = MESSAGES.burning
  await timers.wait(BURN_MS)
  flyer.value = null
  sendingKey.value = ''
  busy.value = false
  message.value = MESSAGES.done
}

onMounted(async () => {
  await reload()
  const instant = fireplace.takePendingBurn()
  if (instant) {
    timers.later(() => burn(instant), 200)
  }
})

watch(
  () => session.isLoggedIn,
  () => reload(),
)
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
    <HearthScene ref="hearth" />
    <div class="after-msg" role="status" aria-live="polite"><PhraseText :text="message" /></div>

    <div class="nightmare-workspace">
      <div class="pbox panel">
        <h3>흉몽 쪽지 작성하기</h3>
        <label for="nightmare">꿈에서 기억나는 장면</label>
        <textarea
          id="nightmare"
          v-model="draft"
          rows="4"
          :maxlength="NOTE_MAX_LENGTH"
          placeholder="오늘 밤 내려놓고 싶은 꿈을 적어 주세요."
        ></textarea>
        <p class="hint">
          접어 둔 쪽지는 불에 던지기 전까지 이 칸에 남아 있어요.<br />
          진열장이나 보관함에는 올라가지 않아요.
        </p>
        <p v-if="!session.isLoggedIn" class="hint guest-note">
          로그인하지 않고 접은 쪽지는 이 브라우저에만 남아요.<br />
          로그인하면 내 계정 쪽지함으로 함께 옮겨져요.
        </p>
        <div class="btns">
          <button class="pbtn" type="button" :disabled="folding" @click="fold">
            쪽지 접어두기
          </button>
        </div>
      </div>
      <div class="pbox panel">
        <h3>내 흉몽 쪽지</h3>
        <p class="hint">‘불에 던지기’를 누르면 쪽지가 불꽃 한가운데로 날아가요.</p>
        <div class="nightmare-list">
          <div
            v-for="note in fireplace.notes"
            :key="note.key"
            class="nightmare-card"
            :class="{ sending: sendingKey === note.key }"
          >
            <p>{{ note.content }}</p>
            <button
              :ref="(el) => bindButton(note.key, el)"
              type="button"
              class="pbtn"
              :disabled="busy"
              @click="burn(note)"
            >
              불에 던지기 ↗
            </button>
          </div>
          <p v-if="!fireplace.notes.length" class="hint">아직 접어둔 흉몽 쪽지가 없어요.</p>
        </div>
      </div>
    </div>

    <div
      v-if="flyer"
      class="flying-note"
      :class="flyer.burning ? 'burning' : 'flying'"
      :style="{
        left: `${flyer.left}px`,
        top: `${flyer.top}px`,
        '--dx': `${flyer.dx}px`,
        '--dy': `${flyer.dy}px`,
      }"
      aria-hidden="true"
    >
      {{ flyer.text }}
    </div>
  </section>
</template>

<style scoped>
.after-msg {
  text-align: center;
  color: var(--gold);
  min-height: 26px;
  margin-top: 12px;
}

.nightmare-workspace {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  margin-top: 24px;
}

.nightmare-workspace h3 {
  color: var(--gold);
  font-size: 18px;
}

.guest-note {
  margin-top: -4px;
  color: #e8b4c0;
}

.nightmare-list {
  display: grid;
  gap: 12px;
  margin-top: 14px;
}

.nightmare-card {
  position: relative;
  min-height: 120px;
  padding: 16px;
  background: var(--paper);
  color: var(--paper-ink);
  border: 3px solid var(--edge);
  box-shadow: 4px 4px 0 #8a7192;
  transform: rotate(-1deg);
}

.nightmare-card:nth-child(even) {
  transform: rotate(1deg);
}

.nightmare-card::before {
  content: '✦';
  position: absolute;
  right: 12px;
  top: 7px;
  color: #9e83a5;
}

.nightmare-card p {
  margin: 0 0 12px;
  max-height: 65px;
  overflow: hidden;
  overflow-wrap: break-word;
}

.nightmare-card .pbtn {
  padding: 4px 10px;
  font-size: 12px;
}

.nightmare-card.sending {
  opacity: 0.35;
}

.flying-note {
  position: fixed;
  z-index: 65;
  width: 140px;
  height: 94px;
  padding: 10px;
  overflow: hidden;
  background: var(--paper);
  color: var(--paper-ink);
  border: 3px solid var(--edge);
  pointer-events: none;
  box-shadow: 4px 4px 0 #36263e;
  transform-origin: center bottom;
  font-size: 12px;
}

.flying-note.flying {
  animation: note-flight 1.05s steps(12) forwards;
}

.flying-note.burning {
  animation: note-burn 0.8s steps(8) forwards;
}

.flying-note.burning::before,
.flying-note.burning::after {
  content: '';
  position: absolute;
  bottom: -5px;
  width: 36px;
  height: 68px;
  background: linear-gradient(#ffe7a5, #f5a04c 65%, #c9582f);
  clip-path: polygon(
    25% 100%,
    0 70%,
    18% 56%,
    16% 34%,
    40% 54%,
    52% 0,
    72% 42%,
    100% 64%,
    75% 100%
  );
  animation: paper-flame 0.8s steps(5) forwards;
}

.flying-note.burning::before {
  left: 8px;
}

.flying-note.burning::after {
  right: 8px;
  animation-delay: 0.08s;
}

@keyframes note-flight {
  from {
    transform: translate(0, 0) rotate(-10deg) scale(1);
  }

  to {
    transform: translate(var(--dx), var(--dy)) rotate(12deg) scale(0.65);
  }
}

@keyframes note-burn {
  0% {
    transform: translate(var(--dx), var(--dy)) rotate(12deg) scale(0.65);
    background: var(--paper);
    opacity: 1;
  }

  35% {
    background: #eaa261;
    clip-path: polygon(0 0, 100% 0, 100% 70%, 78% 72%, 68% 100%, 0 100%);
  }

  65% {
    background: #9d5c42;
    color: #624537;
    opacity: 0.9;
    clip-path: polygon(0 0, 85% 0, 75% 50%, 55% 100%, 0 90%);
  }

  100% {
    transform: translate(var(--dx), var(--dy)) rotate(18deg) scale(0);
    background: #4c3740;
    opacity: 0;
  }
}

@keyframes paper-flame {
  0% {
    opacity: 0;
    transform: scaleY(0.2);
  }

  30% {
    opacity: 1;
    transform: scaleY(1);
  }

  100% {
    opacity: 0;
    transform: scaleY(0.5) translateY(-18px);
  }
}

@media (max-width: 760px) {
  .nightmare-workspace {
    grid-template-columns: 1fr;
  }
}
</style>
