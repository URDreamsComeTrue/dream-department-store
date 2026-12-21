<script setup>
import PhraseText from '@/components/PhraseText.vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { useGuideNpc } from '@/composables/useGuideNpc'
import { PIXEL_PALETTE } from '@/constants/sprites'

// 각 페이지 제목 아래에서 안내 NPC가 이 층에서 할 수 있는 일을 알려 줍니다.
defineProps({
  text: { type: String, required: true },
})

const npc = useGuideNpc()
</script>

<template>
  <div class="page-guide">
    <div class="page-guide-sprite" aria-hidden="true">
      <PixelSprite :rows="npc.rows" :palette="PIXEL_PALETTE" :scale="4" />
    </div>
    <div>
      <b>꿈 안내인 {{ npc.name }}</b>
      <p><PhraseText :text="text" /></p>
    </div>
  </div>
</template>

<style scoped>
.page-guide {
  display: flex;
  align-items: center;
  gap: 24px;
  width: min(100%, 720px);
  margin: 14px 0 24px;
  padding: 11px 15px;
  border: 3px solid var(--gold-lo);
  background: var(--box);
  box-shadow: 4px 4px 0 var(--edge);
}

.page-guide-sprite {
  flex: none;
  width: 52px;
  display: grid;
  place-items: center;
}

b {
  display: block;
  color: var(--gold);
  font-weight: 400;
  margin-bottom: 4px;
}

p {
  margin: 0;
  line-height: 1.6;
  text-wrap: balance;
}

@media (max-width: 520px) {
  .page-guide {
    gap: 14px;
  }
}
</style>
