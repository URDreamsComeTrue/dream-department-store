import { request } from '@/api/client'

// 오늘의 꿈과 내 꿈 보관함 API (docs/api-spec.md 4장)

/** 꿈을 분류합니다. 저장은 하지 않습니다. 하루 3번, 넘으면 429. 응답의 remainingToday는 오늘 남은 횟수. @param {string} content */
export function classifyDream(content) {
  return request('POST', '/dreams/classifications', { body: { content } })
}

/** 분류 때 받은 표를 그대로 돌려주며 보관합니다. @param {{ content: string, classificationToken: string }} payload */
export function keepDream(payload) {
  return request('POST', '/me/dreams', { body: payload })
}

/** @param {{ filter?: 'ALL' | 'KEPT' | 'LISTED' | 'GIVEN', page?: number, size?: number }} [query] */
export function fetchMyDreams(query = {}) {
  return request('GET', '/me/dreams', { query })
}

/** @param {number} dreamId */
export function deleteMyDream(dreamId) {
  return request('DELETE', `/me/dreams/${dreamId}`)
}

export function markSellerNewsSeen() {
  return request('POST', '/me/seller-news/seen')
}
