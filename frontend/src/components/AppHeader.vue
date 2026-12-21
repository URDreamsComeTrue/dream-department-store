<script setup>
import { nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import DreamFlask from '@/components/DreamFlask.vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { MOON_SPRITE, PIXEL_PALETTE, STAR_SPRITE } from '@/constants/sprites'
import { useAuthDialogStore } from '@/stores/authDialog'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'

const NAV_ITEMS = [
  { name: 'dream-reception', label: '오늘의 꿈' },
  { name: 'bubble-showcase', label: '방울 진열장' },
  { name: 'fireplace', label: '꿈 벽난로' },
  { name: 'auction', label: '특별관' },
]

const session = useSessionStore()
const authDialog = useAuthDialogStore()
const toast = useToastStore()
const route = useRoute()
const router = useRouter()

const menuOpen = ref(false)
const menuRoot = ref(null)
const walletBump = ref(false)

function closeMenu() {
  menuOpen.value = false
}

function onDocumentClick(event) {
  if (menuOpen.value && menuRoot.value && !menuRoot.value.contains(event.target)) {
    closeMenu()
  }
}

function onKeydown(event) {
  if (event.key === 'Escape') {
    closeMenu()
  }
}

async function logout() {
  closeMenu()
  await session.logout()
  toast.show('로그아웃했어요')
  router.push({ name: 'home' })
}

// 잔액이 바뀌면 별빛 칸이 한 번 통통 튑니다.
watch(
  () => session.me?.balance,
  async (next, prev) => {
    if (prev === undefined || next === undefined || next === prev) return
    walletBump.value = false
    await nextTick()
    walletBump.value = true
  },
)

watch(() => route.fullPath, closeMenu)

onMounted(() => {
  document.addEventListener('click', onDocumentClick)
  document.addEventListener('keydown', onKeydown)
})

onUnmounted(() => {
  document.removeEventListener('click', onDocumentClick)
  document.removeEventListener('keydown', onKeydown)
})
</script>

<template>
  <header class="app-header">
    <div class="bar">
      <RouterLink class="logo" :to="{ name: 'home' }" aria-label="꿈백화점 첫 화면으로">
        <PixelSprite :rows="MOON_SPRITE" :palette="PIXEL_PALETTE" :scale="3" />
        <span>꿈백화점<small>DREAM DEPARTMENT STORE</small></span>
      </RouterLink>
      <nav aria-label="페이지 이동">
        <RouterLink
          v-for="item in NAV_ITEMS"
          :key="item.name"
          :to="{ name: item.name }"
          active-class="active"
        >
          {{ item.label }}
        </RouterLink>
      </nav>
      <div class="hdr-tools">
        <template v-if="session.isLoggedIn">
          <RouterLink
            class="mini-flask"
            :to="{ name: 'my-page' }"
            :title="`내 꿈병 ${session.me.flask?.length ?? 0}방울 · 마이페이지에서 보기`"
            :aria-label="`내 꿈병 ${session.me.flask?.length ?? 0}방울, 마이페이지로 이동`"
            data-testid="mini-flask"
          >
            <DreamFlask :tags="session.me.flask ?? []" :scale="1.8" />
          </RouterLink>
          <RouterLink
            class="wallet"
            :class="{ bump: walletBump }"
            :to="{ name: 'starlight-book' }"
            :title="
              session.me.checkedInToday
                ? '별빛 수첩 열기'
                : '오늘 아직 출석하지 않았어요 · 별빛 수첩 열기'
            "
            data-testid="wallet"
            @animationend="walletBump = false"
          >
            <PixelSprite :rows="STAR_SPRITE" :palette="PIXEL_PALETTE" :scale="3" />
            <span>{{ session.me.balance.toLocaleString() }} 별빛</span>
            <i v-if="!session.me.checkedInToday" class="dot" aria-label="오늘 출석 전"></i>
          </RouterLink>
          <div ref="menuRoot" class="profile-menu">
            <button
              class="profile-btn"
              type="button"
              aria-haspopup="true"
              :aria-expanded="menuOpen"
              aria-controls="profile-drop"
              aria-label="내 계정 메뉴"
              @click="menuOpen = !menuOpen"
            >
              <span class="account-name">{{ session.me.nickname }} 님</span>
              <span class="pb-short" aria-hidden="true">MY</span>
              <span aria-hidden="true">▾</span>
              <i v-if="session.me.hasSellerNews" class="dot" aria-label="새 소식"></i>
            </button>
            <div v-if="menuOpen" id="profile-drop" class="profile-drop pbox">
              <RouterLink :to="{ name: 'my-page' }">
                마이페이지 <i v-if="session.me.hasSellerNews" class="inline-dot"></i>
              </RouterLink>
              <RouterLink :to="{ name: 'starlight-book' }">별빛 수첩</RouterLink>
              <button type="button" @click="logout">로그아웃</button>
            </div>
          </div>
        </template>
        <button v-else class="pbtn ghost login-btn" type="button" @click="authDialog.open('login')">
          로그인
        </button>
      </div>
    </div>
  </header>
</template>

<style scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: 20;
  background: var(--bg2);
  border-bottom: var(--px) solid var(--edge);
  box-shadow: 0 var(--px) 0 rgba(0, 0, 0, 0.25);
}

.bar {
  max-width: 1280px;
  margin: 0 auto;
  padding: 10px 20px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px 16px;
}

.logo,
.logo span,
nav a {
  white-space: nowrap;
  flex-shrink: 0;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--gold);
  text-decoration: none;
  font-family: var(--font-big);
  font-size: 20px;
}

.logo small {
  display: block;
  font-family: 'Galmuri7', monospace;
  font-size: 8px;
  letter-spacing: 0.2em;
  color: var(--muted);
}

nav {
  display: flex;
  gap: 18px;
  margin-left: auto;
}

nav a {
  color: var(--muted);
  text-decoration: none;
}

nav a:hover {
  color: var(--gold);
}

nav a:hover::before {
  content: '▶ ';
}

nav a.active {
  color: var(--gold);
  text-decoration: underline;
  text-underline-offset: 7px;
}

.hdr-tools {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-left: 12px;
}

.login-btn {
  padding: 7px 14px;
  font-size: 13px;
}

.mini-flask {
  display: flex;
  align-items: center;
  margin-right: 6px;
}

.wallet {
  position: relative;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  color: var(--gold);
  background: var(--edge);
  border: 3px solid var(--gold-lo);
  white-space: nowrap;
  text-decoration: none;
}

.wallet.bump {
  animation: bump 0.3s steps(2);
}

@keyframes bump {
  50% {
    transform: translateY(-4px);
  }
}

.dot {
  position: absolute;
  top: -6px;
  right: -6px;
  width: 11px;
  height: 11px;
  background: #ff7a8a;
  border: 2px solid var(--edge);
}

.profile-menu {
  position: relative;
}

.profile-btn {
  position: relative;
  font: inherit;
  font-size: 13px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 10px;
  color: var(--gold);
  background: var(--box);
  border: 3px solid var(--edge);
  box-shadow: 2px 2px 0 var(--edge);
  white-space: nowrap;
}

.account-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.pb-short {
  display: none;
}

.profile-drop {
  position: absolute;
  right: 0;
  top: calc(100% + 8px);
  min-width: 170px;
  display: grid;
  padding: 6px;
  z-index: 30;
}

.profile-drop a,
.profile-drop button {
  font: inherit;
  font-size: 13px;
  text-align: left;
  padding: 9px 12px;
  color: var(--ink);
  background: none;
  border: 0;
  text-decoration: none;
  cursor: pointer;
  white-space: nowrap;
}

.profile-drop a:hover,
.profile-drop button:hover,
.profile-drop a:focus-visible,
.profile-drop button:focus-visible {
  background: var(--box-hi);
  color: var(--gold);
}

@media (max-width: 1000px) {
  nav {
    order: 3;
    width: 100%;
    justify-content: center;
    margin-left: 0;
    padding-top: 8px;
    border-top: 2px solid var(--box-hi);
  }

  .hdr-tools {
    margin-left: auto;
  }
}

@media (max-width: 760px) {
  nav {
    gap: 5px;
    overflow-x: auto;
    justify-content: flex-start;
  }

  nav a {
    font-size: 11px;
    padding: 2px 5px;
  }

  .hdr-tools {
    gap: 8px;
  }

  .account-name {
    max-width: 70px;
  }
}

@media (max-width: 520px) {
  .bar {
    padding: 8px 12px;
    gap: 8px;
  }

  .logo {
    font-size: 16px;
    gap: 6px;
  }

  .logo small {
    display: none;
  }

  .hdr-tools {
    gap: 6px;
  }

  .wallet {
    padding: 3px 7px;
    font-size: 12px;
  }

  .profile-btn {
    padding: 5px 8px;
    font-size: 12px;
  }

  .account-name {
    display: none;
  }

  .pb-short {
    display: inline;
  }
}
</style>
