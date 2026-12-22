import { gradeOf } from '@/utils/auctionGrade'

/*
 * 목업 서버의 꿈 분류기입니다. 실제 서버는 AI(DreamClassifier)가 분류하고,
 * 목업은 시안의 키워드 규칙을 써서 비슷한 결과를 돌려줍니다.
 */

const BAD_RE =
  /악몽|무서|공포|두려|불안|쫓기|쫓아|도망|죽|피가|피를|다치|떨어지|추락|괴물|귀신|울었|슬펐|잃어버|실패|불길|숨이 막|불이 나/g
const GOOD_RE =
  /행복|기쁘|즐거|따뜻|빛|꽃|선물|웃|성공|합격|행운|반짝|평화|편안|맑|아기|황금|돈|복|친구|열리|열렸|가벼|피어|밝|반가|올랐|오르/g

const SYMBOLS = [
  { re: /문/, subject: '열리는 문은', meaning: '막혀 있던 길이 열리는 상징' },
  {
    re: /계단|산|오르|올랐/,
    subject: '높은 곳으로 오르는 장면은',
    meaning: '한 단계 올라서는 성취의 상징',
  },
  { re: /물|샘|바다|파도/, subject: '맑은 물은', meaning: '새로운 기운이 흘러드는 시작의 상징' },
  {
    re: /돼지|황금|돈|곡식|쌀|들판/,
    subject: '넉넉한 것들은',
    meaning: '복과 풍요가 들어오는 상징',
  },
  { re: /편지|선물|꽃/, subject: '편지와 선물은', meaning: '반가운 소식과 인연의 상징' },
  {
    re: /아기|씨앗|열매|용|호랑이|복숭아/,
    subject: '생명을 품은 것들은',
    meaning: '새로운 생명과 성장의 상징',
  },
  { re: /빛|별|달|해/, subject: '빛과 별은', meaning: '마음이 밝아지고 길이 보이는 상징' },
  { re: /숲|나무|바람|숨/, subject: '숲과 바람은', meaning: '지친 기운이 회복되는 상징' },
]

const TAG_RULES = [
  { re: /문|시험|합격|면접|계단|책/, tag: '합격 응원', mood: '설렘' },
  { re: /물|샘|바다|파도|아침|길|기차/, tag: '새출발', mood: '맑음' },
  { re: /편지|사람|만남|꽃|손|친구/, tag: '인연', mood: '따뜻함' },
  { re: /돼지|황금|돈|들판|금|쌀|곡식/, tag: '풍요', mood: '넉넉함' },
  { re: /산|숨|바람|숲|나무/, tag: '건강', mood: '가뿐함' },
  { re: /씨앗|아기|열매|용|호랑이|복숭아/, tag: '태몽', mood: '포근함' },
]

const DEFAULT_TAG = { tag: '새출발', mood: '맑음' }

const AUCTION_SYMBOL_RE = /별|달|해|꽃|문|빛|물|바다|숲|산|황금|선물|아기/g

function count(text, re) {
  return (text.match(re) ?? []).length
}

/** 길몽 점수. 실제 서버는 AI가 매기고, 목업은 시안처럼 길이와 좋은 상징 수로 계산합니다. */
export function mockDreamScore(text) {
  return Math.min(
    98,
    60 +
      Math.min(15, Math.floor(text.length / 15)) +
      Math.min(20, count(text, GOOD_RE) * 4) +
      Math.min(8, count(text, AUCTION_SYMBOL_RE) * 2),
  )
}

/**
 * @param {string} text 꿈 이야기
 * @returns {{ fortune: 'GOOD' | 'CALM' | 'BAD', tag: string | null, mood: string | null, reading: string, score: number | null, grade: number | null }}
 */
export function mockClassify(text) {
  const symbol = SYMBOLS.find((item) => item.re.test(text))
  const bad = count(text, BAD_RE)
  const good = count(text, GOOD_RE) + (symbol ? 1 : 0)

  if (bad > good) {
    return {
      fortune: 'BAD',
      tag: null,
      mood: null,
      reading:
        '무섭거나 불안한 꿈은 요즘 마음에 쌓인 긴장이 장면으로 나타나는 경우가 많다고 해요. 우리 풍습에서도 흉몽은 말없이 흘려보내면 그만이라고 했어요. 꿈이 앞날을 정하지는 않아요.',
      score: null,
      grade: null,
    }
  }

  const rule = TAG_RULES.find((item) => item.re.test(text)) ?? DEFAULT_TAG
  if (good === 0) {
    return {
      fortune: 'CALM',
      tag: rule.tag,
      mood: '잔잔함',
      reading:
        '길하거나 흉한 기운이 뚜렷하지 않은 잔잔한 꿈이에요. 하루를 정리하는 마음이 그대로 비친 꿈으로 볼 수 있어요.',
      score: null,
      grade: null,
    }
  }
  const score = mockDreamScore(text)
  const prefix = symbol ? `꿈에 나온 ${symbol.subject} ${symbol.meaning}으로 풀이되곤 해요. ` : ''
  return {
    fortune: 'GOOD',
    tag: rule.tag,
    mood: rule.mood,
    reading: `${prefix}전체적으로 ${rule.tag}의 기운이 느껴지는 꿈이에요.`,
    score,
    grade: gradeOf(score),
  }
}
