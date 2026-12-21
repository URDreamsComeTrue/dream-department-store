import { ATTENDANCE_REWARD, STREAK_3_BONUS, STREAK_7_BONUS } from '@/constants/policy'
import { addDays } from '@/utils/seoulDate'

/**
 * 연속 출석 일수. 오늘 출석했으면 오늘부터, 아직이면 어제부터 거꾸로 셉니다.
 * @param {Iterable<string>} dates 출석한 날 'YYYY-MM-DD'
 * @param {string} today 서울 날짜
 */
export function streakOf(dates, today) {
  const set = new Set(dates)
  let day = set.has(today) ? today : addDays(today, -1)
  let count = 0
  while (set.has(day)) {
    count += 1
    day = addDays(day, -1)
  }
  return count
}

/**
 * 출석 보상. 매일 10, 연속 3일째 +20, 연속 7의 배수 일째 +50
 * @param {number} streak 오늘을 포함한 연속 일수
 */
export function attendanceReward(streak) {
  let bonus = 0
  if (streak === 3) bonus = STREAK_3_BONUS
  else if (streak >= 7 && streak % 7 === 0) bonus = STREAK_7_BONUS
  return { reward: ATTENDANCE_REWARD + bonus, bonus }
}

/**
 * 월요일부터 시작하는 달력 칸. 앞쪽 빈칸은 null
 * @param {number} year
 * @param {number} month 1~12
 * @returns {Array<{ day: number, date: string } | null>}
 */
export function calendarCells(year, month) {
  const first = new Date(Date.UTC(year, month - 1, 1))
  const last = new Date(Date.UTC(year, month, 0)).getUTCDate()
  const blank = (first.getUTCDay() + 6) % 7
  const cells = Array.from({ length: blank }, () => null)
  for (let day = 1; day <= last; day += 1) {
    cells.push({
      day,
      date: `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`,
    })
  }
  return cells
}

/** 'YYYY-MM'에 달 수를 더합니다. @param {string} yearMonth @param {number} delta */
export function shiftMonth(yearMonth, delta) {
  const [year, month] = yearMonth.split('-').map(Number)
  const date = new Date(Date.UTC(year, month - 1 + delta, 1))
  return `${date.getUTCFullYear()}-${String(date.getUTCMonth() + 1).padStart(2, '0')}`
}
