<script setup>
import { computed } from 'vue'
import { splitPhrases } from '@/utils/phraseSplitter'

// 긴 한국어 문장을 절 단위로 묶어서, 줄이 바뀔 때 덩어리째 넘어가게 보여 줍니다.
const props = defineProps({
  text: { type: String, required: true },
})

const segments = computed(() => splitPhrases(props.text))
</script>

<template>
  <template v-for="(segment, index) in segments" :key="index">
    <span v-if="segment.phrase" class="phrase">{{ segment.text }}</span>
    <template v-else>{{ segment.text }}</template>
  </template>
</template>

<style scoped>
.phrase {
  display: inline-block;
  max-width: 100%;
  text-indent: 0;
}
</style>
