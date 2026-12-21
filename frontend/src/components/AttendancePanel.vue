<script setup>
import { computed, onMounted, ref } from 'vue'
import * as rewardApi from '@/api/rewardApi'
import { ApiError, errorMessage } from '@/api/ApiError'
import { ATTENDANCE_REWARD, STREAK_3_BONUS, STREAK_7_BONUS } from '@/constants/policy'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'
import { calendarCells, shiftMonth } from '@/utils/attendance'
import { seoulDateKey } from '@/utils/seoulDate'

// 별빛 수첩 · 출석 달력 (F36). 출석한 날은 별로 표시하고, 보상은 서버가 계산한 값을 그대로 씁니다.
const emit = defineEmits(['earned'])

const WEEKDAYS = ['월', '화', '수', '목', '금', '토', '일']

const session = useSessionStore()
const toast = useToastStore()

const today = seoulDateKey(Date.now())
const thisMonth = today.slice(0, 7)
const month = ref(thisMonth)
const dates = ref(new Set())
const streak = ref(0)
const checkedInToday = ref(!!session.me?.checkedInToday)
const checking = ref(false)

const title = computed(() => {
  const [year, m] = month.value.split('-').map(Number)
  return `${year}년 ${m}월`
})
const cells = computed(() => {
  const [year, m] = month.value.split('-').map(Number)
  return calendarCells(year, m)
})

async function load() {
  try {
    const result = await rewardApi.fetchAttendances(month.value)
    dates.value = new Set(result.dates)
    streak.value = result.streak
    checkedInToday.value = result.checkedInToday
  } catch (error) {
    toast.show(errorMessage(error))
  }
}

function moveMonth(delta) {
  const next = shiftMonth(month.value, delta)
  if (next > thisMonth) return
  month.value = next
  load()
}

async function checkIn() {
  if (checking.value || checkedInToday.value) return
  checking.value = true
  try {
    const result = await rewardApi.checkIn()
    session.patch({ balance: result.balance, checkedInToday: true })
    toast.show(
      `${result.reward > ATTENDANCE_REWARD ? `연속 ${result.streak}일 출석` : '출석'} +${result.reward} 별빛`,
    )
    month.value = thisMonth
    await load()
    emit('earned')
  } catch (error) {
    toast.show(errorMessage(error))
    if (error instanceof ApiError && error.status === 409) await load()
  } finally {
    checking.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="pbox panel attendance-panel">
    <h3>출석 달력</h3>
    <p class="reward-balance">보유 별빛 {{ (session.me?.balance ?? 0).toLocaleString() }}개</p>
    <div class="calendar-nav">
      <button type="button" aria-label="이전 달" @click="moveMonth(-1)">◀</button>
      <b data-testid="calendar-title">{{ title }}</b>
      <button
        type="button"
        aria-label="다음 달"
        :disabled="month >= thisMonth"
        @click="moveMonth(1)"
      >
        ▶
      </button>
    </div>
    <div class="calendar-grid" aria-label="출석 달력">
      <span v-for="name in WEEKDAYS" :key="name" class="weekday">{{ name }}</span>
      <template v-for="(cell, index) in cells" :key="cell?.date ?? `blank${index}`">
        <span v-if="!cell" aria-hidden="true"></span>
        <span
          v-else
          class="day"
          :class="{ checked: dates.has(cell.date), today: cell.date === today }"
          :aria-label="`${cell.date}${dates.has(cell.date) ? ' 출석 완료' : ''}`"
        >
          {{ cell.day }}{{ dates.has(cell.date) ? ' ✦' : '' }}
        </span>
      </template>
    </div>
    <p class="streak-note">
      현재 연속 출석 {{ streak }}일 · 3일째 +{{ STREAK_3_BONUS }}, 7일째 +{{ STREAK_7_BONUS }} 별빛
    </p>
    <p class="hint">
      매일 출석 +{{ ATTENDANCE_REWARD }} · 3일 연속 +{{ STREAK_3_BONUS }} · 7일 연속 +{{
        STREAK_7_BONUS
      }}
      별빛
    </p>
    <button
      class="pbtn check-in"
      type="button"
      :disabled="checkedInToday || checking"
      @click="checkIn"
    >
      {{ checkedInToday ? '오늘 출석 완료' : '오늘 출석하기' }}
    </button>
  </div>
</template>

<style scoped>
h3 {
  color: var(--gold);
  font-size: 17px;
  margin: 0;
}

.reward-balance {
  color: var(--gold);
  font-size: 17px;
  margin: 4px 0 14px;
}

.calendar-nav {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin: 14px 0 8px;
}

.calendar-nav b {
  font-weight: 400;
}

.calendar-nav button {
  font: inherit;
  cursor: pointer;
  padding: 2px 9px;
  color: var(--ink);
  background: var(--box-lo);
  border: 2px solid var(--edge);
}

.calendar-nav button:disabled {
  opacity: 0.4;
  cursor: default;
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 4px;
}

.calendar-grid span {
  min-height: 38px;
  display: grid;
  place-items: center;
  font-size: 12px;
}

.calendar-grid .weekday {
  color: var(--muted);
  min-height: 22px;
}

.calendar-grid .day {
  background: var(--box-lo);
  border: 2px solid transparent;
}

.calendar-grid .today {
  border-color: var(--gold-lo);
}

.calendar-grid .checked {
  color: var(--edge);
  background: var(--gold);
}

.streak-note {
  margin: 12px 0;
  color: var(--gold);
}
</style>
