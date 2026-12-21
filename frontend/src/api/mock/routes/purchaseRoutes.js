import { ApiError } from '@/api/ApiError'
import { requireMember, toIso } from '@/api/mock/routes/routeHelpers'
import { BUBBLE_TAG_WISHES } from '@/constants/bubbleTags'

// docs/api-spec.md 5장 중 "데려온 꿈" API를 흉내 냅니다. 꿈 이야기는 구매자에게만 보여 줍니다.

export function findMyPurchase(ctx, memberId) {
  const purchase = ctx.state.purchases.find(
    (item) => item.id === Number(ctx.params.purchaseId) && item.buyerId === memberId,
  )
  if (!purchase) {
    throw new ApiError(404, 'P001', '데려온 꿈을 찾을 수 없어요.')
  }
  return purchase
}

export function purchaseSummary(state, purchase) {
  const bubble = state.bubbles.find((item) => item.id === purchase.bubbleId)
  return {
    id: purchase.id,
    bubbleId: purchase.bubbleId,
    tag: bubble?.tag ?? '',
    mood: bubble?.mood ?? '',
    wish: BUBBLE_TAG_WISHES[bubble?.tag] ?? '',
    status: purchase.status,
    opened: !!purchase.openedAt,
    effectUntil: toIso(purchase.effectUntil),
    reviewed: state.reviews.some((item) => item.purchaseId === purchase.id),
    createdAt: toIso(purchase.createdAt),
  }
}

export const purchaseRoutes = [
  {
    method: 'GET',
    path: '/me/purchases',
    handler(ctx) {
      const member = requireMember(ctx)
      const purchases = ctx.state.purchases
        .filter((item) => item.buyerId === member.id)
        .sort((a, b) => b.createdAt - a.createdAt || b.id - a.id)
      return { purchases: purchases.map((item) => purchaseSummary(ctx.state, item)) }
    },
  },
  {
    method: 'GET',
    path: '/me/purchases/:purchaseId',
    handler(ctx) {
      const member = requireMember(ctx)
      const purchase = findMyPurchase(ctx, member.id)
      const bubble = ctx.state.bubbles.find((item) => item.id === purchase.bubbleId)
      const dream = ctx.state.dreams.find((item) => item.id === bubble?.dreamId)
      return {
        ...purchaseSummary(ctx.state, purchase),
        content: dream?.content ?? '기록이 남아 있지 않은 꿈이에요.',
        reading: dream?.reading ?? '',
        messageToBuyer: bubble?.messageToBuyer ?? '',
        buyerNote: purchase.buyerNote,
      }
    },
  },
  {
    method: 'POST',
    path: '/me/purchases/:purchaseId/open',
    handler(ctx) {
      const member = requireMember(ctx)
      const purchase = findMyPurchase(ctx, member.id)
      if (!purchase.openedAt) {
        purchase.openedAt = ctx.now
      }
    },
  },
]
