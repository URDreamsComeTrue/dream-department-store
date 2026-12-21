<script setup>
import { useAuthDialogStore } from '@/stores/authDialog'

// 로그인해야 열리는 화면(마이페이지, 별빛 수첩)에 비로그인으로 들어오면 보여 주는 잠금 화면입니다. (F02)
const dialog = useAuthDialogStore()
</script>

<template>
  <section class="wrap auth-gate">
    <div class="pbox gate-card" role="region" aria-labelledby="gate-title">
      <div class="gate-icon" aria-hidden="true">✦ 🔒 ✦</div>
      <h2 id="gate-title">로그인 후 이용할 수 있어요</h2>
      <p>
        마이페이지와 별빛 수첩은 내 꿈과 별빛을 보관하는 곳이라, 꿈백화점에 입장한 뒤 열 수 있어요.
      </p>
      <div class="btns">
        <button class="pbtn" type="button" @click="dialog.open('login')">로그인</button>
        <button class="pbtn ghost" type="button" @click="dialog.open('signup')">회원가입</button>
        <RouterLink class="pbtn ghost" :to="{ name: 'home' }">첫 화면으로</RouterLink>
      </div>
    </div>
  </section>
</template>

<style scoped>
.auth-gate {
  display: grid;
  place-items: center;
  min-height: 60vh;
}

.gate-card {
  width: min(100%, 440px);
  padding: 24px;
  text-align: center;
  border-color: var(--gold-lo);
  box-shadow: 8px 8px 0 var(--edge);
}

.gate-icon {
  font-size: 32px;
  line-height: 1;
  color: var(--gold);
}

h2 {
  margin: 8px 0;
}

.btns {
  justify-content: center;
}
</style>
