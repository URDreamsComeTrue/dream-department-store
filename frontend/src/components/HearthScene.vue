<script setup>
import { ref } from 'vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { useInterval } from '@/composables/useInterval'
import { useTimers } from '@/composables/useTimers'
import { FIRE_PALETTE, FLAME_SPRITE, MOON_SPRITE, PIXEL_PALETTE } from '@/constants/sprites'

// 꿈 벽난로 그림. 불꽃은 260ms마다 좌우로 뒤집혀 일렁이고, 쪽지가 타면 불씨가 튑니다.
const FLICKER_MS = 260
const EMBER_MS = 1600

const flip = ref(false)
const ignite = ref(false)
const embers = ref([])
const flame = ref(null)
const root = ref(null)
let emberSeq = 0

const timers = useTimers()
useInterval(() => {
  flip.value = !flip.value
}, FLICKER_MS)

/** 불꽃이 화르륵 커지고 불씨 8개가 튀어 오릅니다. */
function blaze() {
  ignite.value = true
  timers.later(() => {
    ignite.value = false
  }, 700)
  const batch = Array.from({ length: 8 }, (_, i) => {
    emberSeq += 1
    return { id: emberSeq, offset: (i - 4) * 8, dx: (i - 4) * 11 }
  })
  embers.value = [...embers.value, ...batch]
  timers.later(() => {
    const done = new Set(batch.map((ember) => ember.id))
    embers.value = embers.value.filter((ember) => !done.has(ember.id))
  }, EMBER_MS)
}

/** 쪽지가 날아갈 목표(불꽃 한가운데)의 화면 좌표. 벽난로를 화면 가운데로 먼저 데려옵니다. */
function flameRect() {
  root.value?.scrollIntoView?.({ block: 'center', behavior: 'instant' })
  return flame.value?.getBoundingClientRect() ?? null
}

defineExpose({ blaze, flameRect })
</script>

<template>
  <div ref="root" class="pbox hearth" aria-label="도트 벽난로">
    <div class="hearth-crest" aria-hidden="true">
      <PixelSprite :rows="MOON_SPRITE" :palette="PIXEL_PALETTE" :scale="4" />
    </div>
    <div class="mantel"></div>
    <div class="hearth-column left"></div>
    <div class="hearth-column right"></div>
    <div ref="flame" class="fire" :class="{ ignite }" data-testid="flame">
      <PixelSprite :rows="FLAME_SPRITE" :palette="FIRE_PALETTE" :scale="8" :flip="flip" />
    </div>
    <div class="logs"></div>
    <i
      v-for="ember in embers"
      :key="ember.id"
      class="ember"
      :style="{ left: `calc(50% + ${ember.offset}px)`, '--dx': `${ember.dx}px` }"
    ></i>
  </div>
</template>

<style scoped>
.hearth {
  position: relative;
  overflow: hidden;
  padding: 0;
  height: 420px;
  margin: 22px auto 0;
  max-width: 850px;
  background-color: #69536d;
  background-image:
    repeating-linear-gradient(0deg, transparent 0 28px, #32263c 28px 32px),
    repeating-linear-gradient(
      90deg,
      #806b7e 0 44px,
      #a08793 44px 48px,
      #69536d 48px 92px,
      #36283f 92px 96px
    );
  border: 6px solid #1c142a;
  box-shadow:
    inset 0 0 0 6px #b69a9e,
    inset 0 -12px 0 #3d3047,
    6px 6px 0 #100b20;
}

.hearth::before {
  content: '';
  position: absolute;
  left: 21%;
  right: 21%;
  top: 26%;
  bottom: 0;
  z-index: 1;
  background: linear-gradient(#100d1b 0 70%, #281c2b 100%);
  border: 8px solid #d1ae8b;
  border-bottom: 0;
  clip-path: polygon(
    0 100%,
    0 25%,
    7% 25%,
    7% 15%,
    17% 15%,
    17% 7%,
    83% 7%,
    83% 15%,
    93% 15%,
    93% 25%,
    100% 25%,
    100% 100%
  );
}

.hearth::after {
  content: '';
  position: absolute;
  left: 27%;
  right: 27%;
  bottom: 4%;
  height: 52%;
  z-index: 1;
  pointer-events: none;
  background: radial-gradient(ellipse at 50% 100%, rgba(248, 148, 69, 0.3), transparent 68%);
}

.mantel {
  position: absolute;
  left: 5%;
  right: 5%;
  top: 17%;
  height: 28px;
  z-index: 3;
  background: #8e7584;
  border: 6px solid #2b2038;
  box-shadow:
    inset 0 5px 0 #d3b39f,
    0 10px 0 #4d3a52,
    0 15px 0 #bc987d;
}

.mantel::before,
.mantel::after {
  content: '✦';
  position: absolute;
  top: -56px;
  font: 30px var(--font);
  color: #eac781;
  text-shadow: 3px 3px 0 #3b2949;
}

.mantel::before {
  left: 18%;
}

.mantel::after {
  right: 18%;
}

.hearth-column {
  position: absolute;
  top: 25%;
  bottom: 0;
  width: 10%;
  z-index: 2;
  background: repeating-linear-gradient(
    0deg,
    #8b7284 0 22px,
    #4b394e 22px 26px,
    #ac9095 26px 48px,
    #4b394e 48px 52px
  );
  border-left: 6px solid #30233b;
  border-right: 6px solid #30233b;
  box-shadow:
    inset 6px 0 #d3b49d,
    inset -6px 0 #5b455c;
}

.hearth-column.left {
  left: 13%;
}

.hearth-column.right {
  right: 13%;
}

.hearth-crest {
  position: absolute;
  top: 3%;
  left: 50%;
  transform: translateX(-50%);
  z-index: 4;
  width: 76px;
  height: 56px;
  display: grid;
  place-items: center;
  background: #2b1e3b;
  border: 5px solid #c39a74;
  box-shadow: 4px 4px 0 #171024;
}

.fire {
  position: absolute;
  left: 50%;
  bottom: 26px;
  transform: translateX(-50%);
  z-index: 3;
  image-rendering: pixelated;
}

.fire.ignite {
  animation: fire-pulse 0.7s steps(3);
}

@keyframes fire-pulse {
  50% {
    transform: translateX(-50%) scale(1.12);
  }
}

.logs {
  position: absolute;
  left: 50%;
  bottom: 10px;
  transform: translateX(-50%);
  width: 150px;
  height: 18px;
  background: repeating-linear-gradient(
    90deg,
    #6b4e2e 0 17px,
    #875e35 17px 26px,
    #4a321f 26px 34px
  );
  border: 4px solid #130d20;
  z-index: 4;
}

.ember {
  position: absolute;
  bottom: 58px;
  width: 5px;
  height: 5px;
  background: #f6b45c;
  z-index: 5;
  animation: rise 1.6s steps(9) forwards;
}

@keyframes rise {
  to {
    transform: translate(var(--dx), -150px);
    opacity: 0;
  }
}

@media (max-width: 760px) {
  .hearth {
    height: 330px;
  }

  .hearth-column {
    width: 9%;
  }
}
</style>
