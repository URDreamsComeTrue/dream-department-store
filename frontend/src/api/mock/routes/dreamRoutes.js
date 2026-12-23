import { ApiError } from '@/api/ApiError'
import { mockClassify } from '@/api/mock/mockClassifier'
import { mockPasswordHash } from '@/api/mock/mockPassword'
import { requireLength, requireMember, toIso } from '@/api/mock/routes/routeHelpers'
import { BUBBLE_TAG_WISHES } from '@/constants/bubbleTags'
import { CLASSIFICATIONS_PER_DAY, DREAM_MAX_LENGTH, DREAM_MIN_LENGTH } from '@/constants/policy'
import { seoulDateKey } from '@/utils/seoulDate'

// docs/api-spec.md 4장 "오늘의 꿈과 보관함"을 흉내 냅니다.

const TOKEN_TTL_MS = 24 * 3600_000
const TOKEN_SECRET = 'mock-dream-token'
const DREAM_MESSAGE = `꿈은 ${DREAM_MIN_LENGTH}~${DREAM_MAX_LENGTH}자로 적어 주세요.`
const FILTER_STATUS = { KEPT: 'KEPT', LISTED: 'SEALED', AUCTION: 'AUCTIONED', GIVEN: 'GIVEN' }

/** 목업용 분류 결과 표. 실제 서버는 HMAC-SHA256 서명을 씁니다. */
function signToken(payload) {
  const body = encodeURIComponent(JSON.stringify(payload))
  return `mock.${body}.${mockPasswordHash(body, TOKEN_SECRET)}`
}

function contentHash(content) {
  return mockPasswordHash(content, 'content')
}

export function verifyClassificationToken(token, content, now) {
  const text = String(token ?? '')
  const prefix = text.slice(0, text.indexOf('.'))
  const body = text.slice(text.indexOf('.') + 1, text.lastIndexOf('.'))
  const signature = text.slice(text.lastIndexOf('.') + 1)
  if (prefix !== 'mock' || !body || mockPasswordHash(body, TOKEN_SECRET) !== signature) {
    throw new ApiError(400, 'D003', '분류 결과를 확인할 수 없어요. 다시 알아봐 주세요.')
  }
  const payload = JSON.parse(decodeURIComponent(body))
  if (payload.contentHash !== contentHash(content) || now - payload.issuedAt > TOKEN_TTL_MS) {
    throw new ApiError(400, 'D003', '분류 결과를 확인할 수 없어요. 다시 알아봐 주세요.')
  }
  return payload
}

function currentMember(ctx) {
  return ctx.state.members.find((item) => item.id === ctx.state.sessionMemberId) ?? null
}

/**
 * 같은 날, 같은 회원(또는 비회원 쿠키)은 하루 CLASSIFICATIONS_PER_DAY번까지 분류합니다.
 * 기록을 하나 남기고 오늘 남은 횟수를 돌려줍니다.
 */
function useClassification(ctx, member) {
  const date = seoulDateKey(ctx.now)
  const subjectKey = member ? `member-${member.id}` : ctx.state.guestId
  const used = ctx.state.classificationUsage.filter(
    (item) => item.date === date && item.subjectKey === subjectKey,
  ).length
  if (used >= CLASSIFICATIONS_PER_DAY) {
    throw new ApiError(
      429,
      'D001',
      '오늘의 꿈은 하루에 세 번까지 풀이할 수 있어요. 내일 다시 들러 주세요.',
    )
  }
  ctx.state.classificationUsage.push({ date, subjectKey })
  return CLASSIFICATIONS_PER_DAY - used - 1
}

/** 내 꿈 보관함 카드 한 장. 맡긴 꿈이면 방울 요약과 판매자 소식을 붙입니다. */
export function dreamResponse(state, dream, seenAt = 0) {
  const bubble = [...state.bubbles]
    .filter((item) => item.dreamId === dream.id && item.status !== 'WITHDRAWN')
    .sort((a, b) => b.id - a.id)[0]
  const purchase = bubble && state.purchases.find((item) => item.bubbleId === bubble.id)
  const review = purchase && state.reviews.find((item) => item.purchaseId === purchase.id)
  const auction = state.auctions.find((item) => item.dreamId === dream.id && item.status === 'OPEN')
  // 누가 데려간 꿈의 이야기는 데려간 회원의 것이라 맡긴 회원에게 보내지 않습니다. 풀이에도 꿈 내용이 드러나 같이 뺍니다.
  const storyVisible = dream.status !== 'GIVEN'
  const lastEvent = Math.max(purchase?.createdAt ?? 0, review?.createdAt ?? 0)
  return {
    id: dream.id,
    content: storyVisible ? dream.content : null,
    fortune: dream.fortune,
    tag: dream.tag,
    mood: dream.mood,
    reading: storyVisible ? dream.reading : null,
    status: dream.status,
    createdAt: toIso(dream.createdAt),
    bubble: bubble
      ? {
          id: bubble.id,
          status: bubble.status,
          wish: BUBBLE_TAG_WISHES[bubble.tag] ?? '',
          messageToBuyer: bubble.messageToBuyer,
          fromAuction: !!bubble.auctionId,
          createdAt: toIso(bubble.createdAt),
        }
      : null,
    auction: auction
      ? {
          id: auction.id,
          currentPrice: auction.highestBid ?? auction.startPrice,
          bidCount: auction.bidCount,
          endsAt: toIso(auction.endsAt),
        }
      : null,
    news: purchase
      ? {
          takenAt: toIso(purchase.createdAt),
          price: purchase.price,
          buyerNote: purchase.buyerNote,
          review: review
            ? {
                reactions: review.reactions,
                message: review.message,
                createdAt: toIso(review.createdAt),
              }
            : null,
        }
      : null,
    isNew: lastEvent > seenAt,
  }
}

/** 꿈을 보관함에 넣습니다. 같은 회원의 같은 내용이 있으면 기존 꿈을 돌려줍니다. */
export function keepDream(ctx, memberId, content, classified) {
  const existing = ctx.state.dreams.find(
    (item) => item.memberId === memberId && item.content === content,
  )
  if (existing) {
    return { dream: existing, created: false }
  }
  const dream = {
    id: ctx.db.nextId('dreams'),
    memberId,
    content,
    fortune: classified.fortune,
    tag: classified.tag,
    mood: classified.mood,
    reading: classified.reading,
    score: classified.score ?? null,
    status: 'KEPT',
    createdAt: ctx.now,
  }
  ctx.state.dreams.push(dream)
  return { dream, created: true }
}

export const dreamRoutes = [
  {
    method: 'POST',
    path: '/dreams/classifications',
    handler(ctx) {
      const content = requireLength(
        ctx.body.content,
        DREAM_MIN_LENGTH,
        DREAM_MAX_LENGTH,
        DREAM_MESSAGE,
      )
      const member = currentMember(ctx)
      const remainingToday = useClassification(ctx, member)
      const result = mockClassify(content)
      const kept =
        member &&
        ctx.state.dreams.find((item) => item.memberId === member.id && item.content === content)
      return {
        ...result,
        keptDreamId: kept ? kept.id : null,
        classificationToken:
          result.fortune === 'BAD'
            ? null
            : signToken({ ...result, contentHash: contentHash(content), issuedAt: ctx.now }),
        remainingToday,
      }
    },
  },
  {
    method: 'POST',
    path: '/me/dreams',
    handler(ctx) {
      const member = requireMember(ctx)
      const content = requireLength(
        ctx.body.content,
        DREAM_MIN_LENGTH,
        DREAM_MAX_LENGTH,
        DREAM_MESSAGE,
      )
      const classified = verifyClassificationToken(ctx.body.classificationToken, content, ctx.now)
      const { dream } = keepDream(ctx, member.id, content, classified)
      return dreamResponse(ctx.state, dream, member.sellerNewsSeenAt)
    },
  },
  {
    method: 'GET',
    path: '/me/dreams',
    handler(ctx) {
      const member = requireMember(ctx)
      const filter = String(ctx.query.filter ?? 'ALL')
      const status = FILTER_STATUS[filter]
      const page = Math.max(0, Number(ctx.query.page ?? 0))
      const size = Math.min(100, Math.max(1, Number(ctx.query.size ?? 20)))
      const mine = ctx.state.dreams
        .filter((dream) => dream.memberId === member.id && (!status || dream.status === status))
        .sort((a, b) => b.createdAt - a.createdAt || b.id - a.id)
      const slice = mine.slice(page * size, page * size + size)
      return {
        dreams: slice.map((dream) => dreamResponse(ctx.state, dream, member.sellerNewsSeenAt)),
        page,
        size,
        hasNext: mine.length > (page + 1) * size,
        counts: {
          ALL: ctx.state.dreams.filter((dream) => dream.memberId === member.id).length,
          ...Object.fromEntries(
            Object.entries(FILTER_STATUS).map(([key, value]) => [
              key,
              ctx.state.dreams.filter(
                (dream) => dream.memberId === member.id && dream.status === value,
              ).length,
            ]),
          ),
        },
      }
    },
  },
  {
    method: 'DELETE',
    path: '/me/dreams/:dreamId',
    handler(ctx) {
      const member = requireMember(ctx)
      const id = Number(ctx.params.dreamId)
      const dream = ctx.state.dreams.find((item) => item.id === id && item.memberId === member.id)
      if (!dream) {
        throw new ApiError(404, 'D004', '꿈을 찾을 수 없어요.')
      }
      if (dream.status !== 'KEPT') {
        throw new ApiError(409, 'D005', '맡긴 꿈이나 데려간 꿈은 지울 수 없어요.')
      }
      ctx.state.dreams = ctx.state.dreams.filter((item) => item !== dream)
      ctx.state.bubbles = ctx.state.bubbles.filter((item) => item.dreamId !== id)
      ctx.state.auctions = ctx.state.auctions.filter((item) => item.dreamId !== id)
    },
  },
  {
    method: 'POST',
    path: '/me/seller-news/seen',
    handler(ctx) {
      const member = requireMember(ctx)
      member.sellerNewsSeenAt = ctx.now
    },
  },
]
