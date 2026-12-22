import { describe, expect, it } from 'vitest'
import { gradeOf, gradeStars, startPriceOf } from '@/utils/auctionGrade'

describe('auctionGrade', () => {
  it.each([
    [0, 1],
    [59, 1],
    [60, 2],
    [70, 3],
    [80, 4],
    [89, 4],
    [90, 5],
    [100, 5],
  ])('%i점은 %i성급이다', (score, grade) => {
    expect(gradeOf(score)).toBe(grade)
  })

  it('시작가는 등급 x 20이고, 별은 항상 다섯 칸이다', () => {
    expect(startPriceOf(1)).toBe(20)
    expect(startPriceOf(5)).toBe(100)
    expect(gradeStars(3)).toBe('★★★☆☆')
  })
})
