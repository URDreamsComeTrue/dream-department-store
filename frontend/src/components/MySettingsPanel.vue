<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import * as authApi from '@/api/authApi'
import * as dreamApi from '@/api/dreamApi'
import * as profileApi from '@/api/profileApi'
import { errorMessage } from '@/api/ApiError'
import AccountDeleteDialog from '@/components/AccountDeleteDialog.vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { GUIDE_NPCS } from '@/constants/guideNpcs'
import { NICKNAME_MAX_LENGTH, NICKNAME_MIN_LENGTH } from '@/constants/policy'
import { PIXEL_PALETTE } from '@/constants/sprites'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'

// 마이페이지 · 설정 탭: 닉네임(F07), 안내 NPC(F35), 회원 탈퇴(F39)
const props = defineProps({
  profile: { type: Object, required: true },
})
const emit = defineEmits(['profile-changed'])

const router = useRouter()
const session = useSessionStore()
const toast = useToastStore()

const nickname = ref(session.me?.nickname ?? '')
const nicknameStatus = ref('')
const savingNickname = ref(false)
const savingNpc = ref(false)
const leaveOpen = ref(false)
const listedCount = ref(0)
const auctionCount = ref(0)

async function saveNickname() {
  const name = nickname.value.trim()
  if (name.length < NICKNAME_MIN_LENGTH || name.length > NICKNAME_MAX_LENGTH) {
    nicknameStatus.value = `닉네임은 ${NICKNAME_MIN_LENGTH}~${NICKNAME_MAX_LENGTH}자로 입력해 주세요.`
    return
  }
  if (savingNickname.value) return
  savingNickname.value = true
  try {
    const result = await authApi.changeNickname(name)
    session.patch({ nickname: result.nickname })
    nicknameStatus.value = '닉네임을 바꿨어요.'
    toast.show('닉네임을 바꿨어요')
  } catch (error) {
    nicknameStatus.value = errorMessage(error, '닉네임을 저장하지 못했어요.')
  } finally {
    savingNickname.value = false
  }
}

async function chooseNpc(id) {
  if (savingNpc.value || id === props.profile.guideNpc) return
  savingNpc.value = true
  try {
    const profile = await profileApi.updateProfile({ guideNpc: id })
    emit('profile-changed', profile)
    toast.show(`안내 NPC를 ${GUIDE_NPCS[id].name}(으)로 바꿨어요`)
  } catch (error) {
    toast.show(errorMessage(error))
  } finally {
    savingNpc.value = false
  }
}

async function openLeave() {
  try {
    const { counts } = await dreamApi.fetchMyDreams({ filter: 'LISTED', size: 1 })
    listedCount.value = counts.LISTED ?? 0
    auctionCount.value = counts.AUCTION ?? 0
  } catch {
    listedCount.value = 0
    auctionCount.value = 0
  }
  leaveOpen.value = true
}

function onDeleted() {
  leaveOpen.value = false
  toast.show('탈퇴가 완료됐어요. 그동안 꿈백화점을 찾아 주셔서 고마워요')
  router.push({ name: 'home' })
}
</script>

<template>
  <div>
    <h3>설정</h3>
    <div class="nickname-editor">
      <label for="nickname-input">내 닉네임</label>
      <div class="row">
        <input
          id="nickname-input"
          v-model="nickname"
          type="text"
          :minlength="NICKNAME_MIN_LENGTH"
          :maxlength="NICKNAME_MAX_LENGTH"
          autocomplete="nickname"
          :placeholder="`${NICKNAME_MIN_LENGTH}~${NICKNAME_MAX_LENGTH}자`"
        />
        <button
          class="pbtn ghost save-nickname"
          type="button"
          :disabled="savingNickname"
          @click="saveNickname"
        >
          닉네임 변경
        </button>
      </div>
      <p class="hint" aria-live="polite">{{ nicknameStatus }}</p>
    </div>

    <h3 class="sub-h">안내 NPC</h3>
    <p class="hint">고른 친구가 모든 페이지에서 꿈을 안내해요.</p>
    <div class="npc-gallery">
      <button
        v-for="(npc, id) in GUIDE_NPCS"
        :key="id"
        type="button"
        :aria-pressed="profile.guideNpc === id"
        :disabled="savingNpc"
        @click="chooseNpc(id)"
      >
        <span aria-hidden="true"
          ><PixelSprite :rows="npc.rows" :palette="PIXEL_PALETTE" :scale="6"
        /></span>
        <span>{{ npc.name }}</span>
      </button>
    </div>

    <div class="leave-box">
      <h3 class="sub-h">회원 탈퇴</h3>
      <p class="hint">
        탈퇴하면 내 꿈 보관함, 데려온 꿈, 별빛, 별자리가 모두 지워지고 되돌릴 수 없어요.
      </p>
      <button class="pbtn ghost danger leave-btn" type="button" @click="openLeave">
        회원 탈퇴하기
      </button>
    </div>

    <AccountDeleteDialog
      :open="leaveOpen"
      :listed-count="listedCount"
      :auction-count="auctionCount"
      @close="leaveOpen = false"
      @deleted="onDeleted"
    />
  </div>
</template>

<style scoped>
h3 {
  color: var(--gold);
  font-size: 18px;
  margin: 0 0 8px;
}

h3.sub-h {
  margin-top: 28px;
}

.nickname-editor {
  display: grid;
  gap: 7px;
  margin: 18px 0;
}

.nickname-editor label {
  color: var(--gold);
  font-size: 12px;
  margin: 0;
}

.nickname-editor .row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.nickname-editor input {
  flex: 1;
  min-width: 150px;
  width: auto;
}

.nickname-editor .pbtn {
  padding: 7px 11px;
}

.npc-gallery {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 14px;
  margin-top: 18px;
}

.npc-gallery button {
  font: inherit;
  cursor: pointer;
  min-height: 172px;
  display: grid;
  justify-items: center;
  align-content: center;
  gap: 10px;
  padding: 14px;
  color: var(--ink);
  background: var(--box-lo);
  border: 3px solid var(--edge);
  box-shadow: 3px 3px 0 var(--edge);
}

.npc-gallery button[aria-pressed='true'] {
  border-color: var(--gold);
  background: var(--box-hi);
  box-shadow: 0 0 0 3px var(--gold);
}

.leave-box {
  margin-top: 32px;
  padding-top: 18px;
  border-top: 2px dashed var(--box-hi);
}

.leave-box .sub-h {
  margin-top: 0;
}

.danger {
  color: #ffb2bc;
  border-color: #ff9aa8;
}
</style>
