import { describe, expect, it } from 'vitest'
import { bedRows, dreamBubbleRows, dreamBubbles, quiltRows } from '@/utils/heroBed'

describe('heroBed', () => {
  it('몸 길이가 달라도 침대와 이불의 줄 너비가 모두 같다', () => {
    ;[18, 20].forEach((length) => {
      bedRows(length).forEach((row) => expect(row).toHaveLength(length + 4))
      quiltRows(length, 16).forEach((row) => expect(row).toHaveLength(length - 9))
    })
  })

  it('큰 꿈방울에만 달과 별이 있다', () => {
    expect(dreamBubbleRows(11, true).join('')).toMatch(/M.*Y|Y.*M/)
    expect(dreamBubbleRows(7).join('')).not.toMatch(/[MY]/)
  })

  it('방울은 오른쪽 위로 점점 커지며 이어지고, 장면을 넘으면 왼쪽으로 당긴다', () => {
    const free = dreamBubbles({ x: 100, bottom: 60 }, 4, 1000)
    expect(free[0].radius).toBeLessThan(free[2].radius)
    expect(free[2].bottom).toBeGreaterThan(free[1].bottom)

    const [, , big] = dreamBubbles({ x: 380, bottom: 60 }, 4, 390)
    expect(big.left + big.radius * 2).toBeLessThanOrEqual(386)
  })
})
