import { isMockApi } from '@/api/apiMode'
import { createHttpTransport } from '@/api/httpTransport'

/*
 * 모든 서버 호출은 이 request 함수 하나를 거칩니다. api/*.js와 화면 코드는 어떤 서버인지 모릅니다.
 *
 *   transport(method, path, { body, query }) -> Promise<응답 JSON>
 *   실패하면 ApiError(status, code, message)를 던집니다.
 *
 * 기본 transport는 api/apiMode.js가 정합니다.
 *   - npm run dev      : 실제 백엔드 (api/httpTransport.js)
 *   - npm run dev:mock : 브라우저 안 목업 서버 (api/mock). 목업 코드는 이때만 불러오고, 실제 서버용 빌드에서는 불러오지 않습니다.
 */

/** @typedef {(method: string, path: string, options: { body?: unknown, query?: Record<string, unknown> }) => Promise<any>} Transport */

/** @type {Transport | null} */
let transport = null

/** @returns {Transport} */
function defaultTransport() {
  if (!isMockApi) {
    return createHttpTransport()
  }
  const serverPromise = import('@/api/mock/mockServer').then(({ createMockServer }) =>
    createMockServer({ storage: window.localStorage }),
  )
  return async (method, path, options) => (await serverPromise).handle(method, path, options)
}

/**
 * 테스트에서 호출 방식을 바꿉니다.
 * @param {Transport | null} next null이면 기본(api/apiMode.js가 고른 서버)으로 돌아갑니다.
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
