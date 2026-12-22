/*
 * 쪽지가 도트 칸 단위로 타들어 가는 순서를 계산합니다.
 * 불꽃에 닿은 오른쪽 아래 모서리부터 타기 시작하고, 얼룩을 섞어서 가장자리가 들쭉날쭉해집니다.
 */

/** 불이 지나간 직후의 색: 하양, 주황, 빨강, 그을림, 재 */
export const BURN_EDGE_COLORS = Object.freeze([
  '#fff1b8',
  '#ffb347',
  '#d9572a',
  '#5a2a16',
  '#b98a5e',
])
const EDGE_WIDTH = 0.06
const PATCH = 4
const START = -0.05
const TRAVEL = 1.25

/** 4칸 격자의 무작위 값을 이웃끼리 섞은 얼룩 */
function createPatches(cols, rows, random) {
  const width = Math.ceil(cols / PATCH) + 2
  const height = Math.ceil(rows / PATCH) + 2
  const grid = Array.from({ length: width * height }, random)
  return (x, y) => {
    const gx = Math.floor(x / PATCH)
    const gy = Math.floor(y / PATCH)
    const fx = x / PATCH - gx
    const fy = y / PATCH - gy
    const at = (cx, cy) => grid[cy * width + cx]
    const top = at(gx, gy) * (1 - fx) + at(gx + 1, gy) * fx
    const bottom = at(gx, gy + 1) * (1 - fx) + at(gx + 1, gy + 1) * fx
    return top * (1 - fy) + bottom * fy
  }
}

/**
 * 칸마다 불이 붙는 때(작을수록 먼저)를 정합니다.
 * @param {number} cols
 * @param {number} rows
 * @param {() => number} random
 * @returns {{ x: number, y: number, at: number }[]}
 */
export function burnOrder(cols, rows, random) {
  const patch = createPatches(cols, rows, random)
  const far = Math.max(1, cols + rows - 2)
  const cells = []
  for (let y = 0; y < rows; y += 1) {
    for (let x = 0; x < cols; x += 1) {
      const distance = (cols - 1 - x + (rows - 1 - y)) / far
      cells.push({ x, y, at: distance * 0.78 + patch(x, y) * 0.32 + random() * 0.05 })
    }
  }
  return cells
}

/**
 * 지금까지 탄 칸. band는 불이 지나간 지 얼마나 됐는지이고, BURN_EDGE_COLORS보다 크면 다 타서 없어진 칸입니다.
 * @param {{ x: number, y: number, at: number }[]} order
 * @param {number} progress 0~1
 */
export function burntCells(order, progress) {
  const front = START + Math.min(1, Math.max(0, progress)) * TRAVEL
  return order
    .filter((cell) => cell.at <= front)
    .map(({ x, y, at }) => ({ x, y, band: Math.floor((front - at) / EDGE_WIDTH) }))
}
