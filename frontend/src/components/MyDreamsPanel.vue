<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import * as auctionApi from '@/api/auctionApi'
import * as bubbleApi from '@/api/bubbleApi'
import * as dreamApi from '@/api/dreamApi'
import * as purchaseApi from '@/api/purchaseApi'
import { ApiError, errorMessage } from '@/api/ApiError'
import DreamFlask from '@/components/DreamFlask.vue'
import EntrustDialog from '@/components/EntrustDialog.vue'
import KeptDreamCard from '@/components/KeptDreamCard.vue'
import PurchaseReadDialog from '@/components/PurchaseReadDialog.vue'
import { tagColor } from '@/constants/bubbleTags'
import { EFFECT_HOURS } from '@/constants/policy'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'
import { leftText } from '@/utils/seoulDate'

/*
 * 마이페이지 · 내 꿈 탭
 * 위: 데려온 꿈(꿈병, 봉인 열기, 꿈 적용, 별로 놓아주기, 고마운 마음)
 * 아래: 내 꿈 보관함(보관 중, 진열 중, 경매 중, 데려감) + 판매자 소식
 */
const props = defineProps({
  /** 지금 화면 시각(ms). 남은 시간 표시용으로 부모가 1분마다 바꿉니다. */
  now: { type: Number, required: true },
})
const emit = defineEmits(['effect-changed', 'star', 'thank'])

const FILTERS = [
  ['ALL', '전체'],
  ['KEPT', '보관 중'],
  ['LISTED', '진열 중'],
  ['AUCTION', '경매 중'],
  ['GIVEN', '데려감'],
]

const session = useSessionStore()
const toast = useToastStore()

const purchases = ref(null)
const dreams = ref(null)
const counts = ref({})
const filter = ref('ALL')
const busyId = ref(null)
const reading = ref(null)
const entrustSource = ref(null)
const hadNews = ref(false)

/** "경매 중" 칸은 경매에 올린 꿈이 있을 때만 보여 줍니다. (시안과 같음) */
const filters = computed(() =>
  FILTERS.filter(([key]) => key !== 'AUCTION' || counts.value.AUCTION || filter.value === key),
)
const flaskTags = computed(() => (purchases.value ?? []).map((item) => item.tag).reverse())
const tally = computed(() => {
  const total = flaskTags.value.length
  const byTag = {}
  flaskTags.value.forEach((tag) => {
    byTag[tag] = (byTag[tag] ?? 0) + 1
  })
  return Object.entries(byTag)
    .sort((a, b) => b[1] - a[1])
    .map(([tag, count]) => ({ tag, count, width: `${(count / total) * 100}%` }))
})

async function loadPurchases() {
  try {
    const result = await purchaseApi.fetchPurchases()
    purchases.value = result.purchases
  } catch (error) {
    purchases.value = purchases.value ?? []
    toast.show(errorMessage(error))
  }
}

async function loadDreams() {
  try {
    const result = await dreamApi.fetchMyDreams({ filter: filter.value, size: 100 })
    dreams.value = result.dreams
    counts.value = result.counts
    if (result.dreams.some((dream) => dream.isNew) || session.me?.hasSellerNews) {
      hadNews.value = hadNews.value || result.dreams.some((dream) => dream.isNew)
      await dreamApi.markSellerNewsSeen()
      session.patch({ hasSellerNews: false })
    }
  } catch (error) {
    dreams.value = dreams.value ?? []
    toast.show(errorMessage(error))
  }
}

function chooseFilter(name) {
  filter.value = name
  loadDreams()
}

function statusText(item) {
  if (item.status === 'APPLIED') {
    return `기운 적용 중 · ${leftText(Date.parse(item.effectUntil), props.now)} 남음`
  }
  if (item.status === 'STAR') return '별이 되었어요'
  if (item.effectUntil) {
    return `적용 풀림 · ${leftText(Date.parse(item.effectUntil), props.now)} 남음`
  }
  return item.opened ? '보관 중' : '아직 봉인되어 있어요'
}

async function apply(item) {
  if (busyId.value) return
  if (!item.opened) {
    toast.show('먼저 봉인을 열어 꿈 이야기를 읽어 주세요')
    reading.value = item
    return
  }
  busyId.value = item.id
  try {
    await purchaseApi.applyEffect(item.id)
    toast.show(
      item.effectUntil
        ? '이 꿈의 기운을 다시 적용했어요'
        : `데려온 꿈의 기운이 ${EFFECT_HOURS}시간 적용됐어요`,
    )
    await loadPurchases()
    emit('effect-changed')
  } catch (error) {
    toast.show(errorMessage(error))
    if (error instanceof ApiError && error.status === 409) await loadPurchases()
  } finally {
    busyId.value = null
  }
}

async function release(item) {
  if (busyId.value) return
  busyId.value = item.id
  try {
    const result = await purchaseApi.releaseToStar(item.id)
    await loadPurchases()
    emit('effect-changed')
    emit('star', { ...result, purchaseId: item.id, reviewed: item.reviewed })
  } catch (error) {
    toast.show(errorMessage(error))
    await loadPurchases()
  } finally {
    busyId.value = null
  }
}

function onOpened(purchaseId) {
  purchases.value = purchases.value.map((item) =>
    item.id === purchaseId ? { ...item, opened: true } : item,
  )
}

async function withdraw(dream) {
  busyId.value = `d${dream.id}`
  try {
    await bubbleApi.withdrawBubble(dream.bubble.id)
    toast.show('진열을 취소했어요. 꿈은 보관함에 그대로 있어요')
  } catch (error) {
    toast.show(errorMessage(error))
  } finally {
    busyId.value = null
    loadDreams()
  }
}

async function cancelAuction(dream) {
  busyId.value = `d${dream.id}`
  try {
    await auctionApi.cancelAuction(dream.auction.id)
    toast.show('경매를 내렸어요. 꿈은 다시 내 보관함에 있어요')
  } catch (error) {
    toast.show(errorMessage(error))
  } finally {
    busyId.value = null
    loadDreams()
  }
}

async function remove(dream) {
  busyId.value = `d${dream.id}`
  try {
    await dreamApi.deleteMyDream(dream.id)
    toast.show('꿈을 보관함에서 삭제했어요')
  } catch (error) {
    toast.show(errorMessage(error))
  } finally {
    busyId.value = null
    loadDreams()
  }
}

function onSealed() {
  entrustSource.value = null
  toast.show('봉인된 방울이 진열장에 올라갔어요')
  loadDreams()
}

// 꿈마다 24시간이 따로 끝나므로(적용이 풀린 꿈도), 하나라도 끝나면 목록을 다시 받아 별로 바뀐 것을 보여 줍니다.
watch(
  () => props.now,
  (now) => {
    const expired = (purchases.value ?? []).some(
      (item) => item.effectUntil && Date.parse(item.effectUntil) <= now,
    )
    if (expired) loadPurchases()
  },
)

/** 별로 놓아준 뒤 부모가 다시 그리게 하거나, 후기를 보낸 뒤 목록을 새로 받습니다. */
defineExpose({ reload: loadPurchases })

onMounted(() => {
  loadPurchases()
  loadDreams()
})
</script>

<template>
  <div>
    <h3>데려온 꿈</h3>
    <div class="flask-row">
      <div class="flask-box"><DreamFlask :tags="flaskTags" :scale="6" /></div>
      <div class="flask-info">
        <p v-if="!flaskTags.length" class="hint flask-lead">
          아직 데려온 꿈이 없어요. 진열장에서 첫 방울을 데려오면 꿈병이 한 칸씩 물들어요.
        </p>
        <template v-else>
          <p class="hint flask-lead">
            꿈병에 모인 꿈 <span class="ink">{{ flaskTags.length }}방울</span> · 가장 많이 스며든
            기운은
            <span :style="{ color: tagColor(tally[0].tag) }">{{ tally[0].tag }}</span>
          </p>
          <div class="tally">
            <div v-for="row in tally" :key="row.tag" class="tally-row">
              <span>{{ row.tag }}</span>
              <div class="tally-bar">
                <i :style="{ width: row.width, background: tagColor(row.tag) }"></i>
              </div>
              <span class="tally-count">{{ row.count }}방울</span>
            </div>
          </div>
        </template>
      </div>
    </div>
    <p class="hint">
      봉인을 열어 꿈 이야기를 읽은 뒤 꿈을 적용하면, {{ EFFECT_HOURS }}시간 동안 캐릭터에 기운이
      나타나요. 다른 꿈을 적용하면 앞의 꿈은 풀리지만, 처음 적용한 때부터 {{ EFFECT_HOURS }}시간
      안에는 다시 적용할 수 있어요. 시간이 다 되거나 놓아주면 그 꿈은 별이 돼요. 읽은 꿈은 칸을
      누르면 다시 읽을 수 있어요.
    </p>
    <div class="saved-dreams" data-testid="purchased-list">
      <p v-if="purchases && !purchases.length" class="hint">
        진열장에서 꿈을 데려오면 이곳에 나타나요.
      </p>
      <div
        v-for="item in purchases ?? []"
        :key="item.id"
        class="saved-dream"
        :class="{ locked: item.status === 'STAR' }"
      >
        <!-- 칸 전체가 눌리도록 이 버튼의 ::after를 칸 크기로 늘립니다. (오른쪽 버튼들은 그 위에 놓임) -->
        <button
          class="dream-open"
          type="button"
          :aria-label="`${item.tag} · ${item.wish} · ${statusText(item)} · ${item.opened ? '다시 읽기' : '봉인 열기'}`"
          @click="reading = item"
        >
          <b class="dream-title"
            >{{ item.status === 'STAR' ? '★' : '✦' }} {{ item.tag }} · {{ item.wish }}</b
          >
          <span v-if="item.fromAuction" class="badge won">특별관 낙찰</span>
          <em class="dream-status">{{ statusText(item) }}</em>
        </button>
        <div class="dream-actions">
          <button v-if="!item.opened" class="pbtn ghost read" type="button" @click="reading = item">
            봉인 열기
          </button>
          <button
            v-if="item.status !== 'STAR'"
            class="pbtn apply"
            :class="{ ghost: item.status === 'APPLIED' }"
            type="button"
            :disabled="item.status === 'APPLIED' || busyId !== null"
            @click="apply(item)"
          >
            {{ item.status === 'APPLIED' ? '적용 중' : '꿈 적용' }}
          </button>
          <button
            v-if="item.status === 'APPLIED'"
            class="pbtn release"
            type="button"
            :disabled="busyId !== null"
            @click="release(item)"
          >
            별로 놓아주기
          </button>
          <button
            v-if="item.status === 'STAR' && !item.reviewed"
            class="pbtn thank"
            type="button"
            @click="emit('thank', item)"
          >
            고마운 마음 전하기
          </button>
        </div>
      </div>
    </div>

    <h3 class="sub-h">
      내 꿈 보관함 <i v-if="hadNews" class="inline-dot" aria-label="새 소식"></i>
    </h3>
    <p class="hint">
      오늘의 꿈에서 보관한 꿈과 진열장에 맡긴 꿈이 모두 여기 모여요. 누가 데려가면 꿈 이야기는
      그분만 읽을 수 있고, 사연과 고마운 마음이 그 꿈 카드로 도착해요. 데려간 분과 맡긴 분은 서로
      누구인지 알 수 없어요.
    </p>
    <div class="chips my-filter" role="group" aria-label="보관함 상태별 보기">
      <button
        v-for="[key, label] in filters"
        :key="key"
        type="button"
        class="chip"
        :aria-pressed="filter === key"
        @click="chooseFilter(key)"
      >
        {{ label }} <b>{{ counts[key] ?? 0 }}</b>
      </button>
    </div>
    <div class="seller-news">
      <p v-if="dreams && !dreams.length" class="hint">
        {{
          counts.ALL ? '이 상태의 꿈이 없어요.' : '오늘의 꿈에서 꿈을 적고 보관하면 이곳에 모여요.'
        }}
      </p>
      <KeptDreamCard
        v-for="dream in dreams ?? []"
        :key="dream.id"
        :dream="dream"
        :busy="busyId === `d${dream.id}`"
        @sell="entrustSource = { dreamId: dream.id, content: dream.content, tag: dream.tag }"
        :now="now"
        @withdraw="withdraw(dream)"
        @cancel-auction="cancelAuction(dream)"
        @delete="remove(dream)"
      />
    </div>

    <PurchaseReadDialog :purchase="reading" @close="reading = null" @opened="onOpened" />
    <EntrustDialog :source="entrustSource" @close="entrustSource = null" @sealed="onSealed" />
  </div>
</template>

<style scoped>
h3 {
  color: var(--gold);
  font-size: 18px;
  margin: 0 0 8px;
}

h3.sub-h {
  margin-top: 28px;
}

.flask-row {
  display: flex;
  gap: 18px;
  align-items: center;
  margin: 10px 0 12px;
}

.flask-box {
  flex: none;
  display: grid;
  place-items: center;
}

.flask-info {
  flex: 1;
  min-width: 0;
}

.flask-lead {
  margin: 0;
}

.ink {
  color: var(--ink);
}

.tally {
  display: grid;
  gap: 10px;
  margin-top: 12px;
}

.tally-row {
  display: grid;
  grid-template-columns: 90px 1fr 56px;
  gap: 10px;
  align-items: center;
  font-size: 13px;
}

.tally-bar {
  height: 12px;
  background: #120e26;
  border: 2px solid var(--edge);
}

.tally-bar i {
  display: block;
  height: 100%;
}

.tally-count {
  color: var(--muted);
  text-align: right;
}

.saved-dreams {
  margin-top: 12px;
  display: grid;
  gap: 8px;
}

.saved-dream {
  position: relative;
  padding: 10px;
  background: #17122f;
  border: 2px solid var(--box-hi);
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
}

.saved-dream.locked {
  opacity: 0.85;
  border-style: dashed;
}

.saved-dream:has(.dream-open:hover) {
  background: var(--box);
  border-color: var(--gold-lo);
}

.dream-open {
  flex: 1 1 240px;
  min-width: 0;
  padding: 0;
  border: 0;
  background: none;
  color: inherit;
  font: inherit;
  text-align: left;
  overflow-wrap: break-word;
  cursor: pointer;
}

.dream-open::after {
  content: '';
  position: absolute;
  inset: 0;
}

.dream-open:focus-visible {
  outline: none;
}

.dream-open:focus-visible::after {
  outline: 3px solid var(--gold);
  outline-offset: 2px;
}

.dream-title {
  font-weight: 400;
  color: var(--ink);
}

.won {
  margin-left: 6px;
}

.dream-status {
  display: block;
  margin-top: 2px;
  font-style: normal;
  color: var(--gold);
  font-size: 12px;
}

.dream-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 6px;
}

.dream-actions .pbtn {
  position: relative;
  z-index: 1;
  padding: 5px 8px;
  font-size: 12px;
  white-space: nowrap;
}

.my-filter {
  margin: 4px 0 12px;
}

.my-filter b {
  font-weight: 400;
  color: var(--gold);
  margin-left: 2px;
}

.my-filter .chip[aria-pressed='true'] b {
  color: inherit;
}

.seller-news {
  display: grid;
  gap: 10px;
}

@media (max-width: 760px) {
  .flask-row {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
