<script setup>
import { computed, ref, watch } from 'vue'
import * as profileApi from '@/api/profileApi'
import { errorMessage } from '@/api/ApiError'
import PixelModal from '@/components/PixelModal.vue'
import { useSessionStore } from '@/stores/session'

/*
 * 회원 탈퇴 창 (F39, 꿈백화점_1221 시안)
 * 지워지는 것을 먼저 보여 주고, 비밀번호 회원은 비밀번호를 확인하고, 동의해야 탈퇴 버튼이 켜집니다.
 */
const props = defineProps({
  open: { type: Boolean, default: false },
  /** 진열 중인 꿈 수 (안내 문구용) */
  listedCount: { type: Number, default: 0 },
  /** 경매 중인 내 꿈 수 (안내 문구용) */
  auctionCount: { type: Number, default: 0 },
})
const emit = defineEmits(['close', 'deleted'])

const session = useSessionStore()
const password = ref('')
const agreed = ref(false)
const error = ref('')
const deleting = ref(false)

const needPassword = computed(() => !!session.me?.hasPassword)
const balance = computed(() => (session.me?.balance ?? 0).toLocaleString())

watch(
  () => props.open,
  () => {
    password.value = ''
    agreed.value = false
    error.value = ''
    deleting.value = false
  },
)

async function confirm() {
  if (deleting.value || !agreed.value) return
  if (needPassword.value && !password.value) {
    error.value = '비밀번호를 입력해 주세요.'
    return
  }
  deleting.value = true
  error.value = ''
  try {
    await profileApi.deleteAccount(needPassword.value ? password.value : undefined)
  } catch (failure) {
    deleting.value = false
    error.value = errorMessage(failure, '탈퇴를 처리하지 못했어요. 다시 시도해 주세요.')
    return
  }
  session.forgetMe()
  deleting.value = false
  emit('deleted')
}
</script>

<template>
  <PixelModal :open="open" :busy="deleting" label="회원 탈퇴" @close="emit('close')">
    <div class="eyebrow">LEAVE · 회원 탈퇴</div>
    <h3 class="title">정말 꿈백화점을 떠나실 건가요?</h3>
    <p class="hint">탈퇴하면 아래 내용이 모두 지워지고 되돌릴 수 없어요.</p>
    <ul class="leave-list">
      <li>내 꿈 보관함의 꿈과 흉몽 쪽지</li>
      <li>데려온 꿈과 꿈병, 별자리</li>
      <li>보유 별빛 {{ balance }}과 별빛 내역</li>
      <li v-if="listedCount">진열 중인 꿈 {{ listedCount }}개는 진열장에서 내려가요</li>
      <li v-if="auctionCount">경매 중인 꿈 {{ auctionCount }}개는 특별관에서 내려가요</li>
      <li>이미 다른 분이 데려간 꿈은 그분의 꿈으로 남아요</li>
    </ul>
    <p class="hint">
      입찰이 들어온 내 경매가 있거나 내가 최고 입찰자인 경매가 있으면, 경매가 끝난 뒤에 탈퇴할 수
      있어요.
    </p>
    <template v-if="needPassword">
      <label for="leave-password">비밀번호 확인</label>
      <input
        id="leave-password"
        v-model="password"
        type="password"
        autocomplete="current-password"
        placeholder="지금 쓰는 비밀번호"
      />
    </template>
    <p class="leave-error" role="status" aria-live="polite">{{ error }}</p>
    <label class="leave-check">
      <input v-model="agreed" type="checkbox" />
      <span>위 내용을 확인했고, 탈퇴에 동의해요.</span>
    </label>
    <div class="btns">
      <button
        class="pbtn danger-fill leave-confirm"
        type="button"
        :disabled="!agreed || deleting"
        @click="confirm"
      >
        {{ deleting ? '탈퇴하는 중...' : '탈퇴하기' }}
      </button>
      <button class="pbtn ghost" type="button" :disabled="deleting" @click="emit('close')">
        계속 이용하기
      </button>
    </div>
  </PixelModal>
</template>

<style scoped>
.title {
  font-size: 20px;
  margin: 6px 0 4px;
}

.leave-list {
  margin: 10px 0;
  padding: 12px 14px 12px 30px;
  background: var(--box-lo);
  border: 2px solid var(--edge);
  font-size: 13px;
  display: grid;
  gap: 6px;
}

.leave-list li::marker {
  color: var(--gold);
}

.leave-error {
  min-height: 1em;
  margin: 8px 0 0;
  color: #ffb2bc;
  font-size: 13px;
}

.leave-check {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  margin: 12px 0 0;
  font-size: 13px;
  cursor: pointer;
}

.leave-check input {
  margin-top: 3px;
  width: auto;
}

.danger-fill {
  background: #d9576b;
  color: #fff;
}

.danger-fill:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}
</style>
