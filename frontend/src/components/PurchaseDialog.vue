<script setup>
import { computed, onUnmounted, ref, watch } from 'vue'
import * as bubbleApi from '@/api/bubbleApi'
import * as purchaseApi from '@/api/purchaseApi'
import { ApiError, errorMessage } from '@/api/ApiError'
import BubbleTag from '@/components/BubbleTag.vue'
import DreamFlask from '@/components/DreamFlask.vue'
import DreamLetter from '@/components/DreamLetter.vue'
import DropSprite from '@/components/DropSprite.vue'
import PixelModal from '@/components/PixelModal.vue'
import PixelSprite from '@/components/PixelSprite.vue'
import ScratchSeal from '@/components/ScratchSeal.vue'
import StarFlight from '@/components/StarFlight.vue'
import { useGuideNpc } from '@/composables/useGuideNpc'
import { useTimers } from '@/composables/useTimers'
import { BUYER_NOTE_MAX_LENGTH } from '@/constants/policy'
import { PIXEL_PALETTE } from '@/constants/sprites'
import { useFlaskMotionStore } from '@/stores/flaskMotion'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'

/*
 * 데려오기 창 (S06, F16 구매, F18 봉인 열기)
 * 1) 공개 정보와 앞둔 날 사연 -> 2) 꿈값 치르기(헤더 지갑에서 별빛이 방울로 날아감) -> 3) 내가 고른 안내 NPC의 배달 연출 -> 4) 봉인 긁기
 * 결제와 배달 연출 중에는 창이 닫히지 않고, 버튼은 요청 중 비활성화해서 두 번 결제되지 않게 합니다.
 */
const props = defineProps({
  /** 진열장 방울 { id, tag, mood, wish, price } 이 있으면 창이 열립니다. */
  bubble: { type: Object, default: null },
})
const emit = defineEmits(['close', 'purchased', 'gone'])

const DELIVERY_MS = 1000
const REVEAL_MS = 2100
/** 방울이 꿈병에 스며들며 한 칸 차오르는 시간 */
const RISE_MS = 900

const session = useSessionStore()
const flaskMotion = useFlaskMotionStore()
const toast = useToastStore()
const timers = useTimers()
const npc = useGuideNpc()

/** @type {import('vue').Ref<'confirm' | 'delivering' | 'reveal'>} */
const step = ref('confirm')
const buyerNote = ref('')
const paying = ref(false)
const flaskBefore = ref([])
const delivered = ref(false)
const detail = ref(null)
const dropEl = ref(null)
const starFlight = ref(null)

const busy = computed(() => paying.value || step.value === 'delivering')
const flaskTags = computed(() =>
  delivered.value && props.bubble ? [...flaskBefore.value, props.bubble.tag] : flaskBefore.value,
)

watch(
  () => props.bubble,
  (bubble) => {
    if (!bubble) flaskMotion.release()
    timers.clearAll()
    step.value = 'confirm'
    buyerNote.value = ''
    paying.value = false
    delivered.value = false
    detail.value = null
    if (bubble) loadFlask()
  },
  { immediate: true },
)

// 창이 닫히지 않은 채 화면을 떠나도 헤더 연출은 이어서 합니다.
let unmounted = false
onUnmounted(() => {
  unmounted = true
  flaskMotion.release()
})

async function loadFlask() {
  try {
    const { purchases } = await purchaseApi.fetchPurchases()
    flaskBefore.value = purchases.map((item) => item.tag).reverse()
  } catch {
    flaskBefore.value = []
  }
}

async function pay() {
  const bubble = props.bubble
  if (paying.value || !bubble) return
  if ((session.me?.balance ?? 0) < bubble.price) {
    toast.show('별빛이 부족해요. 별빛 수첩에서 출석하거나 미니게임으로 모을 수 있어요')
    return
  }
  paying.value = true
  // 시안처럼 누르자마자 별빛이 헤더 지갑에서 방울로 날아갑니다. 서버 요청은 그동안 같이 보냅니다.
  const flight = starFlight.value?.fly(document.querySelector('[data-wallet-anchor]'), dropEl.value)
  let result
  try {
    result = await bubbleApi.purchaseBubble(bubble.id, buyerNote.value.trim())
  } catch (error) {
    paying.value = false
    toast.show(errorMessage(error))
    if (error instanceof ApiError && (error.status === 409 || error.status === 404)) {
      emit('gone')
    }
    return
  }
  // 창을 닫으면 헤더 꿈병으로 방울이 날아가는 연출을 합니다.
  flaskMotion.queue(bubble.tag)
  // 별빛이 다 도착한 뒤에 잔액을 줄이고 배달 화면으로 넘어갑니다.
  // 연출 중에 화면을 떠나도 fly는 바로 끝나므로 잔액 반영은 빠지지 않습니다.
  await flight
  session.setBalance(result.balance)
  // 헤더의 꿈병도 서버 기준으로 다시 받아 옵니다. 실패해도 구매는 끝났으니 화면은 그대로 둡니다.
  session.load().catch(() => {})
  emit('purchased', result)
  paying.value = false
  // 별이 나는 동안 화면을 떠났으면 배달 연출은 하지 않습니다. (남은 타이머가 생기지 않게)
  if (unmounted || props.bubble !== bubble) return
  step.value = 'delivering'
  const detailRequest = purchaseApi.fetchPurchase(result.purchaseId).catch(() => null)
  timers.later(() => {
    delivered.value = true
  }, DELIVERY_MS)
  await timers.wait(REVEAL_MS)
  detail.value = await detailRequest
  step.value = 'reveal'
}

async function opened() {
  if (!detail.value) return
  try {
    await purchaseApi.openPurchase(detail.value.id)
  } catch {
    // 열어 본 시각 기록에 실패해도 이야기는 이미 받았으니 화면은 그대로 둡니다.
  }
}
</script>

<template>
  <PixelModal :open="!!bubble" :busy="busy" label="꿈 데려오기" @close="emit('close')">
    <template v-if="bubble && step === 'confirm'">
      <div class="center">
        <div ref="dropEl" class="bob drop">
          <DropSprite :tag="bubble.tag" :scale="9" />
        </div>
        <div class="tag-row">
          <BubbleTag :tag="bubble.tag" />
          <span class="hint">{{ bubble.mood }}</span>
        </div>
        <h3 class="wish">{{ bubble.wish }}</h3>
        <p class="hint">꿈 이야기는 꿈값을 치른 한 사람만 열어 볼 수 있어요</p>
      </div>
      <label for="buyer-note">어떤 날을 앞두고 있나요? (맡긴 분에게 전해져요, 선택)</label>
      <input
        id="buyer-note"
        v-model="buyerNote"
        type="text"
        :maxlength="BUYER_NOTE_MAX_LENGTH"
        placeholder="예: 다음 주 화요일에 첫 면접이 있어요"
      />
      <div class="btns">
        <button class="pbtn pay-btn" type="button" :disabled="paying" @click="pay">
          {{ paying ? '꿈값을 건네는 중...' : `꿈값 ${bubble.price} 별빛 치르기` }}
        </button>
      </div>
      <p class="hint center balance">보유 별빛 {{ (session.me?.balance ?? 0).toLocaleString() }}</p>
    </template>

    <template v-else-if="bubble">
      <div class="center">
        <div class="eyebrow">꿈값을 치렀어요</div>
        <h3 class="pour-title">
          {{ delivered ? '당신의 꿈병에 스며들었어요' : `${npc.name}가 방울을 배달하고 있어요` }}
        </h3>
      </div>
      <div class="pour">
        <div class="falling"><DropSprite :tag="bubble.tag" :scale="3" /></div>
        <DreamFlask
          :key="delivered ? 'after' : 'before'"
          :tags="flaskTags"
          :scale="8"
          :rise-from="flaskBefore.length"
          :rise-ms="delivered ? RISE_MS : 0"
          :layout="flaskBefore.length + 1"
        />
        <div class="courier">
          <div class="speech">{{ delivered ? '잘 담겼어요!' : '배달 왔어요!' }}</div>
          <div class="courier-sprite">
            <PixelSprite :rows="npc.rows" :palette="PIXEL_PALETTE" :scale="5" />
          </div>
        </div>
      </div>
      <template v-if="step === 'reveal'">
        <p class="hint center">맡긴 분에게 꿈이 잘 닿았다는 소식이 전해졌어요</p>
        <ScratchSeal v-if="detail" @open="opened">
          <DreamLetter
            :content="detail.content"
            :reading="detail.reading"
            :message-to-buyer="detail.messageToBuyer"
          />
        </ScratchSeal>
        <p class="hint center">
          지금 닫아도 괜찮아요. 마이페이지 · 내 꿈에서 언제든 봉인을 열고 다시 읽을 수 있어요.
        </p>
      </template>
    </template>
  </PixelModal>
  <StarFlight ref="starFlight" />
</template>

<style scoped>
.drop {
  display: inline-block;
  margin: 10px 0;
}

.tag-row {
  display: flex;
  gap: 8px;
  justify-content: center;
  align-items: center;
}

.wish {
  font-size: 18px;
  margin: 10px 0 4px;
}

.pay-btn {
  width: 100%;
}

.balance {
  margin: 8px 0 0;
}

.pour-title {
  font-size: 18px;
  margin: 6px 0;
}

.pour {
  position: relative;
  height: 230px;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  gap: 12px;
}

.falling {
  position: absolute;
  left: 50%;
  top: 0;
  margin-left: -12px;
  animation: pfall 1s steps(8) forwards;
}

@keyframes pfall {
  0% {
    transform: translateY(0);
    opacity: 1;
  }

  90% {
    transform: translateY(96px);
    opacity: 1;
  }

  100% {
    transform: translateY(104px);
    opacity: 0;
  }
}

.courier {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.courier-sprite {
  animation: idle 0.8s steps(2) infinite;
}

.speech {
  position: relative;
  font-size: 12px;
  background: var(--paper);
  color: var(--paper-ink);
  padding: 4px 8px;
  border: 3px solid var(--edge);
  margin-bottom: 6px;
  white-space: nowrap;
}

.hint.center {
  margin: 10px 0 0;
}
</style>
