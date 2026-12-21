import { FLASK_SPRITE } from '@/constants/sprites'
import { mixColor } from '@/utils/dropPalette'

const GLASS = '#D9D2F0'
const CORK = '#8A6A44'
const EMPTY = '#2C2556'
const FIRST_FILL_ROW = 5

/**
 * 꿈병 그림을 픽셀 목록으로 만듭니다. 데려온 방울 색(layers, 오래된 것부터)이 아래부터 쌓입니다.
 * 방울이 적으면 한 방울이 두 줄을 차지하고, 많으면 한 줄씩, 넘치면 최근 것만 보여 줍니다.
 *
 * @param {string[]} layers 방울 색 목록 (오래된 것부터)
 * @param {{ layout?: number, blinkNew?: boolean, rising?: boolean, riseFrom?: number }} [options]
 *   layout: 칸 크기를 정할 기준 개수(차오르는 도중 칸 크기가 바뀌지 않게), blinkNew: 맨 위 방울 깜빡임,
 *   rising: 액체를 따로 돌려줘서 아래부터 차오르게 그림, riseFrom: 차오르기 전에 이미 차 있던 방울 수
 * @returns {{ width: number, height: number, rects: Pixel[], blinkRects: Pixel[], liquidRects: Pixel[], riseFromPercent: number }}
 *   riseFromPercent: 액체 영역 위에서부터 가려 둘 비율(%). 0이면 다 보임
 * @typedef {{ x: number, y: number, fill: string }} Pixel
 */
export function flaskPixels(layers, options = {}) {
  const rows = FLASK_SPRITE
  const height = rows.length
  const width = rows[0].length
  const fillRows = []
  for (let y = height - 2; y >= FIRST_FILL_ROW; y -= 1) fillRows.push(y)

  const layoutCount = Math.max(layers.length, options.layout ?? 0)
  const perLayer = layoutCount <= fillRows.length / 2 ? 2 : 1
  const shown = layers.slice(-Math.floor(fillRows.length / perLayer))
  const rowColor = {}
  const newRows = new Set()
  shown.forEach((color, index) => {
    for (let k = 0; k < perLayer; k += 1) {
      const y = fillRows[index * perLayer + k]
      rowColor[y] = color
      if (options.blinkNew && index === shown.length - 1) newRows.add(y)
    }
  })

  const rects = []
  const blinkRects = []
  const liquidRects = []
  rows.forEach((row, y) => {
    for (let x = 0; x < width; x += 1) {
      const ch = row.charAt(x)
      if (ch === '.') continue
      let fill = EMPTY
      if (ch === 'K') fill = GLASS
      else if (ch === 'b') fill = CORK
      else if (rowColor[y]) {
        fill = row.charAt(x - 1) === 'K' ? mixColor(rowColor[y], '#ffffff', 0.35) : rowColor[y]
      }
      const pixel = { x, y, fill }
      if (options.rising && rowColor[y] && ch !== 'K' && ch !== 'b') {
        // 빈 병 색을 먼저 깔고, 그 위에 액체를 따로 그려서 아래부터 드러나게 합니다.
        rects.push({ x, y, fill: EMPTY })
        liquidRects.push(pixel)
      } else if (ch === '_' && newRows.has(y)) blinkRects.push(pixel)
      else rects.push(pixel)
    }
  })
  const shownRows = shown.length * perLayer
  const fromRows = Math.min(shownRows, Math.max(0, (options.riseFrom ?? 0) * perLayer))
  const riseFromPercent = shownRows ? (1 - fromRows / shownRows) * 100 : 0
  return { width, height, rects, blinkRects, liquidRects, riseFromPercent }
}
