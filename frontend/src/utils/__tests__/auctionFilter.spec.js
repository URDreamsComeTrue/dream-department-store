import { describe, expect, it } from 'vitest'
import { BUBBLE_TAGS } from '@/constants/bubbleTags'
import {
  emptyAuctionFilter,
  filterAuctions,
  filterChips,
  priceCeiling,
  priceText,
  toggleTag,
} from '@/utils/auctionFilter'

const auctions = [
  { id: 1, status: 'OPEN', tag: '풍요', grade: 4, score: 88, currentPrice: 240 },
  { id: 2, status: 'OPEN', tag: '인연', grade: 5, score: 91, currentPrice: 310 },
  { id: 3, status: 'SOLD', tag: '풍요', grade: 2, score: 64, currentPrice: 70 },
  { id: 4, status: 'UNSOLD', tag: '건강', grade: 1, score: 50, currentPrice: 20 },
]

function idsWith(part) {
  return filterAuctions(auctions, { ...emptyAuctionFilter(), ...part }).map(({ id }) => id)
}

describe('auctionFilter', () => {
  it('처음에는 진행 중인 경매만 보이고, 유찰도 마감에 들어간다', () => {
    expect(idsWith({})).toEqual([1, 2])
    expect(idsWith({ status: 'ended' })).toEqual([3, 4])
    expect(idsWith({ status: 'all' })).toEqual([1, 2, 3, 4])
  })

  it('카테고리는 하나라도 맞으면, 나머지 조건은 모두 맞아야 보인다', () => {
    expect(idsWith({ status: 'all', tags: ['풍요', '건강'] })).toEqual([1, 3, 4])
    expect(idsWith({ status: 'all', tags: ['풍요'], grade: 3 })).toEqual([1])
    expect(idsWith({ score: 90 })).toEqual([2])
  })

  it('입찰가는 양 끝값을 포함하고, 위쪽 제한이 없으면 가장 비싼 경매도 보인다', () => {
    expect(idsWith({ status: 'all', minPrice: 70, maxPrice: 240 })).toEqual([1, 3])
    expect(idsWith({ minPrice: 300 })).toEqual([2])
  })

  it('입찰가 끝은 가장 비싼 경매를 50 단위로 올림하고, 최소 100이다', () => {
    expect(priceCeiling(auctions)).toBe(350)
    expect(priceCeiling([])).toBe(100)
  })

  it('카테고리를 모두 켜면 전체로 돌아간다', () => {
    expect(toggleTag(['풍요'], '풍요')).toEqual([])
    expect(toggleTag(BUBBLE_TAGS.slice(1), BUBBLE_TAGS[0])).toEqual([])
  })

  it('걸린 조건만 칩으로 보여 준다', () => {
    expect(filterChips(emptyAuctionFilter(), 350)).toEqual([])
    const filter = {
      status: 'all',
      tags: ['인연'],
      grade: 3,
      score: 60,
      minPrice: 50,
      maxPrice: null,
    }
    expect(filterChips(filter, 350)).toEqual([
      '전체 상태',
      '인연',
      '★3 이상',
      'AI 60점↑',
      '50 ~ 350+ 별빛',
    ])
    expect(priceText({ minPrice: 0, maxPrice: 200 }, 350)).toBe('0 ~ 200 별빛')
  })
})
