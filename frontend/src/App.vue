<script setup>
import AppFooter from '@/components/AppFooter.vue'
import AppHeader from '@/components/AppHeader.vue'
import NightSky from '@/components/NightSky.vue'
import { usePageZoom } from '@/composables/usePageZoom'

usePageZoom()
</script>

<template>
  <NightSky />
  <AppHeader />
  <main>
    <RouterView />
  </main>
  <AppFooter />
</template>
