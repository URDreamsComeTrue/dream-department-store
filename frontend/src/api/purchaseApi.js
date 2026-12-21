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
