import { describe, expect, it } from 'vitest'
import { createSeededRandom } from '@/utils/seededRandom'

describe('createSeededRandom', () => {
  it('시드가 같으면 같은 순서의 수를 돌려준다', () => {
    const first = createSeededRandom(23)
    const second = createSeededRandom(23)

    const a = [first(), first(), first()]
    const b = [second(), second(), second()]

    expect(a).toEqual(b)
  })

  it('32비트 부호 없는 정수 범위 안의 값만 돌려준다', () => {
    const random = createSeededRandom(7)

    for (let i = 0; i < 100; i += 1) {
      const value = random()
      expect(Number.isInteger(value)).toBe(true)
      expect(value).toBeGreaterThanOrEqual(0)
      expect(value).toBeLessThan(2 ** 32)
    }
  })
})
