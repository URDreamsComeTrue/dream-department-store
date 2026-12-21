<script setup>
import { computed } from 'vue'
import { tagColor } from '@/constants/bubbleTags'
import { flaskPixels } from '@/utils/flaskSprite'

/*
 * 나의 꿈병 (F19). 데려온 방울 태그 색이 아래부터 쌓입니다.
 * riseMs를 주면 액체가 아래부터 부드럽게 차오릅니다. 같은 값으로 다시 차오르게 하려면 부모가 key를 바꿉니다.
 */
const props = defineProps({
  /** 데려온 방울 태그 (오래된 것부터) */
  tags: { type: Array, default: () => [] },
  scale: { type: Number, default: 6 },
  blinkNew: { type: Boolean, default: false },
  /** 차오르기 전에 이미 차 있던 방울 수 (0이면 빈 병부터) */
  riseFrom: { type: Number, default: 0 },
  /** 차오르는 시간(ms). 0이면 바로 채워서 그립니다. */
  riseMs: { type: Number, default: 0 },
  /** 차오르기 시작 전 기다리는 시간(ms) */
  riseDelayMs: { type: Number, default: 0 },
  /** 칸 크기를 정할 기준 개수 (차오르는 도중 칸 크기가 바뀌지 않게) */
  layout: { type: Number, default: 0 },
})

const sprite = computed(() =>
  flaskPixels(
    props.tags.map((tag) => tagColor(tag)),
    {
      blinkNew: props.blinkNew,
      layout: props.layout,
      rising: props.riseMs > 0,
      riseFrom: props.riseFrom,
    },
  ),
)
const liquidStyle = computed(() => ({
  '--from': `${sprite.value.riseFromPercent.toFixed(1)}%`,
  animationDuration: `${props.riseMs}ms`,
  animationDelay: `${props.riseDelayMs}ms`,
}))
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
    <g
      v-if="sprite.liquidRects.length"
      class="flask-liquid"
      data-testid="flask-liquid"
      :style="liquidStyle"
    >
      <rect
        v-for="(pixel, index) in sprite.liquidRects"
        :key="`l${index}`"
        :x="pixel.x"
        :y="pixel.y"
        width="1"
        height="1"
        :fill="pixel.fill"
      />
    </g>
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

/* 액체가 아래에서부터 부드럽게 차오르는 모션 */
.flask-liquid {
  clip-path: inset(0 0 0 0);
  animation-name: flask-rise;
  animation-timing-function: cubic-bezier(0.33, 0.1, 0.25, 1);
  animation-fill-mode: both;
}

@keyframes flask-rise {
  from {
    clip-path: inset(var(--from) 0 0 0);
  }

  to {
    clip-path: inset(0 0 0 0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .flask-liquid {
    animation: none;
  }
}
</style>
