import { afterEach, describe, expect, it } from 'vitest'
import { loginAs, resetTransport, useTestServer } from './testServer'

const GOOD_DREAM = '시험장 문이 하나씩 열리고 따뜻한 빛이 쏟아졌어요.'
const HOUR = 3600_000

async function openByToken(server, content = GOOD_DREAM) {
  const { classificationToken } = await server.handle('POST', '/dreams/classifications', {
    body: { content },
  })
  return server.handle('POST', '/auctions', { body: { content, classificationToken } })
}

function memberId(state, loginId) {
  return state.members.find((member) => member.loginId === loginId).id
}

function bid(server, auctionId, amount) {
  return server.handle('POST', `/auctions/${auctionId}/bids`, { body: { amount } })
}

describe('목업 서버 경매 API', () => {
  afterEach(resetTransport)

  it('비회원도 볼 수 있고, 꿈 이야기와 회원 정보는 넣지 않는다', async () => {
    const { server } = useTestServer()

    const { open, ended } = await server.handle('GET', '/auctions')

    expect(open).toHaveLength(4)
    expect(ended).toHaveLength(0)
    open.forEach((auction) => {
      expect(auction).toMatchObject({ mine: false, leading: false, status: 'OPEN' })
      for (const key of ['content', 'reading', 'dreamId', 'sellerId', 'highestBidderId']) {
        expect(auction).not.toHaveProperty(key)
      }
    })
  })

  it('길몽을 올리면 별 등급 x 20이 시작가이고, 보관함에서는 경매 중이 된다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_seller')

    const auction = await openByToken(server)

    expect(auction).toMatchObject({ mine: true, bidCount: 0, startPrice: auction.grade * 20 })
    expect(auction.minimumNextBid).toBe(auction.startPrice)
    expect(Date.parse(auction.endsAt) - Date.parse(auction.createdAt)).toBe(48 * HOUR)
    const page = await server.handle('GET', '/me/dreams', { query: { filter: 'AUCTION' } })
    expect(page.counts.AUCTION).toBe(1)
    expect(page.dreams[0]).toMatchObject({ status: 'AUCTIONED', auction: { id: auction.id } })
  })

  it('입찰하면 바로 맡기고, 밀려나면 전부 돌려받는다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_seller')
    const target = state().auctions[0]
    const first = await bid(server, target.id, 250)
    expect(first.balance).toBe(250)
    expect(first.auction).toMatchObject({ leading: true, currentPrice: 250, minimumNextBid: 260 })

    await loginAs(server, 'test_buyer')
    await expect(bid(server, target.id, 259)).rejects.toMatchObject({ code: 'X007' })
    const second = await bid(server, target.id, 260)

    expect(second.balance).toBe(240)
    expect(state().wallets[memberId(state(), 'test_seller')]).toBe(500)
    await expect(bid(server, target.id, 300)).rejects.toMatchObject({ code: 'X006' })
  })

  it('별빛이 모자라거나 내 경매면 입찰할 수 없다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_seller')
    const mine = await openByToken(server)

    await expect(bid(server, mine.id, 100)).rejects.toMatchObject({ code: 'X005' })
    await expect(bid(server, state().auctions[0].id, 501)).rejects.toMatchObject({ code: 'B002' })
    expect(state().auctions[0].highestBid).toBe(240)
  })

  it('마감되면 낙찰금은 판매자에게, 꿈은 낙찰자의 데려온 꿈으로 간다', async () => {
    const { server, clock, state } = useTestServer()
    await loginAs(server, 'test_seller')
    const auction = await openByToken(server)
    await loginAs(server, 'test_buyer')
    await bid(server, auction.id, 150)
    clock.now += 48 * HOUR

    const { ended } = await server.handle('GET', '/auctions')
    const { purchases } = await server.handle('GET', '/me/purchases')

    expect(ended.find((item) => item.id === auction.id)).toMatchObject({
      status: 'SOLD',
      leading: true,
    })
    expect(purchases[0]).toMatchObject({ fromAuction: true, opened: false })
    expect(state().wallets[memberId(state(), 'test_seller')]).toBe(650)
    expect(state().wallets[memberId(state(), 'test_buyer')]).toBe(350)
    const { bubbles } = await server.handle('GET', '/bubbles', { query: { size: 100 } })
    expect(bubbles.some((bubble) => bubble.takenByMe)).toBe(false)
  })

  it('입찰 없이 마감되면 유찰되고 꿈은 보관함으로 돌아온다', async () => {
    const { server, clock } = useTestServer()
    await loginAs(server, 'test_seller')
    const auction = await openByToken(server)
    clock.now += 48 * HOUR

    const { ended } = await server.handle('GET', '/auctions')
    const { dreams } = await server.handle('GET', '/me/dreams', { query: { filter: 'KEPT' } })

    expect(ended.find((item) => item.id === auction.id).status).toBe('UNSOLD')
    expect(dreams[0]).toMatchObject({ content: GOOD_DREAM, auction: null })
  })

  it('입찰이 없을 때만 내릴 수 있다', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_seller')
    const first = await openByToken(server)
    await server.handle('POST', `/auctions/${first.id}/cancel`)
    const second = await openByToken(server)
    await loginAs(server, 'test_buyer')
    await bid(server, second.id, second.minimumNextBid)
    await loginAs(server, 'test_seller')

    await expect(server.handle('POST', `/auctions/${second.id}/cancel`)).rejects.toMatchObject({
      code: 'X004',
    })
  })

  it('최고 입찰자는 경매가 끝나기 전에 탈퇴할 수 없다', async () => {
    const { server, state } = useTestServer()
    await loginAs(server, 'test_buyer')
    await bid(server, state().auctions[0].id, 250)

    await expect(
      server.handle('DELETE', '/me/account', { body: { password: 'test1234' } }),
    ).rejects.toMatchObject({ code: 'X008' })
    expect(state().members.some((member) => member.loginId === 'test_buyer')).toBe(true)
  })
})
