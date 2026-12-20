<script setup>
import PixelSprite from '@/components/PixelSprite.vue'
import { MOON_SPRITE, PIXEL_PALETTE } from '@/constants/sprites'

const NAV_ITEMS = [
  { name: 'dream-reception', label: '오늘의 꿈' },
  { name: 'bubble-showcase', label: '방울 진열장' },
  { name: 'fireplace', label: '꿈 벽난로' },
  { name: 'auction', label: '특별관' },
]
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
        <RouterLink class="pbtn ghost login-btn" :to="{ name: 'login' }">로그인</RouterLink>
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
}
</style>
