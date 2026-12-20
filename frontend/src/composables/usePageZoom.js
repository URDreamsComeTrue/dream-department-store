import { onMounted, onUnmounted } from 'vue'

// 시안은 1440px(맥북) 화면 기준입니다. 1200px 이상에서는 페이지 전체를 같은 비율로 키우거나 줄입니다.
export const BASE_WIDTH = 1440
export const ZOOM_MIN_WIDTH = 1200

/**
 * 화면 너비에 맞는 확대 비율을 계산합니다. (소수 셋째 자리까지)
 * @param {number} width 창 너비(px)
 */
export function zoomFor(width) {
  if (width < ZOOM_MIN_WIDTH) {
    return 1
  }
  return Math.round((width / BASE_WIDTH) * 1000) / 1000
}

/** 창 크기가 바뀔 때마다 html 요소의 zoom을 맞춥니다. 화면이 사라지면 리스너를 정리합니다. */
export function usePageZoom() {
  function apply() {
    const zoom = zoomFor(window.innerWidth)
    const root = document.documentElement
    root.style.zoom = zoom === 1 ? '' : String(zoom)
    root.style.setProperty('--vh', `${window.innerHeight / zoom / 100}px`)
  }

  onMounted(() => {
    apply()
    window.addEventListener('resize', apply)
  })

  onUnmounted(() => {
    window.removeEventListener('resize', apply)
  })
}
