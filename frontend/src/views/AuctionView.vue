<script setup>
import { computed, onMounted, onScopeDispose, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import * as auctionApi from '@/api/auctionApi'
import { errorMessage } from '@/api/ApiError'
import AuctionLotCard from '@/components/AuctionLotCard.vue'
import PageGuide from '@/components/PageGuide.vue'
import { useInterval } from '@/composables/useInterval'
import { AUCTION_HOURS } from '@/constants/policy'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'

/*
 * 특별관 (S08): 진행 중인 경매, 입찰, 최근 마감된 경매
 * 다른 사람의 입찰과 마감은 이 화면에 저절로 오지 않으므로, 화면을 보고 있는 동안 주기적으로 다시 받습니다.
 */
const REFRESH_MS = 10_000

const session = useSessionStore()
const authDialog = useAuthDialogStore()
const toast = useToastStore()

const open = ref([])
const ended = ref([])
const loaded = ref(false)
const loadFailed = ref(false)
const now = ref(Date.now())
/** 입찰 요청 중인 경매 id */
const biddingId = ref(null)
/** 응답이 늦게 온 옛 목록이 새 목록을 덮지 않게 하는 번호 */
let requestNo = 0
let alive = true

const balance = computed(() => session.me?.balance ?? null)

function replaceBoard(board) {
  const outbid = board.open.some(
    (auction) => !auction.leading && open.value.some((old) => old.id === auction.id && old.leading),
  )
  // 내가 올렸거나 최고 입찰자였던 경매가 끝났으면 별빛이나 꿈병이 달라졌을 수 있습니다.
  const mineEnded = open.value.some(
    (old) => (old.mine || old.leading) && !board.open.some((auction) => auction.id === old.id),
  )
  open.value = board.open
  ended.value = board.ended
  loaded.value = true
  loadFailed.value = false
  if (outbid) toast.show('다른 분이 더 높게 입찰했어요. 맡긴 별빛은 돌려드렸어요')
  if (outbid || mineEnded) refreshMe()
}

async function refreshMe() {
  try {
    await session.load()
  } catch {
    // 헤더 잔액은 다음 화면 이동 때 다시 맞춰지므로 조용히 넘어갑니다.
  }
}

/** @param {boolean} quiet 주기적으로 받는 중이면 실패해도 알리지 않습니다. */
async function load(quiet = false) {
  const no = (requestNo += 1)
  try {
    const board = await auctionApi.fetchAuctions()
    if (alive && no === requestNo) replaceBoard(board)
  } catch (error) {
    if (!alive || no !== requestNo || quiet) return
    loadFailed.value = true
    toast.show(errorMessage(error))
  }
}

async function bid(auction, amount) {
  if (biddingId.value !== null) return
  if (!session.isLoggedIn) {
    authDialog.open('login', '로그인하면 입찰할 수 있어요')
    return
  }
  biddingId.value = auction.id
  try {
    const result = await auctionApi.placeBid(auction.id, amount)
    session.setBalance(result.balance)
    // 입찰 전에 보낸 목록 요청이 나중에 도착해도 무시하게 합니다.
    requestNo += 1
    open.value = open.value.map((item) => (item.id === result.auction.id ? result.auction : item))
    toast.show(`${amount.toLocaleString()} 별빛을 맡기고 입찰했어요`)
  } catch (error) {
    toast.show(errorMessage(error))
    // 그사이 현재가가 올랐거나 마감됐을 수 있으니 최신 상태를 보여 줍니다.
    await load(true)
  } finally {
    biddingId.value = null
  }
}

function resultText(auction) {
  if (auction.status === 'UNSOLD') {
    return auction.mine
      ? '입찰이 없어 유찰됐어요. 꿈은 내 보관함으로 돌아갔어요'
      : '입찰이 없어 유찰됐어요'
  }
  const price = `${auction.currentPrice.toLocaleString()} 별빛`
  if (auction.leading) return `내가 ${price}에 낙찰받았어요`
  if (auction.mine) return `내 꿈이 ${price}에 낙찰됐어요`
  return `다른 분이 ${price}에 낙찰받았어요`
}

useInterval(() => {
  now.value = Date.now()
  if (!document.hidden && biddingId.value === null) load(true)
}, REFRESH_MS)

// 로그인하거나 로그아웃하면 "내 경매", "최고 입찰자" 표시가 달라집니다. 이전 회원의 상태와 비교하지 않게 비웁니다.
watch(
  () => session.me?.id ?? null,
  () => {
    open.value = open.value.map((item) => ({ ...item, mine: false, leading: false }))
    load()
  },
)

onScopeDispose(() => {
  alive = false
})

onMounted(() => load())
</script>

<template>
  <section class="wrap auction-hall">
    <div class="eyebrow">EXTRA · 부가 기능</div>
    <h2>특별관 · 진행 중인 경매</h2>
    <PageGuide
      text="특별관에서는 별 등급이 붙은 길몽을 경매로 만날 수 있어요. 마감 때 가장 높게 입찰한 한 분이 꿈을 데려가요."
    />
    <p class="lead lead-lines">
      AI가 매긴 점수에 따라 꿈방울에 별 등급이 붙어요. 경매는 {{ AUCTION_HOURS }}시간 동안
      열려요.<br />입찰하면 그만큼 별빛을 맡아 두고, 다른 분이 더 높게 입찰하면 바로 전부
      돌려드려요.<br />낙찰되면 마이페이지에서 봉인을 열 수 있어요.
    </p>

    <p v-if="!loaded && !loadFailed" class="hint">경매장을 준비하고 있어요...</p>
    <p v-else-if="loadFailed" class="hint">
      경매를 불러오지 못했어요.
      <button class="pbtn ghost small" type="button" @click="load()">다시 불러오기</button>
    </p>
    <p v-else-if="!open.length" class="hint">현재 진행 중인 경매가 없어요.</p>
    <div class="auction-list">
      <AuctionLotCard
        v-for="auction in open"
        :key="auction.id"
        :auction="auction"
        :now="now"
        :balance="balance"
        :busy="biddingId === auction.id"
        @bid="(amount) => bid(auction, amount)"
      />
    </div>

    <template v-if="ended.length">
      <h3 class="ended-title">마감된 경매</h3>
      <div class="ended-list">
        <div v-for="auction in ended" :key="auction.id" class="ended-item">
          <span>{{ auction.tag }}의 꿈방울 · {{ auction.grade }}성급</span>
          <span class="hint">
            {{ resultText(auction) }}
            <RouterLink
              v-if="auction.status === 'SOLD' && auction.leading"
              :to="{ name: 'my-page' }"
              >봉인 열러 가기</RouterLink
            >
          </span>
        </div>
      </div>
    </template>
  </section>
</template>

<style scoped>
.auction-list {
  display: grid;
  gap: 12px;
  margin: 18px 0 24px;
}

.small {
  padding: 4px 10px;
  font-size: 12px;
  margin-left: 8px;
}

.ended-title {
  margin: 26px 0 8px;
  color: var(--gold);
  font-size: 18px;
}

.ended-list {
  display: grid;
  gap: 8px;
}

.ended-item {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 12px;
  background: var(--box-lo);
  border: 2px solid var(--edge);
  font-size: 13px;
}

.ended-item a {
  color: var(--gold);
}
</style>
