<script setup>
import { computed, ref, watch } from 'vue'
import * as purchaseApi from '@/api/purchaseApi'
import { errorMessage } from '@/api/ApiError'
import ConstellationShape from '@/components/ConstellationShape.vue'
import PixelModal from '@/components/PixelModal.vue'
import { tagColor } from '@/constants/bubbleTags'
import { CONSTELLATIONS } from '@/constants/constellations'
import { REVIEW_MESSAGE_MAX_LENGTH, REVIEW_REWARD } from '@/constants/policy'
import { REVIEW_REACTIONS } from '@/constants/reviewReactions'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'

/*
 * 꿈이 별이 되었어요 창 (F23 별자리, F25 고마운 마음)
 * 기운을 다 쓴 뒤에 후기를 받습니다. 효과를 겪어 본 뒤라야 의미 있는 후기가 되기 때문입니다.
 */
const props = defineProps({
  /** { purchaseId, tag, starCount, needed, completed, reviewed } 가 있으면 창이 열립니다. */
  star: { type: Object, default: null },
})
const emit = defineEmits(['close', 'reviewed'])

const session = useSessionStore()
const toast = useToastStore()
const picked = ref([])
const message = ref('')
const sending = ref(false)
const sent = ref(false)

const shape = computed(() => (props.star ? CONSTELLATIONS[props.star.tag] : null))
const lit = computed(() => (props.star ? Math.min(props.star.starCount, props.star.needed) : 0))

watch(
  () => props.star,
  () => {
    picked.value = []
    message.value = ''
    sending.value = false
    sent.value = false
  },
)

function toggle(code) {
  picked.value = picked.value.includes(code)
    ? picked.value.filter((item) => item !== code)
    : [...picked.value, code]
}

async function send() {
  if (sending.value || !props.star) return
  const text = message.value.trim()
  if (!picked.value.length && !text) {
    toast.show('하나 이상 고르거나 한마디를 남겨 주세요')
    return
  }
  sending.value = true
  try {
    const { balance } = await purchaseApi.sendReview(props.star.purchaseId, {
      reactions: picked.value,
      message: text,
    })
    session.setBalance(balance)
    sent.value = true
    toast.show(`고마운 마음 전하기 +${REVIEW_REWARD} 별빛`)
    emit('reviewed', props.star.purchaseId)
  } catch (error) {
    toast.show(errorMessage(error))
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <PixelModal :open="!!star" :busy="sending" label="꿈이 별이 되었어요" @close="emit('close')">
    <template v-if="star && shape">
      <div class="center">
        <div class="eyebrow">A DREAM BECAME A STAR</div>
        <h3 class="title">꿈이 별이 되었어요</h3>
        <svg class="px star-sky" viewBox="0 0 200 150" width="240" height="180" aria-hidden="true">
          <ConstellationShape
            :tag="star.tag"
            :box="{ x: 30, y: 22, w: 140, h: 100 }"
            :lit="lit"
            :done="star.completed"
            big
          />
        </svg>
        <p v-if="star.completed" class="hint">
          {{ star.tag }}의 <b :style="{ color: tagColor(star.tag) }">{{ shape.name }}</b>가
          완성됐어요! 마이페이지 · 별자리에서 캐릭터 배경으로 고를 수 있어요.
        </p>
        <p v-else class="hint">
          {{ shape.name }}에 별이 하나 더 켜졌어요 · {{ lit }}/{{ star.needed }} · 모두 채우면
          완성돼요
        </p>
      </div>
      <p v-if="star.reviewed" class="hint center">맡긴 분에게 이미 고마운 마음을 전했어요.</p>
      <div v-else class="review-box">
        <p v-if="sent">
          고마운 마음이 맡긴 분에게 전해졌어요. 나에게 +{{ REVIEW_REWARD }} 별빛, 맡긴 분에게도 +{{
            REVIEW_REWARD
          }}
          별빛이 전해져요.
        </p>
        <template v-else>
          <h3 class="review-title">이 꿈의 기운, 어땠나요?</h3>
          <p class="hint">
            해당하는 걸 모두 골라 주세요. 전하면 나에게 +{{ REVIEW_REWARD }} 별빛, 맡긴 분에게도 +{{
              REVIEW_REWARD
            }}
            별빛이 전해져요.
          </p>
          <div class="chips" role="group" aria-label="반응 고르기">
            <button
              v-for="reaction in REVIEW_REACTIONS"
              :key="reaction.code"
              class="chip"
              type="button"
              :aria-pressed="picked.includes(reaction.code)"
              @click="toggle(reaction.code)"
            >
              {{ reaction.mark }} {{ reaction.label }}
            </button>
          </div>
          <label for="review-message">맡긴 분에게 감사 한마디 (익명으로 전해져요, 선택)</label>
          <input
            id="review-message"
            v-model="message"
            type="text"
            :maxlength="REVIEW_MESSAGE_MAX_LENGTH"
            placeholder="예: 덕분에 면접 잘 보고 왔어요"
          />
          <div class="btns">
            <button class="pbtn send-review" type="button" :disabled="sending" @click="send">
              고마운 마음 전하기
            </button>
            <button class="pbtn ghost" type="button" :disabled="sending" @click="emit('close')">
              나중에 할게요
            </button>
          </div>
        </template>
      </div>
    </template>
  </PixelModal>
</template>

<style scoped>
.title {
  font-size: 20px;
  margin: 6px 0;
}

.star-sky {
  display: block;
  margin: 8px auto;
  background: #14112b;
  border: 3px solid var(--edge);
}

.review-box {
  margin-top: 18px;
  padding: 14px;
  border: 3px solid var(--gold-lo);
  background: var(--box-lo);
}

.review-title {
  font-size: 16px;
}

.review-box .chips {
  margin: 10px 0;
  flex-wrap: wrap;
}
</style>
