import { afterEach, describe, expect, it } from 'vitest'
import { TEST_NOW, loginAs, resetTransport, useTestServer } from './testServer'

const HOUR = 3600_000

async function buyOne(server, state) {
  await loginAs(server, 'test_buyer')
  const store = state().members.find((member) => member.loginId === 'sample_store')
  const bubble = state().bubbles.find(
    (item) => item.sellerId === store.id && item.status === 'ON_SALE',
  )
  const { purchaseId } = await server.handle('POST', `/bubbles/${bubble.id}/purchase`, { body: {} })
  return { purchaseId, bubble }
}

function walletOf(state, loginId) {
  const member = state().members.find((item) => item.loginId === loginId)
  return state().wallets[member.id]
}

describe('목업 서버 데려온 꿈 API', () => {
  afterEach(resetTransport)

  it('봉인을 열기 전에는 꿈을 적용할 수 없다', async () => {
    const { server, state } = useTestServer()
    const { purchaseId } = await buyOne(server, state)

    await expect(server.handle('POST', `/me/purchases/${purchaseId}/effect`)).rejects.toMatchObject(
      { status: 422 },
    )
  })

  it('다른 꿈을 적용하면 이전 꿈은 풀리고, 다시 적용해도 24시간은 처음부터 이어서 흐른다', async () => {
    const { server, state, clock } = useTestServer()
    const first = await buyOne(server, state)
    const second = await buyOne(server, state)
    for (const id of [first.purchaseId, second.purchaseId]) {
      await server.handle('POST', `/me/purchases/${id}/open`)
    }

    const { effectUntil } = await server.handle('POST', `/me/purchases/${first.purchaseId}/effect`)

    expect(Date.parse(effectUntil)).toBe(TEST_NOW + 24 * HOUR)

    clock.now += HOUR
    await server.handle('POST', `/me/purchases/${second.purchaseId}/effect`)
    const statusOf = async (id) =>
      (await server.handle('GET', '/me/purchases')).purchases.find((item) => item.id === id)
    expect(await statusOf(first.purchaseId)).toMatchObject({ status: 'KEPT', effectUntil })
    const profile = await server.handle('GET', '/me/profile')
    expect(profile.effect).toMatchObject({ purchaseId: second.purchaseId })

    const again = await server.handle('POST', `/me/purchases/${first.purchaseId}/effect`)
    expect(again.effectUntil).toBe(effectUntil)
    await server.handle('POST', `/me/purchases/${second.purchaseId}/effect`)

    clock.now = TEST_NOW + 24 * HOUR
    expect((await statusOf(first.purchaseId)).status).toBe('STAR')
    expect((await statusOf(second.purchaseId)).status).toBe('APPLIED')
  })

  it('24시간이 지나면 조회할 때 별로 바뀐다', async () => {
    const { server, state, clock } = useTestServer()
    const { purchaseId } = await buyOne(server, state)
    await server.handle('POST', `/me/purchases/${purchaseId}/open`)
    await server.handle('POST', `/me/purchases/${purchaseId}/effect`)

    clock.now += 24 * HOUR
    const { purchases } = await server.handle('GET', '/me/purchases')

    expect(purchases[0].status).toBe('STAR')
    expect(state().stars).toHaveLength(1)
  })

  it('별로 놓아주면 별자리 진행을 돌려주고, 고마운 마음은 한 번만 서로 +10', async () => {
    const { server, state } = useTestServer()
    const { purchaseId, bubble } = await buyOne(server, state)
    await server.handle('POST', `/me/purchases/${purchaseId}/open`)
    await server.handle('POST', `/me/purchases/${purchaseId}/effect`)

    const star = await server.handle('POST', `/me/purchases/${purchaseId}/release`)
    const buyerBefore = walletOf(state, 'test_buyer')
    const review = await server.handle('POST', `/me/purchases/${purchaseId}/review`, {
      body: { reactions: ['LIKED', 'HELPED'], message: '고마워요' },
    })

    expect(star).toMatchObject({ tag: bubble.tag, starCount: 1, completed: false })
    expect(review.balance).toBe(buyerBefore + 10)
    await expect(
      server.handle('POST', `/me/purchases/${purchaseId}/review`, {
        body: { reactions: ['LIKED'] },
      }),
    ).rejects.toMatchObject({ status: 409 })
  })

  it('별이 되기 전에는 고마운 마음을 보낼 수 없고, 빈 후기도 받지 않는다', async () => {
    const { server, state } = useTestServer()
    const { purchaseId } = await buyOne(server, state)

    await expect(
      server.handle('POST', `/me/purchases/${purchaseId}/review`, {
        body: { reactions: ['LIKED'] },
      }),
    ).rejects.toMatchObject({ status: 422 })
    state().purchases[0].status = 'STAR'
    await expect(
      server.handle('POST', `/me/purchases/${purchaseId}/review`, { body: { reactions: [] } }),
    ).rejects.toMatchObject({ status: 400 })
  })
})
