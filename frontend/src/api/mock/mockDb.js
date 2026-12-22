import { addSampleAuctions, createSeedState } from '@/api/mock/mockSeed'

export const MOCK_DB_KEY = 'mongsang-mock-db-v1'

/** 테스트용 메모리 저장소. localStorage와 같은 getItem/setItem/removeItem만 흉내 냅니다. */
export function createMemoryStorage() {
  const map = new Map()
  return {
    getItem: (key) => (map.has(key) ? map.get(key) : null),
    setItem: (key, value) => map.set(key, String(value)),
    removeItem: (key) => map.delete(key),
  }
}

/**
 * 목업 서버의 "DB"입니다. 상태 전체를 JSON 한 덩어리로 storage에 저장합니다.
 * 실제 서버라면 MySQL 테이블이 할 일을 흉내 냅니다.
 *
 * @param {{ getItem(key: string): string | null, setItem(key: string, value: string): void }} storage
 * @param {() => number} now
 * @param {() => number} random
 */
export function createMockDb(storage, now, random) {
  function load() {
    try {
      const saved = JSON.parse(storage.getItem(MOCK_DB_KEY) ?? 'null')
      if (saved && saved.version === 1) {
        // 특별관이 생기기 전에 저장된 목업 데이터면 예시 경매만 더해 줍니다.
        if (!saved.auctions) addSampleAuctions(saved, now())
        return saved
      }
    } catch {
      // 깨진 데이터면 처음 상태로 다시 만듭니다.
    }
    return createSeedState(now(), random)
  }

  let state = load()

  return {
    get state() {
      return state
    },
    /** 오류가 나면 handler가 바꾼 내용을 되돌리기 위해(트랜잭션 롤백 흉내) 상태를 통째로 바꿉니다. */
    replace(next) {
      state = next
    },
    save() {
      try {
        storage.setItem(MOCK_DB_KEY, JSON.stringify(state))
      } catch {
        // 저장 공간이 가득 차도 화면은 계속 동작하게 둡니다.
      }
    },
    /** @param {string} name 컬렉션 이름 */
    nextId(name) {
      state.seq[name] = (state.seq[name] ?? 0) + 1
      return state.seq[name]
    },
  }
}
