import { describe, expect, it } from 'vitest'
import { splitPhrases } from '@/utils/phraseSplitter'

const joined = (segments) => segments.map((segment) => segment.text).join('')
const phrases = (segments) => segments.filter((s) => s.phrase).map((s) => s.text)

describe('splitPhrases', () => {
  it('짧은 문장은 나누지 않는다', () => {
    expect(splitPhrases('별이 머무는 밤,')).toEqual([{ text: '별이 머무는 밤,', phrase: false }])
  })

  it('~요. ~도 같은 절 끝에서 나눠 덩어리로 묶는다', () => {
    const text = '공짜로 받은 꿈은 효력이 없대요. 작은 꿈값이라도 꼭 건네요.'

    const segments = splitPhrases(text)

    expect(phrases(segments)).toEqual([
      '공짜로 받은 꿈은 효력이 없대요.',
      '작은 꿈값이라도',
      '꼭 건네요.',
    ])
    expect(joined(segments)).toBe(text)
  })

  it('긴 절은 조사 뒤에서 한 번 더 나눈다', () => {
    const text =
      '꿈을 기록하고, 좋은 기운은 간직하고, 무거운 밤은 내려놓는 작은 백화점입니다. 오늘의 꿈은 1층 접수처에서 들려주세요.'

    const segments = splitPhrases(text)

    expect(phrases(segments)).toContain('오늘의 꿈은 1층 접수처에서')
    expect(joined(segments)).toBe(text)
  })

  it('빈 문자열도 안전하게 처리한다', () => {
    expect(splitPhrases('')).toEqual([{ text: '', phrase: false }])
  })
})
