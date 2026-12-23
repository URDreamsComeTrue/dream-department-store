<script setup>
import { computed } from 'vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { auraColor, auraSymbols } from '@/constants/avatar'
import { accessorySprite, avatarSprite } from '@/utils/avatarSprite'
import { backgroundDots } from '@/utils/constellationShape'

/*
 * 마이페이지 왼쪽 캐릭터 무대.
 * 꿈 효과가 적용 중이면 기운 색의 빛과 기호가 나타납니다.
 */
const props = defineProps({
  /** 꾸미기 값 (GET /me/profile) */
  profile: { type: Object, required: true },
  /** 적용 중인 효과의 기운. 없으면 빈 문자열 */
  effectTag: { type: String, default: '' },
})

const BACKDROP_DOTS = backgroundDots(65, 260, 340, 11)

const sprite = computed(() => avatarSprite(props.profile))
const accessory = computed(() => accessorySprite(props.profile, sprite.value.palette))
const aura = computed(() => auraSymbols(props.effectTag))
const auraStyle = computed(() => {
  if (!props.effectTag) return undefined
  const { main, deep } = auraColor(props.effectTag)
  return { '--effect': main, '--effect-bg': deep, '--symbol-size': aura.value.size }
})
</script>

<template>
  <div
    class="profile-stage"
    :class="{ aura: !!effectTag }"
    :data-effect="effectTag || undefined"
    :style="auraStyle"
    data-testid="profile-stage"
  >
    <svg class="stage-stars px" viewBox="0 0 260 340" aria-hidden="true">
      <rect
        v-for="([x, y], index) in BACKDROP_DOTS"
        :key="index"
        :x="x"
        :y="y"
        width="2"
        height="2"
        fill="#fff4cf"
        opacity="0.55"
      />
    </svg>
    <div class="aura-rays"></div>
    <div class="avatar">
      <PixelSprite :rows="sprite.rows" :palette="sprite.palette" :scale="13" />
    </div>
    <div v-if="accessory" class="avatar-accessory">
      <PixelSprite :rows="accessory.rows" :palette="accessory.palette" :scale="8" />
    </div>
    <span
      v-for="(symbol, index) in aura.symbols"
      :key="index"
      class="aura-star"
      :class="`a${index + 1}`"
      aria-hidden="true"
      >{{ symbol }}</span
    >
  </div>
</template>

<style scoped>
.profile-stage {
  height: 440px;
  width: 100%;
  position: relative;
  display: grid;
  place-items: center;
  background: radial-gradient(circle at 50% 25%, #35356c, #111529 70%);
  border: 3px solid var(--edge);
  overflow: hidden;
}

.profile-stage.aura {
  background: radial-gradient(circle at 50% 58%, var(--effect-bg) 0%, #30245a 48%, #14142e 100%);
  box-shadow:
    0 0 0 4px var(--effect),
    0 0 22px var(--effect),
    inset 0 0 34px var(--effect);
}

.stage-stars {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  z-index: 2;
  pointer-events: none;
  filter: drop-shadow(0 0 3px #ffe9a9);
}

.avatar {
  position: relative;
  z-index: 3;
  filter: drop-shadow(6px 6px 0 #140d2c);
}

.aura .avatar {
  filter: drop-shadow(0 0 10px #fffbd1) drop-shadow(0 0 30px #ffe275) drop-shadow(0 0 56px #ffdf64);
  animation: saint-rise 1.5s steps(3) infinite alternate;
}

.avatar-accessory {
  position: absolute;
  z-index: 5;
  top: 75px;
  left: 50%;
  transform: translateX(-50%);
  pointer-events: none;
}

.aura .avatar-accessory {
  filter: drop-shadow(0 0 9px #fff9be);
}

.aura-rays {
  display: none;
  position: absolute;
  z-index: 0;
  inset: -30%;
  opacity: 0.2;
  background: repeating-conic-gradient(
    from 0deg at center,
    #fff6b680 0deg 7deg,
    transparent 8deg 22deg
  );
  animation: holy-turn 16s steps(24) infinite;
}

.aura .aura-rays {
  display: block;
}

.aura-star {
  position: absolute;
  z-index: 4;
  display: none;
  font-size: calc(26px * var(--symbol-size, 1));
  color: var(--effect);
  text-shadow: 0 0 12px var(--effect);
  animation: aura-float 1.3s steps(3) infinite alternate;
}

.aura .aura-star {
  display: block;
}

.aura[data-effect='새출발'] .aura-star {
  animation: effect-rise 2.5s steps(8) infinite;
}

.aura[data-effect='인연'] .aura-star {
  animation: effect-heart 1.3s steps(3) infinite alternate;
}

.aura[data-effect='풍요'] .aura-star {
  animation: effect-spin 2s steps(6) infinite;
}

.aura[data-effect='건강'] .aura-star {
  animation: effect-leaf 2.5s steps(6) infinite alternate;
}

.aura[data-effect='태몽'] .aura-star {
  animation: effect-moon 2.8s steps(5) infinite alternate;
}

.a1 {
  left: 16%;
  top: 17%;
}

.a2 {
  right: 18%;
  top: 22%;
  animation-delay: 0.3s;
}

.a3 {
  left: 22%;
  bottom: 20%;
  animation-delay: 0.6s;
}

.a4 {
  right: 16%;
  bottom: 16%;
  animation-delay: 0.9s;
}

.a5 {
  left: 7%;
  top: 48%;
  animation-delay: 0.4s;
}

.a6 {
  right: 6%;
  top: 55%;
  animation-delay: 0.8s;
}

@keyframes holy-turn {
  to {
    transform: rotate(360deg);
  }
}

@keyframes saint-rise {
  to {
    transform: translateY(-10px);
  }
}

@keyframes aura-float {
  to {
    transform: translateY(-12px) scale(1.2);
    opacity: 0.5;
  }
}

@keyframes effect-rise {
  to {
    transform: translateY(-42px);
    opacity: 0;
  }
}

@keyframes effect-heart {
  to {
    transform: scale(1.5);
    opacity: 0.5;
  }
}

@keyframes effect-spin {
  to {
    transform: rotate(360deg) scale(1.3);
  }
}

@keyframes effect-leaf {
  to {
    transform: translate(15px, -25px) rotate(45deg);
    opacity: 0.5;
  }
}

@keyframes effect-moon {
  to {
    transform: translateY(-15px);
    opacity: 0.25;
  }
}
</style>
