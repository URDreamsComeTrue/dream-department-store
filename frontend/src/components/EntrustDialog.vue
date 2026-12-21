<script setup>
import PhraseText from '@/components/PhraseText.vue'
import { computed, ref, watch } from 'vue'
import * as bubbleApi from '@/api/bubbleApi'
import { errorMessage } from '@/api/ApiError'
import DropSprite from '@/components/DropSprite.vue'
import PixelModal from '@/components/PixelModal.vue'
import { BUBBLE_TAG_COLORS, BUBBLE_TAG_WISHES, BUBBLE_TAGS } from '@/constants/bubbleTags'
import { SELLER_NOTE_MAX_LENGTH } from '@/constants/policy'
import { useToastStore } from '@/stores/toast'

/*
 * 진열장에 맡기기 창 (S05, F14)
 * 꿈 이야기와 풀이는 봉인되고, 진열장에는 기운 태그, 색, 소원 문구만 공개됩니다.
 */
const props = defineProps({
  /**
   * 맡길 꿈. 보관한 꿈이면 { dreamId, content, tag },
   * 오늘의 꿈에서 바로 맡기면 { content, tag, classificationToken }
   */
  source: { type: Object, default: null },
})
const emit = defineEmits(['close', 'sealed'])

const toast = useToastStore()
const tag = ref(BUBBLE_TAGS[0])
const note = ref('')
const saving = ref(false)

const wish = computed(() => BUBBLE_TAG_WISHES[tag.value])

watch(
  () => props.source,
  (source) => {
    tag.value = BUBBLE_TAGS.includes(source?.tag) ? source.tag : BUBBLE_TAGS[0]
    note.value = ''
    saving.value = false
  },
  { immediate: true },
)

async function seal() {
  if (saving.value || !props.source) return
  saving.value = true
  try {
    const payload = { tag: tag.value, messageToBuyer: note.value.trim() }
    if (props.source.dreamId) {
      payload.dreamId = props.source.dreamId
    } else {
      payload.content = props.source.content
      payload.classificationToken = props.source.classificationToken
    }
    const bubble = await bubbleApi.createBubble(payload)
    emit('sealed', bubble)
  } catch (error) {
    toast.show(errorMessage(error))
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <PixelModal :open="!!source" :busy="saving" label="진열장에 맡기기" @close="emit('close')">
    <template v-if="source">
      <div class="eyebrow">ENTRUST · 진열장에 맡기기</div>
      <h3 class="title">이 꿈을 봉인해서 맡길까요?</h3>
      <p class="hint">
        꿈 이야기와 풀이는 봉인되어, 꿈값을 치르고 데려간 한 사람만 열어 볼 수 있어요.
      </p>
      <div class="sealed-preview">
        <div class="k">봉인될 꿈 이야기</div>
        <p><PhraseText :text="source.content" /></p>
      </div>
      <div class="sell-row">
        <div class="bob"><DropSprite :tag="tag" :scale="8" /></div>
        <div class="sell-info">
          <div class="k">진열장에 공개되는 정보 · 기운을 바꿀 수 있어요</div>
          <div class="chips" role="group" aria-label="기운 고르기">
            <button
              v-for="name in BUBBLE_TAGS"
              :key="name"
              type="button"
              class="chip"
              :aria-pressed="tag === name"
              @click="tag = name"
            >
              <i :style="{ background: BUBBLE_TAG_COLORS[name] }"></i>{{ name }}
            </button>
          </div>
          <p class="sell-wish">{{ wish }}</p>
        </div>
      </div>
      <label for="seller-note">구매자에게 남기고 싶은 말 (선택, 봉인을 연 사람만 봐요)</label>
      <input
        id="seller-note"
        v-model="note"
        type="text"
        :maxlength="SELLER_NOTE_MAX_LENGTH"
        placeholder="예: 이 꿈이 당신에게 좋은 기운이 되길 바라요."
      />
      <div class="btns">
        <button class="pbtn seal-btn" type="button" :disabled="saving" @click="seal">
          봉인해서 맡기기
        </button>
        <button class="pbtn ghost" type="button" :disabled="saving" @click="emit('close')">
          취소
        </button>
      </div>
    </template>
  </PixelModal>
</template>

<style scoped>
.title {
  font-size: 20px;
  margin: 6px 0 4px;
}

.sealed-preview {
  margin: 12px 0;
  padding: 12px 14px;
  background: var(--paper);
  color: var(--paper-ink);
  border: 3px solid var(--edge);
}

.sealed-preview .k {
  font-size: 11px;
  color: #7a6f96;
  letter-spacing: 0.1em;
}

.sealed-preview p {
  margin: 4px 0 0;
  max-height: 120px;
  overflow: auto;
}

.sell-row {
  display: flex;
  gap: 16px;
  align-items: center;
  margin-top: 10px;
}

.sell-info {
  flex: 1;
  min-width: 0;
}

.sell-row .k {
  font-size: 11px;
  color: var(--muted);
  letter-spacing: 0.1em;
  margin-bottom: 6px;
}

.sell-wish {
  margin: 10px 0 0;
  font-size: 15px;
}

@media (max-width: 760px) {
  .sell-row {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
