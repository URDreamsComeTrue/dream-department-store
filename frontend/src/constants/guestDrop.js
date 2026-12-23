/*
 * 로그인하지 않은 손님을 대신하는 꿈방울 캐릭터의 도트 그림.
 * 진열장에서 파는 꿈 방울(constants/sprites.js의 DROP_SPRITE)과는 다른 그림입니다.
 * 포즈(utils/buddyPose.js)가 팔과 물건을 칠하는 자리에 맞게 폭 16칸, 높이 20칸으로 그립니다.
 */

/** 발이 없어서 걸을 때 발을 드는 그림이 적용되지 않게, 바닥 테두리는 K 대신 k로 적습니다. */
export const GUEST_DROP_SPRITE = Object.freeze([
  '................',
  '................',
  '................',
  '................',
  '.......KK.......',
  '......KSSK......',
  '.....KSSSSK.....',
  '....KSSSSSSK....',
  '...KSHSSSSSSK...',
  '..KSHSSSSSSSDK..',
  '..KSSSSSSSSSDK..',
  '.KSSSSSSSSSSSDK.',
  '.KSSSESSSSESSDK.',
  '.KSSSESSSSESSDK.',
  '.KSSBSSSSSSBSDK.',
  '.KSSSSSMMSSSSDK.',
  '.KSSSSSSSSSSSDK.',
  '..KSSSSSSSSSDK..',
  '...KKSSSSSDKK...',
  '.....kkkkkk.....',
])

export const GUEST_DROP_PALETTE = Object.freeze({
  K: '#24203e',
  k: '#24203e',
  S: '#abb5d3',
  P: '#abb5d3',
  D: '#8993b5',
  H: '#e7ecf6',
  E: '#2a2a46',
  B: '#cea5ba',
  M: '#595475',
  W: '#ffffff',
  Y: '#f2c85b',
  b: '#8A6A44',
  L: '#4a5a9a',
})

/** 손님 캐릭터를 눌렀을 때 하는 말 */
export const GUEST_DROP_LINE = '로그인하면 내 캐릭터가 깨어나요'
