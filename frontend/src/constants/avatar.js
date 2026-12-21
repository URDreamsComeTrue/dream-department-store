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

/** 캐릭터를 고르면 함께 바뀌는 기본 꾸미기 */
export const AVATAR_PRESETS = Object.freeze({
  girl: { avatar: 'girl', hair: 'long', outfit: 'pink' },
  boy: { avatar: 'boy', hair: 'short', outfit: 'blue' },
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

/** 꿈 효과가 적용 중일 때 캐릭터 둘레에 뜨는 기호 (기운별) */
export const AURA_SYMBOLS = Object.freeze({
  '합격 응원': ['✦', '★', '✧', '✦', '★', '✧'],
  새출발: ['◌', '◦', '✧', '◌', '◦', '✧'],
  인연: ['♥', '♡', '♥', '♡', '♥', '♡'],
  풍요: ['◆', '✦', '◆', '✦', '◆', '✦'],
  건강: ['❀', '✿', '❀', '✿', '❀', '✿'],
  태몽: ['☾', '✧', '☽', '✧', '☾', '✧'],
})
