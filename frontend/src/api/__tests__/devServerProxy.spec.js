// @vitest-environment node
import { describe, expect, it } from 'vitest'
import viteConfig, { API_PROXY_TARGET } from '../../../vite.config.js'

// 개발 서버가 /api 요청을 백엔드로 넘기는지 확인합니다. (소셜 로그인 콜백과 세션 쿠키가 여기에 기대고 있습니다)
describe('vite 개발 서버 proxy', () => {
  const apiProxy = viteConfig.server.proxy['/api']

  it('/api 요청을 백엔드 주소로 넘긴다', () => {
    expect(apiProxy.target).toBe(API_PROXY_TARGET)
  })

  it('따로 지정하지 않으면 로컬 백엔드(8080)로 넘긴다', () => {
    expect(API_PROXY_TARGET).toBe('http://localhost:8080')
  })

  it('Host 헤더를 바꾸지 않아 쿠키와 리다이렉트가 개발 서버 주소 기준으로 남는다', () => {
    expect(apiProxy.changeOrigin).toBe(false)
  })

  it('경로를 다시 쓰지 않아 /api가 그대로 백엔드에 전달된다', () => {
    expect(apiProxy.rewrite).toBeUndefined()
  })
})
