import { CONSTELLATIONS } from '@/constants/constellations'

/**
 * 별자리 모양을 상자 안에 맞춘 좌표로 바꿉니다.
 * @param {string} tag
 * @param {{ x: number, y: number, w: number, h: number, stretch?: boolean }} box
 * @returns {Array<[number, number]>}
 */
export function fitShape(tag, box) {
  const shape = CONSTELLATIONS[tag]
  if (!shape) return []
  const k = box.stretch ? box.w : Math.min(box.w, box.h * 1.25)
  const ky = box.stretch ? box.h : Math.min(box.h, k)
  const ox = box.x + (box.w - k) / 2
  const oy = box.y + (box.h - ky) / 2
  return shape.pts.map(([px, py]) => [Math.round(ox + px * k), Math.round(oy + py * ky)])
}

/**
 * SVG로 그릴 선과 별 목록을 만듭니다.
 * lit: 켜진 별 수, done: 완성이면 모든 별과 선을 밝게, big: 굵게 (모달, 프로필 배경)
 * @returns {{ lines: Array<{ x1, y1, x2, y2, on: boolean }>, stars: Array<{ x, y, on: boolean }>, unit: number }}
 */
export function shapeParts(tag, box, lit, done, big = false) {
  const shape = CONSTELLATIONS[tag]
  if (!shape) return { lines: [], stars: [], unit: 1 }
  const pts = fitShape(tag, box)
  const lines = shape.edges.map(([a, b]) => ({
    x1: pts[a][0],
    y1: pts[a][1],
    x2: pts[b][0],
    y2: pts[b][1],
    on: done || (a < lit && b < lit),
  }))
  const stars = pts.map(([x, y], index) => ({ x, y, on: done || index < lit }))
  return { lines, stars, unit: big ? 2 : 1 }
}

/**
 * 고정 씨앗으로 배경 별 좌표를 만듭니다. (그릴 때마다 같은 자리)
 * @returns {Array<[number, number]>}
 */
export function backgroundDots(count, width, height, seed) {
  const dots = []
  let s = seed
  for (let i = 0; i < count; i += 1) {
    s = (s * 1664525 + 1013904223) >>> 0
    const x = s % width
    s = (s * 1664525 + 1013904223) >>> 0
    dots.push([x, s % height])
  }
  return dots
}
