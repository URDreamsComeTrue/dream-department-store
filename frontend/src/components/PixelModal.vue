<script setup>
import { nextTick, onUnmounted, ref, watch } from 'vue'

/*
 * 화면 가운데 뜨는 픽셀 창입니다. 바깥을 누르거나 Esc를 누르면 닫힙니다.
 * busy가 true인 동안(결제 중, 연출 중)에는 닫히지 않습니다.
 * Esc 리스너는 창이 열려 있을 때만 붙이고, 닫히거나 화면이 사라지면 뗍니다.
 */
const props = defineProps({
  open: { type: Boolean, default: false },
  busy: { type: Boolean, default: false },
  label: { type: String, default: '꿈 창' },
  variant: { type: String, default: 'default' },
})
const emit = defineEmits(['close'])

const sheet = ref(null)

function requestClose() {
  if (!props.busy) {
    emit('close')
  }
}

function onKeydown(event) {
  if (event.key === 'Escape') {
    requestClose()
  }
}

watch(
  () => props.open,
  async (open) => {
    if (open) {
      document.addEventListener('keydown', onKeydown)
      await nextTick()
      sheet.value?.focus()
    } else {
      document.removeEventListener('keydown', onKeydown)
    }
  },
  { immediate: true },
)

onUnmounted(() => {
  document.removeEventListener('keydown', onKeydown)
})
</script>

<template>
  <Teleport to="body">
    <div
      v-if="open"
      class="overlay"
      :class="`overlay-${variant}`"
      role="dialog"
      aria-modal="true"
      :aria-label="label"
      @click.self="requestClose"
    >
      <div ref="sheet" class="pbox sheet" tabindex="-1">
        <button v-if="!busy" class="close" type="button" aria-label="닫기" @click="requestClose">
          ×
        </button>
        <slot />
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.overlay {
  position: fixed;
  inset: 0;
  z-index: 50;
  background: rgba(8, 6, 18, 0.82);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
}

.sheet {
  width: 100%;
  max-width: 480px;
  max-height: calc(var(--vh, 1vh) * 92);
  overflow: auto;
  padding: 22px;
  position: relative;
  outline: none;
}

.overlay-auth {
  z-index: 80;
  background: rgba(9, 7, 22, 0.78);
}

.overlay-auth .sheet {
  max-width: 440px;
  padding: 25px;
  border-color: var(--gold-lo);
}

.close {
  position: absolute;
  top: 8px;
  right: 10px;
  background: none;
  border: 0;
  color: var(--muted);
  font: inherit;
  font-size: 18px;
  cursor: pointer;
  z-index: 2;
}
</style>
