import { describe, expect, it } from 'vitest'
import { FLASK_SPRITE } from '@/constants/sprites'
import { flaskPixels } from '@/utils/flaskSprite'

describe('flaskPixels', () => {
  it('그림 크기는 꿈병 도트 데이터와 같다', () => {
    const { width, height } = flaskPixels([])
    expect(height).toBe(FLASK_SPRITE.length)
    expect(width).toBe(FLASK_SPRITE[0].length)
  })

  it('방울 색이 병 안에 칠해진다', () => {
    const { rects } = flaskPixels(['#ff0000'])
    expect(rects.some((pixel) => pixel.fill === '#ff0000')).toBe(true)
  })

  it('blinkNew이면 맨 위 방울 칸만 따로 돌려준다', () => {
    const plain = flaskPixels(['#111111', '#ff0000'])
    const blinking = flaskPixels(['#111111', '#ff0000'], { blinkNew: true })

    expect(plain.blinkRects).toHaveLength(0)
    expect(blinking.blinkRects.length).toBeGreaterThan(0)
    expect(blinking.blinkRects.some((pixel) => pixel.fill === '#ff0000')).toBe(true)
    expect(blinking.blinkRects.some((pixel) => pixel.fill === '#111111')).toBe(false)
    expect(blinking.rects.length + blinking.blinkRects.length).toBe(plain.rects.length)
  })

  it('방울이 넘치면 최근 방울만 보여 준다', () => {
    const many = Array.from({ length: 40 }, (_, index) => (index === 0 ? '#000001' : '#ff0000'))
    const { rects } = flaskPixels(many)
    expect(rects.some((pixel) => pixel.fill === '#000001')).toBe(false)
  })
})

describe('flaskPixels 차오름', () => {
  it('rising이면 액체를 따로 돌려주고 그 자리는 빈 병 색으로 깐다', () => {
    const plain = flaskPixels(['#ff0000'])
    const rising = flaskPixels(['#ff0000'], { rising: true })
    expect(rising.liquidRects.length).toBeGreaterThan(0)
    expect(rising.rects).toHaveLength(plain.rects.length)
    expect(rising.rects.some((pixel) => pixel.fill === '#ff0000')).toBe(false)
  })

  it('riseFrom만큼은 이미 차 있고 나머지만 가려 둔다', () => {
    expect(flaskPixels(['#111111', '#222222'], { rising: true, riseFrom: 0 }).riseFromPercent).toBe(
      100,
    )
    expect(flaskPixels(['#111111', '#222222'], { rising: true, riseFrom: 1 }).riseFromPercent).toBe(
      50,
    )
    expect(flaskPixels(['#111111', '#222222'], { rising: true, riseFrom: 2 }).riseFromPercent).toBe(
      0,
    )
  })
})
