import { describe, expect, it, vi } from 'vitest'
import { ApiError } from '@/api/ApiError'
import { createHttpTransport, toQueryString } from '@/api/httpTransport'

/** fetch 대신 끼워 넣을 가짜 응답을 만듭니다. */
function fakeFetch(status, bodyText = '') {
  return vi.fn(async () => new Response(bodyText === '' ? null : bodyText, { status }))
}

describe('toQueryString', () => {
  it('값이 있는 항목만 주소 뒤에 붙인다', () => {
    expect(toQueryString({ filter: 'KEPT', page: 0, tag: undefined, empty: '', none: null })).toBe(
      '?filter=KEPT&page=0',
    )
  })

  it('보낼 값이 없으면 빈 문자열이다', () => {
    expect(toQueryString(undefined)).toBe('')
    expect(toQueryString({})).toBe('')
  })

  it('한국어 값은 주소에 쓸 수 있게 바꾼다', () => {
    expect(toQueryString({ tag: '합격 응원' })).toBe('?tag=%ED%95%A9%EA%B2%A9+%EC%9D%91%EC%9B%90')
  })
})

describe('createHttpTransport', () => {
  it('/api를 붙인 주소로 보내고 JSON 응답을 돌려준다', async () => {
    const fetchImpl = fakeFetch(200, '{"remainingPlays":3}')
    const transport = createHttpTransport({ fetchImpl })

    const result = await transport('GET', '/me/star-catcher/today', { query: { size: 20 } })

    expect(result).toEqual({ remainingPlays: 3 })
    const [url, init] = fetchImpl.mock.calls[0]
    expect(url).toBe('/api/me/star-catcher/today?size=20')
    expect(init.method).toBe('GET')
    expect(init.credentials).toBe('same-origin')
    expect(init.body).toBeUndefined()
  })

  it('body가 있으면 JSON으로 보낸다', async () => {
    const fetchImpl = fakeFetch(201, '{"reward":5}')
    const transport = createHttpTransport({ fetchImpl })

    await transport('POST', '/me/star-catcher/plays', { body: { caughtStars: 5 } })

    const [, init] = fetchImpl.mock.calls[0]
    expect(init.headers['Content-Type']).toBe('application/json')
    expect(init.body).toBe('{"caughtStars":5}')
  })

  it('본문 없는 성공(204, 202)은 null을 돌려준다', async () => {
    const transport = createHttpTransport({ fetchImpl: fakeFetch(204) })

    expect(await transport('POST', '/auth/logout', {})).toBeNull()
  })

  it('백엔드 오류 형식 { code, message }를 ApiError로 바꾼다', async () => {
    const transport = createHttpTransport({
      fetchImpl: fakeFetch(409, '{"code":"W001","message":"오늘은 이미 출석했어요."}'),
    })

    const error = await transport('POST', '/attendances', {}).catch((caught) => caught)

    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(409)
    expect(error.code).toBe('W001')
    expect(error.message).toBe('오늘은 이미 출석했어요.')
  })

  it('약속한 형식이 아닌 서버 오류는 연결 실패 안내로 바꾼다', async () => {
    const transport = createHttpTransport({ fetchImpl: fakeFetch(502, '<html>Bad Gateway</html>') })

    const error = await transport('GET', '/auth/me', {}).catch((caught) => caught)

    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(502)
    expect(error.code).toBe('C502')
    expect(error.message).toBe('서버에 연결하지 못했어요. 잠시 후 다시 시도해 주세요.')
  })

  it('네트워크가 끊기면 status 0인 ApiError를 던진다', async () => {
    const transport = createHttpTransport({
      fetchImpl: vi.fn(async () => {
        throw new TypeError('Failed to fetch')
      }),
    })

    const error = await transport('GET', '/auth/me', {}).catch((caught) => caught)

    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(0)
    expect(error.code).toBe('NETWORK')
  })
})
