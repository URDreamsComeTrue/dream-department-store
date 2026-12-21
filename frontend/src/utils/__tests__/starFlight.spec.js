import { describe, expect, it } from 'vitest'
import { planStarFlight, STAR_FLIGHT_COUNT } from '@/utils/starFlight'

const wallet = { left: 100, top: 20, width: 40, height: 20 }
const drop = { left: 500, top: 300, width: 60, height: 80 }

describe('planStarFlight', () => {
  it('출발 요소 가운데에서 도착 요소 가운데 근처로 별을 보낸다', () => {
    const stars = planStarFlight(wallet, drop)

    expect(stars).toHaveLength(STAR_FLIGHT_COUNT)
    stars.forEach((star) => {
      expect(star.start).toEqual({ left: 120, top: 30 })
      expect(star.end.top).toBe(340)
    })
    expect(stars.map((star) => star.end.left)).toEqual([510, 518, 526, 534, 542])
  })

  it('별마다 90ms씩 늦게 출발한다', () => {
    expect(planStarFlight(wallet, drop).map((star) => star.delay)).toEqual([30, 120, 210, 300, 390])
  })

  it('화면 배율로 좌표를 나눠 CSS 픽셀로 바꾼다', () => {
    const [star] = planStarFlight(wallet, drop, 2, 1)

    expect(star.start).toEqual({ left: 60, top: 15 })
    expect(star.end).toEqual({ left: 261, top: 170 })
  })

  it('출발 요소가 화면에 없으면 도착 지점에서 출발한다', () => {
    const hidden = { left: 0, top: 0, width: 0, height: 0 }
    const [star] = planStarFlight(hidden, drop, 1, 1)

    expect(star.start).toEqual({ left: 530, top: 340 })
  })
})
