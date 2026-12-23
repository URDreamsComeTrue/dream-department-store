import { request } from '@/api/client'

// 인증과 회원 API (docs/api-spec.md 3장)

/** @param {{ nickname: string, loginId: string, email: string, password: string }} payload */
export function signup(payload) {
  return request('POST', '/auth/signup', { body: payload })
}

/** @param {{ loginIdOrEmail: string, password: string }} payload */
export function login(payload) {
  return request('POST', '/auth/login', { body: payload })
}

export function logout() {
  return request('POST', '/auth/logout')
}

export function fetchMe() {
  return request('GET', '/auth/me')
}

/** @param {string} nickname */
export function changeNickname(nickname) {
  return request('PATCH', '/me/nickname', { body: { nickname } })
}
