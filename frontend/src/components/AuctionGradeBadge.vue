<script setup>
import { computed } from 'vue'
import { gradeStars } from '@/utils/auctionGrade'

// 별 등급 배지. AI 점수와 별 개수를 함께 보여 줍니다.
const props = defineProps({
  grade: { type: Number, required: true },
  score: { type: Number, required: true },
})

const stars = computed(() => gradeStars(props.grade))
</script>

<template>
  <div class="auction-grade">
    <span class="stars" aria-hidden="true">{{ stars }}</span>
    <span class="grade-name">{{ grade }}성급 꿈방울</span>
    <span class="ai-score"
      >AI 감정 <b>{{ score }}</b>점</span
    >
  </div>
</template>

<style scoped>
.auction-grade {
  display: inline-flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 7px;
  margin: 5px 0 12px;
  padding: 6px 10px;
  color: #ffdf82;
  background: #3b2b55;
  border: 2px solid #c7a66e;
  box-shadow: 2px 2px 0 var(--edge);
  font-size: 13px;
}

.stars {
  font-size: 19px;
  line-height: 1;
  letter-spacing: 1px;
  white-space: nowrap;
  text-shadow: 0 0 5px #f7ce75;
}
.ai-score {
  padding-left: 9px;
  border-left: 2px solid #c7a66e;
}

.ai-score b {
  color: #fff3c4;
  font-size: 14px;
  font-weight: 400;
}
</style>
