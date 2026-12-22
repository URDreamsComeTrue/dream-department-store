import { setTransport } from '@/api/client'
import { createMemoryStorage } from '@/api/mock/mockDb'
import { createMockServer } from '@/api/mock/mockServer'
import { createSeededRandom } from '@/utils/seededRandom'

/** 2026-12-21 10:00 (서울) */
export const TEST_NOW = Date.UTC(2026, 11, 21, 1, 0, 0)

/**
 * 테스트마다 새 목업 서버를 만들고 api/client가 그 서버를 쓰게 합니다.
 * 지연 0ms, 시각과 난수가 고정이라 결과가 매번 같습니다. 시각은 clock.now를 바꿔 옮길 수 있습니다.
 */
export function useTestServer() {
  const clock = { now: TEST_NOW }
  const nextRandom = createSeededRandom(42)
  const server = createMockServer({
    storage: createMemoryStorage(),
    now: () => clock.now,
    random: () => nextRandom() / 2 ** 32,
    latencyMs: 0,
  })
  setTransport((method, path, options) => server.handle(method, path, options))
  return { server, clock, state: () => server.db.state }
}

export function resetTransport() {
  setTransport(null)
}

/** 테스트 계정으로 바로 로그인합니다. (비밀번호 test1234) */
export async function loginAs(server, loginId) {
  return server.handle('POST', '/auth/login', {
    body: { loginIdOrEmail: loginId, password: 'test1234' },
  })
}

/** 새 회원으로 가입합니다. 가입하면 바로 로그인됩니다. */
export async function signupMember(server, { loginId = 'new_member', nickname = '새손님' } = {}) {
  const email = `${loginId}@mongsang.test`
  return server.handle('POST', '/auth/signup', {
    body: { nickname, loginId, email, password: 'password1' },
  })
}
