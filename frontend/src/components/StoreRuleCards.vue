<script setup>
import PhraseText from '@/components/PhraseText.vue'

const RULES = [
  { title: '대가는 치릅니다', body: '공짜로 받은 꿈은 효력이 없대요. 작은 꿈값이라도 꼭 건네요.' },
  {
    title: '내용은 말하지 않아요',
    body: '무엇을 위한 꿈인지만 알려요. 이야기는 데려간 한 사람만 열어요.',
  },
  {
    title: '좋은 마음으로 주고받아요',
    body: '겨루지 않아요. 꿈값은 모두 같고, 마음이 간 사람이 데려가요.',
  },
]
</script>

<template>
  <div class="rules">
    <div v-for="rule in RULES" :key="rule.title" class="pbox rule">
      <b>{{ rule.title }}</b>
      <p><PhraseText :text="rule.body" /></p>
    </div>
  </div>
</template>

<style scoped>
.rules {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.rule {
  padding: 16px;
}

.rule b {
  font-family: var(--font-big);
  font-weight: 400;
  color: var(--gold);
  font-size: 16px;
  display: block;
  margin-bottom: 4px;
}

.rule p {
  margin: 0;
  font-size: 13px;
  color: var(--muted);
}

@media (max-width: 760px) {
  .rules {
    grid-template-columns: 1fr;
  }
}
</style>
