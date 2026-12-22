import { afterEach, describe, expect, it } from 'vitest'
import { loginAs, resetTransport, useTestServer } from './testServer'

const GOOD_DREAM = '시험장 문이 하나씩 열리고 따뜻한 빛이 쏟아졌어요.'
const BAD_DREAM = '괴물에게 쫓기다가 떨어지는 무서운 꿈이었어요.'

function sellerBubbleId(state) {
  const seller = state.members.find((member) => member.loginId === 'test_seller')
  return state.bubbles.find((bubble) => bubble.sellerId === seller.id).id
}

function storeBubbleId(state) {
  const store = state.members.find((member) => member.loginId === 'sample_store')
  return state.bubbles.find((bubble) => bubble.sellerId === store.id).id
}

describe('목업 서버 방울 API', () => {
  afterEach(resetTransport)

  it('공개 목록에는 꿈 이야기, 풀이, 남긴 말을 넣지 않는다', async () => {
    const { server } = useTestServer()

    const { bubbles } = await server.handle('GET', '/bubbles', { query: { size: 100 } })

    expect(bubbles.length).toBeGreaterThan(0)
    bubbles.forEach((bubble) => {
      expect(bubble).not.toHaveProperty('content')
      expect(bubble).not.toHaveProperty('reading')
      expect(bubble).not.toHaveProperty('messageToBuyer')
      expect(bubble).toMatchObject({ price: 30, mine: false, takenByMe: false })
    })
  })

  it('데려가면 구매자는 30 별빛이 줄고 판매자는 30 별빛을 받는다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const bubbleId = sellerBubbleId(state())

    const result = await server.handle('POST', `/bubbles/${bubbleId}/purchase`, {
      body: { buyerNote: '다음 주 면접' },
    })

    const buyer = state().members.find((member) => member.loginId === 'test_buyer')
    const seller = state().members.find((member) => member.loginId === 'test_seller')
    expect(result.balance).toBe(470)
    expect(state().wallets[buyer.id]).toBe(470)
    expect(state().wallets[seller.id]).toBe(530)
    const purchase = await server.handle('GET', `/me/purchases/${result.purchaseId}`)
    expect(purchase).toMatchObject({ buyerNote: '다음 주 면접' })
    expect(purchase.content).toEqual(expect.any(String))
  })

  it('이미 데려간 방울을 다시 데려가면 409, 잔액은 그대로다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const bubbleId = storeBubbleId(state())
    await server.handle('POST', `/bubbles/${bubbleId}/purchase`, { body: {} })

    await expect(
      server.handle('POST', `/bubbles/${bubbleId}/purchase`, { body: {} }),
    ).rejects.toMatchObject({ status: 409 })
    const buyer = state().members.find((member) => member.loginId === 'test_buyer')
    expect(state().wallets[buyer.id]).toBe(470)
    expect(state().purchases).toHaveLength(1)
  })

  it('내가 맡긴 방울은 데려올 수 없다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_seller')

    await expect(
      server.handle('POST', `/bubbles/${sellerBubbleId(state())}/purchase`, { body: {} }),
    ).rejects.toMatchObject({ status: 422 })
  })

  it('별빛이 모자라면 422로 막고 방울은 그대로 진열된다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const buyer = state().members.find((member) => member.loginId === 'test_buyer')
    state().wallets[buyer.id] = 10
    const bubbleId = storeBubbleId(state())

    await expect(
      server.handle('POST', `/bubbles/${bubbleId}/purchase`, { body: {} }),
    ).rejects.toMatchObject({ status: 422 })
    expect(state().bubbles.find((bubble) => bubble.id === bubbleId).status).toBe('ON_SALE')
  })

  it('오늘의 꿈을 분류 표로 바로 맡기면 보관함에 SEALED로 남는다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
      body: { content: GOOD_DREAM },
    })

    const bubble = await server.handle('POST', '/bubbles', {
      body: {
        content: GOOD_DREAM,
        classificationToken,
        tag: '합격 응원',
        messageToBuyer: '응원해요',
      },
    })

    expect(bubble).toMatchObject({ status: 'ON_SALE', mine: true, tag: '합격 응원' })
    const dream = state().dreams.find((item) => item.content === GOOD_DREAM)
    expect(dream.status).toBe('SEALED')
  })

  it('보관한 꿈을 맡기고 진열을 취소하면 다시 KEPT가 되고, 두 번 맡기면 409', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
      body: { content: GOOD_DREAM },
    })
    const dream = await server.handle('POST', '/me/dreams', {
      body: { content: GOOD_DREAM, classificationToken },
    })

    const bubble = await server.handle('POST', '/bubbles', {
      body: { dreamId: dream.id, tag: '합격 응원' },
    })
    await expect(
      server.handle('POST', '/bubbles', { body: { dreamId: dream.id, tag: '합격 응원' } }),
    ).rejects.toMatchObject({ status: 409 })
    await server.handle('POST', `/bubbles/${bubble.id}/withdraw`)

    expect(state().dreams.find((item) => item.id === dream.id).status).toBe('KEPT')
  })

  it('길몽이 아니면 맡길 수 없다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')
    const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
      body: { content: BAD_DREAM },
    })

    await expect(
      server.handle('POST', '/bubbles', {
        body: { content: BAD_DREAM, classificationToken, tag: '합격 응원' },
      }),
    ).rejects.toBeTruthy()
  })
})
