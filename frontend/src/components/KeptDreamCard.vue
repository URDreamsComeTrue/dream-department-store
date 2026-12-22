<script setup>
import { computed, ref } from 'vue'
import BubbleTag from '@/components/BubbleTag.vue'
import DropSprite from '@/components/DropSprite.vue'
import { reactionLabel } from '@/constants/reviewReactions'
import { REVIEW_REWARD } from '@/constants/policy'
import { formatSeoulTime, leftText } from '@/utils/seoulDate'

/*
 * 내 꿈 보관함 카드 한 장 (F12, F15 판매자 소식)
 * 보관 중이면 맡기기/삭제, 진열 중이면 진열 취소, 경매 중이면 현재가와 경매 내리기, 누가 데려가면 사연과 고마운 마음이 이 카드로 옵니다.
 * 판별이 끝난 꿈이라 수정 버튼은 없습니다.
 */
const props = defineProps({
  /** GET /me/dreams의 꿈 한 개 */
  dream: { type: Object, required: true },
  busy: { type: Boolean, default: false },
  /** 지금 화면 시각(ms). 경매 남은 시간 표시용 */
  now: { type: Number, required: true },
})
const emit = defineEmits(['sell', 'withdraw', 'cancel-auction', 'delete'])

const TITLE_LENGTH = 90
const STATE = {
  KEPT: { badge: '보관 중', cls: 's0' },
  SEALED: { badge: '진열 중', cls: 's1' },
  AUCTIONED: { badge: '경매 중', cls: 's1' },
  GIVEN: { badge: '데려감', cls: 's2' },
}

const confirmingDelete = ref(false)

const review = computed(() => props.dream.news?.review ?? null)
const state = computed(() =>
  props.dream.status === 'GIVEN' && review.value
    ? { badge: '감사 받음', cls: 's3' }
    : (STATE[props.dream.status] ?? STATE.KEPT),
)
const step = computed(() => {
  if (review.value) return 3
  if (props.dream.news) return 2
  return props.dream.bubble ? 1 : 0
})
const title = computed(() => {
  const text = props.dream.content.replace(/\s+/g, ' ').trim()
  if (props.dream.status === 'GIVEN') return `“${firstPhrase(text)}”`
  return text.length > TITLE_LENGTH ? `${text.slice(0, TITLE_LENGTH)}…` : text
})

/** 건넨 꿈은 첫 구절만 보여 줍니다. 어떤 꿈이었는지 알아볼 만큼만 남깁니다. */
function firstPhrase(text) {
  const first = text.split(/(?<=[.!?요])\s/)[0] || text
  if (first.length <= 32) return first
  const cutAt = first.lastIndexOf(' ', 30)
  return `${first.slice(0, cutAt > 12 ? cutAt : 30)}…`
}
</script>

<template>
  <article class="news-card" :class="{ 'is-new': dream.isNew }">
    <div class="news-drop"><DropSprite :tag="dream.tag" :scale="5" /></div>
    <div class="news-main">
      <div class="news-tags">
        <BubbleTag :tag="dream.tag" />
        <span class="news-state" :class="state.cls">{{ state.badge }}</span>
        <span v-if="dream.isNew" class="news-badge">NEW</span>
      </div>
      <h4 class="news-title">{{ title }}</h4>
      <p class="news-meta">
        <template v-if="dream.status === 'GIVEN'"
          >꿈 이야기는 데려간 분에게 봉인되어 건네졌어요.<br
        /></template>
        <template v-if="dream.status === 'KEPT' && dream.fortune === 'CALM'"
          >잔잔한 꿈이라 보관만 할 수 있어요.<br
        /></template>
        <template v-if="dream.auction">
          특별관 경매 중 · {{ leftText(Date.parse(dream.auction.endsAt), now) }} 남음 ·
          {{ dream.auction.bidCount ? '현재가' : '시작가' }}
          {{ dream.auction.currentPrice.toLocaleString() }} 별빛
          <template v-if="dream.auction.bidCount">· 입찰 {{ dream.auction.bidCount }}회</template>
        </template>
        <template v-if="dream.bubble?.fromAuction">특별관 경매에서 낙찰됐어요.</template>
        <template v-else-if="dream.bubble">
          {{ formatSeoulTime(dream.bubble.createdAt) }} 맡김 · 진열장 문구 “{{ dream.bubble.wish }}”
          <template v-if="dream.bubble.messageToBuyer"
            ><br />내가 남긴 말 “{{ dream.bubble.messageToBuyer }}”</template
          >
        </template>
      </p>

      <template v-if="dream.bubble">
        <ol class="news-steps">
          <li
            v-for="(name, index) in ['맡김', '데려감', '감사']"
            :key="name"
            :class="{ on: index < step }"
          >
            {{ name }}
          </li>
        </ol>
        <div v-if="dream.news" class="news-event">
          <div class="ev-head">
            {{
              dream.bubble.fromAuction
                ? '누군가 특별관에서 낙찰받았어요'
                : '누군가 꿈값을 치르고 데려갔어요'
            }}
            <span class="plus">+{{ dream.news.price.toLocaleString() }} 별빛</span>
            <time>{{ formatSeoulTime(dream.news.takenAt) }}</time>
          </div>
          <div v-if="dream.news.buyerNote" class="news-quote">
            <span class="k">데려간 분이 앞둔 날</span>{{ dream.news.buyerNote }}
          </div>
          <p v-else-if="!dream.bubble.fromAuction" class="hint no-note">남긴 사연은 없어요.</p>
        </div>
        <div v-if="review" class="news-event">
          <div class="ev-head">
            고마운 마음이 도착했어요 <span class="plus">+{{ REVIEW_REWARD }} 별빛</span>
            <time>{{ formatSeoulTime(review.createdAt) }}</time>
          </div>
          <div v-if="review.reactions.length" class="news-reactions">
            <span v-for="code in review.reactions" :key="code">{{ reactionLabel(code) }}</span>
          </div>
          <div v-if="review.message" class="news-quote">
            <span class="k">감사 한마디</span>{{ review.message }}
          </div>
        </div>
        <p v-else-if="dream.news" class="hint no-note">
          데려간 분이 꿈의 기운을 다 받으면 고마운 마음을 전할 수 있어요.
        </p>
      </template>

      <div v-if="dream.status === 'KEPT' && confirmingDelete" class="dream-actions card-actions">
        <span class="confirm-text">이 꿈을 보관함에서 삭제할까요? 되돌릴 수 없어요.</span>
        <button class="pbtn delete-confirm" type="button" :disabled="busy" @click="emit('delete')">
          삭제하기
        </button>
        <button class="pbtn ghost" type="button" :disabled="busy" @click="confirmingDelete = false">
          취소
        </button>
      </div>
      <div v-else-if="dream.status === 'KEPT'" class="dream-actions card-actions">
        <button
          v-if="dream.fortune === 'GOOD'"
          class="pbtn sell"
          type="button"
          :disabled="busy"
          @click="emit('sell')"
        >
          진열장에 맡기기
        </button>
        <button
          class="pbtn ghost delete"
          type="button"
          :disabled="busy"
          @click="confirmingDelete = true"
        >
          삭제
        </button>
      </div>
      <div v-else-if="dream.status === 'SEALED'" class="dream-actions card-actions">
        <button
          class="pbtn ghost withdraw"
          type="button"
          :disabled="busy"
          @click="emit('withdraw')"
        >
          진열 취소
        </button>
      </div>
      <div v-else-if="dream.auction && !dream.auction.bidCount" class="dream-actions card-actions">
        <button
          class="pbtn ghost cancel-auction"
          type="button"
          :disabled="busy"
          @click="emit('cancel-auction')"
        >
          경매 내리기
        </button>
      </div>
    </div>
  </article>
</template>

<style scoped>
.news-card {
  display: grid;
  grid-template-columns: 56px minmax(0, 1fr);
  gap: 12px;
  align-items: start;
  padding: 12px 14px;
  background: var(--box-lo);
  border: 3px solid var(--edge);
}

.news-card.is-new {
  border-color: #ff7a8a;
}

.news-drop {
  display: grid;
  place-items: center;
  padding: 8px 0;
  background: var(--box);
  border: 2px solid var(--edge);
}

.news-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.news-state {
  font-size: 11px;
  padding: 2px 8px;
  border: 2px solid var(--edge);
  white-space: nowrap;
}

.news-state.s0 {
  color: var(--ink);
  background: var(--box);
}

.news-state.s1 {
  color: var(--muted);
  background: var(--box);
}

.news-state.s2 {
  color: #2a1a2e;
  background: var(--gold);
}

.news-state.s3 {
  color: #2a1a2e;
  background: #9fe0a8;
}

.news-badge {
  font-size: 10px;
  padding: 2px 6px;
  color: #2a1a2e;
  background: #ff9aa8;
}

.news-title {
  margin: 8px 0 2px;
  font-size: 15px;
  font-weight: 400;
  color: var(--ink);
  overflow-wrap: anywhere;
}

.news-meta {
  margin: 0;
  font-size: 12px;
  color: var(--muted);
}

.news-steps {
  list-style: none;
  display: flex;
  margin: 10px 0 4px;
  padding: 0;
}

.news-steps li {
  flex: 1;
  position: relative;
  text-align: center;
  font-size: 11px;
  color: var(--muted);
  padding-top: 16px;
  white-space: nowrap;
}

.news-steps li::before {
  content: '';
  position: absolute;
  top: 0;
  left: 50%;
  width: 10px;
  height: 10px;
  margin-left: -5px;
  background: var(--box-hi);
  border: 2px solid var(--edge);
  z-index: 1;
}

.news-steps li + li::after {
  content: '';
  position: absolute;
  top: 5px;
  right: 50%;
  width: 100%;
  height: 2px;
  background: var(--box-hi);
}

.news-steps li.on {
  color: var(--ink);
}

.news-steps li.on::before {
  background: var(--gold);
}

.news-steps li.on + li.on::after {
  background: var(--gold);
}

.news-event {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 2px dashed var(--box-hi);
}

.ev-head {
  font-size: 13px;
  color: var(--ink);
}

.ev-head time {
  color: var(--muted);
  font-size: 11px;
  margin-left: 6px;
}

.ev-head .plus {
  color: #8fd98f;
  margin-left: 4px;
  white-space: nowrap;
}

.news-quote {
  margin: 6px 0 0;
  padding: 8px 10px;
  background: var(--paper);
  color: var(--paper-ink);
  border: 2px solid var(--edge);
  font-size: 13px;
}

.news-quote .k {
  display: block;
  font-size: 11px;
  color: #7a6f96;
  margin-bottom: 2px;
}

.news-reactions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 6px;
}

.news-reactions span {
  font-size: 12px;
  padding: 3px 8px;
  border: 2px solid var(--edge);
  background: var(--box);
  color: var(--gold);
  white-space: nowrap;
}

.no-note {
  margin: 4px 0 0;
}

.card-actions {
  margin-top: 12px;
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  align-items: center;
  gap: 6px;
}

.card-actions .pbtn {
  padding: 5px 8px;
}

.confirm-text {
  flex: 1 1 100%;
  font-size: 13px;
}

@media (max-width: 520px) {
  .news-card {
    grid-template-columns: 1fr;
  }

  .news-drop {
    display: none;
  }
}
</style>
