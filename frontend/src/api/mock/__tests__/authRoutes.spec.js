import { afterEach, describe, expect, it } from 'vitest'
import { SIGNUP_GIFT } from '@/constants/policy'
import { loginAs, resetTransport, signupMember, useTestServer } from './testServer'

describe('목업 서버 인증 API', () => {
  afterEach(resetTransport)

  it('가입하면 바로 로그인되고 가입 선물을 받는다', async () => {
    const { server } = useTestServer()

    const { member } = await signupMember(server)

    expect(member.nickname).toBe('새손님')
    expect(member.balance).toBe(SIGNUP_GIFT)
    const me = await server.handle('GET', '/auth/me')
    expect(me.id).toBe(member.id)
  })

  it('이메일 형식이 틀리면 400으로 거절한다', async () => {
    const { server } = useTestServer()

    await expect(
      server.handle('POST', '/auth/signup', {
        body: {
          nickname: '새손님',
          loginId: 'new_member',
          email: 'new@mongsang',
          password: 'password1',
        },
      }),
    ).rejects.toMatchObject({ status: 400, code: 'C001' })
  })

  it('이미 쓰는 아이디나 이메일이면 409로 거절한다', async () => {
    const { server } = useTestServer()
    const body = { nickname: '쌍둥이', password: 'password1' }

    await expect(
      server.handle('POST', '/auth/signup', {
        body: { ...body, loginId: 'test_buyer', email: 'twin@mongsang.test' },
      }),
    ).rejects.toMatchObject({ status: 409 })
    await expect(
      server.handle('POST', '/auth/signup', {
        body: { ...body, loginId: 'twin_one', email: 'Buyer@mongsang.test' },
      }),
    ).rejects.toMatchObject({ status: 409 })
  })

  it('비밀번호가 틀리면 401이고 로그인되지 않는다', async () => {
    const { server } = useTestServer()

    await expect(
      server.handle('POST', '/auth/login', {
        body: { loginIdOrEmail: 'test_buyer', password: 'wrong-password' },
      }),
    ).rejects.toMatchObject({ status: 401 })
    await expect(server.handle('GET', '/auth/me')).rejects.toMatchObject({ status: 401 })
  })

  it('로그아웃하면 내 정보 조회가 401이 된다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')

    await server.handle('POST', '/auth/logout')

    await expect(server.handle('GET', '/auth/me')).rejects.toMatchObject({ status: 401 })
  })

  it('닉네임은 2~16자만 바꿀 수 있다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')

    await expect(
      server.handle('PATCH', '/me/nickname', { body: { nickname: '꿈' } }),
    ).rejects.toMatchObject({ status: 400 })
    const result = await server.handle('PATCH', '/me/nickname', { body: { nickname: '별손님' } })

    expect(result.nickname).toBe('별손님')
  })
})
