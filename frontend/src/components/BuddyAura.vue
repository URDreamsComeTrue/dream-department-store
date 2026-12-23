<script setup>
import { computed } from 'vue'
import { auraSymbols } from '@/constants/avatar'

/*
 * 돌아다니는 내 캐릭터가 두르는 꿈 기운: 몸 뒤에서 번지는 빛과 둘레에 뜨는 기호.
 * 마이페이지 무대(ProfileStage)와 같은 색과 기호를 쓰고, 색(--effect)은 BuddyCharacter가 넘겨 줍니다.
 * 몸 크기를 기준으로 자리를 잡아서 캐릭터가 걷거나 떨어져도 그대로 따라다닙니다.
 */
const props = defineProps({
  /** 적용 중인 기운 */
  tag: { type: String, required: true },
  /** 캐릭터 도트 한 칸 크기(px) */
  scale: { type: Number, required: true },
})

const SYMBOL_COUNT = 4

const aura = computed(() => auraSymbols(props.tag, SYMBOL_COUNT))
</script>

<template>
  <div
    class="buddy-aura"
    :data-effect="tag"
    :style="{ '--dot': `${scale}px`, '--size': aura.size }"
    data-testid="buddy-aura"
  >
    <i class="aura-light"></i>
    <span
      v-for="(symbol, index) in aura.symbols"
      :key="index"
      :class="['aura-mark', `m${index + 1}`]"
      >{{ symbol }}</span
    >
  </div>
</template>

<style scoped>
.buddy-aura {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

/* 몸 뒤에서 은은하게 번지는 빛 */
.aura-light {
  position: absolute;
  inset: calc(var(--dot) * -9);
  background: radial-gradient(closest-side, var(--effect), transparent);
  opacity: 0.45;
  animation: aura-breathe 1.6s steps(4) infinite alternate;
}

.aura-mark {
  position: absolute;
  font-size: calc(var(--dot) * 3.4 * var(--size));
  line-height: 1;
  color: var(--effect);
  text-shadow: 0 0 6px var(--effect);
  animation: mark-float 1.3s steps(3) infinite alternate;
}

[data-effect='새출발'] .aura-mark {
  animation: mark-rise 2.5s steps(8) infinite;
}

[data-effect='인연'] .aura-mark {
  animation-name: mark-beat;
}

[data-effect='풍요'] .aura-mark {
  animation: mark-spin 2s steps(6) infinite;
}

[data-effect='건강'] .aura-mark {
  animation: mark-leaf 2.5s steps(6) infinite alternate;
}

[data-effect='태몽'] .aura-mark {
  animation: mark-moon 2.8s steps(5) infinite alternate;
}

/* 기호가 한꺼번에 움직이지 않게 엇갈립니다. 위의 animation 뒤에 와야 지연 시간이 덮이지 않습니다. */
.aura-mark.m1 {
  right: calc(100% + var(--dot) * 0.5);
  top: 12%;
}

.aura-mark.m2 {
  left: calc(100% + var(--dot) * 0.5);
  top: 2%;
  animation-delay: 0.3s;
}

.aura-mark.m3 {
  right: calc(100% + var(--dot) * 1.5);
  top: 58%;
  animation-delay: 0.6s;
}

.aura-mark.m4 {
  left: calc(100% + var(--dot) * 1.5);
  top: 50%;
  animation-delay: 0.9s;
}

@keyframes aura-breathe {
  to {
    opacity: 0.7;
  }
}

@keyframes mark-float {
  to {
    transform: translateY(-5px) scale(1.2);
    opacity: 0.5;
  }
}

@keyframes mark-rise {
  to {
    transform: translateY(-16px);
    opacity: 0;
  }
}

@keyframes mark-beat {
  to {
    transform: scale(1.4);
    opacity: 0.5;
  }
}

@keyframes mark-spin {
  to {
    transform: rotate(360deg);
  }
}

@keyframes mark-leaf {
  to {
    transform: translate(5px, -10px) rotate(45deg);
    opacity: 0.5;
  }
}

@keyframes mark-moon {
  to {
    transform: translateY(-6px);
    opacity: 0.25;
  }
}

@media (prefers-reduced-motion: reduce) {
  .aura-light,
  .aura-mark {
    animation: none !important;
  }
}
</style>
