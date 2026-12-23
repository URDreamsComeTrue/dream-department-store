import { mount } from '@vue/test-utils'
import { afterEach, describe, expect, it } from 'vitest'
import { loginAs, resetTransport, TEST_NOW, useTestServer } from '@/api/mock/__tests__/testServer'
import KeptDreamCard from '@/components/KeptDreamCard.vue'

const STORY = '문이 열렸어요.'

async function classify(server) {
  const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
    body: { content: STORY },
  })
  return { content: STORY, classificationToken }
}

async function firstDream(server) {
  const { dreams } = await server.handle('GET', '/me/dreams')
  return dreams[0]
}

function mountCard(dream) {
  return mount(KeptDreamCard, { props: { dream, now: TEST_NOW } })
}

describe('KeptDreamCard', () => {
  afterEach(resetTransport)

  it('진열장에서 팔린 꿈은 응답에도 카드에도 이야기가 없고, 적은 날과 남긴 말로 구분한다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_seller')
    const body = { ...(await classify(server)), tag: '합격 응원', messageToBuyer: '잘 될 거예요' }
    const bubble = await server.handle('POST', '/bubbles', { body })
    expect(mountCard(await firstDream(server)).text()).toContain(STORY)

    await loginAs(server, 'test_buyer')
    const { purchaseId } = await server.handle('POST', `/bubbles/${bubble.id}/purchase`, {
      body: {},
    })
    const detail = await server.handle('GET', `/me/purchases/${purchaseId}`)
    await loginAs(server, 'test_seller')
    const sold = await firstDream(server)
    const text = mountCard(sold).text()

    expect(detail.content).toBe(STORY)
    expect(sold).toMatchObject({ status: 'GIVEN', content: null, reading: null })
    expect(JSON.stringify(sold)).not.toContain(STORY)
    expect(text).not.toContain('문이')
    expect(text).toContain('12월 21일에 적은 꿈')
    expect(text).toContain('설렘')
    expect(text).toContain('잘 될 거예요')
    expect(text).toContain('+30 별빛')
    expect(state().dreams.some((dream) => dream.content === STORY)).toBe(true)
  })

  it('특별관에서 낙찰된 꿈도 이야기를 보여 주지 않는다', async () => {
    const { server, clock } = useTestServer()
    await loginAs(server, 'test_seller')
    const auction = await server.handle('POST', '/auctions', { body: await classify(server) })
    await loginAs(server, 'test_buyer')
    await server.handle('POST', `/auctions/${auction.id}/bids`, {
      body: { amount: auction.minimumNextBid },
    })
    clock.now += 49 * 3600_000
    await server.handle('GET', '/auctions')
    await loginAs(server, 'test_seller')
    const won = await firstDream(server)
    const text = mountCard(won).text()

    expect(won).toMatchObject({ status: 'GIVEN', content: null, reading: null })
    expect(text).not.toContain('문이')
    expect(text).toContain('12월 21일에 적은 꿈')
    expect(text).toContain('특별관 낙찰')
  })
})
