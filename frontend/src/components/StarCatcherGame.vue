<script setup>
import { onMounted, ref } from 'vue'
import * as rewardApi from '@/api/rewardApi'
import { errorMessage } from '@/api/ApiError'
import { useStarCatcher } from '@/composables/useStarCatcher'
import {
  STAR_CATCHER_MAX_REWARD,
  STAR_CATCHER_PLAYS_PER_DAY,
  STAR_CATCHER_SECONDS,
} from '@/constants/policy'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'
import { BASKET_WIDTH, ITEM_SIZE } from '@/utils/starCatcher'

/*
 * 별빛 잡기 미니게임 (F37). 바구니로 떨어지는 별빛만 받습니다.
 * 30초를 다 채운 판만 서버에 보내고, 보상(최대 20)과 남은 횟수는 서버 응답을 씁니다.
 */
const props = defineProps({
  /** 테스트에서 떨어지는 물건을 고정할 때 넘깁니다. */
  random: { type: Function, default: Math.random },
})
const emit = defineEmits(['earned'])

const FALLBACK_SIZE = { width: 560, height: 280 }
const ITEM_MARKS = { star: '✦', trash: '▣', fire: '♨' }
const ITEM_LABELS = { star: '떨어지는 별빛', trash: '쓰레기', fire: '불' }

const session = useSessionStore()
const toast = useToastStore()
const arena = ref(null)
const remaining = ref(null)
const sending = ref(false)
const status = ref('')

const { game, start, stop, moveBasket } = useStarCatcher({ onFinish: submit, random: props.random })

async function loadRemaining() {
  try {
    remaining.value = (await rewardApi.fetchStarCatcherToday()).remainingPlays
  } catch (error) {
    toast.show(errorMessage(error))
  }
}

function play() {
  if (game.running || sending.value || remaining.value === 0) return
  const width = arena.value?.offsetWidth || FALLBACK_SIZE.width
  const height = arena.value?.offsetHeight || FALLBACK_SIZE.height
  status.value = ''
  start({ width, height })
}

async function submit(stars) {
  sending.value = true
  try {
    const result = await rewardApi.finishStarCatcher(stars)
    remaining.value = result.remainingPlays
    session.setBalance(result.balance)
    status.value = `별빛 ${stars}개를 잡았어요. +${result.reward} 별빛!`
    if (result.reward) toast.show(`미니게임 완료 +${result.reward} 별빛`)
    emit('earned')
  } catch (error) {
    status.value = errorMessage(error)
    loadRemaining()
  } finally {
    sending.value = false
  }
}

function onPointerMove(event) {
  if (!game.running || !arena.value) return
  const rect = arena.value.getBoundingClientRect()
  const width = arena.value.offsetWidth || FALLBACK_SIZE.width
  moveBasket(((event.clientX - rect.left) / (rect.width || width)) * width)
}

onMounted(loadRemaining)
</script>

<template>
  <div class="pbox panel reward-game">
    <h3>별빛 잡기</h3>
    <p class="hint">
      마우스나 손가락으로 바구니를 움직여 떨어지는 별빛 ✦만 받으세요. 쓰레기와 불은 지나가게 두세요!
    </p>
    <div class="game-stats">
      <span data-testid="game-time">남은 시간 {{ game.secondsLeft }}초</span>
      <span data-testid="game-score">잡은 별빛 {{ game.score }}개</span>
      <span v-if="remaining !== null">
        오늘 남은 횟수 {{ remaining }}/{{ STAR_CATCHER_PLAYS_PER_DAY }}
      </span>
    </div>
    <div
      ref="arena"
      class="game-arena"
      aria-label="별빛 잡기 게임장"
      @pointermove="onPointerMove"
      @pointerdown="onPointerMove"
    >
      <p v-if="!game.running" class="game-placeholder">
        ✦ &nbsp; ✧ &nbsp; ✦<br />바구니를 움직여 별빛을 받아요
      </p>
      <span
        v-for="item in game.items"
        :key="item.id"
        class="falling-item"
        :class="item.kind"
        :aria-label="ITEM_LABELS[item.kind]"
        :style="{
          transform: `translate(${item.x}px, ${item.y}px)`,
          width: `${ITEM_SIZE}px`,
          height: `${ITEM_SIZE}px`,
        }"
        >{{ ITEM_MARKS[item.kind] }}</span
      >
      <!-- 시안처럼 게임 전에도 바구니가 바닥 가운데에 놓여 있고, 판이 끝나면 마지막 자리에 남습니다. -->
      <div
        class="game-basket"
        :class="{ idle: !game.basketX }"
        aria-hidden="true"
        :style="
          game.basketX
            ? { left: `${game.basketX - BASKET_WIDTH / 2}px`, width: `${BASKET_WIDTH}px` }
            : { width: `${BASKET_WIDTH}px` }
        "
      ></div>
    </div>
    <div class="game-controls">
      <button
        v-if="!game.running"
        class="pbtn start-game"
        type="button"
        :disabled="sending || remaining === 0 || remaining === null"
        @click="play"
      >
        {{ remaining === 0 ? '오늘 게임 끝' : `${STAR_CATCHER_SECONDS}초 게임 시작` }}
      </button>
      <button v-else class="pbtn ghost stop-game" type="button" @click="stop">그만하기</button>
      <p class="hint" role="status" aria-live="polite">
        {{ game.running ? game.message : status || game.message }}
      </p>
    </div>
    <p class="hint">
      하루 {{ STAR_CATCHER_PLAYS_PER_DAY }}판 · 별빛 1개당 +1 별빛, 한 판 최대 +{{
        STAR_CATCHER_MAX_REWARD
      }}
      별빛
    </p>
  </div>
</template>

<style scoped>
h3 {
  color: var(--gold);
  font-size: 17px;
  margin: 0;
}

.game-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  color: var(--gold);
}

.game-arena {
  position: relative;
  height: 280px;
  margin: 12px 0;
  overflow: hidden;
  border: 3px solid var(--gold-lo);
  background: linear-gradient(#15152f, #2d2758);
  touch-action: none;
}

.game-placeholder {
  position: absolute;
  inset: 0;
  margin: 0;
  display: grid;
  place-content: center;
  text-align: center;
  color: var(--gold);
  line-height: 2;
}

.falling-item {
  position: absolute;
  left: 0;
  top: 0;
  display: grid;
  place-items: center;
  font: 30px var(--font-big);
  pointer-events: none;
  text-shadow: 2px 3px 0 #17122d;
}

.falling-item.star {
  color: #ffe388;
  text-shadow:
    0 0 9px #ffe388,
    2px 3px 0 #17122d;
}

.falling-item.trash {
  color: #a9a7b9;
}

.falling-item.fire {
  color: #ff9163;
}

.game-basket {
  position: absolute;
  z-index: 3;
  bottom: 9px;
  height: 44px;
  pointer-events: none;
  filter: drop-shadow(2px 3px 0 #17122d);
}

.game-basket.idle {
  left: 50%;
  transform: translateX(-50%);
}

.game-basket::before {
  content: '';
  position: absolute;
  left: 8px;
  top: 0;
  width: 56px;
  height: 13px;
  border: 5px solid #e8c17d;
  background: #4e3050;
  box-sizing: border-box;
}

.game-basket::after {
  content: '';
  position: absolute;
  left: 14px;
  top: 12px;
  width: 44px;
  height: 27px;
  background: repeating-linear-gradient(90deg, #a97853 0 8px, #c99562 8px 16px);
  border: 5px solid #e8c17d;
  box-sizing: border-box;
  clip-path: polygon(0 0, 100% 0, 87% 100%, 13% 100%);
}

.game-controls {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}
</style>
