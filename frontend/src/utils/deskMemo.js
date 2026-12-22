import { boxPixels, paintPixels } from '@/utils/buddyPose'

/*
 * 오늘의 꿈 책상에서 내 캐릭터가 들고 쓰는 메모지 그림.
 * 글줄 길이는 입력한 글자 수에 맞춰 늘어나고, 쓰는 동안에는 펜을 든 손이 종이 위를 오갑니다.
 */

/** 메모지와 펜을 그리려고 오른쪽에 늘리는 칸 수 */
const EXTRA_COLUMNS = 9
const PAPER = Object.freeze({ left: 15, top: 13, right: 24, bottom: 19 })
/** 글줄이 놓이는 줄. 한 줄에 7칸까지 씁니다. */
const LINE_ROWS = Object.freeze([15, 17, 18])
const LINE_START = 16
const LINE_LENGTH = 7
const LETTERS_PER_PIXEL = 3

/** 펜 끝이 오가는 범위 */
export const PEN_MIN = 16
export const PEN_MAX = 22

function linePixels(textLength) {
  const total = Math.floor(textLength / LETTERS_PER_PIXEL)
  return LINE_ROWS.flatMap((y, index) => {
    const count = Math.max(0, Math.min(LINE_LENGTH, total - index * LINE_LENGTH))
    return Array.from({ length: count }, (_, i) => [LINE_START + i, y, 'L'])
  })
}

/** 펜을 쥐고 종이 위로 뻗은 팔 */
function penPixels(penX) {
  const arm = [[13, 12, 'P']]
  for (let x = 14; x < penX - 1; x += 1) arm.push([x, 12, 'P'])
  return [
    ...arm,
    [penX - 1, 12, 'S'],
    [penX - 1, 13, 'S'],
    [penX, 11, 'Y'],
    [penX, 12, 'b'],
    [penX, 13, 'b'],
    [penX, 14, 'K'],
  ]
}

/** 종이 위에 내려놓은 펜 */
const RESTING_PEN = Object.freeze([
  [18, 12, 'Y'],
  [19, 12, 'b'],
  [20, 12, 'b'],
  [21, 12, 'K'],
])

/**
 * 캐릭터 그림 오른쪽에 메모지를 붙입니다.
 * @param {string[]} rows 포즈를 입힌 캐릭터 그림
 * @param {{ textLength: number, penX: number | null }} memo penX가 null이면 펜을 내려놓은 모습
 */
export function drawDeskMemo(rows, { textLength, penX }) {
  const wide = rows.map((row) => row + '.'.repeat(EXTRA_COLUMNS))
  return paintPixels(wide, [
    ...boxPixels(PAPER.left, PAPER.top, PAPER.right, PAPER.bottom),
    ...linePixels(textLength),
    ...(penX === null ? RESTING_PEN : penPixels(penX)),
  ])
}
