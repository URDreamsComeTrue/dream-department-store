<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

// 아직 만들지 않은 화면에 임시로 보여 주는 안내 화면입니다. 화면을 만들면 라우터에서 교체합니다.
const route = useRoute()
const title = computed(() => route.meta.title ?? '준비 중인 화면')
</script>

<template>
  <section class="wrap coming-soon">
    <div class="eyebrow">COMING SOON · 준비 중</div>
    <h2>{{ title }}</h2>
    <p class="lead">이 층은 아직 공사 중이에요. 곧 문을 열게요.</p>
    <div class="btns">
      <RouterLink class="pbtn ghost" :to="{ name: 'home' }">첫 화면으로</RouterLink>
    </div>
  </section>
</template>
