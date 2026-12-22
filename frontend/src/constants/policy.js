// 기획이 바뀔 수 있는 비즈니스 규칙 값입니다. (CLAUDE.md 공통 규칙 7)
// 화면 문구와 목업 서버가 모두 이 파일을 읽습니다. 실제 판정은 백엔드 정책 상수가 기준입니다.

export const BUBBLE_PRICE = 30
export const SIGNUP_GIFT = 100
export const REVIEW_REWARD = 10

export const ATTENDANCE_REWARD = 10
export const STREAK_3_BONUS = 20
export const STREAK_7_BONUS = 50

export const STAR_CATCHER_SECONDS = 30
export const STAR_CATCHER_PLAYS_PER_DAY = 3
export const STAR_CATCHER_MAX_REWARD = 20

export const EFFECT_HOURS = 24
export const CLASSIFICATIONS_PER_DAY = 3
export const STARLIGHT_HISTORY_SIZE = 30

/** 경매가 열려 있는 시간 */
export const AUCTION_HOURS = 48
/** 다음 입찰은 현재가보다 최소 이만큼 높아야 합니다. 첫 입찰은 시작가 그대로 할 수 있습니다. */
export const AUCTION_MIN_BID_RAISE = 10
export const AUCTION_START_PRICE_PER_GRADE = 20
/** 2성, 3성, 4성, 5성이 되는 최소 점수 */
export const AUCTION_GRADE_SCORES = Object.freeze([60, 70, 80, 90])
/** 특별관에서 거르기로 볼 수 있는 마감된 경매 개수 */
export const AUCTION_ENDED_LIST_SIZE = 30

export const DREAM_MIN_LENGTH = 5
export const DREAM_MAX_LENGTH = 600
export const NOTE_MIN_LENGTH = 2
export const NOTE_MAX_LENGTH = 300
export const BUYER_NOTE_MAX_LENGTH = 60
export const SELLER_NOTE_MAX_LENGTH = 80
export const REVIEW_MESSAGE_MAX_LENGTH = 80

export const NICKNAME_MIN_LENGTH = 2
export const NICKNAME_MAX_LENGTH = 16
export const LOGIN_ID_PATTERN = /^[a-z0-9_]{4,16}$/
export const PASSWORD_MIN_LENGTH = 8
/** 이메일은 형식만 봅니다. backend MemberPolicy와 같습니다 */
export const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
export const EMAIL_MAX_LENGTH = 254
