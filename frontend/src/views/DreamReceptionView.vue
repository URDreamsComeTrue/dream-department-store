<script setup>
import PhraseText from '@/components/PhraseText.vue'
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import * as auctionApi from '@/api/auctionApi'
import * as dreamApi from '@/api/dreamApi'
import { ApiError, errorMessage } from '@/api/ApiError'
import AuctionGradeBadge from '@/components/AuctionGradeBadge.vue'
import BubbleTag from '@/components/BubbleTag.vue'
import DeskBuddy from '@/components/DeskBuddy.vue'
import EntrustDialog from '@/components/EntrustDialog.vue'
import PageGuide from '@/components/PageGuide.vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { useGuideNpc } from '@/composables/useGuideNpc'
import {
  AUCTION_HOURS,
  DREAM_MAX_LENGTH,
  DREAM_MIN_LENGTH,
  NOTE_MAX_LENGTH,
} from '@/constants/policy'
import { PIXEL_PALETTE } from '@/constants/sprites'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useFireplaceStore } from '@/stores/fireplace'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'
import { startPriceOf } from '@/utils/auctionGrade'

// 오늘의 꿈 접수처 (S03, F09 분류, F10 결과별 다음 선택, F11 보관, F14 진열장에 맡기기, 경매에 올리기)
// 꿈은 하루 세 번까지 풀이합니다. 결과가 나오면 입력을 잠그고, 남은 횟수가 있으면 "다시 알아보기"로
// 새 꿈을 적을 수 있게 합니다. 다 쓰면 "오늘의 꿈 접수 완료"로 잠급니다. (꿈백화점_1221 시안)
const WELCOME_LINE = '어서 오세요! 오늘 꾼 꿈을 들려주시면 다음 방을 안내할게요.'
const RESULT_TITLES = {
  GOOD: '길몽 · 좋은 기운이 담긴 꿈이에요',
  CALM: '잔잔한 꿈 · 길흉이 뚜렷하지 않아요',
  BAD: '흉몽 · 벽난로에서 내려놓아요',
}
const RESULT_LINES = {
  GOOD: '좋은 꿈이네요! 보관하거나, 진열장에 맡겨 필요한 분에게 건넬 수 있어요.',
  CALM: '잔잔한 꿈이에요. 보관해 두거나 가볍게 흘려보내도 괜찮아요.',
  BAD: '무거운 꿈이군요. 흉몽은 저장하지 않고, 벽난로에서 내려놓아요.',
}

const router = useRouter()
const npc = useGuideNpc()
const session = useSessionStore()
const authDialog = useAuthDialogStore()
const fireplace = useFireplaceStore()
const toast = useToastStore()

const content = ref('')
const classifying = ref(false)
const closedToday = ref(false)
/** 분류 결과: { fortune, tag, mood, reading, score, grade, keptDreamId, classificationToken, remainingToday, content } */
const result = ref(null)
const keeping = ref(false)
const deskBuddy = ref(null)
/** 결과 카드에서 경매 점수를 보고 있는지 */
const showingScore = ref(false)
const auctioning = ref(false)
/** 로그인 창을 닫고 돌아오면 이어서 할 일 */
const afterLogin = ref('')
/** 진열장에 맡기기 창에 넘길 꿈 */
const entrustSource = ref(null)

const locked = computed(() => result.value !== null || closedToday.value)
/** 결과를 보고 있고 오늘 남은 횟수가 있으면 새 꿈을 다시 적을 수 있습니다. */
const canRetry = computed(() => result.value !== null && result.value.remainingToday > 0)
const mcLine = computed(() => {
  if (result.value) return RESULT_LINES[result.value.fortune]
  if (closedToday.value) return '오늘은 이미 꿈을 들려주셨어요. 내일 또 만나요!'
  return WELCOME_LINE
})
const classifyLabel = computed(() => {
  if (classifying.value) return '꿈의 기운을 살펴보는 중...'
  if (canRetry.value) return `다시 알아보기 · 오늘 ${result.value.remainingToday}번 남음`
  if (result.value) return '✓ 오늘의 꿈 접수 완료'
  if (closedToday.value) return '오늘의 접수 마감'
  return '꿈의 기운 알아보기'
})

/** 결과를 접고 새 꿈을 적을 수 있게 입력을 비웁니다. */
function retry() {
  result.value = null
  showingScore.value = false
  content.value = ''
}

async function onClassifyClick() {
  if (canRetry.value) {
    retry()
    return
  }
  await classify()
}

async function classify() {
  const text = content.value.trim()
  if (text.length < DREAM_MIN_LENGTH) {
    toast.show('꿈을 조금 더 적어 주세요')
    return
  }
  if (classifying.value || locked.value) return
  classifying.value = true
  try {
    const classified = await dreamApi.classifyDream(text)
    result.value = { ...classified, content: text }
    deskBuddy.value?.celebrate(classified.fortune)
  } catch (error) {
    if (error instanceof ApiError && error.status === 429) {
      closedToday.value = true
      toast.show(error.message)
    } else {
      // AI 오류는 횟수에서 빠지므로 입력을 그대로 두고 다시 시도하게 합니다.
      toast.show(errorMessage(error, '꿈의 기운을 읽지 못했어요. 잠시 후 다시 시도해 주세요.'))
    }
  } finally {
    classifying.value = false
  }
}

function requireLogin(action, reason) {
  if (session.isLoggedIn) return false
  afterLogin.value = action
  authDialog.open('login', reason)
  return true
}

async function keep() {
  if (!result.value || result.value.fortune === 'BAD' || keeping.value) return
  if (requireLogin('keep', '로그인하면 꿈을 보관할 수 있어요')) return
  keeping.value = true
  try {
    const dream = await dreamApi.keepDream({
      content: result.value.content,
      classificationToken: result.value.classificationToken,
    })
    result.value = { ...result.value, keptDreamId: dream.id }
    toast.show('마이페이지 · 내 꿈에 보관했어요')
  } catch (error) {
    toast.show(errorMessage(error))
  } finally {
    keeping.value = false
  }
}

/** 흉몽(또는 잔잔한 꿈)을 쪽지로 접어 벽난로로 보냅니다. 쪽지는 300자까지라 넘치면 자릅니다. */
async function sendToFireplace() {
  try {
    await fireplace.fold(result.value.content.slice(0, NOTE_MAX_LENGTH))
    toast.show('쪽지로 접어 벽난로에 두었어요')
    router.push({ name: 'fireplace' })
  } catch (error) {
    toast.show(errorMessage(error))
  }
}

/** 바로 태우기: 어디에도 저장하지 않고 벽난로에서 태우는 연출만 합니다. */
function burnNow() {
  fireplace.queueBurn(result.value.content.slice(0, NOTE_MAX_LENGTH))
  router.push({ name: 'fireplace' })
}

/** 길몽을 진열장에 맡깁니다. 이미 보관했으면 그 꿈을, 아니면 분류 표와 함께 바로 맡깁니다. */
function sell() {
  if (!result.value || result.value.fortune !== 'GOOD') return
  if (requireLogin('sell', '로그인하면 꿈을 진열장에 맡길 수 있어요')) return
  const { keptDreamId, content: text, classificationToken, tag } = result.value
  entrustSource.value = keptDreamId
    ? { dreamId: keptDreamId, content: text, tag }
    : { content: text, classificationToken, tag }
}

/** 길몽을 특별관 경매에 올립니다. 이미 보관했으면 그 꿈을, 아니면 분류 표와 함께 바로 올립니다. */
async function openAuction() {
  if (!result.value || result.value.fortune !== 'GOOD' || auctioning.value) return
  if (requireLogin('auction', '로그인하면 경매에 올릴 수 있어요')) return
  auctioning.value = true
  const { keptDreamId, content: text, classificationToken } = result.value
  try {
    await auctionApi.openAuction(
      keptDreamId ? { dreamId: keptDreamId } : { content: text, classificationToken },
    )
    toast.show('길몽을 특별관 경매에 올렸어요')
    router.push({ name: 'auction' })
  } catch (error) {
    toast.show(errorMessage(error))
  } finally {
    auctioning.value = false
  }
}

function onSealed() {
  entrustSource.value = null
  toast.show('봉인된 방울이 진열장에 올라갔어요')
  router.push({ name: 'bubble-showcase' })
}

function goMyDreams() {
  router.push({ name: 'my-page' })
}

// 로그인 창에서 로그인하고 돌아오면 하려던 일을 이어서 합니다. 창을 그냥 닫으면 잊습니다.
watch(
  () => session.isLoggedIn,
  (loggedIn) => {
    const action = afterLogin.value
    afterLogin.value = ''
    if (loggedIn && action === 'keep') keep()
    if (loggedIn && action === 'sell') sell()
    if (loggedIn && action === 'auction') openAuction()
  },
)
watch(
  () => authDialog.isOpen,
  (open) => {
    if (!open && !session.isLoggedIn) afterLogin.value = ''
  },
)
</script>

<template>
  <section class="wrap dream-reception">
    <div class="eyebrow">DREAM RECEPTION · 1층 꿈 접수처</div>
    <h2>오늘 꾼 꿈, 어떤 기운일까요?</h2>
    <PageGuide
      text="이곳은 꿈 접수처예요. 어떤 꿈이든 먼저 적어 주시면 기운과 풀이를 보여 드리고, 다음에 할 일을 고를 수 있게 안내할게요."
    />
    <p class="lead">
      어떤 꿈이든 먼저 적어 주세요. 길몽·흉몽 분류와 풀이는 체험용 해석이며, 실제 꿈의 의미나 앞날을
      단정하지 않아요.
    </p>
    <div class="pbox panel dream-desk">
      <div class="mc-side">
        <div class="mc-sprite">
          <PixelSprite :rows="npc.rows" :palette="PIXEL_PALETTE" :scale="7" />
        </div>
        <b>꿈 안내인 {{ npc.name }}</b>
        <p data-testid="mc-line"><PhraseText :text="mcLine" /></p>
      </div>
      <div class="desk-form">
        <label for="today-dream">오늘 꾼 꿈</label>
        <textarea
          id="today-dream"
          v-model="content"
          rows="5"
          :maxlength="DREAM_MAX_LENGTH"
          :readonly="locked"
          :class="{ 'locked-input': locked }"
          placeholder="기억나는 장면과 그때의 기분을 자유롭게 적어 주세요."
        ></textarea>
        <DeskBuddy ref="deskBuddy" :text="content" />
        <div class="btns">
          <button
            class="pbtn classify-btn"
            type="button"
            :disabled="classifying || (locked && !canRetry)"
            @click="onClassifyClick"
          >
            {{ classifyLabel }}
          </button>
        </div>

        <div
          v-if="result"
          class="result-card"
          :class="{ bad: result.fortune === 'BAD' }"
          aria-live="polite"
        >
          <template v-if="showingScore">
            <h3>AI 감정 · {{ result.grade }}성급 꿈방울</h3>
            <AuctionGradeBadge :grade="result.grade" :score="result.score" />
            <p>
              <PhraseText
                :text="`시작가는 ${startPriceOf(result.grade)} 별빛이고, 경매는 ${AUCTION_HOURS}시간 동안 열려요. 입찰이 들어오면 내릴 수 없어요.`"
              />
            </p>
            <p class="hint">
              꿈의 상징을 보고 AI가 매긴 재미용 점수예요. 꿈의 가치를 보증하지 않아요.
            </p>
            <div class="btns">
              <button
                class="pbtn auction-btn"
                type="button"
                :disabled="auctioning"
                @click="openAuction"
              >
                {{ auctioning ? '경매에 올리는 중...' : '경매에 올리기' }}
              </button>
              <button
                class="pbtn ghost"
                type="button"
                :disabled="auctioning"
                @click="showingScore = false"
              >
                다른 선택 보기
              </button>
            </div>
          </template>
          <template v-else>
            <h3>{{ RESULT_TITLES[result.fortune] }}</h3>
            <p v-if="result.fortune === 'BAD'">
              이 꿈은 어디에도 저장하지 않아요. 지금 바로 태우거나, 쪽지로 접어 두었다가 던질 수
              있어요.
            </p>
            <p v-else>
              어울리는 기운 <BubbleTag :tag="result.tag" />
              <span class="hint mood">{{ result.mood }}</span>
            </p>
            <div class="reading-box">
              <div class="k">꿈 풀이</div>
              <p><PhraseText :text="result.reading" /></p>
            </div>
            <p class="hint">AI가 풀이한 체험용 해석이에요. 꿈이 앞날을 정하지 않아요.</p>
            <div class="btns">
              <template v-if="result.fortune === 'BAD'">
                <button class="pbtn" type="button" @click="burnNow">바로 태우기</button>
                <button class="pbtn ghost" type="button" @click="sendToFireplace">
                  쪽지로 접어 벽난로로
                </button>
              </template>
              <template v-else>
                <button
                  v-if="result.fortune === 'GOOD'"
                  class="pbtn sell-btn"
                  type="button"
                  @click="sell"
                >
                  진열장에 맡기기
                </button>
                <button
                  v-if="result.keptDreamId"
                  class="pbtn ghost"
                  type="button"
                  @click="goMyDreams"
                >
                  보관됨 · 마이페이지에서 보기
                </button>
                <button
                  v-else
                  class="pbtn"
                  :class="{ ghost: result.fortune === 'GOOD' }"
                  type="button"
                  :disabled="keeping"
                  @click="keep"
                >
                  보관하기
                </button>
                <button
                  v-if="result.fortune === 'CALM'"
                  class="pbtn ghost"
                  type="button"
                  @click="sendToFireplace"
                >
                  벽난로로 흘려보내기
                </button>
                <button
                  v-if="result.fortune === 'GOOD'"
                  class="pbtn ghost"
                  type="button"
                  @click="showingScore = true"
                >
                  경매 점수 보기
                </button>
              </template>
            </div>
          </template>
        </div>
      </div>
    </div>
    <EntrustDialog :source="entrustSource" @close="entrustSource = null" @sealed="onSealed" />
  </section>
</template>

<style scoped>
/* 시안처럼 1층 접수처는 헤더 바로 아래에서 시작합니다. */
.dream-reception {
  padding-top: 14px;
}

.dream-desk {
  display: grid;
  grid-template-columns: 220px 1fr;
  gap: 24px;
}

.mc-side {
  background: #17122f;
  padding: 16px;
  text-align: center;
  border: 3px solid var(--edge);
}

.mc-sprite {
  display: grid;
  place-items: center;
  min-height: 132px;
  animation: idle 1.2s steps(2) infinite;
}

.mc-side b {
  color: var(--gold);
  font-weight: 400;
}

.mc-side p {
  color: var(--muted);
  font-size: 12px;
  text-align: left;
}

.desk-form {
  position: relative;
}

.desk-form label {
  margin-top: 0;
}

.classify-btn:disabled {
  opacity: 1;
  cursor: default;
  color: var(--muted);
  background: var(--box);
  box-shadow: none;
  transform: none;
}

textarea.locked-input {
  opacity: 0.75;
  cursor: default;
}

.result-card {
  margin-top: 16px;
  padding: 16px;
  background: #17122f;
  border: 3px solid var(--gold-lo);
}

.result-card.bad {
  border-color: #f08a4b;
}

.result-card h3 {
  color: var(--gold);
  font-size: 18px;
}

.result-card p {
  color: var(--muted);
  margin: 7px 0;
}

.mood {
  margin-left: 6px;
}

.reading-box {
  margin: 12px 0;
  padding: 12px 14px;
  background: var(--paper);
  color: var(--paper-ink);
  border: 3px solid var(--edge);
}

.reading-box .k {
  font-size: 11px;
  color: #7a6f96;
  letter-spacing: 0.1em;
}

.reading-box p {
  margin: 4px 0 0;
  color: var(--paper-ink);
}

@media (max-width: 760px) {
  .dream-desk {
    grid-template-columns: 1fr;
  }

  /* 내 캐릭터의 말풍선이 위쪽 안내 글을 가리지 않게 자리를 비웁니다. */
  .desk-form {
    margin-top: 34px;
  }

  .mc-side {
    display: grid;
    grid-template-columns: 110px 1fr;
    text-align: left;
    gap: 6px;
    align-items: center;
  }

  .mc-side p {
    grid-column: 2;
    margin: 0;
  }

  .mc-sprite {
    grid-row: 1 / 3;
    min-height: 100px;
  }
}
</style>
