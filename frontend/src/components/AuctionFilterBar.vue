<script setup>
import { computed, nextTick, onScopeDispose, ref, useId, watch } from 'vue'
import { BUBBLE_TAG_COLORS, BUBBLE_TAGS } from '@/constants/bubbleTags'
import {
  AUCTION_STATUS_FILTERS,
  emptyAuctionFilter,
  filterChips,
  gradeText,
  PRICE_STEP,
  priceText,
  scoreText,
  toggleTag,
  TOP_GRADE,
} from '@/utils/auctionFilter'

/*
 * 특별관 목록 위의 필터 줄과 펼쳐지는 필터 판 (S08)
 * 고른 조건은 v-model로 부모에게 넘기고, 실제로 거르는 일은 utils/auctionFilter.js가 합니다.
 */
const filter = defineModel({ type: Object, required: true })
const props = defineProps({
  /** 조건에 맞는 경매 수 */
  count: { type: Number, required: true },
  /** 입찰가 슬라이더의 오른쪽 끝 */
  ceiling: { type: Number, required: true },
})

const SCORE_STEP = 5
const panelId = useId()
const opened = ref(false)
const toggleButton = ref(null)

const chips = computed(() => filterChips(filter.value, props.ceiling))
const shownMax = computed(() => Math.min(filter.value.maxPrice ?? props.ceiling, props.ceiling))
const rangeStyle = computed(() => ({
  left: `${(filter.value.minPrice / props.ceiling) * 100}%`,
  right: `${100 - (shownMax.value / props.ceiling) * 100}%`,
}))

function change(part) {
  filter.value = { ...filter.value, ...part }
}

function chooseGrade(grade) {
  change({ grade: grade === filter.value.grade ? 0 : grade })
}

// 두 손잡이가 서로 지나치지 않게 한 칸은 띄웁니다. 막힌 값이면 손잡이도 그 자리로 되돌립니다.
function changeMin(event) {
  const minPrice = Math.max(0, Math.min(Number(event.target.value), shownMax.value - PRICE_STEP))
  event.target.value = minPrice
  change({ minPrice })
}

function changeMax(event) {
  const value = Math.max(Number(event.target.value), filter.value.minPrice + PRICE_STEP)
  event.target.value = value
  change({ maxPrice: value >= props.ceiling ? null : value })
}

async function close() {
  opened.value = false
  await nextTick()
  toggleButton.value?.focus()
}

function onKeydown(event) {
  if (event.key === 'Escape') close()
}

watch(opened, (isOpen) => {
  if (isOpen) document.addEventListener('keydown', onKeydown)
  else document.removeEventListener('keydown', onKeydown)
})
onScopeDispose(() => document.removeEventListener('keydown', onKeydown))
</script>

<template>
  <div class="filter-bar" data-buddy-aside>
    <span class="hint filter-count" role="status" aria-live="polite">{{ count }}개의 경매</span>
    <div class="filter-chips">
      <span v-for="chip in chips" :key="chip" class="filter-chip">{{ chip }}</span>
    </div>
    <button
      ref="toggleButton"
      class="filter-toggle"
      :class="{ on: opened }"
      type="button"
      :aria-expanded="opened"
      :aria-controls="panelId"
      @click="opened = !opened"
    >
      <svg viewBox="0 0 9 9" width="12" height="12" aria-hidden="true" shape-rendering="crispEdges">
        <path fill="currentColor" d="M0 0h9v1H0zM1 1h7v1H1zM2 2h5v1H2zM3 3h3v1H3zM3 4h3v5H3z" />
      </svg>
      <span>필터</span>
      <b v-if="chips.length" class="filter-badge">{{ chips.length }}</b>
    </button>
  </div>

  <div v-if="opened" :id="panelId" class="filter-panel" data-buddy-aside>
    <div class="filter-row" role="group" aria-label="상태">
      <span class="filter-label">상태</span>
      <div class="status-buttons">
        <button
          v-for="item in AUCTION_STATUS_FILTERS"
          :key="item.value"
          type="button"
          :aria-pressed="filter.status === item.value"
          @click="change({ status: item.value })"
        >
          {{ item.label }}
        </button>
      </div>
    </div>
    <div class="filter-row" role="group" aria-label="카테고리, 여러 개 고를 수 있어요">
      <span class="filter-label">카테고리</span>
      <div class="pills">
        <button
          class="pill"
          type="button"
          :aria-pressed="!filter.tags.length"
          @click="change({ tags: [] })"
        >
          전체
        </button>
        <button
          v-for="tag in BUBBLE_TAGS"
          :key="tag"
          class="pill"
          type="button"
          :style="{ '--tag-color': BUBBLE_TAG_COLORS[tag] }"
          :aria-pressed="filter.tags.includes(tag)"
          @click="change({ tags: toggleTag(filter.tags, tag) })"
        >
          <i></i>{{ tag }}
        </button>
      </div>
    </div>
    <div class="filter-row" role="group" aria-label="별 등급">
      <span class="filter-label">등급</span>
      <div class="grades">
        <button
          class="pill"
          type="button"
          :aria-pressed="!filter.grade"
          @click="change({ grade: 0 })"
        >
          전체
        </button>
        <span class="grade-stars">
          <button
            v-for="grade in TOP_GRADE"
            :key="grade"
            type="button"
            :class="{ on: grade <= filter.grade }"
            :aria-label="grade === TOP_GRADE ? `${grade}성` : `${grade}성 이상`"
            :aria-pressed="grade === filter.grade"
            @click="chooseGrade(grade)"
          >
            ★
          </button>
        </span>
        <span class="filter-value">{{ gradeText(filter.grade) }}</span>
      </div>
    </div>
    <div class="filter-row">
      <span class="filter-label">AI 점수</span>
      <div class="slider">
        <input
          class="score-range"
          type="range"
          min="0"
          max="100"
          :step="SCORE_STEP"
          :value="filter.score"
          :style="{ '--filled': `${filter.score}%` }"
          aria-label="AI 점수 최소값"
          @input="change({ score: Number($event.target.value) })"
        />
        <span class="filter-value">{{ scoreText(filter.score) }}</span>
      </div>
    </div>
    <div class="filter-row">
      <span class="filter-label">입찰가</span>
      <div class="slider">
        <div class="price-range">
          <i class="track"></i><i class="track filled" :style="rangeStyle"></i>
          <input
            class="min-price"
            type="range"
            min="0"
            :max="ceiling"
            :step="PRICE_STEP"
            :value="filter.minPrice"
            aria-label="최소 입찰가"
            @input="changeMin"
          />
          <input
            class="max-price"
            type="range"
            min="0"
            :max="ceiling"
            :step="PRICE_STEP"
            :value="shownMax"
            aria-label="최고 입찰가"
            @input="changeMax"
          />
        </div>
        <span class="filter-value">{{ priceText(filter, ceiling) }}</span>
      </div>
    </div>
    <div class="filter-foot">
      <button class="pbtn ghost reset-filter" type="button" @click="filter = emptyAuctionFilter()">
        초기화
      </button>
      <button class="pbtn close-filter" type="button" @click="close">닫기</button>
    </div>
  </div>
</template>

<style scoped>
.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-top: 18px;
}

.filter-count {
  margin-right: auto;
  font-size: 13px;
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 6px;
}

.filter-chip {
  padding: 3px 8px;
  font-size: 12px;
  color: #ffdf82;
  background: #3b2b55;
  border: 2px solid #6a5a8a;
}

.filter-toggle {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 9px;
  font: inherit;
  font-size: 12px;
  color: var(--gold);
  background: var(--box);
  border: 3px solid var(--edge);
  box-shadow:
    inset -3px -3px 0 var(--box-lo),
    3px 3px 0 var(--edge);
  cursor: pointer;
}

.filter-toggle:hover,
.filter-toggle.on {
  background: #33295f;
}

.filter-toggle:active {
  transform: translate(2px, 2px);
  box-shadow:
    inset -3px -3px 0 var(--box-lo),
    1px 1px 0 var(--edge);
}

.filter-badge {
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  font-size: 11px;
  font-weight: 400;
  line-height: 16px;
  text-align: center;
  color: var(--edge);
  background: var(--gold);
}

.filter-panel {
  display: grid;
  gap: 14px;
  margin-top: 10px;
  padding: 18px 20px 14px;
  background: var(--box-lo);
  border: 3px solid var(--edge);
  box-shadow: 4px 4px 0 var(--edge);
  animation: panel-drop 0.18s steps(3);
}

@keyframes panel-drop {
  from {
    opacity: 0;
    transform: translateY(-6px);
  }
}

.filter-row {
  display: grid;
  grid-template-columns: 76px minmax(0, 1fr);
  align-items: center;
  gap: 12px;
}

.filter-label {
  font-size: 13px;
  color: var(--muted);
}

.filter-value {
  min-width: 110px;
  font-size: 13px;
  color: #ffdf82;
  white-space: nowrap;
}

.status-buttons {
  display: inline-flex;
  width: max-content;
  border: 3px solid var(--edge);
}

.status-buttons button {
  padding: 7px 16px;
  font: inherit;
  font-size: 13px;
  color: var(--muted);
  background: #120c22;
  border: 0;
  border-right: 3px solid var(--edge);
  cursor: pointer;
}

.status-buttons button:last-child {
  border-right: 0;
}

.status-buttons button[aria-pressed='true'] {
  color: var(--edge);
  background: var(--gold);
}

.pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  font: inherit;
  font-size: 13px;
  color: var(--muted);
  background: #120c22;
  border: 2px solid #3e335f;
  cursor: pointer;
}

.pill i {
  width: 8px;
  height: 8px;
  background: var(--tag-color);
  box-shadow: 0 0 4px var(--tag-color);
}

.pill:hover {
  color: #e8e0ff;
  border-color: #6a5a8a;
}

.pill[aria-pressed='true'] {
  color: #fff6dc;
  background: #2e2450;
  border-color: var(--tag-color, var(--gold));
  box-shadow: inset 0 0 0 1px var(--tag-color, var(--gold));
}

.grades {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.grade-stars {
  display: inline-flex;
  gap: 2px;
}

.grade-stars button {
  width: 30px;
  height: 30px;
  padding: 0;
  font-size: 22px;
  line-height: 1;
  color: #4a3f6e;
  background: none;
  border: 0;
  cursor: pointer;
}

.grade-stars button:hover {
  transform: scale(1.15);
}

.grade-stars button.on {
  color: #ffd65c;
  text-shadow: 0 0 6px #f7ce75;
}

.slider {
  display: flex;
  align-items: center;
  gap: 16px;
}

.slider input {
  height: 10px;
  margin: 0;
  padding: 0;
  appearance: none;
  border: 0;
  outline: none;
  cursor: pointer;
}

.score-range {
  flex: 1;
  max-width: 380px;
  background: linear-gradient(90deg, #f2c85b var(--filled), #3a2f5c var(--filled));
}

.slider input::-webkit-slider-thumb {
  width: 16px;
  height: 22px;
  appearance: none;
  background: var(--gold);
  border: 3px solid var(--edge);
  box-shadow: 2px 2px 0 var(--edge);
  pointer-events: auto;
}

.slider input::-moz-range-thumb {
  width: 10px;
  height: 16px;
  background: var(--gold);
  border: 3px solid var(--edge);
  border-radius: 0;
  pointer-events: auto;
}

.slider input:focus-visible::-webkit-slider-thumb {
  background: #fff3c4;
  box-shadow: 0 0 0 3px rgb(245 213 139 / 35%);
}

.slider input:focus-visible::-moz-range-thumb {
  background: #fff3c4;
}

/* 막대 두 개를 겹쳐 놓고 손잡이만 눌리게 합니다. */
.price-range {
  position: relative;
  flex: 1;
  max-width: 380px;
  height: 24px;
}

.track {
  position: absolute;
  top: 7px;
  right: 0;
  left: 0;
  height: 10px;
  background: #3a2f5c;
}

.track.filled {
  background: #f2c85b;
}

.price-range input {
  position: absolute;
  top: 7px;
  left: 0;
  width: 100%;
  background: none;
  pointer-events: none;
}

.filter-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 10px;
  border-top: 2px dashed #2e2450;
}

.filter-foot .pbtn {
  padding: 7px 14px;
  font-size: 13px;
}

@media (max-width: 620px) {
  .filter-row {
    grid-template-columns: 1fr;
    gap: 6px;
  }

  .filter-chips {
    order: 3;
    flex-basis: 100%;
    justify-content: flex-start;
  }

  .status-buttons button {
    padding: 7px 12px;
  }

  .filter-value {
    min-width: 0;
  }
}
</style>
