<script setup>
import { computed, ref } from 'vue'
import * as profileApi from '@/api/profileApi'
import { errorMessage } from '@/api/ApiError'
import PixelSprite from '@/components/PixelSprite.vue'
import { AVATAR_CHOICES, AVATAR_PRESETS, customizeRowsFor } from '@/constants/avatar'
import { useToastStore } from '@/stores/toast'
import { avatarSprite } from '@/utils/avatarSprite'

// 마이페이지 · 캐릭터 탭 (F34). 고르면 서버에 저장하고 왼쪽 캐릭터에 바로 적용합니다.
const props = defineProps({
  profile: { type: Object, required: true },
})
const emit = defineEmits(['profile-changed'])

const toast = useToastStore()
const saving = ref(false)

const previews = computed(() => ({
  girl: avatarSprite({
    avatar: 'girl',
    hairColor: 'brown',
    outfit: 'pink',
    skinTone: props.profile.skinTone,
  }),
  boy: avatarSprite({
    avatar: 'boy',
    hair: 'short',
    outfit: 'blue',
    skinTone: props.profile.skinTone,
  }),
  sleepy: avatarSprite({ ...AVATAR_PRESETS.sleepy, skinTone: props.profile.skinTone }),
}))
const customizeRows = computed(() => customizeRowsFor(props.profile.avatar))

async function save(change) {
  if (saving.value) return
  saving.value = true
  try {
    const profile = await profileApi.updateProfile(change)
    emit('profile-changed', profile)
  } catch (error) {
    toast.show(errorMessage(error))
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div>
    <h3>캐릭터 꾸미기</h3>
    <p class="hint">고르면 왼쪽 캐릭터에 바로 적용돼요.</p>
    <div class="btns">
      <button
        v-for="[key, label] in AVATAR_CHOICES"
        :key="key"
        class="pbtn ghost avatar-choice"
        type="button"
        :aria-pressed="profile.avatar === key"
        :disabled="saving"
        @click="save(AVATAR_PRESETS[key])"
      >
        <span class="preview">
          <PixelSprite :rows="previews[key].rows" :palette="previews[key].palette" :scale="5" />
        </span>
        {{ label }}
      </button>
    </div>
    <div class="avatar-customizer">
      <div v-for="row in customizeRows" :key="row.key" class="custom-row">
        <b>{{ row.label }}</b>
        <div class="custom-options" role="group" :aria-label="row.label">
          <button
            v-for="[value, label] in row.options"
            :key="value"
            type="button"
            :aria-pressed="profile[row.key] === value"
            :disabled="saving"
            @click="save({ [row.key]: value })"
          >
            {{ label }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
h3 {
  color: var(--gold);
  font-size: 18px;
  margin: 0 0 8px;
}

.avatar-choice {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 115px;
}

.avatar-choice .preview {
  height: 110px;
  display: grid;
  place-items: center;
}

.avatar-choice[aria-pressed='true'] {
  outline: 3px solid var(--gold);
  background: #514077;
  color: #fff4c9;
}

.avatar-customizer {
  margin-top: 18px;
  padding: 14px;
  background: var(--box-lo);
  border: 3px solid var(--edge);
}

.custom-row {
  margin-top: 10px;
}

.custom-row b {
  display: block;
  color: var(--muted);
  font-weight: 400;
  font-size: 12px;
  margin-bottom: 4px;
}

.custom-options {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.custom-options button {
  font: inherit;
  font-size: 12px;
  cursor: pointer;
  padding: 5px 9px;
  color: var(--ink);
  background: var(--box);
  border: 2px solid var(--edge);
}

.custom-options button[aria-pressed='true'] {
  color: var(--edge);
  background: var(--gold);
  box-shadow: 2px 2px 0 var(--edge);
}
</style>
