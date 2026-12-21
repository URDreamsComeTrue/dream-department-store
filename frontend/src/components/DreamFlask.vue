<script setup>
import { computed } from 'vue'
import { tagColor } from '@/constants/bubbleTags'
import { flaskPixels } from '@/utils/flaskSprite'

// 나의 꿈병 (F19). 데려온 방울 태그 색이 아래부터 쌓입니다.
const props = defineProps({
  /** 데려온 방울 태그 (오래된 것부터) */
  tags: { type: Array, default: () => [] },
  scale: { type: Number, default: 6 },
  blinkNew: { type: Boolean, default: false },
})

const sprite = computed(() =>
  flaskPixels(
    props.tags.map((tag) => tagColor(tag)),
    { blinkNew: props.blinkNew },
  ),
)
</script>

<template>
  <svg
    class="px"
    :width="sprite.width * scale"
    :height="sprite.height * scale"
    :viewBox="`0 0 ${sprite.width} ${sprite.height}`"
    role="img"
    :aria-label="`꿈병, ${tags.length}방울`"
  >
    <rect
      v-for="(pixel, index) in sprite.rects"
      :key="index"
      :x="pixel.x"
      :y="pixel.y"
      width="1"
      height="1"
      :fill="pixel.fill"
    />
    <g v-if="sprite.blinkRects.length" class="blink-row">
      <rect
        v-for="(pixel, index) in sprite.blinkRects"
        :key="`b${index}`"
        :x="pixel.x"
        :y="pixel.y"
        width="1"
        height="1"
        :fill="pixel.fill"
      />
    </g>
    <rect x="2" y="9" width="1" height="4" fill="#FFFFFF" opacity=".55" />
    <rect x="3" y="8" width="1" height="1" fill="#FFFFFF" opacity=".55" />
  </svg>
</template>

<style scoped>
.blink-row {
  animation: blink 0.25s steps(2) 6;
}
</style>
