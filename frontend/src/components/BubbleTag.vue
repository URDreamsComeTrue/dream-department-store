<script setup>
import { computed } from 'vue'
import { tagColor } from '@/constants/bubbleTags'

// 방울 태그 배지 (색 점 + 태그 이름)
const props = defineProps({
  tag: { type: String, required: true },
})

const color = computed(() => tagColor(props.tag))
</script>

<template>
  <span class="tag" :style="{ color, borderColor: color }">
    <i :style="{ background: color }"></i>{{ tag }}
  </span>
</template>

<style scoped>
.tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  padding: 1px 8px;
  border: 2px solid;
  background: var(--box-lo);
  vertical-align: middle;
  white-space: nowrap;
}

.tag i {
  width: 6px;
  height: 6px;
  display: inline-block;
}
</style>
