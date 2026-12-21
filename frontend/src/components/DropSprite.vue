<script setup>
import { computed } from 'vue'
import PixelSprite from '@/components/PixelSprite.vue'
import { tagColor } from '@/constants/bubbleTags'
import { DROP_SPRITE } from '@/constants/sprites'
import { dropPalette } from '@/utils/dropPalette'

// 태그 색으로 칠한 꿈 방울 그림
const props = defineProps({
  tag: { type: String, default: '' },
  scale: { type: Number, default: 7 },
})

const palette = computed(() => dropPalette(tagColor(props.tag)))
</script>

<template>
  <PixelSprite :rows="DROP_SPRITE" :palette="palette" :scale="scale" />
</template>
