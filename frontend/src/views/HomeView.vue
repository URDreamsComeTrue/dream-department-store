<script setup>
import GuideNpcDialog from '@/components/GuideNpcDialog.vue'
import HeroSkyMap from '@/components/HeroSkyMap.vue'
import PhraseText from '@/components/PhraseText.vue'
import StoreRuleCards from '@/components/StoreRuleCards.vue'

const HERO_LEAD =
  '꿈을 기록하고, 좋은 기운은 간직하고, 무거운 밤은 내려놓는 작은 백화점입니다. 오늘의 꿈은 1층 접수처에서 들려주세요.'
</script>

<template>
  <section class="wrap hero">
    <HeroSkyMap />
    <div class="hero-copy">
      <div class="eyebrow">WELCOME TO THE DREAM DEPARTMENT STORE</div>
      <h1>별이 머무는 밤,<br />꿈백화점이 열려요</h1>
      <p class="lead"><PhraseText :text="HERO_LEAD" /></p>
      <div class="btns">
        <RouterLink class="pbtn" :to="{ name: 'dream-reception' }">오늘의 꿈 적기</RouterLink>
        <RouterLink class="pbtn ghost" :to="{ name: 'bubble-showcase' }">
          방울 진열장 구경하기
        </RouterLink>
      </div>
    </div>
    <GuideNpcDialog />
  </section>

  <section class="wrap rules-section">
    <StoreRuleCards />
  </section>
</template>

<style scoped>
.hero {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 32px;
  align-items: center;
  min-height: 680px;
  padding-top: 40px;
  isolation: isolate;
  overflow: hidden;
  background: linear-gradient(#11132b 0 35%, #302b57 70%, #4b3a67);
}

.hero > :not(.hero-sky-map) {
  position: relative;
  z-index: 2;
}

.hero-copy {
  align-self: center;
  padding: 16px 14px;
  background: linear-gradient(
    90deg,
    rgba(16, 13, 35, 0.78),
    rgba(16, 13, 35, 0.36) 85%,
    transparent
  );
}

.hero .lead {
  max-width: 430px;
  color: #e5d8f8;
  text-shadow: 2px 2px 0 #15112b;
}

.rules-section {
  padding-top: 24px;
}

@media (max-width: 760px) {
  .hero {
    grid-template-columns: 1fr;
    min-height: 700px;
  }
}
</style>
