import { onMounted, onUnmounted } from 'vue'

// 시안은 맥북 13인치 브라우저(너비 1440px, 주소창 등을 뺀 높이 약 790px) 기준입니다.
// 1200px 이상에서는 페이지 전체를 같은 비율로 키우거나 줄입니다.
export const BASE_WIDTH = 1440
export const BASE_HEIGHT = 790
export const ZOOM_MIN_WIDTH = 1200

/**
 * 창 크기에 맞는 확대 비율을 계산합니다. (소수 셋째 자리까지)
 * 27인치(16:9)처럼 맥북보다 옆으로 긴 화면은 너비만 보고 키우면 아래쪽이 잘리므로,
 * 기준 너비보다 넓으면 너비 비율과 높이 비율 중 작은 쪽을 씁니다. (1배보다 작아지지는 않음)
 * @param {number} width 창 너비(px)
 * @param {number} height 창 높이(px)
 */
export function zoomFor(width, height) {
  if (width < ZOOM_MIN_WIDTH) {
    return 1
  }
  const widthRatio = width / BASE_WIDTH
  const ratio =
    widthRatio <= 1 ? widthRatio : Math.max(1, Math.min(widthRatio, height / BASE_HEIGHT))
  return Math.round(ratio * 1000) / 1000
}

// 크롬이 제공하는 확대/축소 단계
const BROWSER_ZOOM_STEPS = [
  0.25,
  1 / 3,
  0.5,
  2 / 3,
  0.75,
  0.8,
  0.9,
  1,
  1.1,
  1.25,
  1.5,
  1.75,
  2,
  2.5,
  3,
  4,
  5,
]

/**
 * 사용자가 브라우저에서 직접 확대/축소한 배율을 구합니다. (Cmd/Ctrl +, -)
 * innerWidth는 브라우저 배율만큼 줄거나 늘지만 outerWidth는 그대로라서 둘을 나누면 배율이 나옵니다.
 * 개발자 도구나 사이드바 때문에 창 안쪽만 좁아진 경우는 화면 배율(devicePixelRatio)과 맞지 않으므로 1로 봅니다.
 * @param {{ innerWidth: number, outerWidth: number, devicePixelRatio: number }} win
 */
export function browserZoomOf({ innerWidth, outerWidth, devicePixelRatio }) {
  const ratio = outerWidth / innerWidth
  const step = BROWSER_ZOOM_STEPS.find((candidate) => Math.abs(ratio / candidate - 1) < 0.03)
  if (!step) {
    return 1
  }
  // 모니터 자체의 배율은 1, 1.25, 1.5, 2처럼 0.25 단위입니다.
  const quarters = (devicePixelRatio / step) * 4
  return Math.abs(quarters - Math.round(quarters)) < 0.1 ? step : 1
}

/**
 * 페이지에 걸 확대 비율입니다. 브라우저 확대/축소를 뺀 원래 창 크기로 계산해야
 * 사용자가 누른 확대/축소가 상쇄되지 않고 화면에 그대로 나타납니다.
 * @param {Window} win
 */
export function pageZoomOf(win) {
  if (win.innerWidth < ZOOM_MIN_WIDTH) {
    return 1
  }
  const browserZoom = browserZoomOf(win)
  return zoomFor(win.innerWidth * browserZoom, win.innerHeight * browserZoom)
}

/** 창 크기가 바뀔 때마다 html 요소의 zoom을 맞춥니다. 화면이 사라지면 리스너를 정리합니다. */
export function usePageZoom() {
  function apply() {
    const zoom = pageZoomOf(window)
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
