import { afterEach, describe, expect, it } from 'vitest'
import { loginAs, resetTransport, useTestServer } from './testServer'

const DAY = 24 * 3600_000

describe('목업 서버 별빛 수첩 API', () => {
  afterEach(resetTransport)

  it('출석은 하루 한 번, 3일 연속이면 보너스를 더한다', async () => {
    const { server, clock } = useTestServer()
    await loginAs(server, 'test_buyer')

    const first = await server.handle('POST', '/attendances')
    await expect(server.handle('POST', '/attendances')).rejects.toMatchObject({ status: 409 })
    clock.now += DAY
    await server.handle('POST', '/attendances')
    clock.now += DAY
    const third = await server.handle('POST', '/attendances')

    expect(first).toMatchObject({ reward: 10, streak: 1, balance: 510 })
    expect(third).toMatchObject({ reward: 30, streak: 3 })
    const month = await server.handle('GET', '/attendances', { query: { month: '2026-12' } })
    expect(month.dates).toEqual(['2026-12-21', '2026-12-22', '2026-12-23'])
  })

  it('별빛 잡기는 최대 20, 하루 3판까지', async () => {
    const { server } = useTestServer()
    await loginAs(server, 'test_buyer')

    const first = await server.handle('POST', '/me/star-catcher/plays', {
      body: { caughtStars: 35 },
    })
    await server.handle('POST', '/me/star-catcher/plays', { body: { caughtStars: 3 } })
    const third = await server.handle('POST', '/me/star-catcher/plays', {
      body: { caughtStars: 0 },
    })

    expect(first).toMatchObject({ reward: 20, remainingPlays: 2, balance: 520 })
    expect(third).toMatchObject({ reward: 0, remainingPlays: 0 })
    await expect(
      server.handle('POST', '/me/star-catcher/plays', { body: { caughtStars: 1 } }),
    ).rejects.toMatchObject({ status: 409 })
    expect(await server.handle('GET', '/me/star-catcher/today')).toEqual({ remainingPlays: 0 })
  })

  it('별빛 내역은 최근 것부터 돌려준다', async () => {
    const { server, clock } = useTestServer()
    await loginAs(server, 'test_buyer')
    clock.now += 1000
    await server.handle('POST', '/attendances')

    const { history } = await server.handle('GET', '/me/starlight-history', { query: { size: 2 } })

    expect(history).toHaveLength(2)
    expect(history[0]).toMatchObject({ amount: 10, reason: '출석' })
  })
})
