// 시안의 도트 그림 데이터. 한 글자가 한 픽셀이고, 색은 PIXEL_PALETTE에서 찾습니다.

export const PIXEL_PALETTE = Object.freeze({
  K: '#0B0819',
  Y: '#F5D58B',
  H: '#6B4FB0',
  h: '#8F72D6',
  S: '#F6D2B0',
  E: '#1A1530',
  B: '#F19AA8',
  R: '#3D6FB5',
  r: '#5B8FD6',
  W: '#FFFFFF',
  C: '#F3E6C8',
  c: '#D8C3A0',
  P: '#F19AA8',
  O: '#F6B45C',
  D: '#B8452A',
  b: '#8A6A44',
})

export const MOON_SPRITE = Object.freeze([
  '...KKKK...',
  '..KYYYK...',
  '.KYYYK....',
  'KYYYK.....',
  'KYYYK.....',
  'KYYYK.....',
  'KYYYYK....',
  '.KYYYYKKK.',
  '..KYYYYYYK',
  '...KKKKKK.',
])

// 안내 NPC 루나
export const LUNA_SPRITE = Object.freeze([
  '..........KY....',
  '.........KHK....',
  '........KHHK....',
  '.......KHhHK....',
  '......KHhHHHK...',
  '.....KHhHHHHHK..',
  '...KYYYYYYYYYYK.',
  '....KSSSSSSSSK..',
  '....KSEESSEESK..',
  '....KSSSSSSSSK..',
  '....KSBSSSSBSK..',
  '.....KSSSSSSK...',
  '....KRRRWWRRRK..',
  '...KRRrRRRRrRRK.',
  '..KSKRrRRRRrRKSK',
  '...KRRrRRRRrRRK.',
  '...KRRRRRRRRRRK.',
  '....KKKKKKKKKK..',
])

// 안내 NPC 별냥이 (방울 배달도 맡아요)
export const CAT_SPRITE = Object.freeze([
  '.K........K...',
  'KCK......KCK..',
  'KCCKKKKKKCCK..',
  'KCCCCCCCCCCK..',
  'KCECCCCCCECK..',
  'KCPCCKKCCPCK..',
  '.KCCCCCCCCK...',
  '..KKKYYKKK....',
  '.KCCCCCCCCK.KK',
  '.KCCCCCCCCKKCK',
  '.KcCCCCCCcKCK.',
  '.KcKKcKKcKKK..',
  '.KK.KK.KK.....',
])

export const RABBIT_SPRITE = Object.freeze([
  '..K......K..',
  '.KSK....KSK.',
  'KSSK....KSSK',
  'KSSKKKKKKSSK',
  '.KSSSSSSSSK.',
  '.KSESSSSESK.',
  '.KSSSBSSSSK.',
  '..KSSSSSSK..',
  '..KRRWWRRK..',
  '.KRRRRRRRRK.',
  '..KK....KK..',
])

export const OWL_SPRITE = Object.freeze([
  '...KK..KK...',
  '..KCCKKCCK..',
  '.KCCCCCCCCK.',
  'KCCCECCCECCK',
  'KCCCYCCCYCCK',
  'KCCCCBCCCCCK',
  '.KCCCCCCCCK.',
  '..KRRWWRRK..',
  '.KRRRRRRRRK.',
  '..KKK..KKK..',
])

export const STAR_SPRITE = Object.freeze(['..K..', '.KYK.', 'KYYYK', '.KYK.', '..K..'])

export const FLAME_SPRITE = Object.freeze([
  '....R.....',
  '....RR....',
  '...RORR...',
  '..RROOR.R.',
  '..ROOOORR.',
  '.RROYYORR.',
  '.ROYYYYOR.',
  'RROYYYYORR',
  'ROOYYYYYOR',
  'ROYYYYYYOR',
  '.ROYYYYOR.',
  '..RRRRRR..',
])

export const FIRE_PALETTE = Object.freeze({
  R: '#F08A4B',
  O: '#F6B45C',
  Y: '#FFE9A8',
  D: '#B8452A',
})

// 꿈 방울. c(본색), l(밝은 면), d(그늘), w(반짝임)는 utils/dropPalette.js가 태그 색으로 채웁니다.
export const DROP_SPRITE = Object.freeze([
  '....K....',
  '...KcK...',
  '...KcK...',
  '..KlccK..',
  '..KlccK..',
  '.KlwccdK.',
  '.KlwccdK.',
  'KlwcccddK',
  'KlccccddK',
  'KcccccddK',
  '.KcccddK.',
  '..KKKKK..',
])

// 꿈병. _ 칸에 데려온 방울 색이 아래부터 한 줄씩 쌓입니다. (utils/flaskSprite.js)
export const FLASK_SPRITE = Object.freeze([
  '....KbbbbbbK....',
  '....KbbbbbbK....',
  '.....K____K.....',
  '.....K____K.....',
  '.....K____K.....',
  '....K______K....',
  '...K________K...',
  '..K__________K..',
  '.K____________K.',
  'K______________K',
  'K______________K',
  'K______________K',
  'K______________K',
  'K______________K',
  'K______________K',
  '.K____________K.',
  '..K__________K..',
  '...KKKKKKKKKK...',
])
