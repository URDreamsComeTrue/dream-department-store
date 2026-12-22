import { ApiError } from '@/api/ApiError'
import { keepDream, verifyClassificationToken } from '@/api/mock/routes/dreamRoutes'
import { changeBalance, requireMember, toIso } from '@/api/mock/routes/routeHelpers'
import { BUBBLE_TAG_WISHES, BUBBLE_TAGS } from '@/constants/bubbleTags'
import {
  BUBBLE_PRICE,
  BUYER_NOTE_MAX_LENGTH,
  DREAM_MAX_LENGTH,
  DREAM_MIN_LENGTH,
  SELLER_NOTE_MAX_LENGTH,
} from '@/constants/policy'

// docs/api-spec.md 5장 "진열장과 데려온 꿈" 중 방울 API를 흉내 냅니다.
// 공개 목록에는 꿈 이야기, 풀이, 남긴 말을 절대 넣지 않습니다.

function sessionMemberId(ctx) {
  return ctx.state.members.some((item) => item.id === ctx.state.sessionMemberId)
    ? ctx.state.sessionMemberId
    : null
}

function publicBubble(bubble, memberId) {
  return {
    id: bubble.id,
    tag: bubble.tag,
    mood: bubble.mood,
    wish: BUBBLE_TAG_WISHES[bubble.tag] ?? '',
    price: BUBBLE_PRICE,
    status: bubble.status,
    mine: memberId !== null && bubble.sellerId === memberId,
    takenByMe: memberId !== null && bubble.status === 'SOLD' && bubble.buyerId === memberId,
    createdAt: toIso(bubble.createdAt),
  }
}

function optionalText(value, max, message) {
  const text = typeof value === 'string' ? value.trim() : ''
  if (text.length > max) {
    throw new ApiError(400, 'C001', message)
  }
  return text
}

/** 맡기거나 경매에 올릴 꿈을 찾습니다. 보관한 꿈(dreamId)이 아니라 오늘의 꿈에서 바로 왔으면 먼저 보관합니다. */
export function dreamToHandOver(ctx, member) {
  if (ctx.body.dreamId !== undefined && ctx.body.dreamId !== null) {
    const dream = ctx.state.dreams.find(
      (item) => item.id === Number(ctx.body.dreamId) && item.memberId === member.id,
    )
    if (!dream) {
      throw new ApiError(404, 'D004', '꿈을 찾을 수 없어요.')
    }
    return dream
  }
  const content = typeof ctx.body.content === 'string' ? ctx.body.content.trim() : ''
  if (content.length < DREAM_MIN_LENGTH || content.length > DREAM_MAX_LENGTH) {
    throw new ApiError(400, 'C001', '맡길 꿈을 다시 확인해 주세요.')
  }
  const classified = verifyClassificationToken(ctx.body.classificationToken, content, ctx.now)
  return keepDream(ctx, member.id, content, classified).dream
}

export const bubbleRoutes = [
  {
    method: 'GET',
    path: '/bubbles',
    handler(ctx) {
      const memberId = sessionMemberId(ctx)
      const tag = ctx.query.tag && ctx.query.tag !== '전체' ? String(ctx.query.tag) : null
      const page = Math.max(0, Number(ctx.query.page ?? 0))
      const size = Math.min(100, Math.max(1, Number(ctx.query.size ?? 20)))
      const visible = ctx.state.bubbles
        .filter((bubble) => !bubble.auctionId)
        .filter(
          (bubble) =>
            bubble.status === 'ON_SALE' ||
            (memberId !== null && bubble.status === 'SOLD' && bubble.buyerId === memberId),
        )
        .filter((bubble) => !tag || bubble.tag === tag)
        .sort((a, b) => b.createdAt - a.createdAt || b.id - a.id)
      return {
        bubbles: visible
          .slice(page * size, page * size + size)
          .map((bubble) => publicBubble(bubble, memberId)),
        page,
        size,
        hasNext: visible.length > (page + 1) * size,
      }
    },
  },
  {
    method: 'POST',
    path: '/bubbles',
    handler(ctx) {
      const member = requireMember(ctx)
      if (!BUBBLE_TAGS.includes(ctx.body.tag)) {
        throw new ApiError(400, 'C001', '기운을 골라 주세요.')
      }
      const messageToBuyer = optionalText(
        ctx.body.messageToBuyer,
        SELLER_NOTE_MAX_LENGTH,
        `남기는 말은 ${SELLER_NOTE_MAX_LENGTH}자까지 적을 수 있어요.`,
      )
      const dream = dreamToHandOver(ctx, member)
      if (dream.fortune !== 'GOOD') {
        throw new ApiError(422, 'B004', '길몽만 진열장에 맡길 수 있어요.')
      }
      if (dream.status !== 'KEPT') {
        throw new ApiError(409, 'B003', '이미 다른 분을 기다리는 꿈이에요.')
      }
      dream.status = 'SEALED'
      const bubble = {
        id: ctx.db.nextId('bubbles'),
        dreamId: dream.id,
        sellerId: member.id,
        tag: ctx.body.tag,
        mood: dream.mood,
        messageToBuyer,
        status: 'ON_SALE',
        createdAt: ctx.now,
      }
      ctx.state.bubbles.push(bubble)
      return publicBubble(bubble, member.id)
    },
  },
  {
    method: 'POST',
    path: '/bubbles/:bubbleId/purchase',
    handler(ctx) {
      const member = requireMember(ctx)
      const bubble = ctx.state.bubbles.find((item) => item.id === Number(ctx.params.bubbleId))
      if (!bubble || bubble.status === 'WITHDRAWN') {
        throw new ApiError(404, 'B001', '방울을 찾을 수 없어요.')
      }
      if (bubble.sellerId === member.id) {
        throw new ApiError(422, 'B005', '내가 맡긴 꿈은 데려올 수 없어요.')
      }
      const buyerNote = optionalText(
        ctx.body.buyerNote,
        BUYER_NOTE_MAX_LENGTH,
        `사연은 ${BUYER_NOTE_MAX_LENGTH}자까지 적을 수 있어요.`,
      )
      // 실제 서버: UPDATE bubble SET status='SOLD' WHERE id=? AND status='ON_SALE' 이 0행이면 409
      if (bubble.status !== 'ON_SALE') {
        throw new ApiError(409, 'B006', '앗, 방금 다른 분이 데려간 꿈이에요.')
      }
      bubble.status = 'SOLD'
      bubble.buyerId = member.id
      bubble.soldAt = ctx.now
      const balance = changeBalance(ctx, member.id, -BUBBLE_PRICE, `꿈값 · ${bubble.tag} 방울`)
      changeBalance(ctx, bubble.sellerId, BUBBLE_PRICE, `꿈값 받음 · ${bubble.tag} 방울`)
      const dream = ctx.state.dreams.find((item) => item.id === bubble.dreamId)
      if (dream) dream.status = 'GIVEN'
      const purchase = {
        id: ctx.db.nextId('purchases'),
        bubbleId: bubble.id,
        buyerId: member.id,
        sellerId: bubble.sellerId,
        price: BUBBLE_PRICE,
        buyerNote,
        createdAt: ctx.now,
        openedAt: null,
        status: 'KEPT',
        effectUntil: null,
      }
      ctx.state.purchases.push(purchase)
      return { purchaseId: purchase.id, bubbleId: bubble.id, price: BUBBLE_PRICE, balance }
    },
  },
  {
    method: 'POST',
    path: '/bubbles/:bubbleId/withdraw',
    handler(ctx) {
      const member = requireMember(ctx)
      const bubble = ctx.state.bubbles.find(
        (item) => item.id === Number(ctx.params.bubbleId) && item.sellerId === member.id,
      )
      if (!bubble || bubble.status === 'WITHDRAWN') {
        throw new ApiError(404, 'B001', '방울을 찾을 수 없어요.')
      }
      if (bubble.status === 'SOLD') {
        throw new ApiError(409, 'B006', '방금 누군가 데려가서 취소할 수 없어요.')
      }
      bubble.status = 'WITHDRAWN'
      const dream = ctx.state.dreams.find((item) => item.id === bubble.dreamId)
      if (dream) dream.status = 'KEPT'
      return { bubbleId: bubble.id, status: bubble.status }
    },
  },
]
