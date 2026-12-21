/** 별빛이 지갑에서 방울로 날아갈 때 띄우는 별 개수 */
export const STAR_FLIGHT_COUNT = 5
/** 별 하나가 출발할 때마다 늦추는 시간 */
export const STAR_FLIGHT_STAGGER_MS = 90
/** 별이 모두 도착했다고 보는 시간(이 뒤에 잔액을 줄입니다) */
export const STAR_FLIGHT_MS = 1300

/**
 * 출발 요소와 도착 요소의 화면 좌표로 별 여러 개의 출발점, 도착점, 출발 지연을 계산합니다.
 * 도착점은 가운데를 기준으로 8px씩 좌우로 흩어 별이 한 점에 겹치지 않게 합니다.
 * @param {{ left: number, top: number, width: number, height: number }} from 출발 요소의 getBoundingClientRect
 * @param {{ left: number, top: number, width: number, height: number }} to 도착 요소의 getBoundingClientRect
 * @param {number} scale 화면 배율(rectScale). 좌표를 CSS 픽셀로 바꿀 때 나눕니다.
 * @param {number} count 별 개수
 */
export function planStarFlight(from, to, scale = 1, count = STAR_FLIGHT_COUNT) {
  const k = scale || 1
  // 출발 요소가 화면에 없으면(크기 0) 도착 지점에서 바로 반짝이게 합니다.
  const start = from.width || from.height ? from : to
  const startLeft = (start.left + start.width / 2) / k
  const startTop = (start.top + start.height / 2) / k
  const endLeft = (to.left + to.width / 2) / k
  const endTop = (to.top + to.height / 2) / k
  return Array.from({ length: count }, (_, i) => ({
    start: { left: startLeft, top: startTop },
    end: { left: endLeft + (i - count / 2) * 8, top: endTop },
    delay: 30 + i * STAR_FLIGHT_STAGGER_MS,
  }))
}
