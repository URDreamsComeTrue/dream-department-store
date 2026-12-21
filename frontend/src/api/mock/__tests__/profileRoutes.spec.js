import { afterEach, describe, expect, it } from 'vitest'
import { loginAs, resetTransport, signupMember, useTestServer } from './testServer'

const GOOD_DREAM = '시험장 문이 하나씩 열리고 따뜻한 빛이 쏟아졌어요.'

describe('목업 서버 프로필과 탈퇴 API', () => {
  afterEach(resetTransport)

  it('꾸미기 값은 정해진 값만 저장한다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')

    const saved = await server.handle('PUT', '/me/profile', {
      body: { accessory: 'crown', guideNpc: 'owl' },
    })

    expect(saved).toMatchObject({ accessory: 'crown', guideNpc: 'owl' })
    await expect(
      server.handle('PUT', '/me/profile', { body: { hairColor: 'green' } }),
    ).rejects.toMatchObject({ status: 400 })
  })

  it('완성하지 않은 별자리는 배경으로 고를 수 없고, 완성하면 고를 수 있다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    await expect(
      server.handle('PUT', '/me/profile', { body: { selectedConstellation: '인연' } }),
    ).rejects.toMatchObject({ status: 422 })

    const buyer = state().members.find((member) => member.loginId === 'test_buyer')
    for (let i = 0; i < 8; i += 1) {
      state().stars.push({ id: 100 + i, memberId: buyer.id, tag: '인연', mood: '', wish: '' })
    }
    const { constellations } = await server.handle('GET', '/me/constellations')
    const saved = await server.handle('PUT', '/me/profile', {
      body: { selectedConstellation: '인연' },
    })

    expect(constellations.find((item) => item.tag === '인연').completed).toBe(true)
    expect(saved.selectedConstellation).toBe('인연')
  })

  it('비밀번호가 틀리면 탈퇴하지 않는다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')

    await expect(
      server.handle('DELETE', '/me/account', { body: { password: 'wrong-pass' } }),
    ).rejects.toMatchObject({ status: 422 })
    expect(state().members.some((member) => member.loginId === 'test_buyer')).toBe(true)
  })

  it('탈퇴하면 내 것은 지우고, 남에게 건넨 꿈은 구매자에게 남긴다', async () => {
    const { server, state } = useTestServer()
    await signupMember(server, { loginId: 'leaver' })
    const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
      body: { content: GOOD_DREAM },
    })
    const sold = await server.handle('POST', '/bubbles', {
      body: { content: GOOD_DREAM, classificationToken, tag: '합격 응원' },
    })
    const leaver = state().members.find((member) => member.loginId === 'leaver')
    await loginAs(server, 'test_buyer')
    const { purchaseId } = await server.handle('POST', `/bubbles/${sold.id}/purchase`, { body: {} })
    await server.handle('POST', '/auth/login', {
      body: { loginIdOrEmail: 'leaver', password: 'password1' },
    })

    await server.handle('DELETE', '/me/account', { body: { password: 'password1' } })

    expect(state().members.some((member) => member.id === leaver.id)).toBe(false)
    expect(state().wallets[leaver.id]).toBeUndefined()
    expect(state().sessionMemberId).toBeNull()
    await loginAs(server, 'test_buyer')
    const detail = await server.handle('GET', `/me/purchases/${purchaseId}`)
    expect(detail.content).toBe(GOOD_DREAM)
    expect(state().bubbles.find((bubble) => bubble.id === sold.id).sellerId).toBeNull()
  })
})
