import { request } from '@/api/client'

// 방울 진열장 API (docs/api-spec.md 5장)

/** @param {{ tag?: string, page?: number, size?: number }} [query] */
export function fetchBubbles(query = {}) {
  return request('GET', '/bubbles', { query })
}

/**
 * 꿈을 봉인해 진열장에 맡깁니다.
 * 보관한 꿈이면 dreamId, 오늘의 꿈에서 바로 맡기면 content와 분류 표(classificationToken)를 보냅니다.
 * @param {{ dreamId?: number, content?: string, classificationToken?: string, tag: string, messageToBuyer?: string }} payload
 */
export function createBubble(payload) {
  return request('POST', '/bubbles', { body: payload })
}

/** @param {number} bubbleId @param {string} buyerNote 앞둔 날 사연 (선택) */
export function purchaseBubble(bubbleId, buyerNote) {
  return request('POST', `/bubbles/${bubbleId}/purchase`, { body: { buyerNote } })
}

/** @param {number} bubbleId */
export function withdrawBubble(bubbleId) {
  return request('POST', `/bubbles/${bubbleId}/withdraw`)
}
