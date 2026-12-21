/*
 * 별빛 잡기 미니게임의 규칙 (DOM 없이 테스트할 수 있게 순수 함수로 둡니다).
 * 좌표는 게임장 픽셀 기준이고, 화면은 이 상태를 그리기만 합니다.
 */

export const ITEM_SIZE = 46
export const BASKET_WIDTH = 72
export const BASKET_HEIGHT = 44
export const BASKET_BOTTOM = 9
const STAR_CHANCE = 0.58

/**
 * 새로 떨어질 물건 하나. 시간이 지날수록(progress 0~1) 빨리 떨어집니다.
 * @param {number} progress 0~1
 * @param {number} arenaWidth
 * @param {number} arenaHeight
 * @param {() => number} random 0 이상 1 미만
 */
export function spawnItem(id, progress, arenaWidth, arenaHeight, random) {
  const roll = random()
  const kind = roll < STAR_CHANCE ? 'star' : random() < 0.5 ? 'trash' : 'fire'
  const fallSeconds = 4.4 - progress * 2.7 + random() * 0.35
  return {
    id,
    kind,
    x: (0.03 + random() * 0.87) * arenaWidth,
    y: -ITEM_SIZE,
    speed: (arenaHeight + ITEM_SIZE * 2) / fallSeconds,
  }
}

/** 다음 물건이 나올 때까지 기다릴 시간(ms) */
export function spawnDelay(progress) {
  return Math.round(650 - progress * 390)
}

/**
 * dt초만큼 물건을 떨어뜨리고, 바구니에 닿은 것과 바닥을 지난 것을 뺍니다.
 * @param {Array<{ id, kind, x, y, speed }>} items
 * @param {number} dt 초
 * @param {{ arenaHeight: number, basketX: number }} field basketX는 바구니 가운데
 * @returns {{ items: Array, stars: number, bad: string | null }}
 */
export function advanceItems(items, dt, field) {
  const basketTop = field.arenaHeight - BASKET_BOTTOM - BASKET_HEIGHT
  const basketLeft = field.basketX - BASKET_WIDTH / 2
  const basketRight = field.basketX + BASKET_WIDTH / 2
  const next = []
  let stars = 0
  let bad = null
  for (const item of items) {
    const y = item.y + item.speed * dt
    const caught =
      y + ITEM_SIZE >= basketTop + 5 &&
      y <= basketTop + BASKET_HEIGHT &&
      item.x + ITEM_SIZE >= basketLeft + 10 &&
      item.x <= basketRight - 10
    if (caught) {
      if (item.kind === 'star') stars += 1
      else bad = item.kind
    } else if (y < field.arenaHeight) {
      next.push({ ...item, y })
    }
  }
  return { items: next, stars, bad }
}

/** 바구니가 게임장 밖으로 나가지 않게 가운데 좌표를 맞춥니다. */
export function clampBasket(x, arenaWidth) {
  return Math.max(BASKET_WIDTH / 2, Math.min(arenaWidth - BASKET_WIDTH / 2, x))
}
