import { request } from '@/api/client'

// 특별관 경매 API (docs/api-spec.md)

/** 진행 중인 경매(open)와 최근 마감된 경매(ended)를 받습니다. 비회원도 볼 수 있습니다. */
export function fetchAuctions() {
  return request('GET', '/auctions')
}

/**
 * 길몽을 경매에 올립니다.
 * 보관한 꿈이면 dreamId, 오늘의 꿈에서 바로 올리면 content와 분류 표(classificationToken)를 보냅니다.
 * @param {{ dreamId?: number, content?: string, classificationToken?: string }} payload
 */
export function openAuction(payload) {
  return request('POST', '/auctions', { body: payload })
}

/**
 * 입찰합니다. 입찰하는 순간 별빛을 맡기므로 응답의 balance로 잔액을 바꿉니다.
 * @param {number} auctionId
 * @param {number} amount 더할 금액이 아니라 총 입찰가
 */
export function placeBid(auctionId, amount) {
  return request('POST', `/auctions/${auctionId}/bids`, { body: { amount } })
}

/** 입찰이 없는 내 경매를 내립니다. @param {number} auctionId */
export function cancelAuction(auctionId) {
  return request('POST', `/auctions/${auctionId}/cancel`)
}
