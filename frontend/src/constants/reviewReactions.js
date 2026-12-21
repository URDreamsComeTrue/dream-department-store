// 고마운 마음 전하기에서 고르는 반응 (F25). 서버에는 code로 보냅니다.
export const REVIEW_REACTIONS = Object.freeze([
  { code: 'LIKED', label: '마음에 들었어요', mark: '♥' },
  { code: 'HELPED', label: '힘이 됐어요', mark: '✦' },
  { code: 'GOOD_THING', label: '좋은 일이 있었어요', mark: '☀' },
  { code: 'CALMED', label: '마음이 편해졌어요', mark: '☾' },
])

export const REVIEW_REACTION_CODES = Object.freeze(REVIEW_REACTIONS.map((item) => item.code))

/** @param {string} code */
export function reactionLabel(code) {
  const found = REVIEW_REACTIONS.find((item) => item.code === code)
  return found ? `${found.mark} ${found.label}` : code
}
