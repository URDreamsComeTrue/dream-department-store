import { afterEach, describe, expect, it } from 'vitest'
import { SIGNUP_GIFT } from '@/constants/policy'
import { loginAs, resetTransport, signupMember, useTestServer } from './testServer'

describe('목업 서버 인증 API', () => {
  afterEach(resetTransport)

  it('이메일 인증 후 가입하면 바로 로그인되고 가입 선물을 받는다', async () => {
    const { server } = useTestServer()

    const { member } = await signupMember(server)

    expect(member.nickname).toBe('새손님')
    expect(member.balance).toBe(SIGNUP_GIFT)
    const me = await server.handle('GET', '/auth/me')
    expect(me.id).toBe(member.id)
  })

  it('인증번호가 틀리면 400으로 거절한다', async () => {
    const { server } = useTestServer()
    await server.handle('POST', '/auth/email-verifications', {
      body: { email: 'a@mongsang.test', purpose: 'SIGNUP' },
    })

    await expect(
      server.handle('POST', '/auth/email-verifications/confirm', {
        body: { email: 'a@mongsang.test', purpose: 'SIGNUP', code: '000000' },
      }),
    ).rejects.toMatchObject({ status: 400 })
  })

  it('이미 쓰는 아이디면 409이고, 그 요청에서 바꾼 상태(인증 표 사용)는 되돌린다', async () => {
    const { server, state } = useTestServer()
    const email = 'twin@mongsang.test'
    const { mockCode } = await server.handle('POST', '/auth/email-verifications', {
      body: { email, purpose: 'SIGNUP' },
    })
    const { verificationToken } = await server.handle('POST', '/auth/email-verifications/confirm', {
      body: { email, purpose: 'SIGNUP', code: mockCode },
    })
    const body = { nickname: '쌍둥이', email, password: 'password1', verificationToken }

    await expect(
      server.handle('POST', '/auth/signup', { body: { ...body, loginId: 'test_buyer' } }),
    ).rejects.toMatchObject({ status: 409 })

    expect(state().verificationTokens.map((item) => item.token)).toContain(verificationToken)
    const { member } = await server.handle('POST', '/auth/signup', {
      body: { ...body, loginId: 'twin_one' },
    })
    expect(member.nickname).toBe('쌍둥이')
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

  it('이메일 인증 후 아이디를 찾고 비밀번호를 바꿀 수 있다', async () => {
    const { server } = useTestServer()
    const verify = async () => {
      const { mockCode } = await server.handle('POST', '/auth/email-verifications', {
        body: { email: 'buyer@mongsang.test', purpose: 'RECOVER' },
      })
      const { verificationToken } = await server.handle(
        'POST',
        '/auth/email-verifications/confirm',
        { body: { email: 'buyer@mongsang.test', purpose: 'RECOVER', code: mockCode } },
      )
      return verificationToken
    }

    const found = await server.handle('POST', '/auth/recover-id', {
      body: { verificationToken: await verify() },
    })
    await server.handle('POST', '/auth/password-reset', {
      body: {
        loginId: 'test_buyer',
        newPassword: 'brand-new-1',
        verificationToken: await verify(),
      },
    })

    expect(found.loginId).toBe('test_buyer')
    const { member } = await server.handle('POST', '/auth/login', {
      body: { loginIdOrEmail: 'test_buyer', password: 'brand-new-1' },
    })
    expect(member.loginId).toBe('test_buyer')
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
