/*
 * 특별관에서 낙하산을 타고 내려와 마우스를 따라다니는 내 캐릭터의 자리 계산.
 * 좌표는 모두 화면 왼쪽 위가 기준인 CSS px입니다.
 */

/** 헤더에 가리지 않는 가장 위 자리 */
const MIN_TOP = 70
const SWAY_PX = 46
const TILT_DEG = 9

function clamp(value, min, max) {
  return Math.max(min, Math.min(max, value))
}

/** 화면 밖으로 나가지 않게 자릅니다. */
function keepInside({ x, y }, size, viewport) {
  return {
    x: clamp(x, 0, Math.max(0, viewport.width - size.width)),
    y: clamp(y, MIN_TOP, Math.max(MIN_TOP, viewport.height - size.height)),
  }
}

/**
 * 마우스 끝이 발밑에 오는 자리
 * @param {number | null} [ledge] 마우스가 올라간 버튼이나 입력 칸의 위쪽 끝. 주면 글씨를 가리지 않게 그 위에 올라섭니다.
 */
export function seatAbove(pointer, size, viewport, ledge = null) {
  const feet = Math.min(pointer.y - 4, ledge ?? Infinity)
  return keepInside({ x: pointer.x - size.width * 0.45, y: feet - size.height }, size, viewport)
}

/**
 * 낙하 중의 자리와 기울기. 좌우로 흔들리다가 땅에 가까울수록 잦아듭니다.
 * @param {number} progress 0~1
 */
export function fallAt(progress, from, to) {
  const eased = 1 - (1 - progress) ** 2.2
  const swing = progress * Math.PI * 3
  const rest = 1 - progress
  return {
    x: from.x + (to.x - from.x) * eased + Math.sin(swing) * SWAY_PX * rest,
    y: from.y + (to.y - from.y) * eased,
    tilt: Math.cos(swing) * TILT_DEG * rest,
  }
}

/** 목표 쪽으로 조금 늦게 따라갑니다. 화면 주사율이 달라도 같은 속도로 움직입니다. */
export function follow(from, to, elapsedMs) {
  const ratio = 1 - 0.9 ** (elapsedMs / 16)
  return { x: from.x + (to.x - from.x) * ratio, y: from.y + (to.y - from.y) * ratio }
}
