import { ApiError } from '@/api/ApiError'
import { mockPasswordHash, mockSalt } from '@/api/mock/mockPassword'
import { currentEffect } from '@/api/mock/routes/purchaseRoutes'
import {
  changeBalance,
  meResponse,
  requireLength,
  requireMember,
} from '@/api/mock/routes/routeHelpers'
import {
  EMAIL_MAX_LENGTH,
  EMAIL_PATTERN,
  LOGIN_ID_PATTERN,
  NICKNAME_MAX_LENGTH,
  NICKNAME_MIN_LENGTH,
  PASSWORD_MIN_LENGTH,
  SIGNUP_GIFT,
} from '@/constants/policy'

// docs/api-spec.md 3장 "인증과 회원"을 흉내 냅니다.

/** 실제 서버처럼 profile에 적용 중인 꿈 효과(없으면 null)도 넣습니다. */
function memberSummary(ctx, member) {
  const summary = meResponse(ctx, member)
  return { ...summary, profile: { ...summary.profile, effect: currentEffect(ctx, member.id) } }
}

const NICKNAME_MESSAGE = `닉네임은 ${NICKNAME_MIN_LENGTH}~${NICKNAME_MAX_LENGTH}자로 입력해 주세요.`

function normalizeEmail(value) {
  const email = typeof value === 'string' ? value.trim().toLowerCase() : ''
  if (email.length > EMAIL_MAX_LENGTH || !EMAIL_PATTERN.test(email)) {
    throw new ApiError(400, 'C001', '이메일 형식을 확인해 주세요.')
  }
  return email
}

function requirePassword(value) {
  if (typeof value !== 'string' || value.length < PASSWORD_MIN_LENGTH) {
    throw new ApiError(400, 'C001', `비밀번호는 ${PASSWORD_MIN_LENGTH}자 이상 입력해 주세요.`)
  }
  return value
}

function login(ctx, member) {
  ctx.state.sessionMemberId = member.id
  return { member: memberSummary(ctx, member) }
}

export const authRoutes = [
  {
    method: 'POST',
    path: '/auth/signup',
    handler(ctx) {
      const nickname = requireLength(
        ctx.body.nickname,
        NICKNAME_MIN_LENGTH,
        NICKNAME_MAX_LENGTH,
        NICKNAME_MESSAGE,
      )
      const loginId = String(ctx.body.loginId ?? '')
        .trim()
        .toLowerCase()
      if (!LOGIN_ID_PATTERN.test(loginId)) {
        throw new ApiError(400, 'C001', '아이디는 영문 소문자, 숫자, 밑줄 4~16자로 입력해 주세요.')
      }
      const password = requirePassword(ctx.body.password)
      const email = normalizeEmail(ctx.body.email)
      if (ctx.state.members.some((item) => item.loginId === loginId || item.email === email)) {
        throw new ApiError(409, 'A001', '이미 사용 중인 아이디 또는 이메일이에요.')
      }
      const salt = mockSalt(ctx.random)
      const member = {
        id: ctx.db.nextId('members'),
        loginId,
        email,
        nickname,
        salt,
        passwordHash: mockPasswordHash(password, salt),
        createdAt: ctx.now,
        sellerNewsSeenAt: 0,
      }
      ctx.state.members.push(member)
      ctx.state.wallets[member.id] = 0
      changeBalance(ctx, member.id, SIGNUP_GIFT, '가입 선물')
      return login(ctx, member)
    },
  },
  {
    method: 'POST',
    path: '/auth/login',
    handler(ctx) {
      const key = String(ctx.body.loginIdOrEmail ?? '')
        .trim()
        .toLowerCase()
      const member = ctx.state.members.find((item) => item.loginId === key || item.email === key)
      if (
        !member?.passwordHash ||
        mockPasswordHash(String(ctx.body.password ?? ''), member.salt) !== member.passwordHash
      ) {
        throw new ApiError(401, 'A002', '아이디 또는 비밀번호를 확인해 주세요.')
      }
      return login(ctx, member)
    },
  },
  {
    method: 'POST',
    path: '/auth/logout',
    handler(ctx) {
      requireMember(ctx)
      ctx.state.sessionMemberId = null
    },
  },
  {
    method: 'GET',
    path: '/auth/me',
    handler(ctx) {
      return memberSummary(ctx, requireMember(ctx))
    },
  },
  {
    method: 'PATCH',
    path: '/me/nickname',
    handler(ctx) {
      const member = requireMember(ctx)
      member.nickname = requireLength(
        ctx.body.nickname,
        NICKNAME_MIN_LENGTH,
        NICKNAME_MAX_LENGTH,
        NICKNAME_MESSAGE,
      )
      return { nickname: member.nickname }
    },
  },
]
