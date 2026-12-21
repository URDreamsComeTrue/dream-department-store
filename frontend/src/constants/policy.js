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
export const CLASSIFICATIONS_PER_DAY = 1
export const STARLIGHT_HISTORY_SIZE = 30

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
export const VERIFICATION_CODE_MINUTES = 10
