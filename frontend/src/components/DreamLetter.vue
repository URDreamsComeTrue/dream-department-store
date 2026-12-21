<script setup>
import PhraseText from '@/components/PhraseText.vue'
// 봉인 안쪽의 꿈 편지: 꿈 이야기, 풀이, 맡긴 분이 남긴 말
defineProps({
  content: { type: String, required: true },
  reading: { type: String, default: '' },
  messageToBuyer: { type: String, default: '' },
})
</script>

<template>
  <div class="letter">
    <div class="k">꿈 이야기</div>
    <p><PhraseText :text="content" /></p>
    <template v-if="reading">
      <div class="k">꿈 풀이</div>
      <p><PhraseText :text="reading" /></p>
    </template>
    <p class="note">풀이는 우리 풍습 속 상징을 소개하는 것이며, 현실의 결과를 약속하지 않아요.</p>
    <p v-if="messageToBuyer" class="note">맡긴 분이 남긴 말: {{ messageToBuyer }}</p>
  </div>
</template>

<style scoped>
.letter {
  background: var(--paper);
  color: var(--paper-ink);
  padding: 18px;
}

.k {
  font-size: 11px;
  color: #7a6f96;
  letter-spacing: 0.1em;
}

p {
  margin: 2px 0 12px;
}

.note {
  font-size: 11px;
  color: #8a80a6;
  margin: 0;
}
</style>
