<script setup>
import { createSeededRandom } from '@/utils/seededRandom'

// 첫 화면 배경의 밤하늘 지도. 시안과 같은 시드(23)를 써서 별 위치가 시안과 같습니다.
const STAR_COUNT = 135
const random = createSeededRandom(23)
const stars = Array.from({ length: STAR_COUNT }, (_, index) => ({
  x: random() % 1000,
  y: random() % 390,
  width: index % 11 === 0 ? 3 : 2,
  opacity: index % 7 === 0 ? 0.65 : 0.27,
}))

const CONSTELLATIONS = [
  {
    color: '#f6d88d',
    points: [
      [100, 85],
      [170, 54],
      [230, 106],
      [300, 62],
      [345, 128],
    ],
  },
  {
    color: '#cbb5ff',
    points: [
      [585, 65],
      [658, 105],
      [730, 52],
      [798, 95],
      [862, 58],
    ],
  },
  {
    color: '#9fd5ec',
    points: [
      [405, 202],
      [467, 158],
      [530, 215],
      [584, 182],
    ],
  },
  {
    color: '#efb8d2',
    points: [
      [80, 310],
      [150, 269],
      [206, 335],
      [276, 292],
    ],
  },
]

const constellations = CONSTELLATIONS.map(({ color, points }) => ({
  color,
  points,
  lines: points.slice(1).map((end, index) => ({ start: points[index], end })),
}))
</script>

<template>
  <svg class="px hero-sky-map" viewBox="0 0 1000 560" aria-hidden="true">
    <rect
      v-for="(star, index) in stars"
      :key="`star-${index}`"
      :x="star.x"
      :y="star.y"
      :width="star.width"
      height="2"
      fill="#fff1ca"
      :opacity="star.opacity"
    />
    <g v-for="(group, groupIndex) in constellations" :key="`group-${groupIndex}`">
      <line
        v-for="(line, lineIndex) in group.lines"
        :key="`line-${lineIndex}`"
        :x1="line.start[0]"
        :y1="line.start[1]"
        :x2="line.end[0]"
        :y2="line.end[1]"
        :stroke="group.color"
        stroke-width="2"
        opacity=".75"
      />
      <g v-for="(point, pointIndex) in group.points" :key="`point-${pointIndex}`">
        <rect :x="point[0] - 6" :y="point[1]" width="13" height="3" :fill="group.color" />
        <rect :x="point[0]" :y="point[1] - 6" width="3" height="13" :fill="group.color" />
        <rect :x="point[0]" :y="point[1]" width="3" height="3" fill="#fff" />
      </g>
    </g>
  </svg>
</template>

<style scoped>
.hero-sky-map {
  position: absolute;
  z-index: 0;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
  opacity: 0.95;
  pointer-events: none;
}
</style>
