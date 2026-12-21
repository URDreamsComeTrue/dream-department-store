/**
 * 문자 격자(rows)를 픽셀 사각형 목록으로 바꿉니다.
 * 같은 줄에서 같은 색이 이어지면 사각형 하나로 합쳐서 SVG 요소 수를 줄입니다.
 * 팔레트에 없는 문자('.' 등)는 투명으로 보고 건너뜁니다.
 *
 * @param {string[]} rows 한 줄이 한 픽셀 행인 문자열 배열
 * @param {Record<string, string>} palette 문자 -> 색
 * @param {{ flip?: boolean }} [options] flip이면 좌우를 뒤집습니다. (불꽃 일렁임 등)
 * @returns {{ width: number, height: number, rects: { x: number, y: number, width: number, fill: string }[] }}
 */
export function toPixelRects(rows, palette, options = {}) {
  const height = rows.length
  const width = height > 0 ? rows[0].length : 0
  const rects = []

  rows.forEach((source, y) => {
    const row = options.flip ? [...source].reverse().join('') : source
    let x = 0
    while (x < row.length) {
      const fill = palette[row.charAt(x)]
      if (!fill) {
        x += 1
        continue
      }
      let run = 1
      while (x + run < row.length && row.charAt(x + run) === row.charAt(x)) {
        run += 1
      }
      rects.push({ x, y, width: run, fill })
      x += run
    }
  })

  return { width, height, rects }
}
