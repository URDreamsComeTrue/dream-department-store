import { describe, expect, it } from 'vitest'
import { starsNeeded } from '@/constants/constellations'
import { backgroundDots, fitShape, shapeParts } from '@/utils/constellationShape'

const BOX = { x: 10, y: 10, w: 100, h: 80 }

describe('constellationShape', () => {
  it('모든 별이 상자 안에 들어간다', () => {
    const points = fitShape('인연', BOX)
    expect(points).toHaveLength(starsNeeded('인연'))
    points.forEach(([x, y]) => {
      expect(x).toBeGreaterThanOrEqual(10)
      expect(x).toBeLessThanOrEqual(110)
      expect(y).toBeGreaterThanOrEqual(10)
      expect(y).toBeLessThanOrEqual(90)
    })
  })

  it('켜진 별 수만큼만 밝히고, 완성이면 전부 밝힌다', () => {
    const partial = shapeParts('합격 응원', BOX, 2, false)
    const done = shapeParts('합격 응원', BOX, 0, true)
    expect(partial.stars.filter((star) => star.on)).toHaveLength(2)
    expect(done.stars.every((star) => star.on)).toBe(true)
    expect(done.lines.every((line) => line.on)).toBe(true)
  })

  it('배경 별은 씨앗이 같으면 같은 자리에 찍힌다', () => {
    expect(backgroundDots(5, 100, 100, 7)).toEqual(backgroundDots(5, 100, 100, 7))
  })
})
