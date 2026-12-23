import { describe, expect, it } from 'vitest'
import { fallAt, follow, seatAbove } from '@/utils/parachuteFlight'

const size = { width: 64, height: 72 }
const viewport = { width: 1000, height: 800 }

describe('parachuteFlight', () => {
  it('마우스 바로 위에 서고, 화면과 헤더 밖으로 나가지 않는다', () => {
    const seat = seatAbove({ x: 500, y: 400 }, size, viewport)
    expect(seat.y + size.height).toBeLessThan(400)
    expect(seatAbove({ x: 0, y: 0 }, size, viewport)).toEqual({ x: 0, y: 70 })
    expect(seatAbove({ x: 5000, y: 5000 }, size, viewport)).toEqual({ x: 936, y: 728 })
  })

  it('버튼 위에서는 버튼 위쪽 끝에 올라서고, 좌우로는 그대로 마우스를 따라간다', () => {
    const free = seatAbove({ x: 500, y: 400 }, size, viewport)
    const perched = seatAbove({ x: 500, y: 400 }, size, viewport, 385)
    expect(perched.y + size.height).toBe(385)
    expect(perched.x).toBe(free.x)
  })

  it('낙하는 출발점에서 시작해 똑바로 선 채 도착점에서 끝난다', () => {
    const from = { x: 100, y: -90 }
    const to = { x: 400, y: 300 }
    expect(fallAt(0, from, to)).toMatchObject(from)
    const end = fallAt(1, from, to)
    expect(end.x).toBeCloseTo(400)
    expect(end.y).toBeCloseTo(300)
    expect(end.tilt).toBeCloseTo(0)
  })

  it('한 번에 32ms를 가나 16ms씩 두 번 가나 같은 자리에 온다', () => {
    const start = { x: 0, y: 0 }
    const target = { x: 100, y: 50 }
    const twice = follow(follow(start, target, 16), target, 16)
    expect(follow(start, target, 32).x).toBeCloseTo(twice.x)
  })
})
