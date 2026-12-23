// 출석, 미니게임, 꿈 분류 횟수는 모두 서울 날짜로 셉니다. (서버도 같은 기준)
const SEOUL_DATE_FORMAT = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Seoul' })
const SEOUL_TIME_FORMAT = new Intl.DateTimeFormat('ko-KR', {
  timeZone: 'Asia/Seoul',
  month: 'numeric',
  day: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
})

/**
 * 시각(ms)을 서울 기준 'YYYY-MM-DD' 문자열로 바꿉니다.
 * @param {number} ms
 */
export function seoulDateKey(ms) {
  return SEOUL_DATE_FORMAT.format(new Date(ms))
}

/**
 * 'YYYY-MM-DD'에 날짜를 더하거나 뺀 'YYYY-MM-DD'를 돌려줍니다.
 * @param {string} dateKey
 * @param {number} days
 */
export function addDays(dateKey, days) {
  const date = new Date(`${dateKey}T00:00:00Z`)
  date.setUTCDate(date.getUTCDate() + days)
  return date.toISOString().slice(0, 10)
}

/**
 * ISO 시각 문자열이나 ms를 "12. 21. 오후 02:30" 같은 짧은 서울 시각으로 보여 줍니다.
 * @param {string | number | null | undefined} value
 */
export function formatSeoulTime(value) {
  if (value === null || value === undefined || value === '') {
    return ''
  }
  return SEOUL_TIME_FORMAT.format(new Date(value))
}

/**
 * ISO 시각 문자열이나 ms를 "12월 21일" 같은 서울 날짜로 보여 줍니다.
 * @param {string | number} value
 */
export function formatSeoulDay(value) {
  const [, month, day] = seoulDateKey(new Date(value).getTime()).split('-')
  return `${Number(month)}월 ${Number(day)}일`
}

/**
 * 남은 시간을 "1일 3시간", "2시간 5분" 같은 글로 바꿉니다. 1분보다 적게 남아도 1분으로 보여 줍니다.
 * @param {number} untilMs 끝나는 시각
 * @param {number} nowMs 지금 시각
 */
export function leftText(untilMs, nowMs) {
  const minutes = Math.max(1, Math.ceil((untilMs - nowMs) / 60000))
  const days = Math.floor(minutes / 1440)
  const hours = Math.floor((minutes % 1440) / 60)
  const rest = minutes % 60
  return [days ? `${days}일` : '', hours ? `${hours}시간` : '', days ? '' : `${rest}분`]
    .filter(Boolean)
    .join(' ')
}
