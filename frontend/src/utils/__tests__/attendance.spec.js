import { describe, expect, it } from 'vitest'
import { attendanceReward, calendarCells, shiftMonth, streakOf } from '@/utils/attendance'

describe('attendance', () => {
  it('오늘 출석 전이면 어제부터 연속 일수를 센다', () => {
    const dates = ['2026-12-18', '2026-12-19', '2026-12-20']
    expect(streakOf(dates, '2026-12-21')).toBe(3)
    expect(streakOf([...dates, '2026-12-21'], '2026-12-21')).toBe(4)
    expect(streakOf(['2026-12-19'], '2026-12-21')).toBe(0)
  })

  it('3일째 +20, 7의 배수 일째 +50을 더한다', () => {
    expect(attendanceReward(1).reward).toBe(10)
    expect(attendanceReward(3).reward).toBe(30)
    expect(attendanceReward(6).reward).toBe(10)
    expect(attendanceReward(7).reward).toBe(60)
    expect(attendanceReward(14).reward).toBe(60)
  })

  it('달력은 월요일부터 시작한다', () => {
    // 2026-12-01은 화요일이라 앞에 빈칸 하나
    const cells = calendarCells(2026, 12)
    expect(cells[0]).toBeNull()
    expect(cells[1]).toEqual({ day: 1, date: '2026-12-01' })
    expect(cells.filter(Boolean)).toHaveLength(31)
  })

  it('달을 넘기면 해도 바뀐다', () => {
    expect(shiftMonth('2026-12', 1)).toBe('2027-01')
    expect(shiftMonth('2026-01', -1)).toBe('2025-12')
  })
})
