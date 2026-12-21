import { request } from '@/api/client'

// 별빛 수첩 API (docs/api-spec.md 8장): 출석, 별빛 잡기, 별빛 내역

/** @param {string} month 'YYYY-MM' */
export function fetchAttendances(month) {
  return request('GET', '/attendances', { query: { month } })
}

export function checkIn() {
  return request('POST', '/attendances')
}

/** @param {number} [size] */
export function fetchStarlightHistory(size) {
  return request('GET', '/me/starlight-history', { query: size ? { size } : {} })
}

export function fetchStarCatcherToday() {
  return request('GET', '/me/star-catcher/today')
}

/** 다 끝난 판만 보냅니다. 중간에 멈추면 보내지 않아 횟수도 쓰지 않습니다. @param {number} caughtStars */
export function finishStarCatcher(caughtStars) {
  return request('POST', '/me/star-catcher/plays', { body: { caughtStars } })
}
