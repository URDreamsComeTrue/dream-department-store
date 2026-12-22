import { BUBBLE_TAGS } from '@/constants/bubbleTags'

/*
 * 특별관 경매 거르기. 서버에서 받은 목록을 화면에서 거르므로 API는 그대로 씁니다.
 */

/** 입찰가 슬라이더 한 칸 */
export const PRICE_STEP = 10
const PRICE_CEILING_UNIT = 50
const MIN_PRICE_CEILING = 100
export const TOP_GRADE = 5

export const AUCTION_STATUS_FILTERS = Object.freeze([
  { value: 'open', label: '진행 중' },
  { value: 'ended', label: '마감' },
  { value: 'all', label: '전체' },
])

/**
 * 아무것도 고르지 않은 상태. 진행 중인 경매만 보입니다.
 * maxPrice가 null이면 위쪽 제한이 없습니다. (더 비싼 경매가 새로 생겨도 빠지지 않습니다)
 */
export function emptyAuctionFilter() {
  return { status: 'open', tags: [], grade: 0, score: 0, minPrice: 0, maxPrice: null }
}

/** 입찰가 슬라이더의 오른쪽 끝. 가장 비싼 경매를 50 단위로 올림합니다. */
export function priceCeiling(auctions) {
  const top = Math.max(0, ...auctions.map((auction) => auction.currentPrice))
  return Math.max(MIN_PRICE_CEILING, Math.ceil(top / PRICE_CEILING_UNIT) * PRICE_CEILING_UNIT)
}

function matches(auction, filter) {
  if (filter.status === 'open' && auction.status !== 'OPEN') return false
  if (filter.status === 'ended' && auction.status === 'OPEN') return false
  if (filter.tags.length && !filter.tags.includes(auction.tag)) return false
  if (auction.grade < filter.grade || auction.score < filter.score) return false
  if (auction.currentPrice < filter.minPrice) return false
  return filter.maxPrice === null || auction.currentPrice <= filter.maxPrice
}

/** @param {object[]} auctions @param {ReturnType<typeof emptyAuctionFilter>} filter */
export function filterAuctions(auctions, filter) {
  return auctions.filter((auction) => matches(auction, filter))
}

/** 카테고리를 켜고 끕니다. 모두 켜면 "전체"와 같으므로 비웁니다. */
export function toggleTag(tags, tag) {
  const next = tags.includes(tag) ? tags.filter((item) => item !== tag) : [...tags, tag]
  return next.length === BUBBLE_TAGS.length ? [] : next
}

export function gradeText(grade) {
  if (!grade) return '전체'
  return grade === TOP_GRADE ? `★${TOP_GRADE}` : `★${grade} 이상`
}

export function scoreText(score) {
  return score ? `${score}점 이상` : '전체'
}

export function priceText({ minPrice, maxPrice }, ceiling) {
  if (minPrice <= 0 && maxPrice === null) return '전체'
  const top = maxPrice === null ? `${ceiling.toLocaleString()}+` : maxPrice.toLocaleString()
  return `${minPrice.toLocaleString()} ~ ${top} 별빛`
}

/** 필터 버튼 옆에 보여 줄, 지금 걸린 조건들 */
export function filterChips(filter, ceiling) {
  const chips = []
  if (filter.status === 'ended') chips.push('마감')
  if (filter.status === 'all') chips.push('전체 상태')
  chips.push(...filter.tags)
  if (filter.grade) chips.push(gradeText(filter.grade))
  if (filter.score) chips.push(`AI ${filter.score}점↑`)
  const price = priceText(filter, ceiling)
  if (price !== '전체') chips.push(price)
  return chips
}
