import { ApiError } from '@/api/ApiError'
import { mockPasswordHash, mockSalt } from '@/api/mock/mockPassword'
import {
  changeBalance,
  meResponse,
  requireLength,
  requireMember,
} from '@/api/mock/routes/routeHelpers'
import {
  LOGIN_ID_PATTERN,
  NICKNAME_MAX_LENGTH,
  NICKNAME_MIN_LENGTH,
  PASSWORD_MIN_LENGTH,
  SIGNUP_GIFT,
  VERIFICATION_CODE_MINUTES,
} from '@/constants/policy'

// docs/api-spec.md 3장 "인증과 회원"을 흉내 냅니다.

const PURPOSES = ['SIGNUP', 'RECOVER']
const NICKNAME_MESSAGE = `닉네임은 ${NICKNAME_MIN_LENGTH}~${NICKNAME_MAX_LENGTH}자로 입력해 주세요.`

function normalizeEmail(value) {
  const email = typeof value === 'string' ? value.trim().toLowerCase() : ''
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    throw new ApiError(400, 'C001', '이메일 형식을 확인해 주세요.')
  }
  return email
}

function requirePurpose(value) {
  if (!PURPOSES.includes(value)) {
    throw new ApiError(400, 'C001', '잘못된 요청이에요.')
  }
  return value
}

function requirePassword(value) {
  if (typeof value !== 'string' || value.length < PASSWORD_MIN_LENGTH) {
    throw new ApiError(400, 'C001', `비밀번호는 ${PASSWORD_MIN_LENGTH}자 이상 입력해 주세요.`)
  }
  return value
}

/** 인증 확인 때 받은 표를 꺼냅니다. 한 번 쓰면 사라집니다. */
function useVerificationToken(ctx, token, purpose) {
  const index = ctx.state.verificationTokens.findIndex(
    (item) => item.token === token && item.purpose === purpose && item.expiresAt > ctx.now,
  )
  if (index === -1) {
    throw new ApiError(400, 'A004', '이메일 인증을 먼저 완료해 주세요.')
  }
  return ctx.state.verificationTokens.splice(index, 1)[0]
}

function login(ctx, member) {
  ctx.state.sessionMemberId = member.id
  return { member: meResponse(ctx, member) }
}

export const authRoutes = [
  {
    method: 'POST',
    path: '/auth/email-verifications',
    handler(ctx) {
      const email = normalizeEmail(ctx.body.email)
      const purpose = requirePurpose(ctx.body.purpose)
      if (purpose === 'RECOVER' && !ctx.state.members.some((item) => item.email === email)) {
        throw new ApiError(404, 'A005', '가입된 이메일을 찾을 수 없어요.')
      }
      const code = String(100000 + Math.floor(ctx.random() * 900000))
      ctx.state.emailVerifications = ctx.state.emailVerifications.filter(
        (item) => !(item.email === email && item.purpose === purpose),
      )
      ctx.state.emailVerifications.push({
        email,
        purpose,
        code,
        expiresAt: ctx.now + VERIFICATION_CODE_MINUTES * 60_000,
      })
      // 실제 서버는 메일로 보내고 응답에 번호를 넣지 않습니다. 목업이라 화면에 보여 주려고 돌려줍니다.
      return { mockCode: code }
    },
  },
  {
    method: 'POST',
    path: '/auth/email-verifications/confirm',
    handler(ctx) {
      const email = normalizeEmail(ctx.body.email)
      const purpose = requirePurpose(ctx.body.purpose)
      const found = ctx.state.emailVerifications.find(
        (item) =>
          item.email === email &&
          item.purpose === purpose &&
          item.code === String(ctx.body.code ?? '').trim() &&
          item.expiresAt > ctx.now,
      )
      if (!found) {
        throw new ApiError(400, 'A003', '인증번호를 다시 확인해 주세요.')
      }
      ctx.state.emailVerifications = ctx.state.emailVerifications.filter((item) => item !== found)
      const token = `verify-${ctx.db.nextId('verificationTokens')}-${Math.floor(ctx.random() * 1e9)}`
      ctx.state.verificationTokens.push({ token, email, purpose, expiresAt: found.expiresAt })
      return { verificationToken: token }
    },
  },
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
      const verified = useVerificationToken(ctx, ctx.body.verificationToken, 'SIGNUP')
      if (normalizeEmail(ctx.body.email) !== verified.email) {
        throw new ApiError(400, 'A004', '이메일 인증을 먼저 완료해 주세요.')
      }
      if (
        ctx.state.members.some((item) => item.loginId === loginId || item.email === verified.email)
      ) {
        throw new ApiError(409, 'A001', '이미 사용 중인 아이디 또는 이메일이에요.')
      }
      const salt = mockSalt(ctx.random)
      const member = {
        id: ctx.db.nextId('members'),
        loginId,
        email: verified.email,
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
      return meResponse(ctx, requireMember(ctx))
    },
  },
  {
    method: 'POST',
    path: '/auth/recover-id',
    handler(ctx) {
      const verified = useVerificationToken(ctx, ctx.body.verificationToken, 'RECOVER')
      const member = ctx.state.members.find((item) => item.email === verified.email)
      if (!member) {
        throw new ApiError(404, 'A005', '계정을 찾을 수 없어요.')
      }
      return { loginId: member.loginId }
    },
  },
  {
    method: 'POST',
    path: '/auth/password-reset',
    handler(ctx) {
      const password = requirePassword(ctx.body.newPassword)
      const verified = useVerificationToken(ctx, ctx.body.verificationToken, 'RECOVER')
      const loginId = String(ctx.body.loginId ?? '')
        .trim()
        .toLowerCase()
      const member = ctx.state.members.find(
        (item) => item.email === verified.email && item.loginId === loginId,
      )
      if (!member) {
        throw new ApiError(422, 'A006', '아이디와 이메일이 일치하지 않아요.')
      }
      member.salt = mockSalt(ctx.random)
      member.passwordHash = mockPasswordHash(password, member.salt)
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
