import { describe, expect, it } from 'vitest'
import { addDays, formatSeoulDay, leftText, seoulDateKey } from '@/utils/seoulDate'

describe('seoulDate', () => {
  it('UTC 15시는 서울 기준 다음 날이다', () => {
    expect(seoulDateKey(Date.UTC(2026, 11, 20, 15, 0, 0))).toBe('2026-12-21')
    expect(seoulDateKey(Date.UTC(2026, 11, 20, 14, 59, 0))).toBe('2026-12-20')
  })

  it('서울 날짜를 몇 월 며칠로 보여 준다', () => {
    expect(formatSeoulDay('2026-12-20T15:00:00Z')).toBe('12월 21일')
    expect(formatSeoulDay(Date.UTC(2026, 0, 5, 3, 0, 0))).toBe('1월 5일')
  })

  it('날짜를 더하고 뺄 때 달과 해를 넘긴다', () => {
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01')
    expect(addDays('2026-03-01', -1)).toBe('2026-02-28')
  })

  it('남은 시간을 일, 시간, 분으로 보여 준다', () => {
    const now = 0
    expect(leftText(now + 90 * 60_000, now)).toBe('1시간 30분')
    expect(leftText(now + 26 * 3600_000, now)).toBe('1일 2시간')
    expect(leftText(now + 10_000, now)).toBe('1분')
  })
})
