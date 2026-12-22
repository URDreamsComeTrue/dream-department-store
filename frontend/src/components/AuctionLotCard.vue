<script setup>
import { computed, ref, useId, watch } from 'vue'
import AuctionGradeBadge from '@/components/AuctionGradeBadge.vue'
import BubbleTag from '@/components/BubbleTag.vue'
import DropSprite from '@/components/DropSprite.vue'
import PhraseText from '@/components/PhraseText.vue'
import { tagColor } from '@/constants/bubbleTags'
import { leftText } from '@/utils/seoulDate'

/*
 * 특별관의 진행 중인 경매 한 장 (S08)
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
  <article class="auction-card">
    <div
      class="auction-bubble"
      :style="{ '--bubble-color': tagColor(auction.tag) }"
      aria-hidden="true"
    >
      <span class="ornament o1">✦</span><span class="ornament o2">✧</span
      ><span class="ornament o3">✦</span>
      <DropSprite :tag="auction.tag" :scale="10" />
    </div>
    <div>
      <span class="badge">{{ closing ? '마감 정리 중' : '진행 중' }}</span>
      <h3>{{ auction.tag }}의 꿈방울</h3>
      <p>
        <BubbleTag :tag="auction.tag" /> <span class="hint">{{ auction.mood }}</span>
      </p>
      <AuctionGradeBadge :grade="auction.grade" :score="auction.score" />
      <p class="lot-price">
        {{ auction.bidCount ? '현재가' : '시작가' }}
        <b>{{ auction.currentPrice.toLocaleString() }} 별빛</b> · 입찰 {{ auction.bidCount }}회
      </p>
      <p v-if="!closing" class="lot-time">
        마감까지 <span>{{ leftText(endsAt, now) }}</span>
      </p>

      <p v-if="closing" class="hint">마감 시각이 지나 결과를 정리하고 있어요.</p>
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
      <form v-else class="bid-form" novalidate @submit.prevent="submit">
        <label :for="inputId">
          총 입찰가 (최소 {{ auction.minimumNextBid.toLocaleString() }})
          <input
            :id="inputId"
            v-model.number="amount"
            type="number"
            inputmode="numeric"
            :min="auction.minimumNextBid"
            step="1"
            @input="edited = true"
          />
        </label>
        <output class="bid-preview" :class="{ warn: notEnough || !isValid }">{{ preview }}</output>
        <button class="pbtn bid-btn" type="submit" :disabled="busy || !isValid || notEnough">
          {{ busy ? '입찰하는 중...' : '입찰하기' }}
        </button>
      </form>
    </div>
  </article>
</template>

<style scoped>
.auction-card {
  display: grid;
  grid-template-columns: 150px minmax(0, 1fr);
  gap: 18px;
  align-items: center;
  padding: 16px;
  border: 3px solid var(--gold-lo);
  background: var(--box);
}

h3 {
  color: var(--gold);
  font-size: 18px;
  margin: 4px 0;
}

p {
  margin: 5px 0 12px;
}

b {
  color: var(--gold);
  font-weight: 400;
}

.auction-bubble {
  position: relative;
  width: 142px;
  height: 156px;
  display: grid;
  place-items: center;
  isolation: isolate;
}

.auction-bubble::before {
  content: '';
  position: absolute;
  inset: 12px 8px;
  z-index: -1;
  border: 3px dotted var(--bubble-color);
  transform: rotate(12deg);
  opacity: 0.72;
}

.auction-bubble::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: 8px;
  width: 74px;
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
  font-size: 22px;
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

.lot-time {
  color: var(--muted);
  font-size: 13px;
  margin: 0 0 10px;
}

.lot-time span,
.leading {
  color: var(--gold);
}

.bid-form {
  display: flex;
  flex-wrap: wrap;
  align-items: end;
  gap: 10px;
  padding-top: 12px;
  border-top: 2px solid var(--gold-lo);
}

.bid-form label {
  display: grid;
  gap: 4px;
  margin: 0;
}

.bid-form input {
  width: 150px;
  padding: 8px;
}

.bid-preview {
  color: var(--gold);
  font-size: 13px;
  padding-bottom: 9px;
}

.bid-preview.warn {
  color: #ffb2bc;
}

@media (max-width: 620px) {
  .auction-card {
    grid-template-columns: 1fr;
  }

  .auction-bubble {
    margin: 0 auto;
  }
}
</style>
