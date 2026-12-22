<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { prefersReducedMotion } from '@/composables/useBuddy'
import { useTimers } from '@/composables/useTimers'
import { BURN_EDGE_COLORS, burnOrder, burntCells } from '@/utils/noteBurn'
import { rectScale } from '@/utils/rectScale'

/*
 * 던진 쪽지 한 장: 불꽃까지 날아간 뒤, 모서리부터 도트 칸 단위로 타들어 가며 불티를 날립니다.
 * 부모가 v-if로 띄우고 lit(불붙음), done(다 탐)을 받아 치웁니다.
 * 탄 칸은 mask로 지우고, 방금 탄 칸만 불빛 색으로 덧칠합니다.
 */
const props = defineProps({
  text: { type: String, required: true },
  /** 출발점과 도착점(화면 고정 좌표, CSS px) */
  from: { type: Object, required: true },
  to: { type: Object, required: true },
})
const emit = defineEmits(['lit', 'fading', 'done'])

const FLIGHT_MS = 1050
const BURN_MS = 2300
const FADING_AT = 0.55
const AFTER_MS = 150
const CELL = 19
/** 탄 모양을 다시 그리는 간격. 도트가 뚝뚝 끊기며 타는 느낌이 나고 그리는 일도 줄어듭니다. */
const DRAW_MS = 45
const NOTE_WIDTH = 140
const NOTE_HEIGHT = 94
const EMBER_LIFE_MS = 2000

const COLS = Math.ceil(NOTE_WIDTH / CELL)
const ROWS = Math.ceil(NOTE_HEIGHT / CELL)
const maskSize = `${COLS * CELL}px ${ROWS * CELL}px`

const timers = useTimers()
const note = ref(null)
const canvas = ref(null)
const burning = ref(false)
const maskUrl = ref('')
const embers = ref([])
const order = burnOrder(COLS, ROWS, Math.random)
let maskCanvas = null
let drawTimer = null
let emberSeq = 0

const style = computed(() => ({
  left: `${props.from.x - NOTE_WIDTH / 2}px`,
  top: `${props.from.y - NOTE_HEIGHT / 2}px`,
  '--dx': `${props.to.x - props.from.x}px`,
  '--dy': `${props.to.y - props.from.y}px`,
  ...(maskUrl.value && { maskImage: maskUrl.value, maskSize }),
}))

function draw(cells) {
  const ink = canvas.value?.getContext?.('2d')
  const mask = maskCanvas?.getContext?.('2d')
  if (!ink || !mask) return
  ink.clearRect(0, 0, COLS, ROWS)
  mask.globalCompositeOperation = 'source-over'
  mask.fillStyle = '#000'
  mask.fillRect(0, 0, COLS, ROWS)
  cells.forEach(({ x, y, band }) => {
    if (band >= BURN_EDGE_COLORS.length) {
      mask.clearRect(x, y, 1, 1)
      return
    }
    ink.globalAlpha = band < BURN_EDGE_COLORS.length - 1 ? 1 : 0.35
    ink.fillStyle = BURN_EDGE_COLORS[band]
    ink.fillRect(x, y, 1, 1)
  })
  maskUrl.value = `url(${maskCanvas.toDataURL()})`
}

/** 방금 불붙은 칸에서 불티가 튀어 오릅니다. */
function throwEmbers(cells) {
  const hot = cells.filter((cell) => cell.band < 2)
  const rect = note.value?.getBoundingClientRect()
  if (!hot.length || !rect) return
  const k = rectScale()
  const batch = Array.from({ length: 2 }, () => {
    const { x, y } = hot[Math.floor(Math.random() * hot.length)]
    emberSeq += 1
    return {
      id: emberSeq,
      big: Math.random() < 0.2,
      style: {
        left: `${(rect.left + ((x + 0.5) / COLS) * rect.width) / k}px`,
        top: `${(rect.top + ((y + 0.5) / ROWS) * rect.height) / k}px`,
        '--ex': `${Math.round(Math.random() * 60 - 30)}px`,
        '--ey': `${Math.round(-(70 + Math.random() * 120))}px`,
        '--life': `${(0.9 + Math.random() * 0.9).toFixed(2)}s`,
      },
    }
  })
  embers.value = [...embers.value, ...batch]
  timers.later(() => {
    const old = new Set(batch.map((ember) => ember.id))
    embers.value = embers.value.filter((ember) => !old.has(ember.id))
  }, EMBER_LIFE_MS)
}

function stopDrawing() {
  clearInterval(drawTimer)
  drawTimer = null
}

function burn() {
  burning.value = true
  emit('lit')
  maskCanvas = document.createElement('canvas')
  maskCanvas.width = COLS
  maskCanvas.height = ROWS
  const calm = prefersReducedMotion()
  const startedAt = performance.now()
  let tick = 0
  drawTimer = setInterval(() => {
    const progress = (performance.now() - startedAt) / BURN_MS
    const cells = burntCells(order, progress)
    draw(cells)
    tick += 1
    if (!calm && tick % 2 === 0) throwEmbers(cells)
    if (progress >= 1) stopDrawing()
  }, DRAW_MS)
}

onMounted(async () => {
  await timers.wait(FLIGHT_MS)
  burn()
  await timers.wait(BURN_MS * FADING_AT)
  emit('fading')
  await timers.wait(BURN_MS * (1 - FADING_AT) + AFTER_MS)
  emit('done')
})

onBeforeUnmount(stopDrawing)
</script>

<template>
  <div
    ref="note"
    class="flying-note"
    :class="burning ? 'burning' : 'flying'"
    :style="style"
    aria-hidden="true"
  >
    {{ text }}
    <canvas
      ref="canvas"
      class="burn-pixels"
      :width="COLS"
      :height="ROWS"
      :style="{ width: `${COLS * CELL}px`, height: `${ROWS * CELL}px` }"
    ></canvas>
  </div>
  <i
    v-for="ember in embers"
    :key="ember.id"
    class="ember"
    :class="{ big: ember.big }"
    :style="ember.style"
    aria-hidden="true"
  ></i>
</template>

<style scoped>
.flying-note {
  position: fixed;
  z-index: 65;
  width: 140px;
  height: 94px;
  padding: 10px;
  overflow: hidden;
  background: var(--paper);
  color: var(--paper-ink);
  border: 3px solid var(--edge);
  pointer-events: none;
  box-shadow: 4px 4px 0 #36263e;
  transform-origin: center bottom;
  font-size: 12px;
  mask-repeat: no-repeat;
  mask-origin: border-box;
  mask-clip: border-box;
  image-rendering: pixelated;
}

.flying-note.flying {
  animation: note-flight 1.05s steps(12) forwards;
}

.flying-note.burning {
  box-shadow: none;
  animation: note-lift 2.3s cubic-bezier(0.3, 0.1, 0.5, 1) forwards;
}

.burn-pixels {
  position: absolute;
  left: -3px;
  top: -3px;
  image-rendering: pixelated;
}

.ember {
  position: fixed;
  z-index: 66;
  width: 6px;
  height: 6px;
  background: #ffd27a;
  box-shadow: 0 0 3px rgb(255 150 60 / 90%);
  opacity: 0;
  pointer-events: none;
  animation: note-ember var(--life, 1.3s) cubic-bezier(0.2, 0.6, 0.4, 1) forwards;
}

.ember.big {
  width: 8px;
  height: 8px;
  background: #ffb04a;
  box-shadow: 0 0 6px 2px rgb(255 130 50 / 50%);
}

@keyframes note-flight {
  from {
    transform: translate(0, 0) rotate(-10deg) scale(1);
  }

  to {
    transform: translate(var(--dx), var(--dy)) rotate(12deg) scale(0.65);
  }
}

/* 더운 바람을 타고 살짝 떠오르며 탑니다. */
@keyframes note-lift {
  0% {
    transform: translate(var(--dx), var(--dy)) rotate(12deg) scale(0.65);
  }

  35% {
    transform: translate(calc(var(--dx) + 6px), calc(var(--dy) - 28px)) rotate(7deg) scale(0.64);
  }

  70% {
    transform: translate(calc(var(--dx) - 6px), calc(var(--dy) - 70px)) rotate(2deg) scale(0.62);
  }

  100% {
    transform: translate(calc(var(--dx) + 4px), calc(var(--dy) - 110px)) rotate(-3deg) scale(0.6);
  }
}

@keyframes note-ember {
  0% {
    opacity: 0;
    transform: translate(0, 0) scale(1);
  }

  12% {
    opacity: 1;
  }

  60% {
    opacity: 0.8;
    transform: translate(calc(var(--ex) * 0.6), calc(var(--ey) * 0.6)) scale(0.9);
  }

  100% {
    opacity: 0;
    transform: translate(var(--ex), var(--ey)) scale(0.4);
  }
}
</style>
