import { ApiError } from '@/api/ApiError'
import { mockDreamScore } from '@/api/mock/mockClassifier'
import { dreamToHandOver } from '@/api/mock/routes/bubbleRoutes'
import { changeBalance, requireMember, toIso } from '@/api/mock/routes/routeHelpers'
import { AUCTION_ENDED_LIST_SIZE, AUCTION_HOURS, AUCTION_MIN_BID_RAISE } from '@/constants/policy'
import { gradeOf, startPriceOf } from '@/utils/auctionGrade'

// docs/api-spec.md의 특별관 경매 API를 흉내 냅니다. 꿈 이야기와 회원이 누구인지는 절대 넣지 않습니다.

function minimumNextBid(auction) {
  return auction.highestBid === null
    ? auction.startPrice
    : auction.highestBid + AUCTION_MIN_BID_RAISE
}

function auctionResponse(auction, memberId) {
  return {
    id: auction.id,
    tag: auction.tag,
    mood: auction.mood,
    score: auction.score,
    grade: gradeOf(auction.score),
    startPrice: auction.startPrice,
    currentPrice: auction.highestBid ?? auction.startPrice,
    minimumNextBid: minimumNextBid(auction),
    bidCount: auction.bidCount,
    status: auction.status,
    mine: memberId !== null && auction.sellerId === memberId,
    leading: memberId !== null && auction.highestBidderId === memberId,
    endsAt: toIso(auction.endsAt),
    createdAt: toIso(auction.createdAt),
  }
}

function setDreamStatus(state, dreamId, status) {
  const dream = state.dreams.find((item) => item.id === dreamId)
  if (dream) dream.status = status
}

/** 낙찰: 판매자에게 낙찰금을 주고, 낙찰자의 "데려온 꿈"으로 넘깁니다. */
function sell(ctx, auction) {
  auction.status = 'SOLD'
  changeBalance(ctx, auction.sellerId, auction.highestBid, `낙찰금 받음 · ${auction.tag} 꿈방울`)
  setDreamStatus(ctx.state, auction.dreamId, 'GIVEN')
  const bubble = {
    id: ctx.db.nextId('bubbles'),
    auctionId: auction.id,
    dreamId: auction.dreamId,
    sellerId: auction.sellerId,
    buyerId: auction.highestBidderId,
    tag: auction.tag,
    mood: auction.mood,
    messageToBuyer: '',
    status: 'SOLD',
    createdAt: ctx.now,
    soldAt: ctx.now,
  }
  ctx.state.bubbles.push(bubble)
  ctx.state.purchases.push({
    id: ctx.db.nextId('purchases'),
    bubbleId: bubble.id,
    buyerId: auction.highestBidderId,
    sellerId: auction.sellerId,
    price: auction.highestBid,
    buyerNote: '',
    createdAt: ctx.now,
    openedAt: null,
    status: 'KEPT',
    effectUntil: null,
  })
}

/** 마감 시각이 지난 경매를 정리합니다. 입찰이 없으면 유찰되고 꿈은 보관함으로 돌아갑니다. */
export function settleAuctions(ctx) {
  ctx.state.auctions
    .filter((auction) => auction.status === 'OPEN' && auction.endsAt <= ctx.now)
    .forEach((auction) => {
      if (auction.highestBidderId === null) {
        auction.status = 'UNSOLD'
        setDreamStatus(ctx.state, auction.dreamId, 'KEPT')
      } else {
        sell(ctx, auction)
      }
    })
}

export const auctionRoutes = [
  {
    method: 'GET',
    path: '/auctions',
    handler(ctx) {
      const memberId = ctx.state.sessionMemberId
      const pick = (statuses) =>
        ctx.state.auctions.filter((auction) => statuses.includes(auction.status))
      return {
        open: pick(['OPEN'])
          .sort((a, b) => a.endsAt - b.endsAt || a.id - b.id)
          .map((auction) => auctionResponse(auction, memberId)),
        ended: pick(['SOLD', 'UNSOLD'])
          .sort((a, b) => b.endsAt - a.endsAt || b.id - a.id)
          .slice(0, AUCTION_ENDED_LIST_SIZE)
          .map((auction) => auctionResponse(auction, memberId)),
      }
    },
  },
  {
    method: 'POST',
    path: '/auctions',
    handler(ctx) {
      const member = requireMember(ctx)
      const dream = dreamToHandOver(ctx, member)
      if (dream.fortune !== 'GOOD') {
        throw new ApiError(422, 'X002', '길몽만 경매에 올릴 수 있어요.')
      }
      if (dream.status !== 'KEPT') {
        throw new ApiError(409, 'B003', '이미 다른 분을 기다리는 꿈이에요.')
      }
      dream.status = 'AUCTIONED'
      const score = dream.score ?? mockDreamScore(dream.content)
      const auction = {
        id: ctx.db.nextId('auctions'),
        dreamId: dream.id,
        sellerId: member.id,
        tag: dream.tag,
        mood: dream.mood,
        score,
        startPrice: startPriceOf(gradeOf(score)),
        highestBid: null,
        highestBidderId: null,
        bidCount: 0,
        status: 'OPEN',
        endsAt: ctx.now + AUCTION_HOURS * 3600_000,
        createdAt: ctx.now,
      }
      ctx.state.auctions.push(auction)
      return auctionResponse(auction, member.id)
    },
  },
  {
    method: 'POST',
    path: '/auctions/:auctionId/bids',
    handler(ctx) {
      const member = requireMember(ctx)
      const amount = ctx.body.amount
      if (!Number.isSafeInteger(amount) || amount <= 0) {
        throw new ApiError(400, 'C001', '입찰가를 다시 확인해 주세요.')
      }
      const auction = ctx.state.auctions.find((item) => item.id === Number(ctx.params.auctionId))
      if (!auction) {
        throw new ApiError(404, 'X001', '경매를 찾을 수 없어요.')
      }
      if (auction.status !== 'OPEN') {
        throw new ApiError(409, 'X003', '이미 마감된 경매예요.')
      }
      if (auction.sellerId === member.id) {
        throw new ApiError(422, 'X005', '내가 올린 경매에는 입찰할 수 없어요.')
      }
      if (auction.highestBidderId === member.id) {
        throw new ApiError(409, 'X006', '이미 내가 최고 입찰자예요.')
      }
      if (amount < minimumNextBid(auction)) {
        throw new ApiError(
          409,
          'X007',
          '입찰가가 너무 낮아요. 지금 현재가를 확인하고 다시 입찰해 주세요.',
        )
      }
      const balance = changeBalance(ctx, member.id, -amount, `입찰금 맡김 · ${auction.tag} 꿈방울`)
      if (auction.highestBidderId !== null) {
        changeBalance(
          ctx,
          auction.highestBidderId,
          auction.highestBid,
          `입찰금 돌려받음 · ${auction.tag} 꿈방울`,
        )
      }
      auction.highestBid = amount
      auction.highestBidderId = member.id
      auction.bidCount += 1
      return { auction: auctionResponse(auction, member.id), balance }
    },
  },
  {
    method: 'POST',
    path: '/auctions/:auctionId/cancel',
    handler(ctx) {
      const member = requireMember(ctx)
      const auction = ctx.state.auctions.find(
        (item) => item.id === Number(ctx.params.auctionId) && item.sellerId === member.id,
      )
      if (!auction) {
        throw new ApiError(404, 'X001', '경매를 찾을 수 없어요.')
      }
      if (auction.status !== 'OPEN') {
        throw new ApiError(409, 'X003', '이미 마감된 경매예요.')
      }
      if (auction.bidCount > 0) {
        throw new ApiError(409, 'X004', '이미 입찰이 들어온 경매는 내릴 수 없어요.')
      }
      auction.status = 'CANCELED'
      setDreamStatus(ctx.state, auction.dreamId, 'KEPT')
    },
  },
]
