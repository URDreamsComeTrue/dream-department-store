import { describe, expect, it } from 'vitest'
import { BASE_WIDTH, zoomFor } from '@/composables/usePageZoom'

describe('zoomFor', () => {
  it('1200px보다 좁은 화면은 확대하지 않는다', () => {
    expect(zoomFor(390)).toBe(1)
    expect(zoomFor(1199)).toBe(1)
  })

  it('기준 너비(1440px)에서는 1배다', () => {
    expect(zoomFor(BASE_WIDTH)).toBe(1)
  })

  it('넓은 화면은 기준 너비에 대한 비율로 확대한다', () => {
    expect(zoomFor(1920)).toBe(1.333)
    expect(zoomFor(2560)).toBe(1.778)
  })
})
