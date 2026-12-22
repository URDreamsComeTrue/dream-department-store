<script setup>
import { createSeededRandom } from '@/utils/seededRandom'

// 화면 뒤에 고정된 반짝이는 별. 시드를 고정해서 새로고침해도 같은 자리에 뜹니다.
const DOT_COUNT = 60
const PLUS_COUNT = 10
const random = createSeededRandom(11)
const percent = () => (random() % 10000) / 100
const delay = () => `${((random() % 300) / 100).toFixed(2)}s`

const dots = Array.from({ length: DOT_COUNT }, () => ({
  left: `${percent()}%`,
  top: `${percent()}%`,
  size: `${random() % 10 < 7 ? 2 : 4}px`,
  delay: delay(),
}))

const pluses = Array.from({ length: PLUS_COUNT }, () => ({
  left: `${percent()}%`,
  top: `${percent()}%`,
  delay: delay(),
}))
</script>

<template>
  <div class="sky" aria-hidden="true">
    <i
      v-for="(dot, index) in dots"
      :key="`dot-${index}`"
      :style="{
        left: dot.left,
        top: dot.top,
        width: dot.size,
        height: dot.size,
        animationDelay: dot.delay,
      }"
    />
    <i
      v-for="(plus, index) in pluses"
      :key="`plus-${index}`"
      class="plus"
      :style="{ left: plus.left, top: plus.top, animationDelay: plus.delay }"
    />
  </div>
</template>

<style scoped>
.sky {
  position: fixed;
  inset: 0;
  pointer-events: none;
  z-index: 0;
}

.sky i {
  position: absolute;
  background: #fff;
  animation: blink 3s steps(2, jump-none) infinite;
}

.sky i.plus {
  background: transparent;
  width: 6px;
  height: 6px;
}

.sky i.plus::before,
.sky i.plus::after {
  content: '';
  position: absolute;
  background: #fff6d8;
}

.sky i.plus::before {
  left: 2px;
  top: 0;
  width: 2px;
  height: 6px;
}

.sky i.plus::after {
  left: 0;
  top: 2px;
  width: 6px;
  height: 2px;
}
</style>
