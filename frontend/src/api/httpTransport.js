import { ApiError } from '@/api/ApiError'

const API_BASE_PATH = '/api'
const NETWORK_ERROR_MESSAGE = '서버에 연결하지 못했어요. 잠시 후 다시 시도해 주세요.'
const SERVER_ERROR_MESSAGE = '잠시 후 다시 시도해 주세요.'

/**
 * query 객체를 '?a=1&b=2'로 바꿉니다. 값이 비어 있는(undefined, null, '') 항목은 보내지 않습니다.
 * @param {Record<string, unknown> | undefined} query
 */
export function toQueryString(query) {
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query ?? {})) {
    if (value === undefined || value === null || value === '') continue
    params.append(key, String(value))
  }
  const text = params.toString()
  return text ? `?${text}` : ''
}

/** 응답 본문을 JSON으로 읽습니다. 본문이 없으면(204 등) null, JSON이 아니면 undefined를 돌려줍니다. */
async function readJson(response) {
  const text = await response.text()
  if (!text) return null
  try {
    return JSON.parse(text)
  } catch {
    return undefined
  }
}

/**
 * 실제 백엔드로 요청을 보내는 transport입니다. (api/client.js의 Transport 모양)
 *
 * - 주소는 '/api' + path 입니다. 개발 중에는 Vite proxy가 localhost:8080 으로 넘겨 줍니다.
 * - 로그인은 세션 쿠키(MONGSANG_SESSION)로 유지됩니다. 같은 주소라 credentials: 'same-origin'이면 쿠키가 자동으로 붙습니다.
 * - 실패 응답은 백엔드 GlobalExceptionHandler 형식 { code, message }를 ApiError로 바꿔 던집니다.
 *
 * @param {{ fetchImpl?: typeof fetch, basePath?: string }} [options] 테스트에서 fetch를 바꿔 끼울 수 있습니다.
 * @returns {import('@/api/client').Transport}
 */
export function createHttpTransport({
  fetchImpl = (...args) => fetch(...args),
  basePath = API_BASE_PATH,
} = {}) {
  return async (method, path, { body, query } = {}) => {
    const hasBody = body !== undefined && method !== 'GET'
    let response
    try {
      response = await fetchImpl(`${basePath}${path}${toQueryString(query)}`, {
        method,
        credentials: 'same-origin',
        headers: hasBody
          ? { Accept: 'application/json', 'Content-Type': 'application/json' }
          : { Accept: 'application/json' },
        body: hasBody ? JSON.stringify(body) : undefined,
      })
    } catch {
      throw new ApiError(0, 'NETWORK', NETWORK_ERROR_MESSAGE)
    }

    const json = await readJson(response)
    if (response.ok) {
      return json ?? null
    }
    if (json && typeof json.code === 'string') {
      throw new ApiError(response.status, json.code, json.message || SERVER_ERROR_MESSAGE)
    }
    // 백엔드가 꺼져 있어 proxy가 대신 답한 경우처럼 약속한 형식이 아닌 오류입니다.
    const message = response.status >= 500 ? NETWORK_ERROR_MESSAGE : SERVER_ERROR_MESSAGE
    throw new ApiError(response.status, `C${response.status}`, message)
  }
}
