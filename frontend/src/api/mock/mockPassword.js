/*
 * 목업 서버 전용 비밀번호 해시입니다. 브라우저 localStorage에 평문이 남지 않게만 하는 용도라 보안용이 아닙니다.
 * 실제 서버는 BCrypt 같은 느린 해시를 씁니다.
 */

/**
 * @param {string} password
 * @param {string} salt
 */
export function mockPasswordHash(password, salt) {
  const text = `${salt}:${password}`
  let hash = 2166136261
  for (let round = 0; round < 64; round += 1) {
    for (let i = 0; i < text.length; i += 1) {
      hash = Math.imul(hash ^ text.charCodeAt(i), 16777619) >>> 0
    }
  }
  return `mock-${hash.toString(16)}`
}

/** @param {() => number} random */
export function mockSalt(random) {
  return Math.floor(random() * 0xffffffff)
    .toString(16)
    .padStart(8, '0')
}
