<script setup>
import { computed } from 'vue'
import { tagColor } from '@/constants/bubbleTags'
import { shapeParts } from '@/utils/constellationShape'

// 별자리 한 개를 <svg> 안에 그립니다. 켜진 별은 십자 모양, 꺼진 별은 흐린 점입니다.
const props = defineProps({
  tag: { type: String, required: true },
  /** { x, y, w, h, stretch? } */
  box: { type: Object, required: true },
  lit: { type: Number, default: 0 },
  done: { type: Boolean, default: false },
  big: { type: Boolean, default: false },
})

const color = computed(() => tagColor(props.tag))
const parts = computed(() => shapeParts(props.tag, props.box, props.lit, props.done, props.big))
</script>

<template>
  <g>
    <line
      v-for="(line, index) in parts.lines"
      :key="`l${index}`"
      :x1="line.x1"
      :y1="line.y1"
      :x2="line.x2"
      :y2="line.y2"
      :stroke="color"
      :stroke-width="(line.on ? 0.8 : 0.5) * parts.unit"
      :opacity="line.on ? 0.9 : 0.22"
      :stroke-dasharray="line.on ? undefined : `${2 * parts.unit} ${2 * parts.unit}`"
    />
    <template v-for="(star, index) in parts.stars" :key="`s${index}`">
      <g v-if="star.on" class="lit-star">
        <rect
          :x="star.x - 2 * parts.unit"
          :y="star.y"
          :width="5 * parts.unit"
          :height="parts.unit"
          :fill="color"
        />
        <rect
          :x="star.x"
          :y="star.y - 2 * parts.unit"
          :width="parts.unit"
          :height="5 * parts.unit"
          :fill="color"
        />
        <rect :x="star.x" :y="star.y" :width="parts.unit" :height="parts.unit" fill="#fff" />
      </g>
      <rect
        v-else
        :x="star.x"
        :y="star.y"
        :width="2 * parts.unit"
        :height="2 * parts.unit"
        :fill="color"
        opacity="0.3"
      />
    </template>
  </g>
</template>
