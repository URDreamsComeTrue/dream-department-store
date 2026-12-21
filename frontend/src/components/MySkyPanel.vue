<script setup>
import { computed, onMounted, ref } from 'vue'
import * as profileApi from '@/api/profileApi'
import { errorMessage } from '@/api/ApiError'
import ConstellationShape from '@/components/ConstellationShape.vue'
import { tagColor } from '@/constants/bubbleTags'
import { SKY_BOXES } from '@/constants/constellations'
import { useToastStore } from '@/stores/toast'
import { backgroundDots, fitShape } from '@/utils/constellationShape'

/*
 * 마이페이지 · 별자리 탭 (F23, F24)
 * 데려와서 기운을 다 쓴 꿈이 별이 되고, 같은 기운의 별로 모양을 다 채우면 별자리가 완성됩니다.
 */
const props = defineProps({
  /** 지금 고른 배경 별자리 */
  selected: { type: String, default: '' },
  /** 방금 별이 된 꿈의 기운 (그 별자리의 마지막 별을 깜빡입니다) */
  newStarTag: { type: String, default: '' },
})
const emit = defineEmits(['profile-changed'])

const SKY_DOTS = backgroundDots(90, 320, 180, 7)

const toast = useToastStore()
const constellations = ref([])
const starInfo = ref('별을 누르면 어떤 꿈이었는지 볼 수 있어요.')
const saving = ref(false)

const groups = computed(() =>
  constellations.value.map((item) => {
    const [x, y, w, h] = SKY_BOXES[item.tag]
    const box = { x, y, w, h }
    const points = fitShape(item.tag, box)
    return {
      ...item,
      box,
      color: tagColor(item.tag),
      lit: Math.min(item.stars.length, item.needed),
      hits: item.stars.slice(0, points.length).map((star, index) => ({
        star,
        x: points[index][0],
        y: points[index][1],
        isNew:
          item.tag === props.newStarTag && index === Math.min(item.stars.length, item.needed) - 1,
      })),
    }
  }),
)
const starTotal = computed(() =>
  constellations.value.reduce((sum, item) => sum + item.stars.length, 0),
)
const completed = computed(() => constellations.value.filter((item) => item.completed))

async function load() {
  try {
    const result = await profileApi.fetchConstellations()
    constellations.value = result.constellations
  } catch (error) {
    toast.show(errorMessage(error))
  }
}

function showStar(group, star) {
  starInfo.value = `${group.name} · ${star.mood} — ${star.wish} (데려온 꿈)`
}

async function choose(tag) {
  if (saving.value || tag === props.selected) return
  saving.value = true
  try {
    const profile = await profileApi.updateProfile({ selectedConstellation: tag })
    emit('profile-changed', profile)
  } catch (error) {
    toast.show(errorMessage(error))
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <h3>나의 별자리</h3>
    <p class="hint">
      데려와서 기운을 다 쓴 꿈이 별이 돼요. 같은 기운의 별로 별자리 모양을 모두 채우면 완성되고,
      캐릭터 배경으로 쓸 수 있어요.
    </p>
    <div class="sky-panel">
      <svg class="sky-map px" viewBox="0 0 320 180" role="img" aria-label="나의 별자리">
        <rect
          v-for="([x, y], index) in SKY_DOTS"
          :key="`d${index}`"
          :x="x"
          :y="y"
          width="1"
          height="1"
          fill="#fff"
          opacity="0.35"
        />
        <g v-for="group in groups" :key="group.tag">
          <text
            :x="group.box.x + group.box.w / 2"
            :y="group.box.y + group.box.h + 13"
            text-anchor="middle"
            font-family="Galmuri9, monospace"
            font-size="7"
            :fill="group.color"
            :opacity="group.completed ? 1 : 0.5"
          >
            {{ group.name }} {{ group.lit }}/{{ group.needed }}
          </text>
          <ConstellationShape
            :tag="group.tag"
            :box="group.box"
            :lit="group.lit"
            :done="group.completed"
          />
          <template v-for="hit in group.hits" :key="hit.star.id">
            <rect
              class="star-hit"
              :x="hit.x - 5"
              :y="hit.y - 5"
              width="11"
              height="11"
              fill="#fff"
              fill-opacity="0"
              role="button"
              :aria-label="`${group.name} 별 보기`"
              @click="showStar(group, hit.star)"
            />
            <rect
              v-if="hit.isNew"
              class="new-star"
              :x="hit.x - 2"
              :y="hit.y - 2"
              width="5"
              height="5"
              fill="#fff"
              pointer-events="none"
            />
          </template>
        </g>
      </svg>
    </div>
    <p class="hint">
      데려온 꿈이 만든 별 {{ starTotal }}개 · 완성한 별자리 {{ completed.length }}개 · 별자리 모양의
      별을 모두 채우면 별자리가 완성돼요
    </p>
    <div class="hint star-info" aria-live="polite">{{ starInfo }}</div>
    <div class="constellation-picker">
      <b>캐릭터 배경 별자리</b>
      <p class="hint">완성한 별자리를 고르면 왼쪽 캐릭터 배경에 나타나요.</p>
      <div class="chips" role="group" aria-label="배경 별자리 고르기">
        <button
          type="button"
          class="chip"
          :aria-pressed="!selected"
          :disabled="saving"
          @click="choose('')"
        >
          기본 밤하늘
        </button>
        <button
          v-for="item in completed"
          :key="item.tag"
          type="button"
          class="chip"
          :aria-pressed="selected === item.tag"
          :disabled="saving"
          @click="choose(item.tag)"
        >
          <i :style="{ background: tagColor(item.tag) }"></i>{{ item.name }}
        </button>
        <span v-if="!completed.length" class="hint">아직 완성된 별자리가 없어요.</span>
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

.sky-panel {
  overflow: hidden;
  border: 3px solid var(--edge);
  background: linear-gradient(#0c0920, #1c1544 70%, #2a1f55);
}

.sky-map {
  display: block;
  width: 100%;
  height: auto;
}

.star-hit {
  cursor: pointer;
}

/* 기운을 다 쓴 꿈이 별이 되면, 그 별이 아래에서 자리로 한 번 떠오릅니다. */
.new-star {
  animation: star-rise 1.4s steps(14) both;
}

@keyframes star-rise {
  from {
    transform: translateY(60px);
    opacity: 0.2;
  }
}

.constellation-picker {
  margin-top: 14px;
  padding: 12px;
  background: var(--box-lo);
  border: 3px solid var(--edge);
}

.constellation-picker b {
  display: block;
  font-weight: 400;
  color: var(--gold);
}

.constellation-picker p {
  margin: 3px 0 9px;
}
</style>
