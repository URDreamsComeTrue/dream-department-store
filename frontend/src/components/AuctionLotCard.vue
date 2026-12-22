<script setup>
import { computed, ref, useId, watch } from 'vue'
import { RouterLink } from 'vue-router'
import AuctionGradeBadge from '@/components/AuctionGradeBadge.vue'
import BubbleTag from '@/components/BubbleTag.vue'
import DropSprite from '@/components/DropSprite.vue'
import PhraseText from '@/components/PhraseText.vue'
import { tagColor } from '@/constants/bubbleTags'
import { leftText } from '@/utils/seoulDate'

/*
 * 특별관의 경매 한 장 (S08). 마감된 경매는 흐리게 그리고 최종가와 결과를 보여 줍니다.
 * 입찰 금액만 여기서 받고, 실제 입찰은 부모가 서버에 요청합니다.
 */
const props = defineProps({
  /** GET /auctions의 경매 한 개 */
  auction: { type: Object, required: true },
  /** 지금 화면 시각(ms) */
  now: { type: Number, required: true },
  /** 내 별빛 잔액. 비로그인이면 null */
  balance: { type: Number, default: null },
  /** 입찰 요청 중 */
  busy: { type: Boolean, default: false },
})
const emit = defineEmits(['bid'])

const inputId = useId()
const amount = ref(props.auction.minimumNextBid)
/** 직접 고친 금액은 다른 사람이 입찰해도 마음대로 바꾸지 않습니다. */
const edited = ref(false)

const ended = computed(() => props.auction.status !== 'OPEN')
const endsAt = computed(() => Date.parse(props.auction.endsAt))
const closing = computed(() => endsAt.value <= props.now)
const isValid = computed(
  () => Number.isSafeInteger(amount.value) && amount.value >= props.auction.minimumNextBid,
)
const notEnough = computed(
  () => props.balance !== null && isValid.value && amount.value > props.balance,
)
const preview = computed(() => {
  if (props.balance === null) return '로그인 후 입찰'
  if (!isValid.value)
    return `${props.auction.minimumNextBid.toLocaleString()} 별빛부터 입찰할 수 있어요`
  if (notEnough.value) return `보유 별빛보다 많아요 (보유 ${props.balance.toLocaleString()})`
  return `보유 ${props.balance.toLocaleString()} 별빛`
})

const priceName = computed(() => {
  if (props.auction.status === 'SOLD') return '최종가'
  return props.auction.bidCount ? '현재가' : '시작가'
})
const resultText = computed(() => {
  const { status, mine, leading, currentPrice } = props.auction
  if (status === 'UNSOLD') {
    return mine ? '입찰이 없어 유찰됐어요. 꿈은 내 보관함으로 돌아갔어요' : '입찰이 없어 유찰됐어요'
  }
  const price = `${currentPrice.toLocaleString()} 별빛`
  if (leading) return `내가 ${price}에 낙찰받았어요`
  if (mine) return `내 꿈이 ${price}에 낙찰됐어요`
  return `다른 분이 ${price}에 낙찰받았어요`
})

watch(
  () => props.auction.minimumNextBid,
  (minimum) => {
    if (!edited.value) amount.value = minimum
  },
)

function submit() {
  if (props.busy || !isValid.value || notEnough.value) return
  emit('bid', amount.value)
}
</script>

<template>
  <article class="auction-card" :class="{ 'is-ended': ended }" :data-auction-id="auction.id">
    <div
      class="auction-bubble"
      :style="{ '--bubble-color': tagColor(auction.tag) }"
      aria-hidden="true"
    >
      <span class="ornament o1">✦</span><span class="ornament o2">✧</span
      ><span class="ornament o3">✦</span>
      <DropSprite :tag="auction.tag" :scale="6" />
    </div>
    <div class="lot-body">
      <div class="lot-top">
        <AuctionGradeBadge :grade="auction.grade" :score="auction.score" />
        <span v-if="ended" class="badge closed">마감</span>
        <span v-else-if="closing" class="lot-time">마감 정리 중</span>
        <span v-else class="lot-time">⏳ {{ leftText(endsAt, now) }} 남음</span>
      </div>
      <div class="lot-head">
        <h3>{{ auction.tag }}의 꿈방울</h3>
        <BubbleTag :tag="auction.tag" /> <span class="hint">{{ auction.mood }}</span>
      </div>
      <div class="lot-bottom">
        <p class="lot-price">
          {{ priceName }} <b>{{ auction.currentPrice.toLocaleString() }} 별빛</b> · 입찰
          {{ auction.bidCount }}회
        </p>
        <p v-if="ended" class="hint lot-result">
          {{ resultText }}
          <RouterLink v-if="auction.status === 'SOLD' && auction.leading" :to="{ name: 'my-page' }"
            >봉인 열러 가기</RouterLink
          >
        </p>
        <p v-else-if="closing" class="hint">마감 시각이 지나 결과를 정리하고 있어요.</p>
        <p v-else-if="auction.mine" class="hint">
          내가 올린 경매예요.
          <template v-if="!auction.bidCount"
            >입찰이 들어오기 전에는 마이페이지에서 내릴 수 있어요.</template
          >
        </p>
        <p v-else-if="auction.leading" class="hint leading">
          <PhraseText
            :text="`지금 내가 최고 입찰자예요. ${auction.currentPrice.toLocaleString()} 별빛을 맡아 두었고, 다른 분이 더 높게 입찰하면 바로 돌려드려요.`"
          />
        </p>
        <form v-else class="bid-form" novalidate data-buddy-aside @submit.prevent="submit">
          <label :for="inputId">
            <span>최소 {{ auction.minimumNextBid.toLocaleString() }}</span>
            <input
              :id="inputId"
              v-model.number="amount"
              type="number"
              inputmode="numeric"
              :min="auction.minimumNextBid"
              step="1"
              :aria-label="`총 입찰가 (최소 ${auction.minimumNextBid.toLocaleString()} 별빛)`"
              @input="edited = true"
            />
          </label>
          <button class="pbtn bid-btn" type="submit" :disabled="busy || !isValid || notEnough">
            {{ busy ? '입찰하는 중...' : '입찰하기' }}
          </button>
          <output class="bid-preview" :class="{ warn: notEnough || !isValid }">{{
            preview
          }}</output>
        </form>
      </div>
    </div>
  </article>
</template>

<style scoped>
.auction-card {
  display: grid;
  grid-template-columns: 96px minmax(0, 1fr);
  gap: 16px;
  align-items: center;
  padding: 12px 16px;
  border: 3px solid var(--gold-lo);
  background: var(--box);
}

.auction-card.is-ended {
  border-color: var(--edge);
  opacity: 0.78;
}

.auction-card.is-ended .auction-bubble {
  filter: grayscale(0.6);
}

.lot-top,
.lot-bottom {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.lot-top :deep(.auction-grade) {
  margin: 0;
  padding: 4px 9px;
  font-size: 12px;
}

.lot-top :deep(.stars) {
  font-size: 15px;
}

.badge.closed {
  background: #6a6390;
  color: #f4ecff;
}

.lot-time {
  padding: 3px 8px;
  font-size: 12px;
  color: var(--gold);
  background: #1a1430;
  border: 2px solid #3e335f;
  white-space: nowrap;
}

.lot-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px 10px;
  margin: 8px 0 6px;
}

h3 {
  margin: 0;
  color: var(--gold);
  font-size: 18px;
}

.lot-bottom {
  gap: 8px 16px;
  padding-top: 8px;
  border-top: 2px solid #3a2f5c;
}

.lot-bottom p {
  margin: 0;
}

.lot-price {
  font-size: 14px;
}

.lot-price b {
  color: var(--gold);
  font-weight: 400;
}

.lot-result a,
.leading {
  color: var(--gold);
}

.auction-bubble {
  position: relative;
  width: 92px;
  height: 100px;
  display: grid;
  place-items: center;
  isolation: isolate;
}

.auction-bubble::before {
  content: '';
  position: absolute;
  inset: 8px 6px;
  z-index: -1;
  border: 3px dotted var(--bubble-color);
  transform: rotate(12deg);
  opacity: 0.72;
}

.auction-bubble::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: 5px;
  width: 48px;
  height: 8px;
  transform: translateX(-50%);
  background: #1a1430;
  opacity: 0.35;
}

.auction-bubble :deep(svg) {
  filter: drop-shadow(4px 5px 0 #20172e) drop-shadow(0 0 10px var(--bubble-color));
  animation: bob 2s steps(3) infinite alternate;
}

.ornament {
  position: absolute;
  color: #ffe7a4;
  font-size: 15px;
  line-height: 1;
  text-shadow: 2px 2px 0 #6a4d7c;
  animation: blink 1.7s steps(2) infinite;
}

.o1 {
  left: 4px;
  top: 10px;
}

.o2 {
  right: 2px;
  top: 30px;
  animation-delay: 0.4s;
}

.o3 {
  left: 16px;
  bottom: 25px;
  animation-delay: 0.8s;
}

.bid-form {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.bid-form label {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0;
  font-size: 12px;
  color: var(--muted);
}

.bid-form input {
  width: 96px;
  height: 34px;
  padding: 4px 8px;
  border: 2px solid var(--edge);
}

.bid-form .pbtn {
  padding: 6px 12px;
  font-size: 13px;
}

.bid-preview {
  color: var(--muted);
  font-size: 12px;
}

.bid-preview.warn {
  color: #ffb2bc;
}

@media (max-width: 620px) {
  .auction-card {
    grid-template-columns: 64px minmax(0, 1fr);
    gap: 10px;
    align-items: start;
    padding: 10px 12px;
  }

  .auction-bubble {
    width: 64px;
    height: 72px;
  }

  .auction-bubble :deep(svg) {
    width: 48px;
    height: auto;
  }

  .ornament,
  .lot-top :deep(.grade-name) {
    display: none;
  }
}
</style>
