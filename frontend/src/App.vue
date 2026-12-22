<script setup>
import { computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import AppFooter from '@/components/AppFooter.vue'
import AppHeader from '@/components/AppHeader.vue'
import AppToast from '@/components/AppToast.vue'
import AuthDialog from '@/components/AuthDialog.vue'
import AuthGate from '@/components/AuthGate.vue'
import NightSky from '@/components/NightSky.vue'
import { usePageZoom } from '@/composables/usePageZoom'
import { useSocialLoginResult } from '@/composables/useSocialLoginResult'
import { useSessionStore } from '@/stores/session'

usePageZoom()

const route = useRoute()
const session = useSessionStore()
const showSocialLoginResult = useSocialLoginResult()

// 로그인 여부를 아직 모르면(첫 응답 전) 잠금 화면이 깜빡이지 않게 아무것도 그리지 않습니다.
const needsLogin = computed(() => !!route.meta.requiresAuth && !session.isLoggedIn)

onMounted(() => {
  session.load().catch(() => {})
  showSocialLoginResult()
})
</script>

<template>
  <NightSky />
  <AppHeader />
  <main>
    <template v-if="needsLogin">
      <AuthGate v-if="session.loaded" />
    </template>
    <RouterView v-else />
  </main>
  <AppFooter />
  <AuthDialog />
  <AppToast />
</template>
