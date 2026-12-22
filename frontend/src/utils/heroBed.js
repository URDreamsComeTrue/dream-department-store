/*
 * 첫 화면 침대, 이불, 꿈방울의 도트 그림과 자리를 계산합니다.
 * 캐릭터마다 키가 달라서(잠꾸러기 등) 그림을 고정해 두지 않고 몸 크기(칸 수)에 맞춰 만듭니다.
 */

export const BED_PALETTE = Object.freeze({
  F: '#8a5a3c',
  D: '#5a3622',
  P: '#fff6dc',
  p: '#d9c9a6',
  M: '#e6e0ff',
  m: '#b3a9e0',
})
export const QUILT_PALETTE = Object.freeze({
  B: '#6a7be0',
  b: '#5867c4',
  E: '#3c468f',
  H: '#fff6dc',
  S: '#ffe9a8',
})
export const DREAM_PALETTE = Object.freeze({
  O: '#9fd8ff',
  L: 'rgba(170,215,255,.28)',
  H: '#ffffff',
  h: 'rgba(255,255,255,.75)',
  M: '#ffe9a8',
  Y: '#f2c85b',
})

/** 매트리스 윗면의 높이(칸) */
export const MATTRESS_TOP = 4
/** 꿈방울의 지름(칸): 작은 방울 둘과 달과 별이 든 큰 방울 */
const DREAM_SIZES = Object.freeze([4, 7, 11])
const DREAM_GAP = 1.3
const DIAGONAL = Math.SQRT1_2

/** 나무 침대. bodyLength는 누웠을 때의 길이(칸)입니다. @param {number} bodyLength */
export function bedRows(bodyLength) {
  const width = bodyLength + 4
  const pillow = 'FDPPPPPp'
  return [
    'DD'.padEnd(width, '.'),
    'FD'.padEnd(width, '.'),
    pillow.padEnd(width, '.'),
    `${pillow.padEnd(width - 1, 'M')}D`,
    `FD${'M'.repeat(width - 3)}D`,
    `FD${'m'.repeat(width - 3)}D`,
    'F'.repeat(width),
    `D${'.'.repeat(width - 2)}D`,
  ]
}

/** 어깨 쪽이 가장 높고 발끝으로 갈수록 낮아지는 이불 윤곽 */
function quiltTop(x, width, height) {
  const slope = Math.round((x / (width - 1)) * height * 0.18)
  return slope + Math.max(0, 2 - x)
}

function quiltPixel(x, y, width, height) {
  const top = quiltTop(x, width, height)
  if (y < top) return '.'
  if (y === top || x === 0 || x === width - 1 || y === height - 1) return 'E'
  if (y === top + 1) return 'H'
  if ((x * 7 + y * 3) % 23 === 0) return 'S'
  return (x + y) % 4 === 0 ? 'b' : 'B'
}

/** 몸통을 덮는 별무늬 이불 @param {number} bodyLength @param {number} bodyWidth */
export function quiltRows(bodyLength, bodyWidth) {
  const width = bodyLength - 9
  const height = Math.max(6, Math.round(bodyWidth * 0.85) + 2)
  return Array.from({ length: height }, (_, y) =>
    Array.from({ length: width }, (_, x) => quiltPixel(x, y, width, height)).join(''),
  )
}

/** 비눗방울 한 칸: 테두리 O, 투명한 속 L, 왼쪽 위 반짝이 H, 오른쪽 아래 작은 반사 h */
function bubblePixel(x, y, size) {
  const center = (size - 1) / 2
  const radius = size / 2
  const distance = Math.hypot(x - center, y - center)
  if (distance > radius - 0.05) return '.'
  if (distance > radius - 1.05) return 'O'
  if (size < 5) return x === 1 && y === 1 ? 'H' : 'L'
  const fromShine = Math.abs(x - center + radius * 0.42) + Math.abs(y - center + radius * 0.42)
  if (
    size >= 9 &&
    x === Math.round(center + radius * 0.5) &&
    y === Math.round(center + radius * 0.45)
  )
    return 'h'
  return fromShine < Math.max(1.3, size / 9) ? 'H' : 'L'
}

/** 큰 방울 속 꿈: 초승달과 반짝이는 별 [가운데에서의 x, y, 색] */
const DREAM_PIXELS = Object.freeze([
  [-1, -1, 'M'],
  [0, -1, 'M'],
  [-2, 0, 'M'],
  [-2, 1, 'M'],
  [-2, 2, 'M'],
  [-1, 3, 'M'],
  [0, 3, 'M'],
  [2, -1, 'Y'],
  [1, 0, 'Y'],
  [2, 0, 'Y'],
  [3, 0, 'Y'],
  [2, 1, 'Y'],
  [2, -3, 'Y'],
])

/** @param {number} size 지름(칸) @param {boolean} [withDream] 달과 별을 넣을지 */
export function dreamBubbleRows(size, withDream = false) {
  const grid = Array.from({ length: size }, (_, y) =>
    Array.from({ length: size }, (_, x) => bubblePixel(x, y, size)),
  )
  if (withDream) {
    const center = Math.round((size - 1) / 2)
    DREAM_PIXELS.forEach(([dx, dy, color]) => {
      grid[center + dy][center + dx] = color
    })
  }
  return grid.map((row) => row.join(''))
}

/**
 * 머리에서 오른쪽 위 사선으로 이어지는 꿈방울들의 자리(px). 오른쪽으로 넘치면 전체를 왼쪽으로 당깁니다.
 * @param {{ x: number, bottom: number }} head 방울이 시작되는 곳
 * @param {number} scale 도트 한 칸 크기
 * @param {number} areaWidth 장면 너비
 */
export function dreamBubbles(head, scale, areaWidth) {
  let travelled = 0
  const chain = DREAM_SIZES.map((size, index) => {
    const big = index === DREAM_SIZES.length - 1
    // 작은 방울은 한 칸을 조금 작게 그려야 더 동글동글해 보입니다.
    const cell = big ? scale : Math.max(2, scale - 1)
    const radius = (size * cell) / 2
    travelled += (index ? DREAM_GAP * scale : 0) + radius
    const along = travelled * DIAGONAL
    travelled += radius
    return { rows: dreamBubbleRows(size, big), cell, big, radius, along }
  })
  const last = chain.at(-1)
  const overflow = Math.max(0, head.x + last.along + last.radius - (areaWidth - 4))
  return chain.map(({ along, ...bubble }) => ({
    ...bubble,
    left: head.x - overflow + along - bubble.radius,
    bottom: head.bottom + along - bubble.radius,
  }))
}
