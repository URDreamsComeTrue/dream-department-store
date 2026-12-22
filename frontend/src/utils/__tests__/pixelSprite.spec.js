import { describe, expect, it } from 'vitest'
import { toPixelRects } from '@/utils/pixelSprite'

describe('toPixelRects', () => {
  it('같은 줄에서 이어진 같은 색 픽셀을 사각형 하나로 합친다', () => {
    const result = toPixelRects(['AAB', '.A.'], { A: '#111', B: '#222' })

    expect(result.width).toBe(3)
    expect(result.height).toBe(2)
    expect(result.rects).toEqual([
      { x: 0, y: 0, width: 2, fill: '#111' },
      { x: 2, y: 0, width: 1, fill: '#222' },
      { x: 1, y: 1, width: 1, fill: '#111' },
    ])
  })

  it('팔레트에 없는 문자는 투명으로 보고 건너뛴다', () => {
    const result = toPixelRects(['...'], { A: '#111' })

    expect(result.rects).toEqual([])
  })

  it('빈 그림은 크기가 0이다', () => {
    expect(toPixelRects([], {})).toEqual({ width: 0, height: 0, rects: [] })
  })

  it('flip이면 좌우를 뒤집어 그린다', () => {
    const result = toPixelRects(['AB.'], { A: '#111', B: '#222' }, { flip: true })

    expect(result.rects).toEqual([
      { x: 1, y: 0, width: 1, fill: '#222' },
      { x: 2, y: 0, width: 1, fill: '#111' },
    ])
  })
})
