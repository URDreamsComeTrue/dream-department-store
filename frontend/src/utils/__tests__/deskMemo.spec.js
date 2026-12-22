import { describe, expect, it } from 'vitest'
import { AVATAR_SPRITES } from '@/constants/avatar'
import { drawDeskMemo, PEN_MAX } from '@/utils/deskMemo'

const rows = AVATAR_SPRITES.girl

function letterCount(textLength) {
  return (
    drawDeskMemo(rows, { textLength, penX: null })
      .map((row) => row.slice(16, 23))
      .join('')
      .split('L').length - 1
  )
}

describe('drawDeskMemo', () => {
  it('캐릭터 몸은 그대로 두고 오른쪽에 종이를 붙인다', () => {
    const drawn = drawDeskMemo(rows, { textLength: 0, penX: null })

    expect(drawn).toHaveLength(rows.length)
    drawn.forEach((row, y) => {
      expect(row).toHaveLength(rows[y].length + 9)
      expect(row.slice(0, 13)).toBe(rows[y].slice(0, 13))
    })
    expect(drawn[14].slice(15, 25)).toBe('KWWWWWWWWK')
  })

  it('글자를 많이 적을수록 글줄이 길어지고, 종이를 넘지 않는다', () => {
    expect(letterCount(0)).toBe(0)
    expect(letterCount(9)).toBe(3)
    expect(letterCount(600)).toBe(21)
  })

  it('쓰는 동안에는 펜 끝이 penX에 있다', () => {
    const drawn = drawDeskMemo(rows, { textLength: 0, penX: PEN_MAX })
    expect(drawn[14][PEN_MAX]).toBe('K')
    expect(drawn[13][PEN_MAX - 1]).toBe('S')
  })
})
