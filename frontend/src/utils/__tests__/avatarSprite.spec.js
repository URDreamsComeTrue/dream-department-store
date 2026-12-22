import { describe, expect, it } from 'vitest'
import { HAIR_COLORS, OUTFIT_COLORS, SLEEPY_COLORS } from '@/constants/avatar'
import { accessorySprite, avatarSprite } from '@/utils/avatarSprite'

describe('avatarSprite', () => {
  it('고른 머리 색과 옷 색으로 칠한다', () => {
    const { palette } = avatarSprite({ avatar: 'boy', hairColor: 'gold', outfit: 'purple' })
    expect(palette.H).toBe(HAIR_COLORS.gold)
    expect(palette.P).toBe(OUTFIT_COLORS.purple)
  })

  it('모르는 값이면 기본 캐릭터로 그린다', () => {
    const { rows } = avatarSprite({ avatar: 'dragon' })
    expect(rows).toHaveLength(21)
  })

  it('짧은 머리는 어깨 아래 머리카락을 옷으로 덮는다', () => {
    const long = avatarSprite({ avatar: 'girl', hair: 'long' }).rows
    const short = avatarSprite({ avatar: 'girl', hair: 'short' }).rows
    expect(long[12]).toContain('H')
    expect(short[12]).not.toContain('H')
  })

  it('잠꾸러기는 머리 색을 모자 색으로, 옷을 잠옷 색으로 쓴다', () => {
    const { rows, palette } = avatarSprite({
      avatar: 'sleepy',
      hairColor: 'gold',
      outfit: 'pink',
      outfitDetail: 'none',
    })
    expect(rows).toHaveLength(20)
    expect(palette.C).toBe(SLEEPY_COLORS.cap.gold)
    expect(palette.P).toBe(SLEEPY_COLORS.pajamas.pink)
    expect(palette.T).toBe(palette.P)
  })

  it('소품이 없으면 null', () => {
    const { palette } = avatarSprite({})
    expect(accessorySprite({ accessory: 'none' }, palette)).toBeNull()
    expect(accessorySprite({ accessory: 'crown' }, palette).rows.length).toBeGreaterThan(0)
  })
})
