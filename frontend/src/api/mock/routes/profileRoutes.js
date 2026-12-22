import { ApiError } from '@/api/ApiError'
import { mockPasswordHash } from '@/api/mock/mockPassword'
import { currentEffect, settleEffects } from '@/api/mock/routes/purchaseRoutes'
import { DEFAULT_PROFILE, profileOf, requireMember, toIso } from '@/api/mock/routes/routeHelpers'
import { CUSTOMIZE_ROWS, AVATAR_SPRITES } from '@/constants/avatar'
import { BUBBLE_TAGS } from '@/constants/bubbleTags'
import { CONSTELLATIONS, starsNeeded } from '@/constants/constellations'
import { GUIDE_NPCS } from '@/constants/guideNpcs'

// docs/api-spec.md 6장 "별자리와 프로필", 3장 "회원 탈퇴"를 흉내 냅니다.

/** 꾸미기 값마다 고를 수 있는 값 (서버의 enum 검증에 해당) */
const PROFILE_CHOICES = {
  avatar: Object.keys(AVATAR_SPRITES),
  guideNpc: Object.keys(GUIDE_NPCS),
  ...Object.fromEntries(
    CUSTOMIZE_ROWS.map((row) => [row.key, row.options.map(([value]) => value)]),
  ),
}

function completedTags(state, memberId) {
  return BUBBLE_TAGS.filter(
    (tag) =>
      state.stars.filter((star) => star.memberId === memberId && star.tag === tag).length >=
      starsNeeded(tag),
  )
}

function profileResponse(ctx, memberId) {
  return { ...profileOf(ctx.state, memberId), effect: currentEffect(ctx, memberId) }
}

/** 탈퇴: 내 것은 지우고, 다른 사람에게 건넨 꿈은 그 사람 것으로 남기고 연결만 끊습니다. */
function deleteAccount(state, member) {
  const id = member.id
  const inProgress = state.auctions.some(
    (item) =>
      item.status === 'OPEN' &&
      (item.highestBidderId === id || (item.sellerId === id && item.bidCount > 0)),
  )
  if (inProgress) {
    throw new ApiError(
      409,
      'X008',
      '입찰이 걸린 경매가 아직 진행 중이에요. 경매가 끝난 뒤에 탈퇴할 수 있어요.',
    )
  }
  // 입찰이 없는 내 경매는 내리고, 끝난 경매에서는 내 연결만 끊습니다.
  state.auctions.forEach((item) => {
    if (item.sellerId === id) {
      if (item.status === 'OPEN') item.status = 'CANCELED'
      item.sellerId = null
    }
    if (item.highestBidderId === id) item.highestBidderId = null
  })
  const givenDreamIds = new Set()
  state.bubbles.forEach((bubble) => {
    if (bubble.sellerId !== id) return
    if (bubble.status === 'SOLD') {
      givenDreamIds.add(bubble.dreamId)
      bubble.sellerId = null
    }
  })
  state.bubbles = state.bubbles.filter((bubble) => bubble.sellerId !== id)
  state.purchases.forEach((purchase) => {
    if (purchase.sellerId === id) purchase.sellerId = null
    if (purchase.buyerId === id) purchase.buyerId = null
  })
  state.dreams.forEach((dream) => {
    if (dream.memberId === id && givenDreamIds.has(dream.id)) dream.memberId = null
  })
  state.dreams = state.dreams.filter((dream) => dream.memberId !== id)
  state.auctions = state.auctions.filter((item) =>
    state.dreams.some((dream) => dream.id === item.dreamId),
  )
  state.stars = state.stars.filter((star) => star.memberId !== id)
  state.notes = state.notes.filter((note) => note.memberId !== id)
  state.attendances = state.attendances.filter((item) => item.memberId !== id)
  state.starCatcherPlays = state.starCatcherPlays.filter((item) => item.memberId !== id)
  state.classificationUsage = state.classificationUsage.filter(
    (item) => item.subjectKey !== `member-${id}`,
  )
  state.ledger = state.ledger.filter((item) => item.memberId !== id)
  delete state.wallets[id]
  delete state.profiles[id]
  state.members = state.members.filter((item) => item.id !== id)
  state.sessionMemberId = null
}

export const profileRoutes = [
  {
    method: 'GET',
    path: '/me/profile',
    handler(ctx) {
      const member = requireMember(ctx)
      settleEffects(ctx, member.id)
      return profileResponse(ctx, member.id)
    },
  },
  {
    method: 'PUT',
    path: '/me/profile',
    handler(ctx) {
      const member = requireMember(ctx)
      const next = { ...profileOf(ctx.state, member.id) }
      for (const [key, value] of Object.entries(ctx.body ?? {})) {
        if (key === 'selectedConstellation') continue
        if (!(key in DEFAULT_PROFILE)) continue
        if (!PROFILE_CHOICES[key]?.includes(value)) {
          throw new ApiError(400, 'C001', '고를 수 없는 값이에요.')
        }
        next[key] = value
      }
      if ('selectedConstellation' in (ctx.body ?? {})) {
        const tag = ctx.body.selectedConstellation ?? ''
        if (tag && !completedTags(ctx.state, member.id).includes(tag)) {
          throw new ApiError(422, 'S001', '완성한 별자리만 배경으로 고를 수 있어요.')
        }
        next.selectedConstellation = tag
      }
      ctx.state.profiles[member.id] = next
      return profileResponse(ctx, member.id)
    },
  },
  {
    method: 'GET',
    path: '/me/constellations',
    handler(ctx) {
      const member = requireMember(ctx)
      settleEffects(ctx, member.id)
      const mine = ctx.state.stars.filter((star) => star.memberId === member.id)
      return {
        constellations: BUBBLE_TAGS.map((tag) => {
          const stars = mine
            .filter((star) => star.tag === tag)
            .map((star) => ({
              id: star.id,
              mood: star.mood,
              wish: star.wish,
              createdAt: toIso(star.createdAt),
            }))
          const needed = starsNeeded(tag)
          return {
            tag,
            name: CONSTELLATIONS[tag].name,
            needed,
            stars,
            completed: stars.length >= needed,
          }
        }),
        selectedConstellation: profileOf(ctx.state, member.id).selectedConstellation,
      }
    },
  },
  {
    method: 'DELETE',
    path: '/me/account',
    handler(ctx) {
      const member = requireMember(ctx)
      if (member.passwordHash) {
        const password = String(ctx.body?.password ?? '')
        if (!password) {
          throw new ApiError(400, 'C001', '비밀번호를 입력해 주세요.')
        }
        if (mockPasswordHash(password, member.salt) !== member.passwordHash) {
          throw new ApiError(422, 'A009', '비밀번호가 맞지 않아요.')
        }
      }
      deleteAccount(ctx.state, member)
    },
  },
]
