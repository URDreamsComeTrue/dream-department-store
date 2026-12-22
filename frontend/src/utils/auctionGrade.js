import { AUCTION_GRADE_SCORES, AUCTION_START_PRICE_PER_GRADE } from '@/constants/policy'

const MAX_GRADE = AUCTION_GRADE_SCORES.length + 1

/** AI 점수를 별 등급(1~5)으로 바꿉니다. @param {number} score */
export function gradeOf(score) {
  return 1 + AUCTION_GRADE_SCORES.filter((minimum) => score >= minimum).length
}

/** 별 등급에 따른 경매 시작가 @param {number} grade */
export function startPriceOf(grade) {
  return grade * AUCTION_START_PRICE_PER_GRADE
}

/** "★★★☆☆" 같은 별 글자 @param {number} grade */
export function gradeStars(grade) {
  return '★'.repeat(grade) + '☆'.repeat(MAX_GRADE - grade)
}
