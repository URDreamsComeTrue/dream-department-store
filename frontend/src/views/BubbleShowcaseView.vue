<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import * as bubbleApi from '@/api/bubbleApi'
import * as dreamApi from '@/api/dreamApi'
import { errorMessage } from '@/api/ApiError'
import BubbleTag from '@/components/BubbleTag.vue'
import DropSprite from '@/components/DropSprite.vue'
import EntrustDialog from '@/components/EntrustDialog.vue'
import PageGuide from '@/components/PageGuide.vue'
import PixelModal from '@/components/PixelModal.vue'
import PurchaseDialog from '@/components/PurchaseDialog.vue'
import ShelfBuddy from '@/components/ShelfBuddy.vue'
import { prefersReducedMotion } from '@/composables/useBuddy'
import { useTimers } from '@/composables/useTimers'
import { BUBBLE_TAG_COLORS, BUBBLE_TAGS } from '@/constants/bubbleTags'
import { BUBBLE_PRICE } from '@/constants/policy'
import { useAuthDialogStore } from '@/stores/authDialog'
import { FLASK_FLY_MS, FLASK_LIFT_MS, useFlaskMotionStore } from '@/stores/flaskMotion'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'
import { rectScale } from '@/utils/rectScale'

/*
 * 방울 진열장 (S04, F13 목록, F14 맡기기, F16 데려오기)
 * 진열장에는 진열 중인 방울을 모두 보여 줍니다. 내가 진열한 방울은 색을 살짝 가라앉히고 버튼을 "진열 중"으로 잠급니다.
 * 데려온 방울은 개수만 알려 주고 마이페이지로 안내합니다. 방금 데려온 방울은 창을 닫을 때까지 카드에 남아 있다가 꿈병으로 떠납니다. 목업 단계라 한 번에 받아 와서 화면에서 태그로 거릅니다.
 */
const ALL = '전체'
const FILTERS = [ALL, ...BUBBLE_TAGS]
const PICK_PREVIEW_LENGTH = 60
const LIST_SIZE = 100
/** 방울이 떠난 빈 카드가 흐려지는 시간 */
const CARD_FADE_MS = 420

const route = useRoute()
const router = useRouter()
const session = useSessionStore()
const authDialog = useAuthDialogStore()
const toast = useToastStore()
const flaskMotion = useFlaskMotionStore()
const timers = useTimers()

const filter = ref(FILTERS.includes(route.query.tag) ? route.query.tag : ALL)
const bubbles = ref([])
const loading = ref(true)
const loadFailed = ref(false)
/** 데려오기 창에 띄울 방울 */
const buying = ref(null)
/** 방금 데려와서 떠나는 방울 { id, step: 'bought' | 'lifted' | 'fading' } */
const leaving = ref(null)
const shelfEl = ref(null)
const shelfBuddy = ref(null)
/** 맡기기 창에 넘길 꿈 */
const entrustSource = ref(null)
const pickerOpen = ref(false)
const candidates = ref(null)
/** 로그인하고 돌아오면 이어서 할 일: { action: 'buy', bubble } | { action: 'sell' } */
const afterLogin = ref(null)

const takenCount = computed(() => bubbles.value.filter((item) => item.takenByMe).length)
const shelf = computed(() =>
  bubbles.value.filter(
    (item) =>
      (item.id === leaving.value?.id || item.status === 'ON_SALE') &&
      (filter.value === ALL || item.tag === filter.value),
  ),
)
async function load() {
  loading.value = true
  loadFailed.value = false
  try {
    const page = await bubbleApi.fetchBubbles({ size: LIST_SIZE })
    bubbles.value = page.bubbles
  } catch (error) {
    loadFailed.value = true
    toast.show(errorMessage(error))
  } finally {
    loading.value = false
  }
}

function chooseFilter(name) {
  filter.value = name
  router.replace({ query: name === ALL ? {} : { tag: name } })
}

function requireLogin(next, reason) {
  if (session.isLoggedIn) return false
  afterLogin.value = next
  authDialog.open('login', reason)
  return true
}

function takeHome(bubble) {
  if (bubble.mine) return
  if (requireLogin({ action: 'buy', bubble }, '로그인하면 방울을 데려갈 수 있어요')) return
  buying.value = bubble
}

function onPurchased(result) {
  leaving.value = { id: result.bubbleId, step: 'bought' }
  bubbles.value = bubbles.value.map((item) =>
    item.id === result.bubbleId ? { ...item, status: 'SOLD', takenByMe: true } : item,
  )
}

function cardOf(id) {
  return shelfEl.value?.querySelector(`[data-bubble-id="${id}"]`) ?? null
}

/** 카드의 방울이 화면에 보이면 그 자리(CSS px) */
function dropOrigin(card) {
  const rect = card?.querySelector('.bob')?.getBoundingClientRect()
  if (!rect?.width || rect.bottom <= 0 || rect.top >= window.innerHeight) return null
  const k = rectScale()
  return { left: rect.left / k, top: rect.top / k }
}

/** 창을 닫습니다. 방금 데려온 방울이 있으면 카드에서 떠올라 헤더 꿈병으로 날아가고, 내 캐릭터가 배웅합니다. */
function closePurchase() {
  buying.value = null
  if (!leaving.value) return
  const { id } = leaving.value
  const card = cardOf(id)
  const origin = prefersReducedMotion() ? null : dropOrigin(card)
  flaskMotion.release(origin)
  if (!origin) {
    leaving.value = null
    return
  }
  leaving.value = { id, step: 'lifted' }
  shelfBuddy.value?.sendOff(card)
  timers.later(() => {
    if (leaving.value?.id === id) leaving.value = { id, step: 'fading' }
  }, FLASK_LIFT_MS + FLASK_FLY_MS)
  timers.later(
    () => {
      if (leaving.value?.id === id) leaving.value = null
    },
    FLASK_LIFT_MS + FLASK_FLY_MS + CARD_FADE_MS,
  )
}

function onLook(event, bubble) {
  shelfBuddy.value?.goTo(event.currentTarget, bubble)
}

function onGone() {
  buying.value = null
  load()
}

async function openPicker() {
  if (requireLogin({ action: 'sell' }, '로그인하면 꿈을 맡길 수 있어요')) return
  pickerOpen.value = true
  candidates.value = null
  try {
    const page = await dreamApi.fetchMyDreams({ filter: 'KEPT', size: 100 })
    candidates.value = page.dreams.filter((dream) => dream.fortune === 'GOOD')
  } catch (error) {
    candidates.value = []
    toast.show(errorMessage(error))
  }
}

function pick(dream) {
  pickerOpen.value = false
  entrustSource.value = { dreamId: dream.id, content: dream.content, tag: dream.tag }
}

function goWrite() {
  pickerOpen.value = false
  router.push({ name: 'dream-reception' })
}

function preview(text) {
  return text.length > PICK_PREVIEW_LENGTH ? `${text.slice(0, PICK_PREVIEW_LENGTH)}…` : text
}

async function onSealed(bubble) {
  entrustSource.value = null
  toast.show('봉인된 방울이 진열장에 올라갔어요')
  // 다른 기운으로 거르고 있었으면 방금 진열한 방울이 가려지므로 전체로 되돌립니다.
  if (filter.value !== ALL && filter.value !== bubble.tag) chooseFilter(ALL)
  await load()
  await showJustListed(bubble.id)
}

/** 방금 진열한 방울이 화면 밖이면 보이는 곳까지 스크롤합니다. */
async function showJustListed(bubbleId) {
  await nextTick()
  cardOf(bubbleId)?.scrollIntoView?.({
    block: 'nearest',
    behavior: prefersReducedMotion() ? 'auto' : 'smooth',
  })
}

/** 오늘의 꿈에서 진열하고 넘어왔으면(?listed=방울 id) 그 방울을 보여 줍니다. 새로고침 때 다시 스크롤하지 않게 주소에서는 지웁니다. */
async function openShowcase() {
  const { listed, ...query } = route.query
  await load()
  if (!listed) return
  router.replace({ query })
  await showJustListed(Number(listed))
}

function takeLabel(bubble) {
  if (bubble.mine) return '진열 중'
  return leaving.value?.id === bubble.id ? '데려왔어요' : '이 방울 데려가기'
}

watch(
  () => route.query.tag,
  (tag) => {
    filter.value = FILTERS.includes(tag) ? tag : ALL
  },
)

// 로그인하거나 로그아웃하면 "내 방울" 표시가 달라지므로 다시 받아 옵니다.
watch(
  () => session.me?.id ?? null,
  async (memberId) => {
    const next = afterLogin.value
    afterLogin.value = null
    await load()
    if (memberId === null || !next) return
    if (next.action === 'sell') {
      openPicker()
    } else {
      const fresh = shelf.value.find((item) => item.id === next.bubble.id)
      if (fresh?.mine) toast.show('내가 진열한 꿈이에요. 다른 방울을 골라 주세요')
      else if (fresh) buying.value = fresh
      else toast.show('그 방울은 데려갈 수 없어요. 다른 방울을 골라 주세요')
    }
  },
)
watch(
  () => authDialog.isOpen,
  (open) => {
    if (!open && !session.isLoggedIn) afterLogin.value = null
  },
)

// 카드가 늘거나 줄거나 걸러지면 내 캐릭터는 맨 앞 카드로 돌아갑니다.
watch(
  [() => shelf.value.map((item) => item.id).join(), shelfEl],
  () => {
    const first = shelfEl.value?.querySelector('.card')
    if (first) shelfBuddy.value?.goHome(first)
  },
  { flush: 'post' },
)

onMounted(openShowcase)
</script>

<template>
  <section class="wrap bubble-showcase">
    <div class="eyebrow">CORE · 핵심 경험</div>
    <h2>방울 진열장</h2>
    <PageGuide
      text="방울 진열장에서는 다른 분이 맡긴 길몽을 살펴보고, 꿈값을 치르고 마음에 드는 꿈을 데려갈 수 있어요."
    />
    <p class="lead lead-lines">
      태그는 어떤 기운을 위한 꿈인지, 색은 그 기운을 나타내요.<br />꿈값은 모두
      {{ BUBBLE_PRICE }}별빛이고, 한 방울은 한 사람만 데려갈 수 있어요.
    </p>
    <div class="shop-bar">
      <div class="chips" role="group" aria-label="기운으로 거르기">
        <button
          v-for="name in FILTERS"
          :key="name"
          type="button"
          class="chip"
          :aria-pressed="filter === name"
          @click="chooseFilter(name)"
        >
          <i v-if="BUBBLE_TAG_COLORS[name]" :style="{ background: BUBBLE_TAG_COLORS[name] }"></i
          >{{ name }}
        </button>
      </div>
      <button class="pbtn sell-btn" type="button" @click="openPicker">내 꿈 맡기기</button>
    </div>
    <p v-if="takenCount" class="shelf-mine hint">
      데려온 방울 {{ takenCount }}개는
      <RouterLink :to="{ name: 'my-page' }">마이페이지</RouterLink>에 모아 뒀어요.
    </p>

    <p v-if="loading && !bubbles.length" class="hint">진열장을 정리하고 있어요...</p>
    <p v-else-if="loadFailed" class="hint">
      진열장을 불러오지 못했어요.
      <button class="pbtn ghost small" type="button" @click="load">다시 불러오기</button>
    </p>
    <p v-else-if="!shelf.length" class="hint empty">
      지금은 데려갈 수 있는 {{ filter === ALL ? '' : `${filter} ` }}방울이 없어요.
    </p>
    <div v-else ref="shelfEl" class="shelf">
      <article
        v-for="(bubble, index) in shelf"
        :key="bubble.id"
        class="pbox card"
        :class="[leaving?.id === bubble.id ? leaving.step : '', { mine: bubble.mine }]"
        :data-bubble-id="bubble.id"
        @mouseenter="onLook($event, bubble)"
        @focusin="onLook($event, bubble)"
      >
        <div class="stage">
          <div class="bob" :style="{ animationDelay: `${(index % 3) * 0.3}s` }">
            <DropSprite :tag="bubble.tag" :scale="7" />
          </div>
        </div>
        <div class="meta">
          <BubbleTag :tag="bubble.tag" />
          <span class="mood">{{ bubble.mood }}</span>
        </div>
        <div class="wish">{{ bubble.wish }}</div>
        <div class="price">
          꿈값 <b>{{ bubble.price }} 별빛</b>
        </div>
        <button
          class="pbtn take-btn"
          :class="{ ghost: bubble.mine }"
          type="button"
          :disabled="bubble.mine || leaving?.id === bubble.id"
          @click="takeHome(bubble)"
        >
          {{ takeLabel(bubble) }}
        </button>
      </article>
    </div>
    <ShelfBuddy v-if="shelf.length && !loadFailed" ref="shelfBuddy" />

    <PixelModal :open="pickerOpen" label="내 꿈 맡기기" @close="pickerOpen = false">
      <div class="eyebrow">ENTRUST · 내 꿈 맡기기</div>
      <h3 class="pick-title">어떤 꿈을 맡길까요?</h3>
      <p v-if="candidates === null" class="hint">보관함을 살펴보고 있어요...</p>
      <template v-else-if="candidates.length">
        <p class="hint">
          보관함에 있는 길몽 중에서 골라 주세요. 다음 화면에서 봉인하기 전에 한 번 더 확인할 수
          있어요.
        </p>
        <div class="pick-list">
          <button
            v-for="dream in candidates"
            :key="dream.id"
            type="button"
            class="pick-item"
            @click="pick(dream)"
          >
            <span class="pick-drop"><DropSprite :tag="dream.tag" :scale="3" /></span>
            <span class="pick-body">
              <BubbleTag :tag="dream.tag" />
              <span class="pick-text">{{ preview(dream.content) }}</span>
            </span>
          </button>
        </div>
      </template>
      <p v-else class="hint">
        보관함에 맡길 수 있는 길몽이 아직 없어요. 오늘의 꿈에서 꿈을 먼저 적어 주세요.
      </p>
      <div class="btns">
        <button
          class="pbtn write-btn"
          :class="{ ghost: candidates?.length }"
          type="button"
          @click="goWrite"
        >
          새 꿈 적으러 가기
        </button>
      </div>
    </PixelModal>

    <EntrustDialog :source="entrustSource" @close="entrustSource = null" @sealed="onSealed" />
    <PurchaseDialog
      :bubble="buying"
      @close="closePurchase"
      @purchased="onPurchased"
      @gone="onGone"
    />
  </section>
</template>

<style scoped>
.bubble-showcase {
  position: relative;
}

.shop-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 18px;
}

.shop-bar .chips {
  margin: 0;
}

.shelf-mine {
  margin: 12px 0 0;
}

.shelf-mine a {
  color: var(--gold);
}

.empty {
  margin-top: 18px;
}

.small {
  padding: 4px 10px;
  font-size: 12px;
  margin-left: 8px;
}

.shelf {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 18px;
  margin-top: 18px;
}

.card {
  padding: 12px 14px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  position: relative;
  scroll-margin: 28px;
}

.card.mine {
  filter: saturate(0.65) brightness(0.92);
}

.card.mine .take-btn {
  opacity: 0.8;
}

.card.lifted .bob,
.card.fading .bob {
  visibility: hidden;
}

.card.fading {
  opacity: 0;
  transform: scale(0.96);
  transition:
    opacity 0.4s ease,
    transform 0.4s ease;
}

.card .stage {
  height: 120px;
  display: grid;
  place-items: center;
  background: repeating-linear-gradient(0deg, transparent 0 8px, rgb(255 255 255 / 2.5%) 8px 16px);
  position: relative;
}

.card .stage::after {
  content: '';
  position: absolute;
  bottom: 14px;
  width: 40px;
  height: 6px;
  background: rgb(0 0 0 / 35%);
}

.meta {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
}

.mood {
  font-size: 12px;
  color: var(--muted);
}

.wish {
  font-size: 14px;
  min-height: 48px;
}

.price {
  font-size: 12px;
  color: var(--muted);
}

.price b {
  color: var(--gold);
  font-weight: 400;
}

.take-btn {
  width: 100%;
}

.pick-title {
  font-size: 20px;
  margin: 6px 0 4px;
}

.pick-list {
  display: grid;
  gap: 8px;
  margin-top: 10px;
  max-height: 45vh;
  overflow: auto;
}

.pick-item {
  font: inherit;
  text-align: left;
  cursor: pointer;
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 10px 12px;
  color: var(--ink);
  background: var(--box-lo);
  border: 3px solid var(--edge);
}

.pick-item:hover,
.pick-item:focus-visible {
  border-color: var(--gold);
}

.pick-body {
  display: grid;
  gap: 4px;
  min-width: 0;
}

.pick-body .tag {
  justify-self: start;
}

.pick-text {
  font-size: 13px;
}
</style>
