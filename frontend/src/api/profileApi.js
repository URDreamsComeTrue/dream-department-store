import { request } from '@/api/client'

// 별자리, 캐릭터 프로필, 회원 탈퇴 API (docs/api-spec.md 3장, 6장)

export function fetchProfile() {
  return request('GET', '/me/profile')
}

/** @param {object} profile 꾸미기 값, 안내 NPC, 배경 별자리 */
export function updateProfile(profile) {
  return request('PUT', '/me/profile', { body: profile })
}

export function fetchConstellations() {
  return request('GET', '/me/constellations')
}

/** @param {string} [password] 아이디/비밀번호 회원만 */
export function deleteAccount(password) {
  return request('DELETE', '/me/account', { body: password ? { password } : {} })
}
