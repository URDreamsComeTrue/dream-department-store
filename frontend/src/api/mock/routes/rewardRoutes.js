import { ApiError } from '@/api/ApiError'
import { changeBalance, requireMember, toIso } from '@/api/mock/routes/routeHelpers'
import {
  STAR_CATCHER_MAX_REWARD,
  STAR_CATCHER_PLAYS_PER_DAY,
  STARLIGHT_HISTORY_SIZE,
} from '@/constants/policy'
import { attendanceReward, streakOf } from '@/utils/attendance'
import { seoulDateKey } from '@/utils/seoulDate'

// docs/api-spec.md 8장 "별빛 수첩"을 흉내 냅니다.

function attendedDates(state, memberId) {
  return state.attendances.filter((item) => item.memberId === memberId).map((item) => item.date)
}

function playsToday(state, memberId, today) {
  return state.starCatcherPlays.filter((item) => item.memberId === memberId && item.date === today)
    .length
}

export const rewardRoutes = [
  {
    method: 'GET',
    path: '/wallets/me',
    handler(ctx) {
      const member = requireMember(ctx)
      return { balance: ctx.state.wallets[member.id] ?? 0 }
    },
  },
  {
    method: 'GET',
    path: '/me/starlight-history',
    handler(ctx) {
      const member = requireMember(ctx)
      const size = Math.min(100, Math.max(1, Number(ctx.query.size ?? STARLIGHT_HISTORY_SIZE)))
      return {
        history: ctx.state.ledger
          .filter((item) => item.memberId === member.id)
          .sort((a, b) => b.at - a.at || b.id - a.id)
          .slice(0, size)
          .map((item) => ({
            id: item.id,
            at: toIso(item.at),
            amount: item.amount,
            reason: item.reason,
          })),
      }
    },
  },
  {
    method: 'GET',
    path: '/attendances',
    handler(ctx) {
      const member = requireMember(ctx)
      const today = seoulDateKey(ctx.now)
      const month = /^\d{4}-\d{2}$/.test(String(ctx.query.month ?? ''))
        ? String(ctx.query.month)
        : today.slice(0, 7)
      const dates = attendedDates(ctx.state, member.id)
      return {
        month,
        dates: dates.filter((date) => date.startsWith(month)).sort(),
        checkedInToday: dates.includes(today),
        streak: streakOf(dates, today),
      }
    },
  },
  {
    method: 'POST',
    path: '/attendances',
    handler(ctx) {
      const member = requireMember(ctx)
      const today = seoulDateKey(ctx.now)
      // 실제 서버: UNIQUE(member_id, attend_date)라 같은 날 두 번째 INSERT는 실패합니다.
      if (attendedDates(ctx.state, member.id).includes(today)) {
        throw new ApiError(409, 'W001', '오늘은 이미 출석했어요.')
      }
      ctx.state.attendances.push({ memberId: member.id, date: today })
      const streak = streakOf(attendedDates(ctx.state, member.id), today)
      const { reward, bonus } = attendanceReward(streak)
      const balance = changeBalance(
        ctx,
        member.id,
        reward,
        bonus ? `연속 ${streak}일 출석` : '출석',
      )
      return { reward, streak, balance }
    },
  },
  {
    method: 'GET',
    path: '/me/star-catcher/today',
    handler(ctx) {
      const member = requireMember(ctx)
      const used = playsToday(ctx.state, member.id, seoulDateKey(ctx.now))
      return { remainingPlays: Math.max(0, STAR_CATCHER_PLAYS_PER_DAY - used) }
    },
  },
  {
    method: 'POST',
    path: '/me/star-catcher/plays',
    handler(ctx) {
      const member = requireMember(ctx)
      const caught = Number(ctx.body.caughtStars)
      if (!Number.isInteger(caught) || caught < 0) {
        throw new ApiError(400, 'C001', '잡은 별빛 수를 다시 확인해 주세요.')
      }
      const today = seoulDateKey(ctx.now)
      const used = playsToday(ctx.state, member.id, today)
      if (used >= STAR_CATCHER_PLAYS_PER_DAY) {
        throw new ApiError(409, 'W002', '오늘 게임은 모두 했어요. 내일 다시 만나요.')
      }
      ctx.state.starCatcherPlays.push({ memberId: member.id, date: today, caught })
      const reward = Math.min(STAR_CATCHER_MAX_REWARD, caught)
      const balance = reward
        ? changeBalance(ctx, member.id, reward, '미니게임 완료')
        : (ctx.state.wallets[member.id] ?? 0)
      return { reward, remainingPlays: STAR_CATCHER_PLAYS_PER_DAY - used - 1, balance }
    },
  },
]
