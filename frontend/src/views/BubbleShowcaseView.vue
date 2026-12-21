<script setup>
import { computed, onMounted, ref, watch } from 'vue'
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
import { BUBBLE_TAG_COLORS, BUBBLE_TAGS } from '@/constants/bubbleTags'
import { BUBBLE_PRICE } from '@/constants/policy'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'

/*
 * 방울 진열장 (S04, F13 목록, F14 맡기기, F16 데려오기)
 * 진열장에는 "데려갈 수 있는 방울"만 보여 줍니다. 내가 맡긴 방울과 데려온 방울은 개수만 알려 주고
 * 마이페이지로 안내합니다. 목업 단계라 한 번에 받아 와서 화면에서 태그로 거릅니다.
 */
const ALL = '전체'
const FILTERS = [ALL, ...BUBBLE_TAGS]
const PICK_PREVIEW_LENGTH = 60
const LIST_SIZE = 100

const route = useRoute()
const router = useRouter()
const session = useSessionStore()
const authDialog = useAuthDialogStore()
const toast = useToastStore()

const filter = ref(FILTERS.includes(route.query.tag) ? route.query.tag : ALL)
const bubbles = ref([])
const loading = ref(true)
const loadFailed = ref(false)
/** 데려오기 창에 띄울 방울 */
const buying = ref(null)
/** 맡기기 창에 넘길 꿈 */
const entrustSource = ref(null)
const pickerOpen = ref(false)
const candidates = ref(null)
/** 로그인하고 돌아오면 이어서 할 일: { action: 'buy', bubble } | { action: 'sell' } */
const afterLogin = ref(null)

const mineCount = computed(() => bubbles.value.filter((item) => item.mine).length)
const takenCount = computed(() => bubbles.value.filter((item) => item.takenByMe).length)
const shelf = computed(() =>
  bubbles.value.filter(
    (item) =>
      item.status === 'ON_SALE' &&
      !item.mine &&
      !item.takenByMe &&
      (filter.value === ALL || item.tag === filter.value),
  ),
)
const mineText = computed(() => {
  const parts = []
  if (mineCount.value) parts.push(`내가 진열한 방울 ${mineCount.value}개`)
  if (takenCount.value) parts.push(`데려온 방울 ${takenCount.value}개`)
  return parts.join(' · ')
})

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
  if (requireLogin({ action: 'buy', bubble }, '로그인하면 방울을 데려갈 수 있어요')) return
  buying.value = bubble
}

function onPurchased(result) {
  bubbles.value = bubbles.value.map((item) =>
    item.id === result.bubbleId ? { ...item, status: 'SOLD', takenByMe: true } : item,
  )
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

function onSealed() {
  entrustSource.value = null
  toast.show('봉인된 방울이 진열장에 올라갔어요')
  load()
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
      if (fresh) buying.value = fresh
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

onMounted(load)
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
    <p v-if="mineText" class="shelf-mine hint">
      {{ mineText }}는 <RouterLink :to="{ name: 'my-page' }">마이페이지</RouterLink>에 모아 뒀어요.
    </p>

    <p v-if="loading && !bubbles.length" class="hint">진열장을 정리하고 있어요...</p>
    <p v-else-if="loadFailed" class="hint">
      진열장을 불러오지 못했어요.
      <button class="pbtn ghost small" type="button" @click="load">다시 불러오기</button>
    </p>
    <p v-else-if="!shelf.length" class="hint empty">
      지금은 데려갈 수 있는 {{ filter === ALL ? '' : `${filter} ` }}방울이 없어요.
    </p>
    <div v-else class="shelf">
      <article v-for="(bubble, index) in shelf" :key="bubble.id" class="pbox card">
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
        <button class="pbtn take-btn" type="button" @click="takeHome(bubble)">
          이 방울 데려가기
        </button>
      </article>
    </div>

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
      @close="buying = null"
      @purchased="onPurchased"
      @gone="onGone"
    />
  </section>
</template>

<style scoped>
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
