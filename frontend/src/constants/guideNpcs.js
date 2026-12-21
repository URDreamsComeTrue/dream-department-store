import { CAT_SPRITE, LUNA_SPRITE, OWL_SPRITE, RABBIT_SPRITE } from '@/constants/sprites'

// 안내 NPC 4종. 마이페이지 설정에서 고르면 모든 페이지의 안내인이 바뀝니다. (F35)
export const GUIDE_NPCS = Object.freeze({
  luna: { name: '루나', rows: LUNA_SPRITE },
  cat: { name: '별냥이', rows: CAT_SPRITE },
  rabbit: { name: '달토끼', rows: RABBIT_SPRITE },
  owl: { name: '꿈부엉이', rows: OWL_SPRITE },
})

export const DEFAULT_GUIDE_NPC = 'luna'

/** @param {string | null | undefined} id */
export function guideNpcOf(id) {
  return GUIDE_NPCS[id] ?? GUIDE_NPCS[DEFAULT_GUIDE_NPC]
}
