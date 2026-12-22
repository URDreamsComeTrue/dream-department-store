import { AVATAR_SPRITES } from '@/constants/avatar'
import { accessorySprite, avatarSprite } from '@/utils/avatarSprite'

/*
 * 화면에 나와 움직이는 내 캐릭터(버디)의 그림을 만듭니다.
 * 포즈는 마이페이지에서 꾸민 그림의 몇 픽셀만 바꿔서 만들기 때문에 머리, 옷, 피부색이 모든 포즈에 그대로 나옵니다.
 */

/** 로그인하지 않은 손님은 색을 뺀 실루엣으로 보여 줍니다. */
const GUEST_COLOR = '#6a6390'
const GUEST_PALETTE = Object.freeze({ K: '#221b3a', E: '#2f2850', W: '#8a84b0' })
/** 손에 드는 물건 색: 나무 손잡이 b, 금빛 Y, 글씨 L */
const PROP_COLORS = Object.freeze({ b: '#8A6A44', Y: '#f2c85b', L: '#4a5a9a' })

/** 포즈마다 바꿔 칠할 픽셀 [x, y, 색 문자] */
const POSE_PIXELS = Object.freeze({
  cheer: [
    [13, 11, 'P'],
    [14, 10, 'P'],
    [14, 9, 'S'],
    [2, 11, 'P'],
    [1, 10, 'P'],
    [1, 9, 'S'],
  ],
  wave: [
    [13, 11, 'P'],
    [14, 10, 'P'],
    [15, 9, 'S'],
    [15, 8, 'S'],
  ],
  hold: [
    [13, 13, 'P'],
    [14, 14, 'S'],
    [15, 13, 'W'],
    [15, 14, 'W'],
    [15, 15, 'W'],
  ],
  warm: [
    [13, 12, 'P'],
    [14, 12, 'S'],
    [2, 12, 'P'],
    [1, 12, 'S'],
  ],
})
const PADDLE_PIXELS = Object.freeze([
  [17, 2, 'Y'],
  [18, 2, 'Y'],
  [17, 3, 'Y'],
  [18, 3, 'Y'],
  [17, 6, 'b'],
  [17, 7, 'b'],
  [17, 8, 'b'],
  [17, 9, 'S'],
  [16, 10, 'P'],
  [15, 10, 'P'],
  [14, 11, 'P'],
  [13, 11, 'P'],
])

/**
 * 그림에서 [x, y, 색 문자] 픽셀만 바꾼 새 그림을 돌려줍니다. 그림 밖의 좌표는 무시합니다.
 * @param {string[]} rows
 * @param {ReadonlyArray<readonly [number, number, string]>} pixels
 */
export function paintPixels(rows, pixels) {
  const grid = rows.map((row) => row.split(''))
  pixels.forEach(([x, y, ch]) => {
    if (grid[y] && x >= 0 && x < grid[y].length) grid[y][x] = ch
  })
  return grid.map((row) => row.join(''))
}

/**
 * 테두리 K, 안쪽 W인 네모(메모지, 팻말)의 픽셀 목록
 * @param {number} left
 * @param {number} top
 * @param {number} right
 * @param {number} bottom
 */
export function boxPixels(left, top, right, bottom) {
  const pixels = []
  for (let y = top; y <= bottom; y += 1) {
    for (let x = left; x <= right; x += 1) {
      const edge = y === top || y === bottom || x === left || x === right
      pixels.push([x, y, edge ? 'K' : 'W'])
    }
  }
  return pixels
}

function eyeRowIndex(rows) {
  return rows.findIndex((row) => row.includes('E'))
}

/** 눈을 감습니다. 눈 한 칸을 안쪽으로 한 칸 늘린 가로줄로 바꿉니다. */
function closeEyes(rows) {
  const y = eyeRowIndex(rows)
  if (y < 0) return rows
  const row = rows[y].split('')
  const eyes = row.flatMap((ch, x) => (ch === 'E' ? [x] : []))
  eyes.forEach((x, index) => {
    row[x] = 'K'
    const inner = index === 0 ? x + 1 : x - 1
    if (row[inner] === 'S') row[inner] = 'K'
  })
  return rows.map((source, index) => (index === y ? row.join('') : source))
}

/** 눈동자를 한 줄 올려서 위를 봅니다. */
function lookUp(rows) {
  const y = eyeRowIndex(rows)
  if (y < 1) return rows
  const eyes = rows[y]
  return rows.map((row, index) => {
    if (index === y - 1) return [...row].map((ch, x) => (eyes[x] === 'E' ? 'E' : ch)).join('')
    return index === y ? row.replace(/E/g, 'S') : row
  })
}

/** 걸을 때 한쪽 발을 듭니다. */
function liftFoot(rows) {
  const last = rows.length - 1
  return rows.map((row, index) => (index === last ? row.replace('KK', '..') : row))
}

/** 오른쪽에 자리를 늘려 입찰 팻말을 들어 올립니다. */
function raisePaddle(rows) {
  const wide = rows.map((row) => `${row}.....`)
  return paintPixels(wide, [...boxPixels(15, 0, 20, 5), ...PADDLE_PIXELS])
}

const POSES = Object.freeze({
  stand: (rows) => rows,
  step: liftFoot,
  blink: closeEyes,
  lookUp,
  cheer: (rows) => paintPixels(rows, POSE_PIXELS.cheer),
  wave: (rows) => paintPixels(rows, POSE_PIXELS.wave),
  hold: (rows) => paintPixels(rows, POSE_PIXELS.hold),
  warm: (rows) => closeEyes(paintPixels(rows, POSE_PIXELS.warm)),
  paddle: raisePaddle,
})

/**
 * @param {string[]} rows 기본 그림
 * @param {string} pose 모르는 포즈면 서 있는 모습
 */
export function poseRows(rows, pose) {
  return (POSES[pose] ?? POSES.stand)(rows)
}

/**
 * 내 캐릭터의 그림, 색, 소품. 로그인하지 않았으면(profile이 없으면) 실루엣입니다.
 * @param {object | null | undefined} profile 꾸미기 값
 */
export function buddyLook(profile) {
  if (!profile) {
    const base = avatarSprite({}).palette
    const palette = Object.fromEntries(Object.keys(base).map((key) => [key, GUEST_COLOR]))
    return {
      rows: [...AVATAR_SPRITES.girl],
      palette: { ...palette, ...GUEST_PALETTE },
      accessory: null,
      guest: true,
    }
  }
  const { rows, palette } = avatarSprite(profile)
  // 잠꾸러기의 방울(Y)처럼 그림에 이미 쓰는 색은 물건 색으로 덮지 않습니다.
  const props = profile.avatar === 'sleepy' ? { ...PROP_COLORS, Y: palette.Y } : PROP_COLORS
  return {
    rows,
    palette: { ...palette, ...props },
    accessory: accessorySprite(profile, palette),
    guest: false,
  }
}

/** 화면 너비에 맞는 도트 한 칸 크기(px). 휴대폰에서는 작게 그립니다. */
export function buddyScale(windowWidth, { small = false } = {}) {
  if (windowWidth <= 760) return 3
  return small ? 4 : 5
}
