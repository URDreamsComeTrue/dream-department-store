<script setup>
import { computed } from 'vue'
import { toPixelRects } from '@/utils/pixelSprite'

const props = defineProps({
  rows: { type: Array, required: true },
  palette: { type: Object, required: true },
  scale: { type: Number, default: 1 },
  flip: { type: Boolean, default: false },
})

const sprite = computed(() => toPixelRects(props.rows, props.palette, { flip: props.flip }))
</script>

<template>
  <svg
    class="px"
    :width="sprite.width * scale"
    :height="sprite.height * scale"
    :viewBox="`0 0 ${sprite.width} ${sprite.height}`"
    aria-hidden="true"
  >
    <rect
      v-for="(rect, index) in sprite.rects"
      :key="index"
      :x="rect.x"
      :y="rect.y"
      :width="rect.width"
      height="1"
      :fill="rect.fill"
    />
  </svg>
</template>
