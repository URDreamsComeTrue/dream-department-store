import { describe, expect, it } from 'vitest'
import { createMemoryStorage, createMockDb, MOCK_DB_KEY } from '@/api/mock/mockDb'

describe('mockDb', () => {
  it('특별관 이전에 저장된 데이터는 지우지 않고 예시 경매만 더한다', () => {
    const storage = createMemoryStorage()
    const old = structuredClone(
      createMockDb(
        storage,
        () => 0,
        () => 0,
      ).state,
    )
    delete old.auctions
    old.wallets[2] = 123
    storage.setItem(MOCK_DB_KEY, JSON.stringify(old))

    const { state } = createMockDb(
      storage,
      () => 0,
      () => 0,
    )

    expect(state.wallets[2]).toBe(123)
    expect(state.auctions).toHaveLength(4)
  })
})
