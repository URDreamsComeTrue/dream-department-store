import { ApiError } from '@/api/ApiError'
import { changeBalance, requireMember, toIso } from '@/api/mock/routes/routeHelpers'
import { BUBBLE_TAG_WISHES } from '@/constants/bubbleTags'
import { starsNeeded } from '@/constants/constellations'
import { EFFECT_HOURS, REVIEW_MESSAGE_MAX_LENGTH, REVIEW_REWARD } from '@/constants/policy'
import { REVIEW_REACTION_CODES } from '@/constants/reviewReactions'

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
    fromAuction: !!bubble?.auctionId,
    reviewed: state.reviews.some((item) => item.purchaseId === purchase.id),
    createdAt: toIso(purchase.createdAt),
  }
}

/** 데려온 꿈을 별로 바꿉니다. 같은 기운의 별 수와 완성 여부를 돌려줍니다. */
function becomeStar(ctx, purchase) {
  const bubble = ctx.state.bubbles.find((item) => item.id === purchase.bubbleId)
  purchase.status = 'STAR'
  purchase.effectUntil = null
  const star = {
    id: ctx.db.nextId('stars'),
    memberId: purchase.buyerId,
    purchaseId: purchase.id,
    tag: bubble?.tag ?? '',
    mood: bubble?.mood ?? '',
    wish: BUBBLE_TAG_WISHES[bubble?.tag] ?? '',
    createdAt: ctx.now,
  }
  ctx.state.stars.push(star)
  const starCount = ctx.state.stars.filter(
    (item) => item.memberId === purchase.buyerId && item.tag === star.tag,
  ).length
  const needed = starsNeeded(star.tag)
  return { starId: star.id, tag: star.tag, starCount, needed, completed: starCount >= needed }
}

/**
 * 24시간이 지난 꿈은(적용이 풀려 있어도) 조회할 때 별로 바꿉니다. (실제 서버도 조회 시점에 정리)
 * @returns {void}
 */
export function settleEffects(ctx, memberId) {
  ctx.state.purchases
    .filter(
      (item) =>
        item.buyerId === memberId &&
        item.status !== 'STAR' &&
        item.effectUntil !== null &&
        item.effectUntil <= ctx.now,
    )
    .forEach((item) => becomeStar(ctx, item))
}

/** 지금 적용 중인 꿈 효과 { tag, effectUntil } 또는 null */
export function currentEffect(ctx, memberId) {
  const applied = ctx.state.purchases.find(
    (item) => item.buyerId === memberId && item.status === 'APPLIED' && item.effectUntil > ctx.now,
  )
  if (!applied) return null
  const bubble = ctx.state.bubbles.find((item) => item.id === applied.bubbleId)
  return { purchaseId: applied.id, tag: bubble?.tag ?? '', effectUntil: toIso(applied.effectUntil) }
}

export const purchaseRoutes = [
  {
    method: 'GET',
    path: '/me/purchases',
    handler(ctx) {
      const member = requireMember(ctx)
      settleEffects(ctx, member.id)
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
  {
    method: 'POST',
    path: '/me/purchases/:purchaseId/effect',
    handler(ctx) {
      const member = requireMember(ctx)
      settleEffects(ctx, member.id)
      const purchase = findMyPurchase(ctx, member.id)
      if (!purchase.openedAt) {
        throw new ApiError(422, 'P002', '먼저 봉인을 열어 꿈 이야기를 읽어 주세요.')
      }
      if (purchase.status === 'STAR') {
        throw new ApiError(409, 'P003', '이미 기운을 쓴 꿈이에요.')
      }
      // 효과는 하나뿐이라 다른 꿈의 적용은 풀고, 24시간은 처음 적용한 때부터 그대로 흐릅니다.
      ctx.state.purchases
        .filter((item) => item.buyerId === member.id && item.status === 'APPLIED')
        .forEach((item) => {
          item.status = 'KEPT'
        })
      purchase.status = 'APPLIED'
      purchase.effectUntil ??= ctx.now + EFFECT_HOURS * 3600_000
      return { effectUntil: toIso(purchase.effectUntil) }
    },
  },
  {
    method: 'POST',
    path: '/me/purchases/:purchaseId/release',
    handler(ctx) {
      const member = requireMember(ctx)
      const purchase = findMyPurchase(ctx, member.id)
      if (purchase.status !== 'APPLIED') {
        throw new ApiError(409, 'P005', '기운이 적용 중인 꿈만 별로 놓아줄 수 있어요.')
      }
      return becomeStar(ctx, purchase)
    },
  },
  {
    method: 'POST',
    path: '/me/purchases/:purchaseId/review',
    handler(ctx) {
      const member = requireMember(ctx)
      settleEffects(ctx, member.id)
      const purchase = findMyPurchase(ctx, member.id)
      if (purchase.status !== 'STAR') {
        throw new ApiError(422, 'R001', '꿈이 별이 된 뒤에 고마운 마음을 전할 수 있어요.')
      }
      if (ctx.state.reviews.some((item) => item.purchaseId === purchase.id)) {
        throw new ApiError(409, 'R002', '이미 고마운 마음을 전했어요.')
      }
      const reactions = Array.isArray(ctx.body.reactions) ? [...new Set(ctx.body.reactions)] : []
      if (reactions.some((code) => !REVIEW_REACTION_CODES.includes(code))) {
        throw new ApiError(400, 'C001', '반응을 다시 골라 주세요.')
      }
      const message = typeof ctx.body.message === 'string' ? ctx.body.message.trim() : ''
      if (message.length > REVIEW_MESSAGE_MAX_LENGTH) {
        throw new ApiError(
          400,
          'C001',
          `감사 한마디는 ${REVIEW_MESSAGE_MAX_LENGTH}자까지 적을 수 있어요.`,
        )
      }
      if (!reactions.length && !message) {
        throw new ApiError(400, 'C001', '하나 이상 고르거나 한마디를 남겨 주세요.')
      }
      ctx.state.reviews.push({
        id: ctx.db.nextId('reviews'),
        purchaseId: purchase.id,
        reactions,
        message,
        createdAt: ctx.now,
      })
      const balance = changeBalance(ctx, member.id, REVIEW_REWARD, '고마운 마음 전하기')
      // 판매자가 탈퇴했으면(연결이 끊겼으면) 판매자 보상은 건너뜁니다.
      if (purchase.sellerId !== null && ctx.state.wallets[purchase.sellerId] !== undefined) {
        changeBalance(ctx, purchase.sellerId, REVIEW_REWARD, '고마운 마음 받음')
      }
      return { balance }
    },
  },
]
