import { describe, expect, it } from 'vitest'
import { createSeededRandom } from '@/utils/seededRandom'
import { burnOrder, burntCells } from '@/utils/noteBurn'

describe('noteBurn', () => {
  // createSeededRandom은 0 이상 2^32 미만의 정수를 주므로 0~1로 바꿔 씁니다.
  const nextInt = createSeededRandom(3)
  const order = burnOrder(8, 5, () => nextInt() / 2 ** 32)

  it('칸을 빠짐없이 하나씩 만든다', () => {
    expect(new Set(order.map(({ x, y }) => `${x},${y}`)).size).toBe(40)
  })

  it('처음에는 하나도 타지 않고 끝나면 모두 탄다', () => {
    expect(burntCells(order, 0)).toHaveLength(0)
    expect(burntCells(order, 1)).toHaveLength(40)
  })

  it('시간이 갈수록 탄 칸이 늘기만 한다', () => {
    const counts = [0.2, 0.4, 0.6, 0.8].map((progress) => burntCells(order, progress).length)
    expect(counts).toEqual([...counts].sort((a, b) => a - b))
  })

  it('불꽃에 닿은 오른쪽 아래가 왼쪽 위보다 먼저 탄다', () => {
    const at = (x, y) => order.find((cell) => cell.x === x && cell.y === y).at
    expect(at(7, 4)).toBeLessThan(at(0, 0))
  })
})
