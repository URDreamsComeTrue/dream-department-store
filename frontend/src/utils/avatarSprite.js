import {
  ACCESSORY_SPRITES,
  AVATAR_SPRITES,
  EYE_COLORS,
  HAIR_COLORS,
  OUTFIT_COLORS,
  OUTFIT_DETAIL_COLORS,
  SKIN_COLORS,
  SLEEPY_COLORS,
} from '@/constants/avatar'
import { PIXEL_PALETTE } from '@/constants/sprites'
import { mixColor } from '@/utils/dropPalette'

/** 잠꾸러기: 머리 색은 모자 색, 옷은 잠옷 색으로 씁니다. */
function sleepySprite(profile) {
  const skin = SLEEPY_COLORS.skin[profile.skinTone] ?? SLEEPY_COLORS.skin.peach
  const pajamas = SLEEPY_COLORS.pajamas[profile.outfit] ?? SLEEPY_COLORS.pajamas.blue
  return {
    rows: [...AVATAR_SPRITES.sleepy],
    palette: {
      ...PIXEL_PALETTE,
      C: SLEEPY_COLORS.cap[profile.hairColor] ?? SLEEPY_COLORS.cap.purple,
      w: SLEEPY_COLORS.capBand,
      Y: SLEEPY_COLORS.pompom,
      M: SLEEPY_COLORS.mouth,
      P: pajamas,
      S: skin,
      E: EYE_COLORS[profile.eyeColor] ?? EYE_COLORS.night,
      B: mixColor(skin, '#e9879d', 0.55),
      T:
        profile.outfitDetail === 'none'
          ? pajamas
          : (SLEEPY_COLORS.button[profile.outfitDetail] ?? SLEEPY_COLORS.button.gold),
    },
  }
}

/**
 * 꾸미기 값으로 캐릭터 도트 줄과 색을 만듭니다. (시안 renderProfile을 순수 함수로 옮김)
 * @param {{ avatar?: string, hair?: string, hairColor?: string, skinTone?: string, eyeColor?: string, outfit?: string, outfitDetail?: string }} profile
 * @returns {{ rows: string[], palette: Record<string, string> }}
 */
export function avatarSprite(profile) {
  if (profile.avatar === 'sleepy') return sleepySprite(profile)
  const avatar = AVATAR_SPRITES[profile.avatar] ? profile.avatar : 'girl'
  const hair = HAIR_COLORS[profile.hairColor] ?? HAIR_COLORS.brown
  const outfit = OUTFIT_COLORS[profile.outfit] ?? OUTFIT_COLORS.pink
  const skin = SKIN_COLORS[profile.skinTone] ?? SKIN_COLORS.peach
  const palette = {
    ...PIXEL_PALETTE,
    H: hair,
    h: mixColor(hair, '#ffffff', 0.22),
    P: outfit,
    R: outfit,
    S: skin,
    E: EYE_COLORS[profile.eyeColor] ?? EYE_COLORS.night,
    B: mixColor(skin, '#e9879d', 0.5),
    T:
      profile.outfitDetail === 'none'
        ? outfit
        : (OUTFIT_DETAIL_COLORS[profile.outfitDetail] ?? OUTFIT_DETAIL_COLORS.gold),
  }
  const style = profile.hair || 'long'
  const rows = AVATAR_SPRITES[avatar].map((row, y) => {
    // 여자 캐릭터의 긴 머리가 아니면 어깨 아래 머리카락을 옷으로 덮습니다.
    if (
      avatar === 'girl' &&
      y >= 10 &&
      y <= 15 &&
      style !== 'long' &&
      (style === 'short' || y >= 12)
    ) {
      return row.replace(/H/g, 'P')
    }
    if (y < 5 || y > 9) return row
    const pixels = row.split('')
    for (const x of [3, 12]) {
      if (style === 'short' && pixels[x] === 'H') pixels[x] = 'S'
      if (style === 'long' && pixels[x] === 'S') pixels[x] = 'H'
      if (style === 'bob' && y <= 7 && pixels[x] === 'S') pixels[x] = 'H'
    }
    return pixels.join('')
  })
  return { rows, palette }
}

/**
 * 소품 도트 줄과 색. 소품이 없으면 null
 * @param {{ accessory?: string }} profile
 * @param {Record<string, string>} palette avatarSprite가 만든 색
 */
export function accessorySprite(profile, palette) {
  const rows = ACCESSORY_SPRITES[profile.accessory]
  return rows ? { rows, palette: { ...palette, Y: '#ffe28a' } } : null
}
