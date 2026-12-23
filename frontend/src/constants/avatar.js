// 마이페이지 캐릭터 꾸미기 (F34). 고를 수 있는 값은 서버(PUT /me/profile)도 같은 목록으로 검증합니다.

export const AVATAR_SPRITES = Object.freeze({
  girl: Object.freeze([
    '.....KKKKKK.....',
    '....KHHHHHHK....',
    '...KHHhhHHHHK...',
    '..KHHHHHHHHHHK..',
    '..KHHSSSSSSHHK..',
    '..KHSSSSSSSSHK..',
    '..KHSESSSSESHK..',
    '..KHSBSSSSBSHK..',
    '..KHSSSBSSSSHK..',
    '..KHHSSSSSSHHK..',
    '..KHHHPPPPHHHK..',
    '..KHHPWWWWPHHK..',
    '..KHPPPTTPPPHK..',
    '..KHPPPPPPPPHK..',
    '..KHPPPPPPPPHK..',
    '..KHPPPPPPPPHK..',
    '...KPPPPPPPPK...',
    '...KPPPPPPPPK...',
    '....KKKKKKKK....',
    '....KRR..RRK....',
    '....KK....KK....',
  ]),
  boy: Object.freeze([
    '.....KKKKKK.....',
    '....KHHHHHHK....',
    '...KHHHHHHHHK...',
    '..KHHHHHHHHHHK..',
    '..KHSSSSSSSSHK..',
    '..KSSSSSSSSSSK..',
    '..KSESSSSESSSK..',
    '..KSBSSSSBSSSK..',
    '..KSSSSBSSSSSK..',
    '...KSSSSSSSSK...',
    '....KKSSSSKK....',
    '...KRRWWWWRRK...',
    '..KRRRRRRRRRRK..',
    '..KRRRTTRRRRRK..',
    '...KRRRRRRRRK...',
    '....KRRRRRRK....',
    '....KRRKKRRK....',
    '....KRR..RRK....',
    '...KRRK..KRRK...',
    '...KKKK..KKKK...',
  ]),
  // 잠꾸러기: 수면 모자(C, 띠 w)와 잠옷 차림. T는 단추, M은 입
  sleepy: Object.freeze([
    '........KKK.KK..',
    '.......KCCCKYYK.',
    '......KCCCCCKK..',
    '.....KCCCCCCK...',
    '...KKwwwwwwwwK..',
    '..KSSSSSSSSSSSK.',
    '..KSSSSSSSSSSSK.',
    '..KSSESSSSSESSK.',
    '..KSBSSSSSSSBSK.',
    '..KSSSSSMMSSSSK.',
    '...KSSSSSSSSSK..',
    '...KPPPPPPPPPK..',
    '..KPPPPPTPPPPPK.',
    '..KPPPPPPPPPPPK.',
    '..KPPPPPTPPPPPK.',
    '..KPPPPPPPPPPPK.',
    '...KPPPPPPPPPK..',
    '....KKKKKKKKK...',
    '....KSSK.KSSK...',
    '....KKK...KKK...',
  ]),
})

export const ACCESSORY_SPRITES = Object.freeze({
  bow: Object.freeze(['.PP.PP.', 'PPPPPPP', '.PPPPP.', '..PPP..']),
  crown: Object.freeze(['..Y.Y..', '.YYYYY.', 'YYYYYYY', '.YYYYY.']),
  flower: Object.freeze(['..P.P..', '.PPPPP.', 'PPPYPPP', '.PPPPP.', '..P.P..']),
  hat: Object.freeze(['..KKK..', '.KHHHK.', 'KHHHHHK', 'KKKKKKK']),
})

export const HAIR_COLORS = Object.freeze({ brown: '#5a3d36', gold: '#e2ac52', purple: '#8c6baa' })
export const OUTFIT_COLORS = Object.freeze({ pink: '#df86a6', blue: '#5f8fc9', purple: '#a082c4' })
export const SKIN_COLORS = Object.freeze({ peach: '#f6d2b0', warm: '#c9966f', deep: '#895c48' })
export const EYE_COLORS = Object.freeze({ night: '#1a1530', amber: '#82512c', violet: '#574179' })
export const OUTFIT_DETAIL_COLORS = Object.freeze({ gold: '#f7d985', silver: '#e6e3f0' })

/** 잠꾸러기는 파스텔 색을 씁니다. 저장되는 값은 다른 캐릭터와 같습니다. */
export const SLEEPY_COLORS = Object.freeze({
  cap: Object.freeze({ brown: '#a07e6c', gold: '#e2ac52', purple: '#8f7fd6' }),
  pajamas: Object.freeze({ pink: '#f5b8cc', blue: '#a9d8f5', purple: '#c9b6f0' }),
  skin: Object.freeze({ peach: '#ffe6cf', warm: '#e0b48f', deep: '#a8775e' }),
  button: Object.freeze({ gold: '#f7d985', silver: '#ffffff' }),
  capBand: '#fff4da',
  pompom: '#ffe28a',
  mouth: '#c86a7a',
})

/** 마이페이지의 캐릭터 고르기 버튼 순서 */
export const AVATAR_CHOICES = Object.freeze([
  ['sleepy', '잠꾸러기'],
  ['girl', '여자 캐릭터'],
  ['boy', '남자 캐릭터'],
])

/** 캐릭터를 고르면 함께 바뀌는 기본 꾸미기 */
export const AVATAR_PRESETS = Object.freeze({
  girl: { avatar: 'girl', hair: 'long', hairColor: 'brown', outfit: 'pink' },
  boy: { avatar: 'boy', hair: 'short', hairColor: 'brown', outfit: 'blue' },
  sleepy: { avatar: 'sleepy', hairColor: 'purple', outfit: 'blue', accessory: 'none' },
})

/** 꾸미기 줄: 화면에 보이는 순서대로 */
export const CUSTOMIZE_ROWS = Object.freeze([
  {
    key: 'hair',
    label: '머리 모양',
    options: [
      ['long', '긴 머리'],
      ['bob', '단발'],
      ['short', '짧은 머리'],
    ],
  },
  {
    key: 'hairColor',
    label: '머리 색',
    options: [
      ['brown', '밤색'],
      ['gold', '금빛'],
      ['purple', '보라빛'],
    ],
  },
  {
    key: 'skinTone',
    label: '피부색',
    options: [
      ['peach', '복숭아빛'],
      ['warm', '따뜻한 갈색'],
      ['deep', '짙은 갈색'],
    ],
  },
  {
    key: 'eyeColor',
    label: '눈 색',
    options: [
      ['night', '밤빛'],
      ['amber', '호박빛'],
      ['violet', '보라빛'],
    ],
  },
  {
    key: 'outfit',
    label: '옷',
    options: [
      ['pink', '분홍 드레스'],
      ['blue', '파랑 제복'],
      ['purple', '보라 로브'],
    ],
  },
  {
    key: 'outfitDetail',
    label: '옷 장식',
    options: [
      ['gold', '금빛 단추'],
      ['silver', '은빛 단추'],
      ['none', '장식 없음'],
    ],
  },
  {
    key: 'accessory',
    label: '소품',
    options: [
      ['none', '없음'],
      ['bow', '리본'],
      ['crown', '별 왕관'],
      ['flower', '꽃핀'],
      ['hat', '작은 모자'],
    ],
  },
])

/** 잠꾸러기는 머리 대신 모자와 잠옷을 고르므로 줄 이름과 옷 이름이 달라집니다. */
const SLEEPY_ROWS = Object.freeze({
  hairColor: { label: '모자 색' },
  outfit: {
    label: '잠옷',
    options: [
      ['pink', '분홍 잠옷'],
      ['blue', '하늘 잠옷'],
      ['purple', '보라 잠옷'],
    ],
  },
  outfitDetail: { label: '단추' },
})

/**
 * 고른 캐릭터에 맞는 꾸미기 줄. 잠꾸러기는 머리 모양을 고르지 않습니다.
 * @param {string} avatar
 */
export function customizeRowsFor(avatar) {
  if (avatar !== 'sleepy') return CUSTOMIZE_ROWS
  return CUSTOMIZE_ROWS.filter((row) => row.key !== 'hair').map((row) => ({
    ...row,
    ...SLEEPY_ROWS[row.key],
  }))
}

/** 꿈 효과가 적용 중일 때 캐릭터 둘레에 뜨는 기호 (기운별) */
export const AURA_SYMBOLS = Object.freeze({
  '합격 응원': ['✦', '★', '✧', '✦', '★', '✧'],
  새출발: ['◌', '◦', '✧', '◌', '◦', '✧'],
  인연: ['♥', '♡', '♥', '♡', '♥', '♡'],
  풍요: ['◆', '✦', '◆', '✦', '◆', '✦'],
  건강: ['❀', '✿', '❀', '✿', '❀', '✿'],
  태몽: ['☾', '✧', '☽', '✧', '☾', '✧'],
})

/** 꿈 효과의 빛 색 (기운별). main은 빛과 기호, deep은 마이페이지 무대 배경에 씁니다. */
export const AURA_COLORS = Object.freeze({
  '합격 응원': { main: '#ffe275', deep: '#725792' },
  새출발: { main: '#8dd4f1', deep: '#3a80ae' },
  인연: { main: '#ffa6d1', deep: '#a44b83' },
  풍요: { main: '#ffc879', deep: '#9e6730' },
  건강: { main: '#a5df82', deep: '#4c8656' },
  태몽: { main: '#c9b1ff', deep: '#7457a8' },
})

/** @param {string} tag 목록에 없는 기운이면 합격 응원 색 */
export function auraColor(tag) {
  return AURA_COLORS[tag] ?? AURA_COLORS['합격 응원']
}

/** 하트는 글자가 꽉 차 보여서 다른 기호보다 덜 키웁니다. */
const HEART_SIZE = 1.15
const SYMBOL_SIZE = 1.3

/**
 * 캐릭터 둘레에 띄울 기호와 크기 배율
 * @param {string} tag
 * @param {number} [count] 앞에서부터 쓸 개수
 */
export function auraSymbols(tag, count) {
  return {
    symbols: (AURA_SYMBOLS[tag] ?? AURA_SYMBOLS['합격 응원']).slice(0, count),
    size: tag === '인연' ? HEART_SIZE : SYMBOL_SIZE,
  }
}
