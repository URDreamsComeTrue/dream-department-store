import { request } from '@/api/client'

// 데려온 꿈 API (docs/api-spec.md 5장). 꿈 이야기는 구매자만 받을 수 있습니다.

export function fetchPurchases() {
  return request('GET', '/me/purchases')
}

/** @param {number} purchaseId */
export function fetchPurchase(purchaseId) {
  return request('GET', `/me/purchases/${purchaseId}`)
}

/** 봉인을 연 시각을 남깁니다. (처음 한 번만) @param {number} purchaseId */
export function openPurchase(purchaseId) {
  return request('POST', `/me/purchases/${purchaseId}/open`)
}

/** 꿈 효과를 24시간 적용합니다. @param {number} purchaseId */
export function applyEffect(purchaseId) {
  return request('POST', `/me/purchases/${purchaseId}/effect`)
}

/** 효과 중인 꿈을 별로 놓아줍니다. @param {number} purchaseId */
export function releaseToStar(purchaseId) {
  return request('POST', `/me/purchases/${purchaseId}/release`)
}

/**
 * 맡긴 분에게 고마운 마음을 전합니다. (한 번만)
 * @param {number} purchaseId
 * @param {{ reactions: string[], message?: string }} payload
 */
export function sendReview(purchaseId, payload) {
  return request('POST', `/me/purchases/${purchaseId}/review`, { body: payload })
}
