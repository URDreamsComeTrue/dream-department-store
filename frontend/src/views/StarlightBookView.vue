<script setup>
import { onMounted, ref } from 'vue'
import * as rewardApi from '@/api/rewardApi'
import { errorMessage } from '@/api/ApiError'
import AttendancePanel from '@/components/AttendancePanel.vue'
import StarCatcherGame from '@/components/StarCatcherGame.vue'
import { STARLIGHT_HISTORY_SIZE } from '@/constants/policy'
import { useToastStore } from '@/stores/toast'
import { formatSeoulTime } from '@/utils/seoulDate'

/*
 * 별빛 수첩 (S10, F36 출석, F37 미니게임, F38 별빛 내역)
 * 별빛을 얻으면 잔액은 서버 응답으로 헤더에 바로 반영하고, 내역은 다시 받아 옵니다.
 */
const toast = useToastStore()
const history = ref(null)

async function loadHistory() {
  try {
    history.value = (await rewardApi.fetchStarlightHistory(STARLIGHT_HISTORY_SIZE)).history
  } catch (error) {
    history.value = history.value ?? []
    toast.show(errorMessage(error))
  }
}

onMounted(loadHistory)
</script>

<template>
  <section class="wrap starlight-page">
    <div class="eyebrow">STARLIGHT BOOK · 별빛 수첩</div>
    <h2>나의 별빛 수첩</h2>
    <p class="lead">
      출석한 날을 별로 표시했어요. 미니게임에서는 떨어지는 것들 중 별빛만 잡아 주세요.
    </p>
    <div class="starlight-layout">
      <AttendancePanel @earned="loadHistory" />
      <StarCatcherGame @earned="loadHistory" />
    </div>
    <div class="pbox panel ledger-panel">
      <h3>별빛 내역</h3>
      <p class="hint">
        별빛을 언제 얼마나 받고 썼는지 최근 {{ STARLIGHT_HISTORY_SIZE }}건을 보여 줘요.
      </p>
      <ul class="ledger" data-testid="ledger">
        <li v-if="history && !history.length" class="hint">아직 기록이 없어요.</li>
        <li v-for="item in history ?? []" :key="item.id">
          <span
            ><time>{{ formatSeoulTime(item.at) }}</time
            >{{ item.reason }}</span
          >
          <span :class="item.amount >= 0 ? 'plus' : 'minus'">
            {{ item.amount >= 0 ? '+' : '' }}{{ item.amount.toLocaleString() }}
          </span>
        </li>
      </ul>
    </div>
  </section>
</template>

<style scoped>
.starlight-layout {
  display: grid;
  grid-template-columns: minmax(300px, 0.9fr) minmax(360px, 1.1fr);
  gap: 20px;
  align-items: start;
  margin-top: 20px;
}

.starlight-layout :deep(.panel) {
  margin: 0;
  min-width: 0;
}

.ledger-panel {
  margin-top: 20px;
}

.ledger-panel h3 {
  color: var(--gold);
  font-size: 17px;
  margin: 0;
}

.ledger {
  list-style: none;
  margin: 10px 0 0;
  padding: 0;
  display: grid;
  gap: 6px;
  max-height: 320px;
  overflow: auto;
}

.ledger li {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 10px;
  background: var(--box-lo);
  border: 2px solid var(--edge);
  font-size: 13px;
}

.ledger li span:first-child {
  min-width: 0;
}

.ledger time {
  color: var(--muted);
  margin-right: 8px;
}

.plus {
  color: #8fd98f;
  white-space: nowrap;
}

.minus {
  color: #ff9aa8;
  white-space: nowrap;
}

@media (max-width: 900px) {
  .starlight-layout {
    grid-template-columns: 1fr;
  }
}
</style>
