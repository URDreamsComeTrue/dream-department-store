import { ApiError } from '@/api/ApiError'
import { createMockDb } from '@/api/mock/mockDb'
import { settleAuctions } from '@/api/mock/routes/auctionRoutes'
import { mockRoutes } from '@/api/mock/routes'

/** 실제 네트워크처럼 응답이 조금 늦게 오게 해서, 버튼 비활성화 같은 처리를 화면에서 확인할 수 있게 합니다. */
const DEFAULT_LATENCY_MS = 250

/**
 * '/me/dreams/:dreamId' 같은 경로 패턴을 정규식으로 바꿉니다.
 * @param {string} pattern
 */
function compilePath(pattern) {
  const names = []
  const source = pattern.replace(/:([a-zA-Z]+)/g, (_, name) => {
    names.push(name)
    return '([^/]+)'
  })
  return { regex: new RegExp(`^${source}$`), names }
}

const compiledRoutes = mockRoutes.map((route) => ({ ...route, ...compilePath(route.path) }))

function findRoute(method, path) {
  for (const route of compiledRoutes) {
    if (route.method !== method) {
      continue
    }
    const match = route.regex.exec(path)
    if (match) {
      const params = Object.fromEntries(
        route.names.map((name, index) => [name, decodeURIComponent(match[index + 1])]),
      )
      return { route, params }
    }
  }
  return null
}

/**
 * 브라우저 안에서 API 명세대로 대답하는 가짜 서버를 만듭니다.
 * handler 하나가 실패하면 그 안에서 바꾼 상태를 모두 되돌립니다. (한 요청 = 한 트랜잭션)
 *
 * @param {{
 *   storage: { getItem(key: string): string | null, setItem(key: string, value: string): void },
 *   now?: () => number,
 *   random?: () => number,
 *   latencyMs?: number,
 * }} options
 */
export function createMockServer({
  storage,
  now = () => Date.now(),
  random = Math.random,
  latencyMs = DEFAULT_LATENCY_MS,
}) {
  const db = createMockDb(storage, now, random)

  async function handle(method, path, { body = undefined, query = {} } = {}) {
    if (latencyMs > 0) {
      await new Promise((resolve) => setTimeout(resolve, latencyMs))
    }
    const found = findRoute(method, path)
    if (!found) {
      throw new ApiError(404, 'C404', '없는 주소예요.')
    }
    // 실제 서버는 몇 초마다 마감 시각이 지난 경매를 정리합니다. 목업은 요청이 올 때마다 먼저 정리합니다.
    settleAuctions({ db, state: db.state, now: now() })
    const snapshot = structuredClone(db.state)
    try {
      const result = found.route.handler({
        db,
        state: db.state,
        now: now(),
        random,
        params: found.params,
        body: body ?? {},
        query,
      })
      db.save()
      return result === undefined ? null : structuredClone(result)
    } catch (error) {
      db.replace(snapshot)
      if (error instanceof ApiError) {
        throw error
      }
      throw new ApiError(500, 'C500', '잠시 후 다시 시도해 주세요.')
    }
  }

  return { handle, db }
}
