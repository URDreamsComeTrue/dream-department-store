import { ApiError } from '@/api/ApiError'
import { seoulDateKey } from '@/utils/seoulDate'

/*
 * 목업 서버 handler들이 같이 쓰는 함수입니다. 실제 서버의 Service 계층 공통 로직에 해당합니다.
 */

export const DEFAULT_PROFILE = Object.freeze({
  avatar: 'sleepy',
  hair: 'long',
  hairColor: 'purple',
  skinTone: 'peach',
  eyeColor: 'night',
  outfit: 'blue',
  outfitDetail: 'gold',
  accessory: 'none',
  guideNpc: 'luna',
  selectedConstellation: '',
})

/** 로그인한 회원을 돌려주고, 아니면 401을 던집니다. */
export function requireMember(ctx) {
  const member = ctx.state.members.find((item) => item.id === ctx.state.sessionMemberId)
  if (!member) {
    throw new ApiError(401, 'C003', '로그인이 필요해요.')
  }
  return member
}

export function profileOf(state, memberId) {
  return { ...DEFAULT_PROFILE, ...state.profiles[memberId] }
}

/**
 * 잔액을 바꾸고 별빛 내역을 한 줄 남깁니다. 잔액이 모자라면 422를 던집니다.
 * (실제 서버: 조건부 UPDATE + starlight_history INSERT를 같은 트랜잭션으로)
 */
export function changeBalance(ctx, memberId, amount, reason) {
  const balance = (ctx.state.wallets[memberId] ?? 0) + amount
  if (balance < 0) {
    throw new ApiError(422, 'B002', '별빛이 부족해요.')
  }
  ctx.state.wallets[memberId] = balance
  ctx.state.ledger.push({ id: ctx.db.nextId('ledger'), memberId, amount, reason, at: ctx.now })
  return balance
}

export function hasSellerNews(state, member) {
  const seenAt = member.sellerNewsSeenAt ?? 0
  return state.bubbles.some((bubble) => {
    if (bubble.sellerId !== member.id || bubble.status !== 'SOLD') {
      return false
    }
    if ((bubble.soldAt ?? 0) > seenAt) {
      return true
    }
    const purchase = state.purchases.find((item) => item.bubbleId === bubble.id)
    const review = purchase && state.reviews.find((item) => item.purchaseId === purchase.id)
    return !!review && review.createdAt > seenAt
  })
}

export function checkedInToday(state, memberId, now) {
  const today = seoulDateKey(now)
  return state.attendances.some((item) => item.memberId === memberId && item.date === today)
}

/** 꿈병에 쌓인 방울 기운 (오래된 것부터). 헤더의 작은 꿈병과 마이페이지 꿈병이 씁니다. */
export function flaskTags(state, memberId) {
  return state.purchases
    .filter((item) => item.buyerId === memberId)
    .sort((a, b) => a.createdAt - b.createdAt || a.id - b.id)
    .map((item) => state.bubbles.find((bubble) => bubble.id === item.bubbleId)?.tag ?? '')
}

/** GET /auth/me 응답. 헤더를 그리는 데 필요한 값을 한 번에 돌려줍니다. */
export function meResponse(ctx, member) {
  return {
    id: member.id,
    loginId: member.loginId,
    nickname: member.nickname,
    hasPassword: !!member.passwordHash,
    balance: ctx.state.wallets[member.id] ?? 0,
    checkedInToday: checkedInToday(ctx.state, member.id, ctx.now),
    hasSellerNews: hasSellerNews(ctx.state, member),
    profile: profileOf(ctx.state, member.id),
    flask: flaskTags(ctx.state, member.id),
  }
}

/** 문자열 길이를 검사합니다. 공백만 있으면 0자로 봅니다. */
export function requireLength(value, min, max, message) {
  const text = typeof value === 'string' ? value.trim() : ''
  if (text.length < min || text.length > max) {
    throw new ApiError(400, 'C001', message)
  }
  return text
}

export function toIso(ms) {
  return ms ? new Date(ms).toISOString() : null
}
