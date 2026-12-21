import { createMockServer } from '@/api/mock/mockServer'

/*
 * 모든 서버 호출은 이 request 함수 하나를 거칩니다.
 * 지금은 백엔드가 없어서 브라우저 안의 목업 서버(api/mock)가 API 명세(docs/api-spec.md)대로 대답합니다.
 * 서버를 붙일 때는 transport만 axios 구현으로 바꾸면 되고, api/*.js와 화면 코드는 그대로 둡니다.
 *
 *   transport(method, path, { body, query }) -> Promise<응답 JSON>
 *   실패하면 ApiError(status, code, message)를 던집니다.
 */

/** @typedef {(method: string, path: string, options: { body?: unknown, query?: Record<string, unknown> }) => Promise<any>} Transport */

/** @type {Transport | null} */
let transport = null

function defaultTransport() {
  const server = createMockServer({ storage: window.localStorage })
  return (method, path, options) => server.handle(method, path, options)
}

/**
 * 테스트나 서버 연결 시 호출 방식을 바꿉니다.
 * @param {Transport | null} next null이면 기본(목업 서버)으로 돌아갑니다.
 */
export function setTransport(next) {
  transport = next
}

/**
 * @param {'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'} method
 * @param {string} path '/api'를 뺀 경로 (예: '/auth/me')
 * @param {{ body?: unknown, query?: Record<string, unknown> }} [options]
 */
export function request(method, path, options = {}) {
  if (!transport) {
    transport = defaultTransport()
  }
  return transport(method, path, options)
}
