// 한국어 문장을 "문맥 단위(절)"로 묶습니다. 묶인 덩어리는 화면에서 줄이 모자라면 통째로 아랫줄로 넘어가서
// "간직하고, 무거운 / 밤은" 처럼 어색하게 끊기지 않습니다. (시안의 phraseNode 로직을 순수 함수로 옮김)

// 이 글자로 끝나는 어절 뒤에서 절을 나눕니다. (~고, ~며, ~요. 등)
const BREAK_AFTER = /([.,!?·:)\]…」』]|[고며면서데만게요다니죠도록나야지]$)/
// 덩어리가 이보다 길면 조사 뒤에서 한 번 더 나눕니다.
const PHRASE_MAX = 22
const SUB_BREAK = /([이가을를에와과]|으로|에서|에게|까지|부터|처럼)$/
const MIN_TEXT_LENGTH = 14

const isSpaces = (chunk) => /^ +$/.test(chunk)

function splitAfter(text, pattern) {
  const chunks = []
  let current = ''
  for (const word of text.split(/( +)/)) {
    if (isSpaces(word) && pattern.test(current.trim())) {
      chunks.push(current, word)
      current = ''
    } else {
      current += word
    }
  }
  if (current) {
    chunks.push(current)
  }
  return chunks
}

/**
 * @param {string} text 원문
 * @returns {{ text: string, phrase: boolean }[]} phrase가 true인 조각은 줄바꿈 없이 한 덩어리로 보여 줍니다.
 *   조각의 text를 이어 붙이면 항상 원문과 같습니다.
 */
export function splitPhrases(text) {
  if (!text || text.length < MIN_TEXT_LENGTH || !text.includes(' ')) {
    return [{ text: text ?? '', phrase: false }]
  }

  const clauses = splitAfter(text, BREAK_AFTER)
  const pieces = clauses.filter((chunk) => !isSpaces(chunk) && chunk.trim())
  if (pieces.length < 2) {
    return [{ text, phrase: false }]
  }

  const chunks = clauses.flatMap((chunk) =>
    isSpaces(chunk) || chunk.trim().length <= PHRASE_MAX ? [chunk] : splitAfter(chunk, SUB_BREAK),
  )

  const segments = []
  for (const chunk of chunks) {
    const trimmed = chunk.trim()
    if (isSpaces(chunk) || !trimmed || trimmed.length > PHRASE_MAX || !trimmed.includes(' ')) {
      segments.push({ text: chunk, phrase: false })
      continue
    }
    const leading = chunk.match(/^ */)[0]
    const trailing = chunk.match(/ *$/)[0]
    if (leading) segments.push({ text: leading, phrase: false })
    segments.push({ text: trimmed, phrase: true })
    if (trailing) segments.push({ text: trailing, phrase: false })
  }
  return segments
}
