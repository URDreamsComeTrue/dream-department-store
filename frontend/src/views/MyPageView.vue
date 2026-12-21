<script setup>
import PhraseText from '@/components/PhraseText.vue'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as profileApi from '@/api/profileApi'
import { errorMessage } from '@/api/ApiError'
import MyCharacterPanel from '@/components/MyCharacterPanel.vue'
import MyDreamsPanel from '@/components/MyDreamsPanel.vue'
import MySettingsPanel from '@/components/MySettingsPanel.vue'
import MySkyPanel from '@/components/MySkyPanel.vue'
import PageGuide from '@/components/PageGuide.vue'
import ProfileStage from '@/components/ProfileStage.vue'
import StarDialog from '@/components/StarDialog.vue'
import { useInterval } from '@/composables/useInterval'
import { EFFECT_HOURS } from '@/constants/policy'
import { useSessionStore } from '@/stores/session'
import { useToastStore } from '@/stores/toast'
import { leftText } from '@/utils/seoulDate'

/*
 * 마이페이지 (S07~S09): 내 꿈, 별자리, 캐릭터, 설정 탭
 * 왼쪽 캐릭터 무대는 탭과 상관없이 늘 보이고, 꿈 효과와 배경 별자리를 보여 줍니다.
 * 로그인이 필요한 화면이라 App.vue가 비로그인일 때 잠금 화면을 대신 보여 줍니다.
 */
const TABS = [
  { id: 'dreams', label: '내 꿈' },
  { id: 'sky', label: '별자리' },
  { id: 'character', label: '캐릭터' },
  { id: 'settings', label: '설정' },
]
const CLOCK_MS = 30_000

const route = useRoute()
const router = useRouter()
const session = useSessionStore()
const toast = useToastStore()

const tab = ref(TABS.some((item) => item.id === route.query.tab) ? route.query.tab : 'dreams')
const profile = ref(null)
const effect = ref(null)
const now = ref(Date.now())
const star = ref(null)
const newStarTag = ref('')
const panelKey = ref(0)
const dreamsPanel = ref(null)

const effectUntil = computed(() => (effect.value ? Date.parse(effect.value.effectUntil) : 0))
const effectTag = computed(() => (effectUntil.value > now.value ? effect.value.tag : ''))
const auraStatus = computed(() =>
  effectTag.value
    ? `✦ ${effectTag.value}의 기운이 적용 중 · ${leftText(effectUntil.value, now.value)} 남음`
    : `데려온 꿈을 적용하면 ${EFFECT_HOURS}시간 동안 캐릭터에 기운이 나타나요.`,
)

async function loadProfile() {
  try {
    applyProfile(await profileApi.fetchProfile())
  } catch (error) {
    toast.show(errorMessage(error))
  }
}

/** 서버가 돌려준 프로필을 화면과 헤더(안내 NPC)에 반영합니다. */
function applyProfile(next) {
  const { effect: nextEffect, ...rest } = next
  profile.value = rest
  effect.value = nextEffect ?? null
  session.patch({ profile: rest })
}

function openTab(id) {
  tab.value = id
  router.replace({ query: id === 'dreams' ? {} : { tab: id } })
}

function onTabKey(event) {
  if (event.key !== 'ArrowRight' && event.key !== 'ArrowLeft') return
  event.preventDefault()
  const index = TABS.findIndex((item) => item.id === tab.value)
  const step = event.key === 'ArrowRight' ? 1 : TABS.length - 1
  const next = TABS[(index + step) % TABS.length]
  openTab(next.id)
  event.currentTarget.querySelector(`[data-tab="${next.id}"]`)?.focus()
}

/** 별로 놓아주면 별자리 탭으로 옮기고 별이 된 창을 띄웁니다. */
function onStar(result) {
  newStarTag.value = result.tag
  star.value = result
  openTab('sky')
}

async function onThank(purchase) {
  try {
    const { constellations } = await profileApi.fetchConstellations()
    const group = constellations.find((item) => item.tag === purchase.tag)
    star.value = {
      purchaseId: purchase.id,
      tag: purchase.tag,
      starCount: group?.stars.length ?? 0,
      needed: group?.needed ?? 0,
      completed: !!group?.completed,
      reviewed: purchase.reviewed,
    }
  } catch (error) {
    toast.show(errorMessage(error))
  }
}

function onReviewed() {
  dreamsPanel.value?.reload()
}

// 효과 남은 시간을 1분 안쪽으로 갱신하고, 24시간이 끝나면 서버에서 다시 받아 별로 바뀐 것을 보여 줍니다.
useInterval(() => {
  now.value = Date.now()
  if (effect.value && effectUntil.value <= now.value) {
    effect.value = null
    loadProfile()
    panelKey.value += 1
  }
}, CLOCK_MS)

onMounted(loadProfile)
</script>

<template>
  <section class="wrap my-page">
    <div class="eyebrow">MY PAGE · 나의 꿈 기운</div>
    <h2>마이페이지</h2>
    <PageGuide
      text="데려온 꿈의 봉인을 열고 기운을 적용해 보세요. 기운을 다 쓴 꿈은 별이 되어 별자리를 이어요."
    />
    <div class="mypage-tabs" role="tablist" aria-label="마이페이지 메뉴" @keydown="onTabKey">
      <button
        v-for="item in TABS"
        :id="`my-tab-${item.id}`"
        :key="item.id"
        type="button"
        role="tab"
        :data-tab="item.id"
        :aria-selected="tab === item.id"
        :aria-controls="`my-panel-${item.id}`"
        :tabindex="tab === item.id ? 0 : -1"
        @click="openTab(item.id)"
      >
        {{ item.label }}
      </button>
    </div>
    <div class="pbox panel profile-grid">
      <div class="profile-col">
        <ProfileStage v-if="profile" :profile="profile" :effect-tag="effectTag" />
        <p class="hint center aura-status" aria-live="polite"><PhraseText :text="auraStatus" /></p>
      </div>
      <div
        :id="`my-panel-${tab}`"
        class="profile-side"
        role="tabpanel"
        :aria-labelledby="`my-tab-${tab}`"
      >
        <MyDreamsPanel
          v-if="tab === 'dreams'"
          ref="dreamsPanel"
          :key="`dreams${panelKey}`"
          :now="now"
          @effect-changed="loadProfile"
          @star="onStar"
          @thank="onThank"
        />
        <MySkyPanel
          v-else-if="tab === 'sky'"
          :key="`sky${panelKey}`"
          :selected="profile?.selectedConstellation ?? ''"
          :new-star-tag="newStarTag"
          @profile-changed="applyProfile"
        />
        <template v-else-if="profile">
          <MyCharacterPanel
            v-if="tab === 'character'"
            :profile="profile"
            @profile-changed="applyProfile"
          />
          <MySettingsPanel v-else :profile="profile" @profile-changed="applyProfile" />
        </template>
      </div>
    </div>
    <StarDialog :star="star" @close="star = null" @reviewed="onReviewed" />
  </section>
</template>

<style scoped>
.my-page {
  padding-top: 14px;
}

.mypage-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 18px 0 20px;
}

.mypage-tabs button {
  font: inherit;
  cursor: pointer;
  padding: 9px 16px;
  border: 3px solid var(--edge);
  color: var(--ink);
  background: var(--box);
  box-shadow: 3px 3px 0 var(--edge);
}

.mypage-tabs button[aria-selected='true'] {
  color: var(--edge);
  background: var(--gold);
  border-color: var(--gold-lo);
}

.profile-grid {
  display: grid;
  grid-template-columns: minmax(320px, 400px) minmax(0, 1fr);
  gap: 24px;
  align-items: start;
}

.profile-col {
  min-width: 0;
}

.profile-side {
  min-width: 0;
}

.aura-status {
  margin: 10px 0 0;
}

@media (max-width: 900px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }

  .profile-col {
    width: min(100%, 400px);
    margin: 0 auto;
  }
}
</style>
