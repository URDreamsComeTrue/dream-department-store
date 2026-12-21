<script setup>
import { ref, watch } from 'vue'
import * as purchaseApi from '@/api/purchaseApi'
import { errorMessage } from '@/api/ApiError'
import BubbleTag from '@/components/BubbleTag.vue'
import DreamLetter from '@/components/DreamLetter.vue'
import DropSprite from '@/components/DropSprite.vue'
import PixelModal from '@/components/PixelModal.vue'
import ScratchSeal from '@/components/ScratchSeal.vue'
import { useToastStore } from '@/stores/toast'

/*
 * 데려온 꿈 읽기 (F18). 아직 봉인되어 있으면 긁어서 열고, 연 적이 있으면 바로 보여 줍니다.
 * 꿈 이야기는 창을 열 때마다 서버에서 받아 오고, 화면에 오래 들고 있지 않습니다.
 */
const props = defineProps({
  /** 데려온 꿈 요약 { id, tag, wish, opened } 이 있으면 창이 열립니다. */
  purchase: { type: Object, default: null },
})
const emit = defineEmits(['close', 'opened'])

const toast = useToastStore()
const detail = ref(null)
const opened = ref(false)
let requestId = 0

watch(
  () => props.purchase,
  async (purchase) => {
    detail.value = null
    opened.value = !!purchase?.opened
    if (!purchase) return
    const id = (requestId += 1)
    try {
      const loaded = await purchaseApi.fetchPurchase(purchase.id)
      if (id === requestId) detail.value = loaded
    } catch (error) {
      toast.show(errorMessage(error))
      emit('close')
    }
  },
  { immediate: true },
)

async function onOpen() {
  opened.value = true
  try {
    await purchaseApi.openPurchase(props.purchase.id)
  } catch {
    // 연 시각 기록에 실패해도 이야기는 이미 받았으니 화면은 그대로 둡니다.
  }
  emit('opened', props.purchase.id)
}
</script>

<template>
  <PixelModal :open="!!purchase" label="데려온 꿈 읽기" @close="emit('close')">
    <template v-if="purchase">
      <div class="center">
        <div class="bob drop"><DropSprite :tag="purchase.tag" :scale="8" /></div>
        <div><BubbleTag :tag="purchase.tag" /></div>
        <h3 class="wish">{{ purchase.wish }}</h3>
      </div>
      <p v-if="!detail" class="hint center">봉인된 편지를 꺼내고 있어요...</p>
      <template v-else>
        <ScratchSeal :sealed="!purchase.opened" @open="onOpen">
          <DreamLetter
            :content="detail.content"
            :reading="detail.reading"
            :message-to-buyer="detail.messageToBuyer"
          />
        </ScratchSeal>
        <p v-if="detail.buyerNote" class="hint">내가 남긴 말: {{ detail.buyerNote }}</p>
        <p v-if="opened" class="hint center after-open">
          꿈을 적용하면 24시간 동안 기운이 머물러요. 기운을 다 받고 별로 놓아줄 때, 맡긴 분에게
          고마운 마음을 전할 수 있어요.
        </p>
      </template>
    </template>
  </PixelModal>
</template>

<style scoped>
.drop {
  display: inline-block;
  margin: 6px 0;
}

.wish {
  font-size: 18px;
  margin: 8px 0 12px;
}

.after-open {
  margin: 12px 0 0;
}
</style>
