import { request } from '@/api/client'

// 인증과 회원 API (docs/api-spec.md 3장)

/** @param {{ email: string, purpose: 'SIGNUP' | 'RECOVER' }} payload */
export function sendEmailVerification(payload) {
  return request('POST', '/auth/email-verifications', { body: payload })
}

/** @param {{ email: string, purpose: 'SIGNUP' | 'RECOVER', code: string }} payload */
export function confirmEmailVerification(payload) {
  return request('POST', '/auth/email-verifications/confirm', { body: payload })
}

/** @param {{ nickname: string, loginId: string, email: string, password: string, verificationToken: string }} payload */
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

/** @param {{ verificationToken: string }} payload */
export function recoverId(payload) {
  return request('POST', '/auth/recover-id', { body: payload })
}

/** @param {{ loginId: string, newPassword: string, verificationToken: string }} payload */
export function resetPassword(payload) {
  return request('POST', '/auth/password-reset', { body: payload })
}

/** @param {string} nickname */
export function changeNickname(nickname) {
  return request('PATCH', '/me/nickname', { body: { nickname } })
}
