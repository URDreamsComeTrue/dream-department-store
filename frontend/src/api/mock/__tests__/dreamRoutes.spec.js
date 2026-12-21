import { afterEach, describe, expect, it } from 'vitest'
import { loginAs, resetTransport, useTestServer } from './testServer'

const GOOD_DREAM = '시험장 문이 하나씩 열리고 따뜻한 빛이 쏟아졌어요.'
const BAD_DREAM = '괴물에게 쫓기다가 떨어지는 무서운 꿈이었어요.'

describe('목업 서버 오늘의 꿈 API', () => {
  afterEach(resetTransport)

  it('길몽은 태그와 보관용 표를, 흉몽은 표 없이 돌려준다', async () => {
    const { server, clock } = useTestServer()

    const good = await server.handle('POST', '/dreams/classifications', {
      body: { content: GOOD_DREAM },
    })
    clock.now += 24 * 3600_000
    const bad = await server.handle('POST', '/dreams/classifications', {
      body: { content: BAD_DREAM },
    })

    expect(good).toMatchObject({ fortune: 'GOOD', tag: '합격 응원', keptDreamId: null })
    expect(good.classificationToken).toEqual(expect.any(String))
    expect(bad).toMatchObject({ fortune: 'BAD', tag: null, classificationToken: null })
  })

  it('같은 날 세 번까지 분류하고 남은 횟수를 알려 주며, 네 번째는 429 D001로 막는다', async () => {
    const { server } = useTestServer()
    const remaining = []
    for (let i = 0; i < 3; i += 1) {
      const result = await server.handle('POST', '/dreams/classifications', {
        body: { content: GOOD_DREAM },
      })
      remaining.push(result.remainingToday)
    }

    expect(remaining).toEqual([2, 1, 0])
    await expect(
      server.handle('POST', '/dreams/classifications', { body: { content: BAD_DREAM } }),
    ).rejects.toMatchObject({ status: 429, code: 'D001' })
  })

  it('4자 이하 꿈은 분류하지 않고 횟수도 쓰지 않는다', async () => {
    const { server } = useTestServer()

    await expect(
      server.handle('POST', '/dreams/classifications', { body: { content: '꿈꿈' } }),
    ).rejects.toMatchObject({ status: 400 })
    const result = await server.handle('POST', '/dreams/classifications', {
      body: { content: GOOD_DREAM },
    })
    expect(result.fortune).toBe('GOOD')
  })

  it('분류 표로 보관하고, 같은 내용을 다시 보관하면 기존 꿈을 돌려준다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
      body: { content: GOOD_DREAM },
    })

    const first = await server.handle('POST', '/me/dreams', {
      body: { content: GOOD_DREAM, classificationToken },
    })
    const second = await server.handle('POST', '/me/dreams', {
      body: { content: GOOD_DREAM, classificationToken },
    })

    expect(first).toMatchObject({ status: 'KEPT', tag: '합격 응원', fortune: 'GOOD' })
    expect(second.id).toBe(first.id)
  })

  it('내용을 바꾸거나 표를 고치면 보관을 거절한다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
      body: { content: GOOD_DREAM },
    })

    await expect(
      server.handle('POST', '/me/dreams', {
        body: { content: `${GOOD_DREAM} 끝`, classificationToken },
      }),
    ).rejects.toMatchObject({ status: 400 })
    await expect(
      server.handle('POST', '/me/dreams', {
        body: { content: GOOD_DREAM, classificationToken: `${classificationToken}x` },
      }),
    ).rejects.toMatchObject({ status: 400 })
  })

  it('보관 중인 꿈만 지울 수 있다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
      body: { content: GOOD_DREAM },
    })
    const dream = await server.handle('POST', '/me/dreams', {
      body: { content: GOOD_DREAM, classificationToken },
    })

    await server.handle('DELETE', `/me/dreams/${dream.id}`)

    const { dreams } = await server.handle('GET', '/me/dreams', { query: { filter: 'ALL' } })
    expect(dreams).toHaveLength(0)
  })
})
