import { describe, expect, it } from 'vitest'
import {
  advanceItems,
  BASKET_BOTTOM,
  BASKET_HEIGHT,
  clampBasket,
  ITEM_SIZE,
  spawnDelay,
  spawnItem,
} from '@/utils/starCatcher'

const FIELD = { arenaHeight: 280, basketX: 100 }
const basketTop = 280 - BASKET_BOTTOM - BASKET_HEIGHT

describe('starCatcher', () => {
  it('바구니에 닿은 별빛은 점수가 되고 사라진다', () => {
    const star = {
      id: 1,
      kind: 'star',
      x: 100 - ITEM_SIZE / 2,
      y: basketTop - ITEM_SIZE,
      speed: 100,
    }
    const result = advanceItems([star], 0.1, FIELD)
    expect(result.stars).toBe(1)
    expect(result.items).toHaveLength(0)
  })

  it('불이 닿으면 점수 없이 알려 준다', () => {
    const fire = {
      id: 1,
      kind: 'fire',
      x: 100 - ITEM_SIZE / 2,
      y: basketTop - ITEM_SIZE,
      speed: 100,
    }
    const result = advanceItems([fire], 0.1, FIELD)
    expect(result).toMatchObject({ stars: 0, bad: 'fire' })
  })

  it('바구니를 비껴간 물건은 바닥을 지나면 사라진다', () => {
    const far = { id: 1, kind: 'star', x: 400, y: 270, speed: 100 }
    expect(advanceItems([far], 0.05, FIELD).items).toHaveLength(1)
    expect(advanceItems([far], 0.2, FIELD).items).toHaveLength(0)
  })

  it('시간이 갈수록 빨리 떨어지고 자주 나온다', () => {
    const fixed = () => 0.1
    expect(spawnItem(1, 1, 500, 280, fixed).speed).toBeGreaterThan(
      spawnItem(1, 0, 500, 280, fixed).speed,
    )
    expect(spawnDelay(1)).toBeLessThan(spawnDelay(0))
  })

  it('바구니는 게임장 밖으로 나가지 않는다', () => {
    expect(clampBasket(-50, 500)).toBe(36)
    expect(clampBasket(900, 500)).toBe(464)
  })
})
