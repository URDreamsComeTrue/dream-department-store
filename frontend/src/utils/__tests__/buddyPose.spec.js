import { describe, expect, it } from 'vitest'
import { AVATAR_SPRITES } from '@/constants/avatar'
import { avatarSprite } from '@/utils/avatarSprite'
import { boxPixels, buddyLook, buddyScale, paintPixels, poseRows } from '@/utils/buddyPose'

const POSES = ['stand', 'step', 'blink', 'lookUp', 'cheer', 'wave', 'hold', 'warm', 'paddle']

describe('buddyPose', () => {
  it.each(Object.keys(AVATAR_SPRITES))(
    '%s 캐릭터는 어떤 포즈든 줄 수가 같고 줄마다 폭이 같다',
    (avatar) => {
      const { rows } = avatarSprite({ avatar })
      POSES.forEach((pose) => {
        const posed = poseRows(rows, pose)
        expect(posed).toHaveLength(rows.length)
        expect(new Set(posed.map((row) => row.length)).size).toBe(1)
      })
    },
  )

  it('포즈를 만들어도 원래 그림은 바뀌지 않는다', () => {
    const { rows } = avatarSprite({ avatar: 'girl' })
    const before = [...rows]
    POSES.forEach((pose) => poseRows(rows, pose))
    expect(rows).toEqual(before)
  })

  it('눈을 감으면 눈동자가 사라지고, 위를 보면 한 줄 위로 올라간다', () => {
    const { rows } = avatarSprite({ avatar: 'boy' })
    const eyeRow = rows.findIndex((row) => row.includes('E'))
    expect(poseRows(rows, 'blink').join('')).not.toContain('E')
    const up = poseRows(rows, 'lookUp')
    expect(up[eyeRow - 1]).toContain('E')
    expect(up[eyeRow]).not.toContain('E')
  })

  it('모르는 포즈면 서 있는 모습이다', () => {
    expect(poseRows(['.K.'], 'dance')).toEqual(['.K.'])
  })

  it('그림 밖의 픽셀은 무시한다', () => {
    expect(
      paintPixels(
        ['..'],
        [
          [5, 0, 'K'],
          [0, 9, 'K'],
          [1, 0, 'K'],
        ],
      ),
    ).toEqual(['.K'])
  })

  it('네모는 테두리만 K다', () => {
    expect(paintPixels(['...', '...', '...'], boxPixels(0, 0, 2, 2))).toEqual(['KKK', 'KWK', 'KKK'])
  })

  it('로그인하지 않았으면 소품 없는 실루엣이다', () => {
    const look = buddyLook(null)
    expect(look.guest).toBe(true)
    expect(look.accessory).toBeNull()
    expect(look.palette.H).toBe(look.palette.P)
  })

  it('로그인하면 꾸민 색과 소품이 나온다', () => {
    const look = buddyLook({ avatar: 'girl', outfit: 'blue', accessory: 'crown' })
    expect(look.guest).toBe(false)
    expect(look.palette.P).toBe('#5f8fc9')
    expect(look.accessory).not.toBeNull()
  })

  it('휴대폰에서는 작게 그린다', () => {
    expect(buddyScale(390)).toBe(3)
    expect(buddyScale(1440)).toBe(5)
    expect(buddyScale(1440, { small: true })).toBe(4)
  })
})
