<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import HeroBuddy from '@/components/HeroBuddy.vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { useGuideNpc } from '@/composables/useGuideNpc'
import { useTypewriter } from '@/composables/useTypewriter'
import { BUBBLE_TAG_COLORS, GUIDE_WELCOME_LINE, OCCASIONS } from '@/constants/occasions'
import { PIXEL_PALETTE } from '@/constants/sprites'
import { useSessionStore } from '@/stores/session'

// 첫 화면의 안내 NPC 대화창. 상황을 고르면 대사를 보여 준 뒤 방울 진열장으로 안내합니다.
const router = useRouter()
const npc = useGuideNpc()
const session = useSessionStore()
const { text, say } = useTypewriter()
const selectedLabel = ref(null)
const keeper = ref(null)

function chooseOccasion(occasion) {
  selectedLabel.value = occasion.label
  say(occasion.line, () => {
    router.push({ name: 'bubble-showcase', query: { tag: occasion.tag } })
  })
}

/** 내 캐릭터가 일어나 옆에 오면 아침 인사를 합니다. 이미 상황을 골랐으면 그 안내를 끊지 않습니다. */
function greetMorning() {
  if (selectedLabel.value !== null || !session.me) return
  say(`${session.me.nickname} 님, 잘 주무셨어요? 오늘 꾼 꿈을 1층 접수처에서 들려주세요!`)
}

onMounted(() => {
  say(GUIDE_WELCOME_LINE)
})
</script>

<template>
  <div class="scene">
    <div class="scene-top">
      <div ref="keeper" class="keeper-sprite">
        <PixelSprite :rows="npc.rows" :palette="PIXEL_PALETTE" :scale="8" />
      </div>
      <HeroBuddy :keeper="keeper" @awake="greetMorning" />
    </div>
    <div class="dialog">
      <div class="who">꿈 안내인 {{ npc.name }} · 꿈백화점 MC</div>
      <div class="line" aria-live="polite" data-testid="guide-line">{{ text }}</div>
      <div class="menu">
        <button
          v-for="occasion in OCCASIONS"
          :key="occasion.label"
          type="button"
          :style="{ '--c': BUBBLE_TAG_COLORS[occasion.tag] }"
          :aria-pressed="selectedLabel === occasion.label"
          @click="chooseOccasion(occasion)"
        >
          {{ occasion.label }}
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.scene {
  position: relative;
  padding: 0;
  overflow: visible;
  align-self: center;
  justify-self: end;
  width: min(100%, 390px);
}

.scene-top {
  position: relative;
  height: 270px;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.keeper-sprite :deep(svg) {
  display: block;
}

.keeper-sprite {
  position: relative;
  z-index: 1;
  animation: idle 1.2s steps(2) infinite;
  filter: drop-shadow(5px 6px 0 #180f28);
}

.dialog {
  position: relative;
  width: 94%;
  margin: -2px auto 0;
  padding: 14px 16px 16px;
  min-height: 150px;
  border: 4px solid #cda876;
  background: rgba(22, 15, 45, 0.93);
  box-shadow: 5px 5px 0 #100b20;
}

.who {
  color: var(--gold);
  font-size: 12px;
}

.line {
  min-height: 50px;
  font-size: 15px;
}

.line::after {
  content: '▼';
  font-size: 10px;
  color: var(--gold);
  margin-left: 6px;
  animation: blink 1s steps(2) infinite;
}

.menu {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 4px 12px;
  margin-top: 8px;
}

.menu button {
  font: inherit;
  font-size: 13px;
  text-align: left;
  background: none;
  border: 0;
  color: var(--ink);
  cursor: pointer;
  padding: 3px 0 3px 16px;
  position: relative;
}

.menu button::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  margin-top: -5px;
  width: 8px;
  height: 8px;
  background: var(--c);
  outline: 2px solid var(--edge);
}

.menu button:hover,
.menu button[aria-pressed='true'] {
  color: var(--gold);
}

.menu button[aria-pressed='true']::after {
  content: '◀';
  color: var(--gold);
  margin-left: 4px;
  font-size: 10px;
}

@media (max-width: 760px) {
  .scene-top {
    height: 180px;
  }

  .menu {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
