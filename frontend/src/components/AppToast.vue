<script setup>
import { useToastStore } from '@/stores/toast'

const toast = useToastStore()
</script>

<template>
  <div class="toast" role="status" :hidden="!toast.message">{{ toast.message }}</div>
</template>

<style scoped>
.toast {
  position: fixed;
  left: 50%;
  bottom: 26px;
  transform: translateX(-50%);
  background: var(--gold);
  color: var(--edge);
  padding: 8px 16px;
  border: 3px solid var(--edge);
  box-shadow: 3px 3px 0 var(--edge);
  z-index: 90;
  max-width: calc(100% - 32px);
  text-align: center;
}
</style>
