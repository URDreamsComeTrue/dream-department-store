/**
 * 두 색을 t 비율로 섞습니다. (0이면 from, 1이면 to)
 * @param {string} from '#RRGGBB'
 * @param {string} to '#RRGGBB'
 * @param {number} t
 */
export function mixColor(from, to, t) {
  const a = parseInt(from.slice(1), 16)
  const b = parseInt(to.slice(1), 16)
  const channel = (shift) => Math.round(((a >> shift) & 255) * (1 - t) + ((b >> shift) & 255) * t)
  const value = (1 << 24) | (channel(16) << 16) | (channel(8) << 8) | channel(0)
  return `#${value.toString(16).slice(1)}`
}

/**
 * 태그 색 하나로 방울 그림의 팔레트를 만듭니다.
 * @param {string} color
 */
export function dropPalette(color) {
  return {
    K: '#0B0819',
    c: color,
    l: mixColor(color, '#ffffff', 0.45),
    d: mixColor(color, '#000000', 0.3),
    w: '#FFFFFF',
  }
}
