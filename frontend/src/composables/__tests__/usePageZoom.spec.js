import { describe, expect, it } from 'vitest'
import {
  BASE_HEIGHT,
  BASE_WIDTH,
  browserZoomOf,
  pageZoomOf,
  zoomFor,
} from '@/composables/usePageZoom'

describe('zoomFor', () => {
  it('1200px보다 좁은 화면은 확대하지 않는다', () => {
    expect(zoomFor(390, 844)).toBe(1)
    expect(zoomFor(1199, 1600)).toBe(1)
  })

  it('기준 크기(맥북 13인치)에서는 1배다', () => {
    expect(zoomFor(BASE_WIDTH, BASE_HEIGHT)).toBe(1)
  })

  it('기준 너비보다 좁으면 높이와 상관없이 너비 비율로 줄인다', () => {
    expect(zoomFor(1280, 680)).toBe(0.889)
    expect(zoomFor(1280, 1000)).toBe(0.889)
  })

  it('27인치 브라우저 창은 높이 비율로 키워서 맥북과 같은 세로 범위가 보인다', () => {
    expect(zoomFor(1920, 950)).toBe(1.203)
    expect(zoomFor(2560, 1310)).toBe(1.658)
  })

  it('높이가 넉넉하면(전체 화면) 너비 비율까지만 키운다', () => {
    expect(zoomFor(1920, 1080)).toBe(1.333)
    expect(zoomFor(2560, 1440)).toBe(1.778)
  })

  it('넓지만 낮은 창에서도 1배보다 작아지지 않는다', () => {
    expect(zoomFor(1920, 600)).toBe(1)
  })
})

describe('browserZoomOf', () => {
  it('브라우저 확대/축소 배율을 구한다', () => {
    expect(browserZoomOf({ innerWidth: 2133, outerWidth: 1920, devicePixelRatio: 0.9 })).toBe(0.9)
    expect(browserZoomOf({ innerWidth: 1309, outerWidth: 1440, devicePixelRatio: 2.2 })).toBe(1.1)
  })

  it('확대/축소하지 않았으면 1이다', () => {
    expect(browserZoomOf({ innerWidth: 1920, outerWidth: 1920, devicePixelRatio: 1 })).toBe(1)
    expect(browserZoomOf({ innerWidth: 1920, outerWidth: 1936, devicePixelRatio: 1.25 })).toBe(1)
  })

  it('개발자 도구로 창 안쪽만 좁아진 것은 확대로 보지 않는다', () => {
    expect(browserZoomOf({ innerWidth: 1400, outerWidth: 1920, devicePixelRatio: 1 })).toBe(1)
    expect(browserZoomOf({ innerWidth: 1745, outerWidth: 1920, devicePixelRatio: 1 })).toBe(1)
  })
})

describe('pageZoomOf', () => {
  it('브라우저를 축소해도 페이지 비율은 그대로라서 축소가 상쇄되지 않는다', () => {
    const normal = { innerWidth: 1920, innerHeight: 950, outerWidth: 1920, devicePixelRatio: 1 }
    const zoomedOut = {
      innerWidth: 2400,
      innerHeight: 1188,
      outerWidth: 1920,
      devicePixelRatio: 0.8,
    }
    expect(pageZoomOf(normal)).toBe(1.203)
    expect(pageZoomOf(zoomedOut)).toBeCloseTo(1.203, 2)
  })

  it('확대해서 창 안쪽이 1200px보다 좁아지면 더 키우지 않는다', () => {
    expect(
      pageZoomOf({ innerWidth: 960, innerHeight: 475, outerWidth: 1920, devicePixelRatio: 2 }),
    ).toBe(1)
  })
})
