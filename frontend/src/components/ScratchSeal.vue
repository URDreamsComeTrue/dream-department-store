<script setup>
import { onMounted, ref } from 'vue'
import { useTimers } from '@/composables/useTimers'

/*
 * 데려온 꿈의 봉인. 금빛 픽셀 덮개를 긁어서 절반 넘게 벗기면 열립니다. (F18)
 * 긁기 어려우면 "바로 열기"로도 열 수 있습니다. 포인터 리스너는 canvas 요소에 붙어 있어 화면과 함께 사라집니다.
 */
const props = defineProps({
  sealed: { type: Boolean, default: true },
})
const emit = defineEmits(['open'])

const PIXEL = 8
const TONES = ['#C9A55E', '#D9B66C', '#E5C589', '#B8914A']
const CHECK_EVERY = 10
const OPEN_RATIO = 0.5

const box = ref(null)
const canvas = ref(null)
const covered = ref(props.sealed)
const fading = ref(false)
const timers = useTimers()
let context = null
let drawing = false
let moves = 0

function paintCover() {
  const el = canvas.value
  context = el?.getContext?.('2d') ?? null
  if (!context) return
  el.width = box.value.offsetWidth
  el.height = box.value.offsetHeight
  for (let y = 0; y < el.height; y += PIXEL) {
    for (let x = 0; x < el.width; x += PIXEL) {
      context.fillStyle = TONES[(((x / PIXEL) * 7 + (y / PIXEL) * 3) % TONES.length) | 0]
      context.fillRect(x, y, PIXEL, PIXEL)
    }
  }
  context.fillStyle = '#0B0819'
  context.font = '16px Galmuri11, monospace'
  context.textAlign = 'center'
  context.fillText('봉인을 긁어서 열어 보세요', el.width / 2, el.height / 2)
}

function clearedRatio() {
  const { width, height } = canvas.value
  const data = context.getImageData(0, 0, width, height).data
  let total = 0
  let clear = 0
  for (let i = 3; i < data.length; i += 4 * 24) {
    total += 1
    if (data[i] === 0) clear += 1
  }
  return total ? clear / total : 1
}

function scratchAt(event) {
  if (!context) return
  const rect = canvas.value.getBoundingClientRect()
  const px = ((event.clientX - rect.left) / rect.width) * canvas.value.width
  const py = ((event.clientY - rect.top) / rect.height) * canvas.value.height
  const gx = Math.floor(px / PIXEL) * PIXEL
  const gy = Math.floor(py / PIXEL) * PIXEL
  context.clearRect(gx - PIXEL * 2, gy - PIXEL * 2, PIXEL * 5, PIXEL * 5)
  moves += 1
  if (moves % CHECK_EVERY === 0 && clearedRatio() > OPEN_RATIO) {
    open()
  }
}

function onDown(event) {
  drawing = true
  canvas.value.setPointerCapture?.(event.pointerId)
  scratchAt(event)
}

function onMove(event) {
  if (drawing) scratchAt(event)
}

function onUp() {
  drawing = false
}

function open() {
  if (!covered.value || fading.value) return
  fading.value = true
  emit('open')
  timers.later(() => {
    covered.value = false
    context = null
  }, 600)
}

onMounted(() => {
  if (covered.value) paintCover()
})
</script>

<template>
  <div ref="box" class="reveal-box">
    <slot />
    <canvas
      v-if="covered"
      ref="canvas"
      class="scratch"
      :class="{ gone: fading }"
      aria-hidden="true"
      @pointerdown="onDown"
      @pointermove="onMove"
      @pointerup="onUp"
      @pointercancel="onUp"
    ></canvas>
  </div>
  <div v-if="covered && !fading" class="btns">
    <button class="pbtn ghost" type="button" @click="open">긁기 어려우면 바로 열기</button>
  </div>
</template>

<style scoped>
.reveal-box {
  position: relative;
  overflow: hidden;
  margin-top: 16px;
  border: 3px solid var(--edge);
}

.scratch {
  position: absolute;
  inset: 0;
  cursor: crosshair;
  touch-action: none;
  image-rendering: pixelated;
  transition: opacity 0.5s steps(4);
}

.scratch.gone {
  opacity: 0;
  pointer-events: none;
}
</style>
