<script setup>
import { ref } from 'vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { useInterval } from '@/composables/useInterval'
import { useTimers } from '@/composables/useTimers'
import { FIRE_PALETTE, FLAME_SPRITE } from '@/constants/sprites'

// 꿈 벽난로 그림. 불꽃은 260ms마다 좌우로 뒤집혀 일렁입니다. 캐릭터는 slot으로 벽난로 앞에 세웁니다.
const FLICKER_MS = 260
const IGNITE_MS = 700
const MOBILE_WIDTH = 760

const flip = ref(false)
const ignite = ref(false)
const flame = ref(null)
const root = ref(null)
const leftColumn = ref(null)
const flameScale = window.innerWidth <= MOBILE_WIDTH ? 6 : 14

const timers = useTimers()
useInterval(() => {
  flip.value = !flip.value
}, FLICKER_MS)

/** 쪽지에 불이 붙을 때 불꽃이 화르륵 커집니다. */
function blaze() {
  ignite.value = true
  timers.later(() => {
    ignite.value = false
  }, IGNITE_MS)
}

/** 쪽지를 던지기 전에 벽난로를 화면 가운데로 데려옵니다. */
function bringIntoView() {
  root.value?.scrollIntoView?.({ block: 'center', behavior: 'instant' })
}

defineExpose({
  blaze,
  bringIntoView,
  rect: () => root.value?.getBoundingClientRect() ?? null,
  flameRect: () => flame.value?.getBoundingClientRect() ?? null,
  /** 캐릭터가 다가가 서는 왼쪽 기둥 */
  columnRect: () => leftColumn.value?.getBoundingClientRect() ?? null,
})
</script>

<template>
  <div ref="root" class="hearth" role="img" aria-label="도트 벽난로">
    <div class="surround"></div>
    <div class="keystone"></div>
    <div class="floor"></div>
    <div class="sign" aria-hidden="true">DREAM DEPARTMENT STORE</div>
    <div class="mantel"></div>
    <div ref="leftColumn" class="hearth-column left"></div>
    <div class="hearth-column right"></div>
    <div ref="flame" class="fire" :class="{ ignite }" data-testid="flame">
      <PixelSprite :rows="FLAME_SPRITE" :palette="FIRE_PALETTE" :scale="flameScale" :flip="flip" />
    </div>
    <div class="logs"></div>
    <slot></slot>
  </div>
</template>

<style scoped>
.hearth {
  --outline: #2a1720;

  position: relative;
  width: 100%;
  max-width: 850px;
  aspect-ratio: 850 / 470;
  margin: 18px auto 0;
}

/* 벽돌 굴뚝 */
.surround {
  position: absolute;
  inset: 3.4% 7.65% 12.1%;
  background-color: #8a4a3c;
  background-image:
    repeating-linear-gradient(0deg, transparent 0 28px, #4a2626 28px 34px),
    repeating-linear-gradient(
      90deg,
      #8f4e3f 0 56px,
      #4a2626 56px 62px,
      #9c5a47 62px 118px,
      #4a2626 118px 124px
    );
  border: 8px solid var(--outline);
  box-shadow:
    inset 8px 0 0 rgb(255 214 170 / 18%),
    inset -8px 0 0 rgb(0 0 0 / 25%),
    8px 8px 0 rgb(10 6 18 / 55%);
}

/* 불이 타는 안쪽 */
.hearth::before {
  content: '';
  position: absolute;
  inset: 28.6% 26% 12.1%;
  z-index: 1;
  background-color: #2a1514;
  background-image:
    linear-gradient(
      to bottom,
      rgb(10 4 8 / 85%) 0%,
      rgb(10 4 8 / 35%) 55%,
      rgb(255 140 60 / 12%) 100%
    ),
    repeating-linear-gradient(0deg, transparent 0 20px, #1a0c0c 20px 24px),
    repeating-linear-gradient(
      90deg,
      #4a2420 0 36px,
      #1a0c0c 36px 40px,
      #55291f 40px 76px,
      #1a0c0c 76px 80px
    );
  border: 14px solid #d6c2a8;
  border-bottom: 0;
  box-shadow: inset 0 0 0 5px #7b6a5c;
  clip-path: polygon(
    0 100%,
    0 14%,
    4% 14%,
    4% 7%,
    12% 7%,
    12% 2%,
    24% 2%,
    24% 0,
    76% 0,
    76% 2%,
    88% 2%,
    88% 7%,
    96% 7%,
    96% 14%,
    100% 14%,
    100% 100%
  );
}

/* 불빛 */
.hearth::after {
  content: '';
  position: absolute;
  inset: 30% 10% 0;
  z-index: 1;
  pointer-events: none;
  background: radial-gradient(
    ellipse at 50% 86%,
    rgb(255 150 70 / 42%),
    rgb(255 120 50 / 12%) 45%,
    transparent 70%
  );
}

.keystone {
  position: absolute;
  left: 50%;
  top: calc(28.6% - 18px);
  z-index: 3;
  width: 48px;
  height: 34px;
  transform: translateX(-50%);
  background: #e4d2b8;
  border: 6px solid var(--outline);
  box-shadow: inset 0 -6px 0 #a8927c;
}

.floor {
  position: absolute;
  left: 2%;
  right: 2%;
  bottom: 0;
  z-index: 2;
  height: 12.1%;
  background: repeating-linear-gradient(90deg, #7d7280 0 78px, #4a404f 78px 84px);
  border: 7px solid var(--outline);
  border-bottom: 0;
  box-shadow: inset 0 7px 0 #a69aa8;
}

.mantel {
  position: absolute;
  left: 2%;
  right: 2%;
  top: 0.8%;
  z-index: 3;
  height: 31px;
  background: #7a4a2c;
  border: 7px solid var(--outline);
  box-shadow:
    inset 0 7px 0 #b07a4c,
    inset 0 -6px 0 #5a341f,
    0 11px 0 #3d2416;
}

.hearth-column {
  position: absolute;
  top: 28.6%;
  bottom: 12.1%;
  z-index: 2;
  width: 7.06%;
  background: repeating-linear-gradient(0deg, #d6c2a8 0 36px, #a8927c 36px 42px);
  border: solid var(--outline);
  border-width: 0 7px;
  box-shadow:
    inset 7px 0 #efe1cc,
    inset -7px 0 #8f7a66;
}

.hearth-column.left {
  left: 18.94%;
}

.hearth-column.right {
  right: 18.94%;
}

/* 나무 간판 */
.sign {
  position: absolute;
  left: 50%;
  top: 11.5%;
  z-index: 3;
  padding: 12px 26px 13px;
  transform: translateX(-50%);
  white-space: nowrap;
  font-weight: 700;
  font-size: 24px;
  line-height: 1;
  letter-spacing: 2px;
  color: #fbe7b4;
  text-shadow: 3px 3px 0 var(--outline);
  background: #7a4a2c;
  border: 6px solid var(--outline);
  box-shadow:
    inset 0 6px 0 #a8703f,
    inset 0 -6px 0 #563220,
    inset 6px 0 0 #8e5833,
    inset -6px 0 0 #643c24,
    6px 6px 0 rgb(20 8 12 / 55%);
}

.sign::before,
.sign::after {
  content: '';
  position: absolute;
  top: 50%;
  width: 6px;
  height: 6px;
  margin-top: -3px;
  background: #d9c38f;
  box-shadow: 2px 2px 0 var(--outline);
}

.sign::before {
  left: 10px;
}

.sign::after {
  right: 10px;
}

.fire {
  position: absolute;
  left: 50%;
  bottom: calc(12.1% + 14px);
  z-index: 3;
  transform: translateX(-50%);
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
  bottom: calc(12.1% + 8px);
  z-index: 4;
  width: 200px;
  height: 18px;
  transform: translateX(-50%);
  background: repeating-linear-gradient(
    90deg,
    #6b4e2e 0 17px,
    #875e35 17px 26px,
    #4a321f 26px 34px
  );
  border: 4px solid #130d20;
}

/* 쇠 받침대 */
.logs::after {
  content: '';
  position: absolute;
  left: -14px;
  right: -14px;
  bottom: -10px;
  height: 6px;
  background: #2a2630;
  border: 2px solid #0f0c14;
  box-shadow:
    12px 4px 0 -1px #2a2630,
    -12px 4px 0 -1px #2a2630;
}

@media (max-width: 760px) {
  .surround {
    border-width: 4px;
  }

  .hearth::before {
    border-width: 7px;
    border-bottom: 0;
  }

  .keystone {
    top: calc(28.6% - 9px);
    width: 24px;
    height: 17px;
    border-width: 3px;
  }

  .floor {
    border-width: 4px;
    border-bottom: 0;
    box-shadow: inset 0 3px 0 #a69aa8;
  }

  .mantel {
    height: 12px;
    border-width: 4px;
    box-shadow:
      inset 0 3px 0 #b07a4c,
      0 5px 0 #3d2416;
  }

  .hearth-column {
    width: 9%;
    border-width: 0 4px;
    box-shadow:
      inset 3px 0 #efe1cc,
      inset -3px 0 #8f7a66;
  }

  .sign {
    top: 9.5%;
    padding: 5px 14px 6px;
    font-size: 12px;
    letter-spacing: 1px;
    text-shadow: 2px 2px 0 var(--outline);
    border-width: 3px;
    box-shadow:
      inset 0 3px 0 #a8703f,
      inset 0 -3px 0 #563220,
      3px 3px 0 rgb(20 8 12 / 55%);
  }

  .sign::before,
  .sign::after {
    width: 3px;
    height: 3px;
    margin-top: -1.5px;
  }

  .sign::before {
    left: 5px;
  }

  .sign::after {
    right: 5px;
  }

  .logs {
    bottom: calc(12.1% + 5px);
    width: 110px;
    height: 12px;
  }
}
</style>
