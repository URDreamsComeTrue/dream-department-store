import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { ApiError } from '@/api/ApiError'
import { setTransport } from '@/api/client'
import { loginAs, resetTransport, useTestServer } from '@/api/mock/__tests__/testServer'
import { useSessionStore } from '@/stores/session'

describe('session 스토어', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  afterEach(resetTransport)

  it('로그인하지 않았으면 load 후 비로그인 상태가 된다', async () => {
    useTestServer()
    const session = useSessionStore()

    await session.load()

    expect(session.loaded).toBe(true)
    expect(session.isLoggedIn).toBe(false)
  })

  it('로그인하면 회원 정보와 잔액을 들고 있고, 로그아웃하면 비운다', async () => {
    useTestServer()
    const session = useSessionStore()

    await session.login({ loginIdOrEmail: 'test_buyer', password: 'test1234' })
    expect(session.me.nickname).toBe('꿈사는사람')
    expect(session.me.balance).toBe(500)

    await session.logout()
    expect(session.isLoggedIn).toBe(false)
  })

  it('동시에 여러 번 load해도 서버에는 한 번만 묻는다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')
    const transport = vi.fn((method, path, options) => server.handle(method, path, options))
    setTransport(transport)
    const session = useSessionStore()

    await Promise.all([session.load(), session.load(), session.load()])

    expect(transport).toHaveBeenCalledTimes(1)
    expect(session.me.loginId).toBe('test_buyer')
  })

  it('잔액은 서버가 준 값으로만 바꾼다', async () => {
    useTestServer()
    const session = useSessionStore()
    await session.login({ loginIdOrEmail: 'test_buyer', password: 'test1234' })

    session.setBalance(470)

    expect(session.me.balance).toBe(470)
  })

  it('서버에서 이미 로그인이 풀렸으면(401) 로그아웃은 오류 없이 비로그인으로 끝난다', async () => {
    useTestServer()
    const session = useSessionStore()
    await session.login({ loginIdOrEmail: 'test_buyer', password: 'test1234' })
    setTransport(async () => {
      throw new ApiError(401, 'C401', '로그인이 필요해요.')
    })

    await expect(session.logout()).resolves.toBeUndefined()
    expect(session.isLoggedIn).toBe(false)
  })
})
